package com.adamaho.goho.ui.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import com.adamaho.goho.R
import com.adamaho.goho.api.generated.model.Book
import com.adamaho.goho.theme.*
import com.adamaho.goho.ui.components.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Shared book presentation for Books rows and the options-sheet header. A null [entry] keeps the
 * same layout for skeleton loading. Saved books show no category tag here, so their text takes the
 * full width; only the book overlay shows the category. A scan's upload tag sits at the bottom end,
 * past a wider gap than the cover's; [expanded] moves it below the text for large fonts and narrow
 * screens. Saved titles wrap; scan labels and skeleton rows stay on one line. Only rows set
 * [liftCover], so the sheet header never registers a second shared cover for the book overlay. A
 * saved book's metadata is its author, or a dash without one, then the reading level unless rows
 * clear [showReadingLevel]; saved list rows keep the author on one line at any size, while sheet
 * headers and scan timestamps wrap when [expanded]. Both rows and the sheet header are
 * display-only.
 */
@Composable
internal fun BookSummary(
    entry: BookListEntry?,
    now: Instant,
    zone: ZoneId,
    locale: Locale,
    expanded: Boolean,
    covers: ThumbnailCache,
    modifier: Modifier = Modifier,
    liftCover: Boolean = false,
    showReadingLevel: Boolean = true,
) {
    val c = GohoTheme.colors
    val scan = entry as? BookListEntry.Scan
    val title =
        when (entry) {
            null -> ""
            is BookListEntry.Saved -> entry.book.title
            is BookListEntry.Scan ->
                stringResource(if (entry.failed) R.string.book_unknown else R.string.book_new)
        }
    Row(
        modifier.semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookCover(entry, covers, liftCover)
        Spacer(Modifier.width(GohoSpacing.bookCoverToText))
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(GohoSpacing.lineGap),
        ) {
            Text(
                title,
                modifier = Modifier.fillMaxWidth().skeleton(fraction = 0.8f),
                style = GohoTheme.type.rowTitle,
                color = if (entry is BookListEntry.Saved) c.textPrimary else c.textSecondary,
                maxLines = if (entry is BookListEntry.Saved) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
            )
            BookMetadata(entry, now, zone, locale, expanded, showReadingLevel)
            if (scan != null && expanded)
                BookUploadTag(processing = !scan.failed, Modifier.align(Alignment.End))
        }
        if (scan != null && !expanded) {
            Spacer(Modifier.width(GohoSpacing.textToTag))
            BookUploadTag(
                processing = !scan.failed,
                Modifier.align(Alignment.Bottom).widthIn(max = GohoSpacing.tagMaxWidth),
            )
        }
    }
}

/** The author and reading level joined, either one alone, or null when the book has neither. */
@Composable
internal fun bookMetadata(book: Book): String? {
    val author = book.author
    val level = book.readingLevel
    return if (author != null && level != null) {
        stringResource(R.string.book_author_level, author, level)
    } else {
        author ?: level
    }
}

@Composable
private fun BookMetadata(
    entry: BookListEntry?,
    now: Instant,
    zone: ZoneId,
    locale: Locale,
    expanded: Boolean,
    showReadingLevel: Boolean,
) {
    val c = GohoTheme.colors
    val style = GohoTheme.type.meta
    if (entry is BookListEntry.Scan && !entry.failed) {
        // A scan has no author yet: keep one metadata line with a shimmering placeholder.
        Box(contentAlignment = Alignment.CenterStart) {
            Text("", style = style, modifier = Modifier.clearAndSetSemantics {})
            Box(
                Modifier.fillMaxWidth(0.55f)
                    .height(GohoSpacing.skeletonHeight)
                    .clip(GohoShapes.pill)
                    .background(shimmerBrush(c.skeletonBase, c.skeletonShimmer)),
            )
        }
        return
    }
    val text =
        when (entry) {
            null -> AnnotatedString("")
            is BookListEntry.Saved -> {
                val author = entry.book.author ?: stringResource(R.string.book_author_missing)
                val level = entry.book.readingLevel?.takeIf { showReadingLevel }
                AnnotatedString(
                    if (level == null) author
                    else stringResource(R.string.book_author_level, author, level),
                )
            }
            is BookListEntry.Scan -> uploadTime(entry.uploadedAt, now, zone, locale)
        }
    Text(
        text,
        modifier = Modifier.fillMaxWidth().skeleton(fraction = 0.55f),
        style = style,
        color = c.textTertiary,
        maxLines =
            if (expanded && (entry !is BookListEntry.Saved || showReadingLevel)) Int.MAX_VALUE
            else 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Matches receipt rows: "Today, 8:14 AM" for today's scans, otherwise a relative date. */
@Composable
private fun uploadTime(
    uploadedAt: Instant?,
    now: Instant,
    zone: ZoneId,
    locale: Locale,
): AnnotatedString {
    val today = now.atZone(zone).toLocalDate()
    val uploaded = uploadedAt?.atZone(zone)
    val date =
        if (uploaded == null) stringResource(R.string.date_unknown)
        else relativeDate(uploaded.toLocalDate(), today, locale)
    val timestamp = GohoTheme.type.timestamp.toSpanStyle()
    return buildAnnotatedString {
        if (uploaded != null && uploaded.toLocalDate() == today) {
            append("$date, ")
            withStyle(timestamp) {
                append(
                    uploaded.format(
                        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale),
                    ),
                )
            }
        } else append(date)
    }
}

/**
 * Loads a saved cover once visible. Saved books without one, or whose cover fails to load, show the
 * small generated cover; scans in progress show a lavender scan mark, and failed scans an orange
 * book with an attention dot. Decorative: the row text and tag describe the state. A [lift] cover
 * flies into the book overlay.
 */
@Composable
private fun BookCover(entry: BookListEntry?, covers: ThumbnailCache, lift: Boolean) {
    val book = (entry as? BookListEntry.Saved)?.book
    val bookId = book?.takeIf { it.hasImage }?.id
    var visible by remember { mutableStateOf(false) }
    // A cover already loaded shows at once, so a row composed as it scrolls in doesn't flash the
    // placeholder. One still loading keeps the neutral placeholder rather than the generated one.
    val cached = remember(bookId, covers) { bookId?.let(covers::peek) }
    var loading by remember(bookId) { mutableStateOf(bookId != null && cached == null) }
    val bitmap by
        produceState(cached, bookId, visible, covers) {
            // Keep a loaded cover while off screen so it doesn't flash the generated one on return.
            if (bookId == null) value = null
            else if (visible) value = covers.get(bookId).also { loading = false }
        }
    val image = bitmap
    @Composable
    fun Cover(modifier: Modifier) {
        when {
            image != null -> {
                val ratio = image.width.toFloat() / image.height
                val width = minOf(GohoSpacing.coverWidth, GohoSpacing.coverHeight * ratio)
                Image(
                    remember(image) { image.asImageBitmap() },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                        modifier
                            .size(width, width / ratio)
                            .clip(GohoShapes.thumb)
                            .border(
                                GohoSpacing.hairline,
                                GohoTheme.colors.outline,
                                GohoShapes.thumb,
                            ),
                )
            }
            book != null && !loading -> GeneratedBookCover(book, BookCoverSize.Small, modifier)
            else -> CoverPlaceholder(entry, modifier)
        }
    }
    // The slot keeps its size while a lifted cover is away in the book overlay; photo covers
    // size to their own aspect ratio inside it so corners and shared lift bounds match the art.
    Box(
        Modifier.onGloballyPositioned { visible = !it.boundsInWindow().isEmpty }
            .size(GohoSpacing.coverWidth, GohoSpacing.coverHeight)
            .then(if (entry == null) Modifier.clip(GohoShapes.thumb) else Modifier)
            .skeleton(block = true),
        contentAlignment = Alignment.Center,
    ) {
        if (book != null && lift)
            LiftableBookCover(book.id, onScreen = visible, photo = image != null) { Cover(it) }
        else Cover(Modifier)
    }
}

@Composable
private fun CoverPlaceholder(entry: BookListEntry?, modifier: Modifier = Modifier) {
    val c = GohoTheme.colors
    val shape = GohoShapes.thumb
    val processing = entry is BookListEntry.Scan && !entry.failed
    val failed = entry?.needsAttention == true
    Box(
        modifier
            .fillMaxSize()
            .clip(shape)
            .background(
                when {
                    processing -> c.accentContainer
                    failed -> c.attentionContainer
                    else -> c.surfaceMuted
                },
            )
            .border(GohoSpacing.hairline, c.outline, shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(
                if (processing) R.drawable.ic_processing else R.drawable.ic_book,
            ),
            contentDescription = null,
            tint =
                when {
                    processing -> c.onAccentContainer
                    failed -> c.attention
                    else -> c.textSecondary
                },
            modifier = Modifier.size(GohoSpacing.coverIcon),
        )
        if (failed)
            Box(
                Modifier.align(Alignment.BottomEnd)
                    .padding(GohoSpacing.coverDotInset)
                    .size(GohoSpacing.coverDot)
                    .background(c.attention, GohoShapes.pill),
            )
    }
}
