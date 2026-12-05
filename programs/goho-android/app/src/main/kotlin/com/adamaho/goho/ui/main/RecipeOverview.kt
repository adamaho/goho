package com.adamaho.goho.ui.main

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.adamaho.goho.R
import com.adamaho.goho.api.generated.model.RecipeSummary
import com.adamaho.goho.theme.*
import com.adamaho.goho.ui.components.*
import kotlinx.coroutines.delay

/**
 * Recipes content below the section title: one lazily rendered two-column gallery directly on the
 * page background, with no filters or cards. Failed imports lead as compact full-width rows, newest
 * first, with no heading; links being sent ([adding]) and queued or processing imports lead the
 * gallery as reading tiles, newest first, then saved recipes A–Z. Saved tiles open their details
 * through [onRecipeClick] on a tap and their options sheet on a hold; failed imports open theirs on
 * a tap or hold. [deleteEntry] returns whether the held recipe's or import's deletion was accepted.
 * A saved recipe's sheet offers Share recipe, which calls [shareRecipe] with its ID and title, and
 * Copy recipe, which calls [copyRecipe] with its ID, as the summary has no ingredients or steps to
 * copy; both run in the sheet's scope. Reading tiles are display-only. [reveal] scrolls to the top
 * so the newest reading tile shows, as after Add recipe, until the listing settles, then calls
 * [onRevealed].
 */
@Composable
internal fun RecipeOverview(
    state: RecipeListState,
    adding: List<RecipeListEntry.Adding>,
    thumbnails: ThumbnailCache,
    onRetryClick: () -> Unit,
    onRefresh: () -> Unit,
    onRecipeClick: (String) -> Unit,
    deleteEntry: suspend (RecipeListEntry) -> Boolean,
    shareRecipe: suspend (recipeId: String, title: String) -> Unit,
    copyRecipe: suspend (recipeId: String) -> Unit,
    modifier: Modifier = Modifier,
    menuOpen: Boolean = false,
    reveal: Boolean = false,
    onRevealed: () -> Unit = {},
) {
    val reduced = rememberReducedMotion()
    val entries =
        remember(adding, state.recipes, state.uploads) {
            adding + recipeListEntries(state.recipes, state.uploads)
        }
    val failed = remember(entries) { entries.filter { it.needsAttention } }
    val tiles = remember(entries) { entries.filterNot { it.needsAttention } }
    val gridState = rememberLazyGridState()
    val settled = (state.hasLoaded || state.error) && !state.loading
    LaunchedEffect(reveal, settled, failed.size) {
        if (!reveal) return@LaunchedEffect
        // The new link leads the gallery, below any failed imports. Show the top, or, when the
        // failed imports push the link out of view, the gallery's top, until the listing settles;
        // later refreshes keep the scroll position.
        gridState.scrollToItem(0)
        if (failed.isNotEmpty() && tiles.isNotEmpty()) {
            val first = galleryStart(failed.size)
            val info = gridState.layoutInfo
            val tile = info.visibleItemsInfo.find { it.index == first }
            if (
                tile == null ||
                    tile.offset.y + tile.size.height >
                        info.viewportEndOffset - info.afterContentPadding
            )
                gridState.scrollToItem(first - 1)
        }
        if (settled) onRevealed()
    }
    // The held entry's snapshot, so refreshes and its own deletion never change the open sheet.
    var optionsEntry by remember { mutableStateOf<RecipeListEntry?>(null) }
    val optionsKey = optionsEntry?.key
    val config = LocalConfiguration.current
    // The same large-text and narrow-window thresholds as Books.
    val largeText = config.fontScale >= 1.3f
    val stacked = largeText || config.screenWidthDp < GohoSpacing.compactWidth.value
    val rows =
        remember(thumbnails, onRecipeClick, optionsKey, largeText, stacked) {
            RecipeRowContext(
                thumbnails = thumbnails,
                onRecipeClick = onRecipeClick,
                onOptions = { optionsEntry = it },
                optionsKey = optionsKey,
                largeText = largeText,
                stacked = stacked,
            )
        }
    val recovery = updateTransition(state.error, label = "List recovery")
    PullToRefresh(
        refreshing = state.refreshing,
        failed = state.refreshError || state.error,
        enabled =
            !menuOpen && optionsEntry == null && !state.loading && (state.hasLoaded || state.error),
        onRefresh = onRefresh,
        refreshLabel = stringResource(R.string.recipes_refresh),
        progressLabel = stringResource(R.string.recipes_refreshing),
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
            RecipeGallery(
                state = state,
                failed = failed,
                tiles = tiles,
                error = shownError,
                animateEntrance = !recovery.currentState,
                rows = rows,
                gridState = gridState,
                onRetryClick = onRetryClick,
                modifier =
                    if (shownError != state.error) Modifier.clearAndSetSemantics {} else Modifier,
            )
        }
    }
    optionsEntry?.let { entry ->
        key(entry.key) {
            RecipeOptions(
                entry = entry,
                thumbnails = thumbnails,
                onDelete = { deleteEntry(entry) },
                onDismiss = { optionsEntry = null },
                onShare =
                    (entry as? RecipeListEntry.Saved)?.let { saved ->
                        { shareRecipe(saved.recipe.id, saved.recipe.title) }
                    },
                onCopy =
                    (entry as? RecipeListEntry.Saved)?.let { saved ->
                        { copyRecipe(saved.recipe.id) }
                    },
            )
        }
    }
}

/**
 * The gallery's first tile's grid index: after the top gap, the failed imports and, when there are
 * any, the gap below them.
 */
private fun galleryStart(failedCount: Int): Int = 1 + failedCount + if (failedCount > 0) 1 else 0

/** What every Recipes entry shares. */
private data class RecipeRowContext(
    val thumbnails: ThumbnailCache,
    val onRecipeClick: (String) -> Unit,
    val onOptions: (RecipeListEntry) -> Unit,
    val optionsKey: String?,
    /** Large text: gallery titles wrap without a line limit. */
    val largeText: Boolean,
    /** Large text or a narrow window: a failed import's tag goes below its domain. */
    val stacked: Boolean,
)

/**
 * The gallery, or the empty or load-error state. Links being sent show at once, even before the
 * first listing arrives or after it fails: their tiles lead, above the loading tiles or the load
 * error, which then sits in the grid rather than centred. Only the visible items compose; a removed
 * entry fades out and can't be opened while the ones after it slide into place, as on Books.
 */
@Composable
private fun RecipeGallery(
    state: RecipeListState,
    failed: List<RecipeListEntry>,
    tiles: List<RecipeListEntry>,
    error: Boolean,
    animateEntrance: Boolean,
    rows: RecipeRowContext,
    gridState: LazyGridState,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showLoading = rememberLoadingVisible(state.loading)
    val reduced = rememberReducedMotion()
    val empty = rememberEmptyShown(failed.isEmpty() && tiles.isEmpty())
    // Entries check the current ones, so an entry fading out can't be opened again.
    val current by rememberUpdatedState(failed + tiles)
    val leaving: (RecipeListEntry) -> Boolean = { entry -> current.none { it.key == entry.key } }
    val loadError: @Composable () -> Unit = {
        LoadErrorState(
            description = stringResource(R.string.recipes_load_failed_body),
            onRetry = { if (state.error && !state.loading) onRetryClick() },
            isRetrying = state.loading || !state.error,
            showProgress = state.error && showLoading && !state.refreshing,
        )
    }
    val bottomPadding = GohoSpacing.listBottom + sectionBottomPadding()
    Box(modifier.fillMaxSize()) {
        if (empty && (error || state.hasLoaded)) {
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
                    if (error) loadError() else NoRecipesState(animateEntrance = animateEntrance)
                }
            }
        } else
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                modifier = Modifier.fillMaxSize().headerFade(GohoTheme.colors.background),
                contentPadding = PaddingValues(bottom = bottomPadding),
            ) {
                // The gallery starts below the header fade. The gap is an item, so an entry
                // arriving first while the grid is at the top shows rather than lands above it.
                item("top", span = { GridItemSpan(maxLineSpan) }, contentType = "top") {
                    Spacer(Modifier.height(GohoSpacing.headerFadeHeight))
                }
                itemsIndexed(
                    failed,
                    key = { _, entry -> entry.key },
                    span = { _, _ -> GridItemSpan(maxLineSpan) },
                    contentType = { _, _ -> "failed" },
                ) { index, entry ->
                    Column(Modifier.listRowMotion(this, reduced)) {
                        if (index > 0)
                            ListDivider(GohoSpacing.recipeFailedDividerStart, GohoSpacing.textInset)
                        FailedImportRow(entry, rows, leaving = { leaving(entry) })
                    }
                }
                // Left out without failed imports, so the gallery starts right below the title.
                if (failed.isNotEmpty())
                    item("failed-gap", span = { GridItemSpan(maxLineSpan) }, contentType = "gap") {
                        Spacer(Modifier.height(GohoSpacing.contentGap))
                    }
                itemsIndexed(
                    tiles,
                    key = { _, entry -> entry.key },
                    contentType = { _, entry ->
                        if (entry is RecipeListEntry.Saved) "recipe" else "reading"
                    },
                ) { index, entry ->
                    // A link's import replaces its tile in place, and a refused link has its
                    // snackbar, so a link being sent doesn't fade.
                    RecipeTile(
                        entry,
                        rows,
                        Modifier.listRowMotion(
                                this,
                                reduced,
                                fade = entry !is RecipeListEntry.Adding,
                            )
                            .galleryCell(start = index % 2 == 0),
                        leaving = { leaving(entry) },
                    )
                }
                if (!state.hasLoaded && state.loading && !error)
                    item("loading", span = { GridItemSpan(maxLineSpan) }, contentType = "loading") {
                        SkeletonScope(loading = true) {
                            // The tiles wait for the masks, so quick loads show no bare squares.
                            Column(
                                Modifier.fillMaxWidth()
                                    .padding(horizontal = GohoSpacing.screenMargin)
                                    .skeletonContainer()
                                    .loadingSemantics(
                                        true,
                                        stringResource(R.string.recipes_loading),
                                    ),
                            ) {
                                repeat(2) {
                                    Row(
                                        horizontalArrangement =
                                            Arrangement.spacedBy(GohoSpacing.contentGap),
                                    ) {
                                        repeat(2) {
                                            RecipeTile(
                                                null,
                                                rows,
                                                Modifier.weight(1f)
                                                    .padding(
                                                        bottom = GohoSpacing.recipeGalleryRowGap,
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                if (error)
                    item("error", span = { GridItemSpan(maxLineSpan) }, contentType = "error") {
                        Box(Modifier.padding(GohoSpacing.screenMargin)) { loadError() }
                    }
            }
    }
}

/**
 * A gallery tile's cell: the screen margin on its outer side and half the column gap on the inner
 * one, so both columns are the same width, with the row gap below its caption.
 */
private fun Modifier.galleryCell(start: Boolean): Modifier {
    val outer = GohoSpacing.screenMargin
    val inner: Dp = GohoSpacing.contentGap / 2
    return padding(
        start = if (start) outer else inner,
        end = if (start) inner else outer,
        bottom = GohoSpacing.recipeGalleryRowGap,
    )
}

/**
 * Tap and hold input shared by saved tiles and failed imports: [onClick] on a tap, the options
 * sheet on a hold with one platform long-press haptic, and [feedback] given the interaction and
 * whether the press has become a hold. An entry [leaving] the gallery, such as one fading out,
 * can't open anything, and focus returns to it when its options sheet closes unless it's leaving.
 */
@Composable
private fun Modifier.entryInput(
    entry: RecipeListEntry,
    rows: RecipeRowContext,
    leaving: () -> Boolean,
    onClick: () -> Unit,
    @StringRes optionsLabel: Int,
    feedback: @Composable Modifier.(MutableInteractionSource, held: Boolean) -> Modifier,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    var held by remember { mutableStateOf(false) }
    LaunchedEffect(pressed) {
        held = false
        if (pressed) {
            delay(GohoMotion.HOLD_DELAY_MILLIS)
            held = true
        }
    }
    val focus = remember { FocusRequester() }
    val optionsOpen = entry.key == rows.optionsKey
    var wasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(optionsOpen) {
        if (wasOpen && !optionsOpen && !leaving()) focus.requestFocus()
        wasOpen = optionsOpen
    }
    return focusRequester(focus)
        .combinedClickable(
            interactionSource = interaction,
            indication = null,
            role = Role.Button,
            onClick = { if (!leaving()) onClick() },
            onLongClickLabel = stringResource(optionsLabel),
            // combinedClickable supplies exactly one platform long-press haptic.
            onLongClick = {
                held = false
                if (!leaving()) rows.onOptions(entry)
            },
        )
        .feedback(interaction, held)
}

/**
 * The Goho press for a gallery tile: it scales to 97% and moves down 1dp while pressed, then eases
 * to `HOLD_SCALE` once the press becomes a hold, snapping with reduced motion. Drawn only.
 */
@Composable
private fun Modifier.tilePressFeedback(
    interaction: MutableInteractionSource,
    held: Boolean,
): Modifier {
    val press by pressProgress(interaction)
    val reduced = rememberReducedMotion()
    val hold by
        animateFloatAsState(
            if (held) GohoMotion.HOLD_SCALE else 1f,
            if (reduced) snap() else if (held) GohoMotion.pressIn else GohoMotion.pressOut,
            label = "Tile hold",
        )
    return pressFeedback { press }
        .graphicsLayer {
            scaleX = hold
            scaleY = hold
        }
}

/**
 * A compact failed import: its orange link mark, the page's domain and the failure's short tag,
 * which goes below the domain when [RecipeRowContext.stacked]. A tap or hold opens its options.
 */
@Composable
private fun FailedImportRow(
    entry: RecipeListEntry,
    rows: RecipeRowContext,
    leaving: () -> Boolean,
) {
    val c = GohoTheme.colors
    val import = entry as? RecipeListEntry.Import
    val shape = GohoShapes.thumb
    Row(
        Modifier.fillMaxWidth()
            .entryInput(
                entry,
                rows,
                leaving,
                onClick = { rows.onOptions(entry) },
                optionsLabel = R.string.recipe_import_options,
            ) { interaction, held ->
                listRowPressFeedback(
                    interaction,
                    held,
                    base = c.background,
                    pressed = c.surfaceMutedPressed,
                )
            }
            .heightIn(min = GohoSpacing.recipeFailedRowMinHeight)
            .padding(
                horizontal = GohoSpacing.textInset,
                vertical = GohoSpacing.recipeFailedRowVertical,
            ),
        horizontalArrangement = Arrangement.spacedBy(GohoSpacing.thumbToText),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(GohoSpacing.recipeFailedThumb)
                .clip(shape)
                .background(c.attentionContainer)
                .border(GohoSpacing.hairline, c.outline, shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_link),
                contentDescription = null,
                tint = c.attention,
                modifier = Modifier.size(GohoSpacing.coverIcon),
            )
        }
        val domain: @Composable (Modifier) -> Unit = { modifier ->
            Text(
                import?.url?.let(::recipeDomain).orEmpty(),
                modifier = modifier,
                style = GohoTheme.type.rowTitle,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val tag: @Composable () -> Unit = {
            RecipeUploadTag(
                processing = false,
                failed = recipeFailureLabel(import?.failure),
                modifier = Modifier.widthIn(max = GohoSpacing.tagMaxWidth),
            )
        }
        if (rows.stacked)
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(GohoSpacing.lineGap),
            ) {
                domain(Modifier.fillMaxWidth())
                tag()
            }
        else
            Row(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(GohoSpacing.contentGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                domain(Modifier.weight(1f))
                tag()
            }
    }
}

/**
 * A gallery tile: a square photo with its caption below at the text inset. Saved recipes show the
 * wrapping title, up to four lines unless [RecipeRowContext.largeText], then the total time when
 * it's known; a saved tile opens details on a tap and its options on a hold. Links being sent and
 * queued or processing imports show the shared shimmering mask in the square, the page's domain and
 * “Reading recipe…”, and take no input. A null [entry] keeps the layout for skeleton loading. The
 * whole tile reads as one element, with the full title even when it's cut short.
 */
@Composable
private fun RecipeTile(
    entry: RecipeListEntry?,
    rows: RecipeRowContext,
    modifier: Modifier = Modifier,
    leaving: () -> Boolean = { false },
) {
    val c = GohoTheme.colors
    val recipe = (entry as? RecipeListEntry.Saved)?.recipe
    val link =
        when (entry) {
            is RecipeListEntry.Import -> entry.url
            is RecipeListEntry.Adding -> entry.url
            else -> null
        }
    val input =
        if (entry != null && recipe != null)
            Modifier.entryInput(
                entry,
                rows,
                leaving,
                onClick = { rows.onRecipeClick(recipe.id) },
                optionsLabel = R.string.recipe_options,
            ) { interaction, held ->
                tilePressFeedback(interaction, held)
            }
        else Modifier
    Column(modifier.then(input).semantics(mergeDescendants = true) {}) {
        RecipeThumbnail(
            entry,
            rows.thumbnails,
            Modifier.fillMaxWidth().aspectRatio(1f),
            shape = GohoShapes.card,
            iconSize = GohoSpacing.recipeGalleryIcon,
            tile = true,
        )
        Column(
            Modifier.fillMaxWidth()
                .padding(
                    top = GohoSpacing.recipeGalleryCaptionTop,
                    start = GohoSpacing.textInsetFromMargin,
                    end = GohoSpacing.textInsetFromMargin,
                ),
            verticalArrangement =
                Arrangement.spacedBy(
                    if (link != null) GohoSpacing.recipeGalleryTagTop
                    else GohoSpacing.recipeGalleryCaptionGap,
                ),
        ) {
            if (link != null) {
                Text(
                    recipeDomain(link),
                    modifier = Modifier.fillMaxWidth(),
                    style = GohoTheme.type.rowTitle,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                RecipeUploadTag(processing = true, failed = R.string.not_processed)
            } else {
                Text(
                    recipe?.title.orEmpty(),
                    modifier = Modifier.fillMaxWidth().skeleton(fraction = 0.8f),
                    style = GohoTheme.type.rowTitle,
                    color = c.textPrimary,
                    maxLines = if (rows.largeText) Int.MAX_VALUE else GALLERY_TITLE_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
                recipeTime(recipe)?.let {
                    Text(
                        it,
                        modifier = Modifier.fillMaxWidth().skeleton(fraction = 0.55f),
                        style = GohoTheme.type.meta,
                        color = c.textTertiary,
                    )
                }
            }
        }
    }
}

/** Gallery titles wrap to at most this many lines at regular text sizes. */
private const val GALLERY_TITLE_LINES = 4

/**
 * A Recipes entry's summary for the display-only options-sheet header: a 40dp square photo or
 * placeholder, the one-line title, then the total time (“25 min”), left out when it's unknown, or
 * an import's upload tag. A link being sent shows as reading.
 */
@Composable
internal fun RecipeEntrySummary(
    entry: RecipeListEntry?,
    thumbnails: ThumbnailCache,
    modifier: Modifier = Modifier,
) {
    val c = GohoTheme.colors
    val recipe = (entry as? RecipeListEntry.Saved)?.recipe
    val import = entry as? RecipeListEntry.Import
    val link =
        when (entry) {
            is RecipeListEntry.Import -> entry.url
            is RecipeListEntry.Adding -> entry.url
            else -> null
        }
    Row(
        modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(GohoSpacing.thumbToText),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RecipeThumbnail(entry, thumbnails, Modifier.size(GohoSpacing.recipeThumb))
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(GohoSpacing.lineGap),
        ) {
            Text(
                when {
                    recipe != null -> recipe.title
                    link != null -> recipeDomain(link)
                    else -> ""
                },
                modifier = Modifier.fillMaxWidth().skeleton(fraction = 0.8f),
                style = GohoTheme.type.rowTitle,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            when {
                link != null ->
                    RecipeUploadTag(
                        processing = import?.failed != true,
                        failed = recipeFailureLabel(import?.failure),
                        modifier = Modifier.widthIn(max = GohoSpacing.tagMaxWidth),
                    )
                else ->
                    recipeTime(recipe)?.let {
                        Text(
                            it,
                            modifier = Modifier.fillMaxWidth().skeleton(fraction = 0.55f),
                            style = GohoTheme.type.meta,
                            color = c.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
            }
        }
    }
}

/** Total time, or null when it's unknown; empty while loading so the mask keeps its line. */
@Composable
private fun recipeTime(recipe: RecipeSummary?): String? {
    if (recipe == null) return ""
    val resources = LocalResources.current
    return recipe.totalTimeSeconds?.let { recipeDuration(it, resources) }
}

/**
 * A saved recipe's photo once visible, cropped to fill [modifier]'s box, or the neutral utensils
 * placeholder without one or when it fails to load (the plain fill stands in while it loads). In
 * the sheet header, imports and links being sent show a lavender link while reading and an orange
 * one when failed; a gallery [tile] still reading shows the shared shimmering skeleton mask instead
 * (static with reduced motion). Decorative: the text and tag describe the state.
 */
@Composable
private fun RecipeThumbnail(
    entry: RecipeListEntry?,
    thumbnails: ThumbnailCache,
    modifier: Modifier,
    shape: RoundedCornerShape = GohoShapes.thumb,
    iconSize: Dp = GohoSpacing.coverIcon,
    tile: Boolean = false,
) {
    val c = GohoTheme.colors
    val recipeId = (entry as? RecipeListEntry.Saved)?.recipe?.takeIf { it.hasImage }?.id
    val import = entry as? RecipeListEntry.Import
    val link = import != null || entry is RecipeListEntry.Adding
    val reading = tile && link && import?.failed != true
    var visible by remember { mutableStateOf(false) }
    // A photo already loaded shows at once, so a tile composed as it scrolls in doesn't flash the
    // placeholder. One still loading keeps the plain fill rather than flashing the utensils.
    val cached = remember(recipeId, thumbnails) { recipeId?.let(thumbnails::peek) }
    var loading by remember(recipeId) { mutableStateOf(recipeId != null && cached == null) }
    val bitmap by
        produceState(cached, recipeId, visible, thumbnails) {
            // Keep a loaded photo while off screen so it doesn't flash the placeholder on return.
            value =
                when {
                    recipeId == null -> null
                    cached != null -> cached
                    visible -> thumbnails.get(recipeId).also { loading = false }
                    else -> value
                }
        }
    val image = bitmap
    val fill =
        if (reading) Modifier.background(shimmerBrush(c.skeletonBase, c.skeletonShimmer))
        else
            Modifier.background(
                when {
                    !link -> c.surfaceMuted
                    import?.failed == true -> c.attentionContainer
                    else -> c.accentContainer
                },
            )
    Box(
        // Only a photo still to load watches whether it's on screen.
        modifier
            .then(
                if (recipeId != null && image == null)
                    Modifier.onGloballyPositioned { visible = !it.boundsInWindow().isEmpty }
                else Modifier,
            )
            .clip(shape)
            .skeleton(block = true)
            .then(fill)
            .border(GohoSpacing.hairline, c.outline, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (image != null)
            Image(
                remember(image) { image.asImageBitmap() },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        else if (entry != null && !loading && !reading)
            Icon(
                painterResource(if (link) R.drawable.ic_link else R.drawable.ic_meals),
                contentDescription = null,
                tint =
                    when {
                        !link -> c.textSecondary
                        import?.failed == true -> c.attention
                        else -> c.onAccentContainer
                    },
                modifier = Modifier.size(iconSize),
            )
    }
}
