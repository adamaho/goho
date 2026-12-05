package com.adamaho.goho.ui.main

import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import com.adamaho.goho.R
import com.adamaho.goho.api.generated.model.Book
import com.adamaho.goho.ui.components.*
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/**
 * Books row: a [FlatListRow] around [BookSummary]. Saved books open the book overlay through
 * [onClick] and, on a hold, their options sheet through [onOptions]; failed scans open their
 * options on a tap or hold, and queued or processing scans are display-only. Rows show a saved
 * book's author, or a dash without one, and no reading level or category. A null [entry] keeps the
 * same layout for skeleton loading. [optionsOpen] marks the row whose options sheet is open. A row
 * [leaving] the list, such as one fading out, can't open anything or take back focus.
 */
@Composable
internal fun BookRow(
    entry: BookListEntry?,
    now: Instant,
    zone: ZoneId,
    locale: Locale,
    expanded: Boolean,
    covers: ThumbnailCache,
    onClick: ((Book) -> Unit)? = null,
    onOptions: ((BookListEntry) -> Unit)? = null,
    optionsOpen: Boolean = false,
    leaving: () -> Boolean = { false },
) {
    val book = (entry as? BookListEntry.Saved)?.book
    val failedScan = entry?.needsAttention == true
    val open: (() -> Unit)? =
        when {
            book != null -> onClick?.let { { it(book) } }
            entry != null && failedScan -> onOptions?.let { { it(entry) } }
            else -> null
        }
    FlatListRow(
        onClick = open,
        onLongClick = if (entry != null) onOptions?.let { { it(entry) } } else null,
        longClickLabel =
            stringResource(if (failedScan) R.string.scan_options else R.string.book_options),
        // Focus returns to the row when its book overlay or options sheet closes.
        selected =
            optionsOpen || (book != null && LocalBookOverlay.current?.isLifted(book.id) == true),
        leaving = leaving,
    ) { row ->
        BookSummary(
            entry = entry,
            now = now,
            zone = zone,
            locale = locale,
            expanded = expanded,
            covers = covers,
            liftCover = true,
            showReadingLevel = false,
            modifier = row,
        )
    }
}
