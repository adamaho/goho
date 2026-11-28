package com.adamaho.goho.ui.main

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.DpSize
import com.adamaho.goho.api.generated.BookUploadsApi
import com.adamaho.goho.api.generated.BooksApi
import com.adamaho.goho.api.generated.model.Book
import com.adamaho.goho.api.generated.model.BookImageNotFound
import com.adamaho.goho.api.generated.model.BookNotFound
import com.adamaho.goho.api.generated.model.BookUpload
import com.adamaho.goho.api.generated.model.BookUploadNotFound
import com.adamaho.goho.api.generated.model.BookUploadStatus
import com.adamaho.goho.api.generated.model.PatchBookRequest
import com.adamaho.goho.api.isNotFound
import com.adamaho.goho.theme.GohoSpacing
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MultipartBody

/**
 * Books data owned by the activity, independent of receipts. Books and their cover scans refresh
 * together; a refresh joins or queues behind one already running, and a failure keeps the cached
 * list. A refresh that began before an accepted scan, a deletion or a saved author never drops the
 * scan, restores the deleted book or failed scan, or loses the author.
 */
internal class BookListController(
    private val scope: CoroutineScope,
    private val booksApi: BooksApi,
    private val uploadsApi: BookUploadsApi,
    private val deletions: PendingDeletions,
    private val feedback: Feedback,
    private val isOffline: () -> Boolean,
) {
    var state by mutableStateOf(BookListState())
        private set

    private val authors = PendingAuthors(scope)

    /**
     * Pending deletions stay hidden and pending authors shown even when an overlapping refresh
     * still returns the old book.
     */
    val visibleState: BookListState
        get() =
            state.copy(
                books =
                    state.books
                        .filterNot { deletions.contains(DeletionKey(DeletionKind.Book, it.id)) }
                        .map { book ->
                            authors
                                .author(book.id)
                                ?.takeIf { book.author == null }
                                ?.let { book.copy(author = it) } ?: book
                        },
                uploads =
                    state.uploads.filterNot {
                        deletions.contains(
                            DeletionKey(DeletionKind.BookUpload, it.id.toString()),
                        ) ||
                            (it.status == BookUploadStatus.succeeded &&
                                it.bookId?.let { id ->
                                    deletions.contains(DeletionKey(DeletionKind.Book, id))
                                } == true)
                    },
            )

    private var refreshAfterCurrent = false
    /** Counts local changes that a listing started earlier would miss. */
    private var changeRevision = 0L

    /** Keeps loaded covers across section switches; only books with a cover request one. */
    val covers =
        ThumbnailCache(
            DpSize(GohoSpacing.coverWidth, GohoSpacing.coverHeight),
            loadImage = ::loadCover,
        )

    fun refresh(userInitiated: Boolean = false) {
        if (state.loading) {
            if (userInitiated) {
                // Join the in-flight request instead of scheduling a duplicate pull refresh.
                state = state.copy(refreshing = true, refreshError = false)
            } else refreshAfterCurrent = true
            return
        }

        val revision = changeRevision
        state = state.copy(loading = true, refreshing = userInitiated, refreshError = false)
        scope.launch {
            try {
                // A scan succeeds in the same transaction that saves its book, so listing scans
                // first guarantees every succeeded scan's book is in the following list.
                val uploadsResponse = uploadsApi.bookUploadsList()
                val booksResponse = booksApi.booksList()
                val uploads = uploadsResponse.body()?.data
                val books = booksResponse.body()?.data
                state =
                    if (revision != changeRevision) reloadAfterChange()
                    else if (
                        uploadsResponse.isSuccessful &&
                            booksResponse.isSuccessful &&
                            uploads != null &&
                            books != null
                    )
                        BookListState(books = books, uploads = uploads, hasLoaded = true)
                    else failed()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                Log.w("GohoBooks", "Book listing failed", error)
                state = if (revision != changeRevision) reloadAfterChange() else failed()
            } finally {
                if (refreshAfterCurrent) {
                    refreshAfterCurrent = false
                    refresh(userInitiated = state.refreshing)
                }
            }
        }
    }

    /** Polls while a scan is queued or processing. Run it only while the activity is started. */
    suspend fun pollPendingUploads() {
        snapshotFlow {
            state.uploads.any {
                it.status == BookUploadStatus.queued || it.status == BookUploadStatus.processing
            }
        }
            .collectLatest { hasPendingUploads ->
                if (hasPendingUploads) {
                    while (true) {
                        delay(5_000)
                        if (!state.loading) refresh()
                    }
                }
            }
    }

    /**
     * Uploads a cover scan; only the server's 202 with a scan that hasn't failed counts as
     * accepted. The accepted scan joins the top of a loaded list right away, then the list
     * refreshes. Returns its ID, or null when the upload wasn't accepted.
     */
    suspend fun upload(cover: MultipartBody.Part): UUID? =
        try {
            val response = uploadsApi.bookUploadsCreate(cover)
            val upload = response.body()?.data
            if (
                response.code() == 202 && upload != null && upload.status != BookUploadStatus.failed
            ) {
                changeRevision++
                if (state.hasLoaded)
                    state =
                        state.copy(
                            uploads =
                                listOf(upload) + state.uploads.filterNot { it.id == upload.id },
                        )
                refresh()
                upload.id
            } else {
                Log.w("GohoBooks", "Book upload was not accepted: ${response.code()}")
                null
            }
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            Log.w("GohoBooks", "Book upload failed", error)
            null
        }

    /**
     * Accepts a confirmed deletion immediately; the activity-owned operation reconciles failures
     * before restoring the book. Raw data changes only once its absence is confirmed.
     */
    suspend fun delete(bookId: String): Boolean =
        deletions.start(DeletionKey(DeletionKind.Book, bookId)) {
            val deleted =
                deleteAndConfirm(
                    delete = { booksApi.booksDelete(bookId) },
                    lookup = { booksApi.booksGet(bookId) },
                    notFound = BookNotFound.serializer(),
                )
            if (deleted) removeBook(bookId) else refresh()
            deleted
        }

    /** The listed book with this ID that can take an author: not being deleted and without one. */
    fun authorless(bookId: String): Book? =
        visibleState.books.find { it.id == bookId }?.takeIf { it.author == null }

    /**
     * [book] as a snapshot, such as the book overlay's, should show it: with an author added since
     * it was taken, whether saved or still pending. A listed author wins, as in [visibleState].
     */
    fun current(book: Book): Book {
        if (book.author != null) return book
        val author = state.books.find { it.id == book.id }?.author ?: authors.author(book.id)
        return if (author == null) book else book.copy(author = author)
    }

    /**
     * Shows [author] on a book without one at once and saves it in the background. Only the
     * server's book replaces the listed one, before the pending author is released; a conflict or
     * failure drops it and reports through [feedback], keeping the trimmed text for Edit or Try
     * again. [retry] checks the book first so it doesn't overwrite an author that arrived since.
     * Books that are gone, being deleted or already have an author are left alone.
     */
    fun addAuthor(bookId: String, author: String, retry: Boolean = false) {
        val name = author.trim()
        if (name.isEmpty() || authorless(bookId) == null) return
        authors.start(bookId, name) {
            when (
                val outcome =
                    patchAndConfirm(
                        patch = { booksApi.booksPatch(bookId, PatchBookRequest(author = name)) },
                        lookup = { booksApi.booksGet(bookId) },
                        lookupFirst = retry,
                    )
            ) {
                is AuthorOutcome.Saved -> {
                    changeRevision++
                    state =
                        state.copy(
                            books = state.books.map { if (it.id == bookId) outcome.book else it },
                        )
                }
                AuthorOutcome.Missing -> removeBook(bookId)
                AuthorOutcome.Conflict ->
                    feedback.send(FeedbackMessage.AuthorConflict(bookId, name))
                is AuthorOutcome.Failed -> {
                    feedback.send(
                        FeedbackMessage.AuthorFailed(
                            bookId,
                            name,
                            offline = outcome.unanswered && isOffline(),
                        ),
                    )
                    refresh()
                }
            }
        }
    }

    /** Commits a book's confirmed absence, with the scans that saved it. */
    private fun removeBook(bookId: String) {
        changeRevision++
        state =
            state.copy(
                books = state.books.filterNot { it.id == bookId },
                uploads =
                    state.uploads.filterNot {
                        it.status == BookUploadStatus.succeeded && it.bookId == bookId
                    },
            )
    }

    /** Deletes a held Books row: a saved book, or a failed scan. */
    suspend fun delete(entry: BookListEntry): Boolean =
        when (entry) {
            is BookListEntry.Saved -> delete(entry.book.id)
            is BookListEntry.Scan -> deleteUpload(entry)
        }

    /**
     * Deletes a failed cover scan in the same way as a book; queued and processing scans can't be
     * deleted, so they're never accepted.
     */
    private suspend fun deleteUpload(scan: BookListEntry.Scan): Boolean {
        if (!scan.failed) return false
        return deletions.start(DeletionKey(DeletionKind.BookUpload, scan.uploadId.toString())) {
            val deleted =
                deleteAndConfirm(
                    delete = { uploadsApi.bookUploadsDelete(scan.uploadId) },
                    lookup = { uploadsApi.bookUploadsGet(scan.uploadId) },
                    notFound = BookUploadNotFound.serializer(),
                )
            if (deleted) {
                changeRevision++
                state = state.copy(uploads = state.uploads.filterNot { it.id == scan.uploadId })
            } else refresh()
            deleted
        }
    }

    /** The full-size cover for the book overlay and photo viewer, outside the thumbnail cache. */
    suspend fun loadFullCover(bookId: String): ImageBitmap? =
        loadCover(bookId)?.let { decodePhoto(it) }

    /**
     * A listing that began before a local change may still include a deleted book or miss an
     * accepted scan, so its result, success or failure, is dropped and the list reloads.
     */
    private fun reloadAfterChange(): BookListState {
        refreshAfterCurrent = true
        return state.copy(loading = false)
    }

    private fun failed() =
        state.copy(
            loading = false,
            refreshing = false,
            error = !state.hasLoaded,
            refreshError = state.hasLoaded,
        )

    private suspend fun loadCover(bookId: String): ByteArray? =
        try {
            val response = booksApi.booksGetImage(bookId)
            when {
                response.isSuccessful ->
                    withContext(Dispatchers.IO) { response.body()?.use { it.bytes() } }
                response.isNotFound(BookImageNotFound.serializer()) -> null
                else -> {
                    Log.w("GohoBooks", "Book cover request failed: ${response.code()}")
                    null
                }
            }
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            Log.w("GohoBooks", "Book cover failed to load", error)
            null
        }
}
