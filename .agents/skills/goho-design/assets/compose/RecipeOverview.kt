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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.adamaho.goho.R
import com.adamaho.goho.api.generated.model.RecipeSummary
import com.adamaho.goho.theme.*
import com.adamaho.goho.ui.components.*
import java.text.NumberFormat
import kotlinx.coroutines.delay

/**
 * Recipes content below the section title: the shared [FlatList] directly on the page background,
 * with no filters or cards. Failed imports lead, newest first, with no heading; links being sent
 * ([adding]) and queued or processing imports follow as reading rows, newest first, then saved
 * recipes A–Z. Saved rows open their details through [onRecipeClick] on a tap and their options
 * sheet on a hold; failed imports open theirs on a tap or hold. [deleteEntry] returns whether the
 * held recipe's or import's deletion was accepted. A saved recipe's sheet offers Share recipe,
 * which calls [shareRecipe] with its ID and title, and Copy recipe, which calls [copyRecipe] with
 * its ID, as the summary has no ingredients or steps to copy; both run in the sheet's scope.
 * Reading rows are display-only. [reveal] closes [search] and scrolls to the top so the newest
 * reading row shows, as after Add recipe, until the listing settles, then calls [onRevealed]. Open
 * [search] filters the list in place by title once its query has a key, as on Books: only the
 * matching saved recipes stay, under their count, and the list starts at the top whenever the key
 * changes, including on closing a filtered search.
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
    search: SectionSearch,
    modifier: Modifier = Modifier,
    menuOpen: Boolean = false,
    reveal: Boolean = false,
    onRevealed: () -> Unit = {},
) {
    val reduced = rememberReducedMotion()
    val entries =
        remember(adding, state.recipes, state.uploads) {
            val all = adding + recipeListEntries(state.recipes, state.uploads)
            all.filter { it.needsAttention } + all.filterNot { it.needsAttention }
        }
    val failedCount = remember(entries) { entries.count { it.needsAttention } }
    val listState = rememberLazyListState()
    val settled = (state.hasLoaded || state.error) && !state.loading
    val fadeHeight = with(LocalDensity.current) { GohoSpacing.headerFadeHeight.toPx() }
    LaunchedEffect(reveal, settled, failedCount, search.open) {
        if (!reveal) return@LaunchedEffect
        // A new link reads in the full list, so revealing it ends a search first.
        if (search.open) return@LaunchedEffect search.close()
        // The new link leads the reading rows, below any failed imports. Show the top, or, when
        // the failed imports push the link out of view, its row just below the header fade, until
        // the listing settles; later refreshes keep the scroll position.
        listState.scrollToItem(0)
        if (failedCount > 0 && entries.size > failedCount) {
            // After the list's top gap and the failed imports.
            val first = 1 + failedCount
            val info = listState.layoutInfo
            val row = info.visibleItemsInfo.find { it.index == first }
            if (
                row == null ||
                    row.offset + row.size > info.viewportEndOffset - info.afterContentPadding
            ) {
                listState.scrollToItem(first)
                listState.scrollBy(-fadeHeight)
            }
        }
        if (settled) onRevealed()
    }
    // The held entry's snapshot, so refreshes and its own deletion never change the open sheet.
    var optionsEntry by remember { mutableStateOf<RecipeListEntry?>(null) }
    // The options sheet handles Back first while open, including while it deletes.
    BackHandler(enabled = search.open) { search.close() }
    val searchKey = if (search.open) searchKey(search.query.text.toString()) else ""
    // Saved recipes by title, in list order (A–Z).
    val matches =
        rememberSearchMatches(entries, searchKey) {
            listOfNotNull((it as? RecipeListEntry.Saved)?.recipe?.title)
        }
    // A new key, including closing a filtered search, starts the list at the top in the same
    // remeasure that applies the new rows, as on Books.
    val shownKey = remember { arrayOf(searchKey) }
    SideEffect {
        if (shownKey[0] != searchKey) {
            shownKey[0] = searchKey
            listState.requestScrollToItem(0)
        }
    }
    val optionsKey = optionsEntry?.key
    val focusManager = LocalFocusManager.current
    val rows =
        remember(thumbnails, onRecipeClick, optionsKey, search, focusManager) {
            // While searching, the keyboard goes away before a recipe's details or options open,
            // and stays away on returning from details.
            RecipeRowContext(
                thumbnails = thumbnails,
                onRecipeClick = {
                    if (search.open) search.leave(focusManager)
                    onRecipeClick(it)
                },
                onOptions = {
                    if (search.open) focusManager.clearFocus()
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
            RecipeListPage(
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

/** What every Recipes row shares. */
private data class RecipeRowContext(
    val thumbnails: ThumbnailCache,
    val onRecipeClick: (String) -> Unit,
    val onOptions: (RecipeListEntry) -> Unit,
    val optionsKey: String?,
)

/**
 * The flat Recipes list, or the empty or load-error state. Links being sent show at once, even
 * before the first listing arrives or after it fails: their rows lead, above the loading rows or
 * the load error, which then sits in the list rather than centred. Only the visible rows compose,
 * each its own lazy item separated by quiet inset dividers; a removed row fades out and can't be
 * opened while the rows below slide up, as on Books. While [search] is open the list pads for the
 * keyboard and dragging it puts the keyboard away; a non-empty [searchKey] means [entries] are its
 * matches, shown under their count, or the no-matches state. Rows the filter brings back fade in.
 */
@Composable
private fun RecipeListPage(
    state: RecipeListState,
    entries: List<RecipeListEntry>,
    error: Boolean,
    animateEntrance: Boolean,
    rows: RecipeRowContext,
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
    // Rows check the current entries, so a row fading out can't be opened again.
    val current by rememberUpdatedState(entries)
    // Rows return with a fade while filtering and as a filtered search closes.
    var filtered by remember { mutableStateOf(filtering) }
    LaunchedEffect(filtering) {
        if (!filtering && !reduced) delay(GohoMotion.SHEET_CONTENT_MILLIS.toLong())
        filtered = filtering
    }
    val fadeIn = filtering || filtered
    val locale = LocalConfiguration.current.locales[0]
    val count =
        pluralStringResource(
            R.plurals.recipes_count,
            entries.size,
            NumberFormat.getIntegerInstance(locale).format(entries.size),
        )
    val noMatches = filtering && empty && !error
    val loadError: @Composable () -> Unit = {
        LoadErrorState(
            description = stringResource(R.string.recipes_load_failed_body),
            onRetry = { if (state.error && !state.loading) onRetryClick() },
            isRetrying = state.loading || !state.error,
            showProgress = state.error && showLoading && !state.refreshing,
        )
    }
    val bottomPadding = GohoSpacing.listBottom + sectionBottomPadding(excludeIme = search != null)
    Box(modifier.fillMaxSize().then(if (search != null) Modifier.imePadding() else Modifier)) {
        if (noMatches && search != null) NoSearchMatches(search)
        else if (empty && (error || state.hasLoaded)) {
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
            FlatList(listState, bottomPadding) {
                if (filtering)
                    item("count", contentType = "count") {
                        SearchCount(count, Modifier.listRowMotion(this, reduced, fadeIn = true))
                    }
                itemsIndexed(
                    entries,
                    key = { _, entry -> entry.key },
                    contentType = { _, _ -> "recipe" },
                ) { index, entry ->
                    // A link's import replaces its row in place, and a refused link has its
                    // snackbar, so a link being sent doesn't fade.
                    Column(
                        Modifier.listRowMotion(
                            this,
                            reduced,
                            fade = entry !is RecipeListEntry.Adding,
                            fadeIn = fadeIn,
                        ),
                    ) {
                        if (index > 0) FlatListDivider(GohoSpacing.recipeRowPhoto)
                        RecipeRow(entry, rows, leaving = { current.none { it.key == entry.key } })
                    }
                }
                if (!state.hasLoaded && state.loading && !error)
                    item("loading", contentType = "loading") {
                        SkeletonScope(loading = true) {
                            // The dividers wait for the masks, so quick loads show no bare rules.
                            Column(
                                Modifier.fillMaxWidth()
                                    .skeletonContainer()
                                    .loadingSemantics(
                                        true,
                                        stringResource(R.string.recipes_loading),
                                    ),
                            ) {
                                repeat(4) { index ->
                                    if (index > 0 || entries.isNotEmpty())
                                        FlatListDivider(GohoSpacing.recipeRowPhoto)
                                    RecipeRow(null, rows)
                                }
                            }
                        }
                    }
                if (error)
                    item("error", contentType = "error") {
                        Box(Modifier.padding(GohoSpacing.screenMargin)) { loadError() }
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

/**
 * A flat Recipes row ([FlatListRow]): a 58dp square photo or placeholder, then the text. Saved
 * recipes show their title on one line, ellipsized at every text size (the row still reads the full
 * title), with the total time below only when it's known; without it the title sits centred alone.
 * A saved row opens details on a tap and its options on a hold. Failed imports show their orange
 * link mark, the page's domain and the failure's short tag, and open their options on a tap or
 * hold. Links being sent and queued or processing imports show the shared shimmering mask in the
 * photo's place, the domain and “Reading recipe…”, and take no input. A null [entry] keeps the
 * layout for skeleton loading.
 */
@Composable
private fun RecipeRow(
    entry: RecipeListEntry?,
    rows: RecipeRowContext,
    leaving: () -> Boolean = { false },
) {
    val c = GohoTheme.colors
    val recipe = (entry as? RecipeListEntry.Saved)?.recipe
    val import = entry as? RecipeListEntry.Import
    val failed = import?.failed == true
    val link =
        when (entry) {
            is RecipeListEntry.Import -> entry.url
            is RecipeListEntry.Adding -> entry.url
            else -> null
        }
    val options: (() -> Unit)? =
        if (entry != null && (recipe != null || failed)) {
            { rows.onOptions(entry) }
        } else null
    FlatListRow(
        onClick =
            if (recipe != null) {
                { rows.onRecipeClick(recipe.id) }
            } else options,
        onLongClick = options,
        longClickLabel =
            stringResource(if (failed) R.string.recipe_import_options else R.string.recipe_options),
        selected = entry != null && entry.key == rows.optionsKey,
        leaving = leaving,
    ) { row ->
        Row(
            row.semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RecipeThumbnail(
                entry,
                rows.thumbnails,
                Modifier.size(GohoSpacing.recipeRowPhoto),
                reading = link != null && !failed,
            )
            Spacer(Modifier.width(GohoSpacing.flatRowGap))
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(GohoSpacing.lineGap),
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
                    RecipeUploadTag(
                        processing = !failed,
                        failed = recipeFailureLabel(import?.failure),
                        modifier = Modifier.widthIn(max = GohoSpacing.tagMaxWidth),
                    )
                } else {
                    Text(
                        recipe?.title.orEmpty(),
                        modifier = Modifier.fillMaxWidth().skeleton(fraction = 0.8f),
                        style = GohoTheme.type.rowTitle,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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
}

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
 * A saved recipe's photo once visible, cropped to fill [modifier]'s square, or the neutral utensils
 * placeholder without one or when it fails to load (the plain fill stands in while it loads).
 * Failed imports show an orange link. A [reading] row shows the shared shimmering skeleton mask
 * instead (static with reduced motion); the sheet header shows a lavender link for a link still
 * reading. Decorative: the text and tag describe the state.
 */
@Composable
private fun RecipeThumbnail(
    entry: RecipeListEntry?,
    thumbnails: ThumbnailCache,
    modifier: Modifier,
    reading: Boolean = false,
) {
    val c = GohoTheme.colors
    val recipeId = (entry as? RecipeListEntry.Saved)?.recipe?.takeIf { it.hasImage }?.id
    val import = entry as? RecipeListEntry.Import
    val link = import != null || entry is RecipeListEntry.Adding
    val shape = GohoShapes.thumb
    var visible by remember { mutableStateOf(false) }
    // A photo already loaded shows at once, so a row composed as it scrolls in doesn't flash the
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
                modifier = Modifier.size(GohoSpacing.coverIcon),
            )
    }
}
