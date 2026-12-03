package com.adamaho.goho.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.adamaho.goho.R
import com.adamaho.goho.api.generated.model.Book
import com.adamaho.goho.api.generated.model.BookUpload
import com.adamaho.goho.api.generated.model.BookUploadStatus
import com.adamaho.goho.theme.*
import com.adamaho.goho.ui.components.*
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.delay

data class BookListState(
    val books: List<Book> = emptyList(),
    val uploads: List<BookUpload> = emptyList(),
    val hasLoaded: Boolean = false,
    val loading: Boolean = false,
    val error: Boolean = false,
    val refreshing: Boolean = false,
    val refreshError: Boolean = false,
)

/**
 * Books content below the section title: a single flat A–Z list directly on the screen background,
 * with unfinished and failed scans pinned at the top. Saved rows open the book overlay on tap and
 * their options sheet on a hold, and failed scans open theirs on a tap or hold; [deleteEntry]
 * returns whether the deletion of the held book or scan was accepted, and [addAuthor] saves the
 * author typed for a held book without one. [uploadToReveal] scrolls to the top until that accepted
 * scan, or the book it saved, is listed. Open [search] filters the list in place once its query has
 * a key: only the matching saved books stay, under their count, and the list starts at the top
 * whenever the key changes, including on closing a filtered search.
 */
@Composable
internal fun BookOverview(
    state: BookListState,
    covers: ThumbnailCache,
    onRetryClick: () -> Unit,
    onRefresh: () -> Unit,
    onBookClick: (Book) -> Unit,
    deleteEntry: suspend (BookListEntry) -> Boolean,
    addAuthor: (bookId: String, author: String) -> Unit,
    search: SectionSearch,
    modifier: Modifier = Modifier,
    menuOpen: Boolean = false,
    uploadToReveal: UUID? = null,
    onUploadRevealed: () -> Unit = {},
) {
    val clock by rememberClock()
    val zone = ZoneId.systemDefault()
    val locale = LocalConfiguration.current.locales[0]
    val reduced = rememberReducedMotion()
    val entries =
        remember(state.books, state.uploads, locale) {
            bookListEntries(state.books, state.uploads, locale)
        }
    val listState = rememberLazyListState()
    // A scan that already succeeded is listed as its book, which may be one saved before.
    val uploadedEntryVisible =
        state.uploads
            .find { it.id == uploadToReveal }
            ?.let { upload ->
                entries.any {
                    when (it) {
                        is BookListEntry.Scan -> it.uploadId == upload.id
                        is BookListEntry.Saved ->
                            upload.status == BookUploadStatus.succeeded &&
                                it.book.id == upload.bookId
                    }
                }
            } ?: false
    LaunchedEffect(uploadToReveal, uploadedEntryVisible) {
        if (uploadToReveal == null) return@LaunchedEffect
        // Reset on return, then again when the scan's row arrives, as on Receipts.
        listState.scrollToItem(0)
        if (uploadedEntryVisible) onUploadRevealed()
    }
    // The held row's snapshot, so refreshes and its own deletion never change the open sheet.
    var optionsEntry by remember { mutableStateOf<BookListEntry?>(null) }
    val overlay = LocalBookOverlay.current
    // The open overlay and options sheet handle Back first, including while they delete.
    BackHandler(enabled = search.open && overlay?.open != true) { search.close() }
    val searchKey = if (search.open) bookSearchKey(search.query.text.toString()) else ""
    val matches = rememberBookMatches(entries, searchKey)
    // A new key, including closing a filtered search, starts the list at the top in the same
    // remeasure that applies the new rows. The request resets item animations, so from further down
    // it cuts straight to the top; rows fade and slide only when the list is already at the top.
    val shownKey = remember { arrayOf(searchKey) }
    SideEffect {
        if (shownKey[0] != searchKey) {
            shownKey[0] = searchKey
            listState.requestScrollToItem(0)
        }
    }
    val config = LocalConfiguration.current
    val expanded = config.fontScale >= 1.3f || config.screenWidthDp < GohoSpacing.compactWidth.value
    val optionsKey = optionsEntry?.key
    val focusManager = LocalFocusManager.current
    val rows =
        remember(
            clock,
            zone,
            locale,
            expanded,
            covers,
            onBookClick,
            optionsKey,
            search,
            focusManager,
        ) {
            // While searching, the keyboard goes away before a book's overlay or options open.
            fun closeKeyboard() {
                if (search.open) focusManager.clearFocus()
            }
            BookRowContext(
                now = clock,
                zone = zone,
                locale = locale,
                expanded = expanded,
                covers = covers,
                onBookClick = {
                    closeKeyboard()
                    onBookClick(it)
                },
                onBookOptions = {
                    closeKeyboard()
                    optionsEntry = it
                },
                optionsKey = optionsKey,
            )
        }
    val recovery = updateTransition(state.error, label = "List recovery")
    PullToRefresh(
        refreshing = state.refreshing,
        failed = state.refreshError || state.error,
        enabled =
            !menuOpen &&
                optionsEntry == null &&
                !search.open &&
                !state.loading &&
                (state.hasLoaded || state.error),
        onRefresh = onRefresh,
        refreshLabel = stringResource(R.string.books_refresh),
        progressLabel = stringResource(R.string.books_refreshing),
        modifier = modifier.fillMaxSize().padding(top = GohoSpacing.contentGap),
    ) {
        recovery.AnimatedContent(
            transitionSpec = {
                if (initialState && !targetState && !reduced)
                    (fadeIn(tween(GohoMotion.STATUS_CROSSFADE_MILLIS)) togetherWith
                            fadeOut(tween(GohoMotion.STATUS_CROSSFADE_MILLIS)))
                        .using(null)
                else (EnterTransition.None togetherWith ExitTransition.None).using(null)
            },
        ) { shownError ->
            BookListPage(
                state = state,
                entries = matches ?: entries,
                error = shownError,
                animateEntrance = !recovery.currentState,
                rows = rows,
                listState = listState,
                onRetryClick = onRetryClick,
                search = search.takeIf { it.open },
                searchKey = searchKey,
                modifier =
                    if (shownError != state.error) Modifier.clearAndSetSemantics {} else Modifier,
            )
        }
    }
    optionsEntry?.let { entry ->
        key(entry.key) {
            BookOptions(
                entry,
                clock,
                zone,
                locale,
                covers,
                onDelete = { deleteEntry(entry) },
                onDismiss = { optionsEntry = null },
                onAddAuthor =
                    (entry as? BookListEntry.Saved)
                        ?.book
                        ?.takeIf { it.author == null }
                        ?.let { book -> { author -> addAuthor(book.id, author) } },
            )
        }
    }
}

/** What every Books row shares. */
internal data class BookRowContext(
    val now: Instant,
    val zone: ZoneId,
    val locale: Locale,
    val expanded: Boolean,
    val covers: ThumbnailCache,
    val onBookClick: (Book) -> Unit,
    val onBookOptions: (BookListEntry) -> Unit,
    val optionsKey: String?,
)

/**
 * The flat Books list. Only the visible rows compose, each its own lazy item separated by quiet
 * inset dividers; a removed row fades out and can't be opened while the rows below slide up, and
 * the empty state waits for the last row to fade. While [search] is open the list pads for the
 * keyboard and dragging it puts the keyboard away; a non-empty [searchKey] means [entries] are its
 * matches, shown under their count, or the no-matches state. Rows the filter brings back fade in.
 */
@Composable
private fun BookListPage(
    state: BookListState,
    entries: List<BookListEntry>,
    error: Boolean,
    animateEntrance: Boolean,
    rows: BookRowContext,
    listState: LazyListState,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
    search: SectionSearch? = null,
    searchKey: String = "",
) {
    val showLoading = rememberLoadingVisible(state.loading)
    val reduced = rememberReducedMotion()
    val filtering = searchKey.isNotEmpty()
    // A new key swaps to or from no matches at once; deleting the last match fades its row first.
    val empty = rememberEmptyShown(entries.isEmpty(), resetKey = searchKey)
    // Rows check the current entries, so a row fading out can't reopen its book.
    val current by rememberUpdatedState(entries)
    // Rows return with a fade while filtering and as a filtered search closes.
    var filtered by remember { mutableStateOf(filtering) }
    LaunchedEffect(filtering) {
        if (!filtering && !reduced) delay(GohoMotion.SHEET_CONTENT_MILLIS.toLong())
        filtered = filtering
    }
    val fadeIn = filtering || filtered
    val count =
        pluralStringResource(
            R.plurals.books_count,
            entries.size,
            NumberFormat.getIntegerInstance(rows.locale).format(entries.size),
        )
    val noMatches = filtering && empty && !error
    val bottomPadding = GohoSpacing.listBottom + sectionBottomPadding(excludeIme = search != null)
    Box(modifier.fillMaxSize().then(if (search != null) Modifier.imePadding() else Modifier)) {
        if (noMatches && search != null) NoBookMatches(search)
        else if (error || (state.hasLoaded && empty)) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(bottom = bottomPadding)) {
                Column(
                    Modifier.fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                        .padding(
                            horizontal = GohoSpacing.screenMargin,
                            vertical = GohoSpacing.screenMargin,
                        ),
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (error)
                        LoadErrorState(
                            description = stringResource(R.string.books_load_failed_body),
                            onRetry = { if (state.error && !state.loading) onRetryClick() },
                            isRetrying = state.loading || !state.error,
                            showProgress = state.error && showLoading && !state.refreshing,
                        )
                    else NoBooksState(animateEntrance = animateEntrance)
                }
            }
        } else
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().headerFade(GohoTheme.colors.background),
                contentPadding = PaddingValues(bottom = bottomPadding),
            ) {
                // Books has no section labels, so the list starts below the header fade. The gap
                // is an item, so a row arriving first while the list is at the top shows rather
                // than lands above it.
                item("top", contentType = "top") {
                    Spacer(Modifier.height(GohoSpacing.headerFadeHeight))
                }
                if (!state.hasLoaded && state.loading)
                    item("loading", contentType = "loading") {
                        SkeletonScope(loading = true) {
                            // The dividers wait for the masks, so quick loads show no bare rules.
                            Column(
                                Modifier.fillMaxWidth()
                                    .skeletonContainer()
                                    .loadingSemantics(true, stringResource(R.string.books_loading)),
                            ) {
                                repeat(4) { index ->
                                    if (index > 0)
                                        ListDivider(
                                            GohoSpacing.bookDividerStart,
                                            GohoSpacing.textInset,
                                        )
                                    BookRow(
                                        null,
                                        rows.now,
                                        rows.zone,
                                        rows.locale,
                                        rows.expanded,
                                        rows.covers,
                                    )
                                }
                            }
                        }
                    }
                if (filtering)
                    item("count", contentType = "count") {
                        BookSearchCount(count, Modifier.listRowMotion(this, reduced, fadeIn = true))
                    }
                itemsIndexed(
                    entries,
                    key = { _, entry -> entry.key },
                    contentType = { _, _ -> "book" },
                ) { index, entry ->
                    Column(Modifier.listRowMotion(this, reduced, fadeIn = fadeIn)) {
                        if (index > 0)
                            ListDivider(GohoSpacing.bookDividerStart, GohoSpacing.textInset)
                        BookRow(
                            entry,
                            rows.now,
                            rows.zone,
                            rows.locale,
                            rows.expanded,
                            rows.covers,
                            onClick = rows.onBookClick,
                            onOptions = rows.onBookOptions,
                            optionsOpen = entry.key == rows.optionsKey,
                            leaving = { current.none { it.key == entry.key } },
                        )
                    }
                }
            }
        if (search != null) {
            DismissKeyboardOnDrag(listState.interactionSource)
            SearchAnnouncement(
                when {
                    noMatches -> noMatchesTitle(search)
                    filtering -> count
                    else -> ""
                },
                search,
            )
        }
    }
}
