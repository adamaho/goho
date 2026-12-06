package com.adamaho.goho.ui.main

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.adamaho.goho.R
import com.adamaho.goho.api.generated.model.Receipt
import com.adamaho.goho.api.generated.model.ReceiptUploadsList200ResponseDataInner
import com.adamaho.goho.theme.*
import com.adamaho.goho.ui.components.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ReceiptOverviewState(
    val uploads: List<ReceiptUploadsList200ResponseDataInner> = emptyList(),
    val receipts: List<Receipt> = emptyList(),
    val hasLoaded: Boolean = false,
    val loading: Boolean = false,
    val error: Boolean = false,
    val refreshing: Boolean = false,
    val refreshError: Boolean = false,
)

/**
 * Receipts content below the section title: the shared [FlatList] directly on the page background,
 * with no filters or cards. Failed scans lead, newest first, then queued and processing scans,
 * newest first, both with no heading; saved receipts follow newest first under their day and week
 * headings. Saved rows open details through [onReceiptClick] on a tap and their options sheet on a
 * hold; failed scans open theirs on a tap or hold, and processing scans are display-only.
 * [thumbnails] outlives section switches so returning to Receipts does not reload photos that
 * already loaded. [uploadToReveal] scrolls to the top, or, when the rows above push it out of view,
 * to that scan's row just below the header fade, until it's listed.
 */
@Composable
internal fun ReceiptOverview(
    state: ReceiptOverviewState,
    onRetryClick: () -> Unit,
    onReceiptClick: (String) -> Unit,
    thumbnails: ThumbnailCache,
    modifier: Modifier = Modifier,
    menuOpen: Boolean = false,
    previewTime: Instant? = null,
    deleteReceipt: suspend (ReceiptListEntry) -> Boolean = { false },
    onRefresh: () -> Unit = onRetryClick,
    uploadToReveal: String? = null,
    onUploadRevealed: () -> Unit = {},
) {
    val clock by rememberClock(previewTime)
    val locale = LocalConfiguration.current.locales[0]
    val zone = ZoneId.systemDefault()
    val reduced = rememberReducedMotion()
    val today = clock.atZone(zone).toLocalDate()
    val entries =
        remember(state.receipts, state.uploads, zone) {
            receiptListEntries(state.receipts, state.uploads, zone)
        }
    val items = remember(entries, today, locale) { receiptListItems(entries, today, locale) }
    val listState = rememberLazyListState()
    val revealIndex =
        if (uploadToReveal == null) -1
        else items.indexOfFirst { it.key == "upload:$uploadToReveal" }
    val fadeHeight = with(LocalDensity.current) { GohoSpacing.headerFadeHeight.toPx() }
    LaunchedEffect(uploadToReveal, revealIndex) {
        if (uploadToReveal == null) return@LaunchedEffect
        // Reset on return, then again when the uploaded row arrives: stable item keys otherwise
        // preserve the old first visible row as rows are inserted above it. When the rows above
        // push it out of view, such as many failed scans, show it, with its heading, just below
        // the header fade instead.
        listState.scrollToItem(0)
        if (revealIndex < 0) return@LaunchedEffect
        // After the list's top gap.
        val index = 1 + revealIndex
        val info = listState.layoutInfo
        val row = info.visibleItemsInfo.find { it.index == index }
        if (
            row == null || row.offset + row.size > info.viewportEndOffset - info.afterContentPadding
        ) {
            val headed = revealIndex > 0 && items[revealIndex - 1] is ReceiptListItem.Heading
            listState.scrollToItem(if (headed) index - 1 else index)
            listState.scrollBy(-fadeHeight)
        }
        onUploadRevealed()
    }
    // The held entry's snapshot, so refreshes and its own deletion never change the open sheet.
    var optionsEntry by remember { mutableStateOf<ReceiptListEntry?>(null) }
    val config = LocalConfiguration.current
    val expanded = config.fontScale >= 1.3f || config.screenWidthDp < GohoSpacing.compactWidth.value
    val optionsKey = optionsEntry?.key
    val rows =
        remember(clock, zone, locale, expanded, thumbnails, onReceiptClick, optionsKey) {
            ReceiptRowContext(
                now = clock,
                zone = zone,
                locale = locale,
                expanded = expanded,
                thumbnails = thumbnails,
                onReceiptClick = onReceiptClick,
                onOptions = { optionsEntry = it },
                optionsKey = optionsKey,
            )
        }
    val recovery = updateTransition(state.error, label = "List recovery")
    PullToRefresh(
        refreshing = state.refreshing,
        failed = state.refreshError || state.error,
        enabled =
            !menuOpen && optionsEntry == null && !state.loading && (state.hasLoaded || state.error),
        onRefresh = onRefresh,
        refreshLabel = stringResource(R.string.receipts_refresh),
        progressLabel = stringResource(R.string.receipts_refreshing),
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
            ReceiptListPage(
                state = state,
                items = items,
                error = shownError,
                animateEntrance = !recovery.currentState,
                rows = rows,
                listState = listState,
                onRetryClick = onRetryClick,
                modifier =
                    if (shownError != state.error) Modifier.clearAndSetSemantics {} else Modifier,
            )
        }
    }
    optionsEntry?.let { entry ->
        key(entry.key) {
            ReceiptOptions(
                entry,
                locale,
                clock,
                zone,
                thumbnail = { ReceiptThumbnail(entry.receiptId, entry.status, thumbnails) },
                onDelete = { deleteReceipt(entry) },
                onDismiss = { optionsEntry = null },
            )
        }
    }
}

/** One lazy item of the Receipts list: a saved receipts' heading or a row. */
private sealed interface ReceiptListItem {
    val key: String

    /** [first] when nothing comes above it, so it needs no gap from rows before it. */
    data class Heading(val group: ReceiptDateGroup, val first: Boolean) : ReceiptListItem {
        override val key = "section:$group"
    }

    /** [divider] when a row comes directly above it. */
    data class Row(val entry: ReceiptListEntry, val divider: Boolean) : ReceiptListItem {
        override val key = entry.key
    }
}

/** Unfinished scans with no heading, then saved receipts under their day and week headings. */
private fun receiptListItems(
    entries: List<ReceiptListEntry>,
    today: LocalDate,
    locale: Locale,
): List<ReceiptListItem> = buildList {
    entries
        .filter { it.status != ReceiptListStatus.Processed }
        .forEachIndexed { index, entry -> add(ReceiptListItem.Row(entry, divider = index > 0)) }
    receiptListSections(entries, today, locale).forEach { section ->
        add(ReceiptListItem.Heading(section.group, first = isEmpty()))
        section.entries.forEachIndexed { index, entry ->
            add(ReceiptListItem.Row(entry, divider = index > 0))
        }
    }
}

/** What every Receipts row shares. */
private data class ReceiptRowContext(
    val now: Instant,
    val zone: ZoneId,
    val locale: Locale,
    val expanded: Boolean,
    val thumbnails: ThumbnailCache,
    val onReceiptClick: (String) -> Unit,
    val onOptions: (ReceiptListEntry) -> Unit,
    val optionsKey: String?,
)

/**
 * The flat Receipts list, or the empty or load-error state. Only the visible headings and rows
 * compose, each its own lazy item, with quiet inset dividers between rows; a removed row fades out
 * and can't be opened while the rows below slide up, and a heading fades with its last row.
 */
@Composable
private fun ReceiptListPage(
    state: ReceiptOverviewState,
    items: List<ReceiptListItem>,
    error: Boolean,
    animateEntrance: Boolean,
    rows: ReceiptRowContext,
    listState: LazyListState,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showLoading = rememberLoadingVisible(state.loading)
    val reduced = rememberReducedMotion()
    val empty = rememberEmptyShown(items.isEmpty())
    // Rows check the current items, so a row fading out can't be opened again.
    val current by rememberUpdatedState(items)
    val bottomPadding = GohoSpacing.listBottom + sectionBottomPadding()
    Box(modifier.fillMaxSize()) {
        if (error || (state.hasLoaded && empty)) {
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
                            description = stringResource(R.string.receipts_load_failed_body),
                            onRetry = { if (state.error && !state.loading) onRetryClick() },
                            isRetrying = state.loading || !state.error,
                            showProgress = state.error && showLoading && !state.refreshing,
                        )
                    else NoReceiptsState(animateEntrance = animateEntrance)
                }
            }
        } else
            FlatList(listState, bottomPadding) {
                items(
                    items,
                    key = { it.key },
                    contentType = {
                        when (it) {
                            is ReceiptListItem.Heading -> "heading"
                            is ReceiptListItem.Row -> "receipt"
                        }
                    },
                ) { item ->
                    when (item) {
                        is ReceiptListItem.Heading ->
                            ReceiptSectionHeading(
                                sectionTitle(item.group, rows.locale, rows.now, rows.zone),
                                first = item.first,
                                modifier = Modifier.listRowMotion(this, reduced),
                            )
                        is ReceiptListItem.Row ->
                            Column(Modifier.listRowMotion(this, reduced)) {
                                if (item.divider) FlatListDivider(GohoSpacing.thumbWidth)
                                ReceiptRow(
                                    item.entry,
                                    rows,
                                    leaving = { current.none { it.key == item.key } },
                                )
                            }
                    }
                }
                if (!state.hasLoaded && state.loading)
                    item("loading", contentType = "loading") {
                        SkeletonScope(loading = true) {
                            // The dividers wait for the masks, so quick loads show no bare rules.
                            Column(
                                Modifier.fillMaxWidth()
                                    .skeletonContainer()
                                    .loadingSemantics(
                                        true,
                                        stringResource(R.string.receipts_loading),
                                    ),
                            ) {
                                ReceiptSectionHeading("", first = items.isEmpty())
                                repeat(4) { index ->
                                    if (index > 0) FlatListDivider(GohoSpacing.thumbWidth)
                                    ReceiptRow(null, rows)
                                }
                            }
                        }
                    }
            }
    }
}

/** A saved receipts' day or week heading at the text inset; the first one needs no top gap. */
@Composable
private fun ReceiptSectionHeading(title: String, first: Boolean, modifier: Modifier = Modifier) {
    Text(
        title,
        style = GohoTheme.type.section,
        color = GohoTheme.colors.textTertiary,
        modifier =
            modifier
                .padding(
                    start = GohoSpacing.textInset,
                    end = GohoSpacing.textInset,
                    top = if (first) 0.dp else GohoSpacing.sectionTop,
                    bottom = GohoSpacing.sectionLabelBottom,
                )
                .skeleton(GohoSpacing.skeletonWidth)
                .semantics { heading() },
    )
}

@Composable
private fun sectionTitle(
    group: ReceiptDateGroup,
    locale: Locale,
    now: Instant,
    zone: ZoneId,
): String =
    when (group.period) {
        ReceiptDatePeriod.Today -> stringResource(R.string.date_today)
        ReceiptDatePeriod.Yesterday -> stringResource(R.string.date_yesterday)
        ReceiptDatePeriod.ThisWeek -> stringResource(R.string.date_this_week)
        ReceiptDatePeriod.LastWeek -> stringResource(R.string.date_last_week)
        ReceiptDatePeriod.Unknown -> stringResource(R.string.date_unknown)
        ReceiptDatePeriod.Month ->
            group.month!!.format(
                DateTimeFormatter.ofPattern(
                    DateFormat.getBestDateTimePattern(
                        locale,
                        if (group.month!!.year == now.atZone(zone).year) "MMMM" else "MMMMyyyy",
                    ),
                    locale,
                ),
            )
    }

/**
 * A flat Receipts row ([FlatListRow]) around [ReceiptSummary]. Saved receipts open details on a tap
 * and their options on a hold; failed scans open their options on a tap or hold; processing scans
 * take no input. A null [entry] keeps the layout for skeleton loading.
 */
@Composable
private fun ReceiptRow(
    entry: ReceiptListEntry?,
    rows: ReceiptRowContext,
    leaving: () -> Boolean = { false },
) {
    val receiptId = entry?.receiptId
    val options: (() -> Unit)? =
        if (entry != null && entry.status != ReceiptListStatus.Processing) {
            { rows.onOptions(entry) }
        } else null
    FlatListRow(
        onClick =
            if (receiptId != null) {
                { rows.onReceiptClick(receiptId) }
            } else options,
        onLongClick = options,
        longClickLabel =
            stringResource(
                if (receiptId == null) R.string.scan_options else R.string.receipt_options,
            ),
        selected = entry != null && entry.key == rows.optionsKey,
        leaving = leaving,
    ) { row ->
        ReceiptSummary(
            entry = entry,
            now = rows.now,
            locale = rows.locale,
            zone = rows.zone,
            expanded = rows.expanded,
            thumbnail = {
                ReceiptThumbnail(
                    entry?.receiptId,
                    entry?.status ?: ReceiptListStatus.Processed,
                    rows.thumbnails,
                )
            },
            modifier = row,
        )
    }
}
