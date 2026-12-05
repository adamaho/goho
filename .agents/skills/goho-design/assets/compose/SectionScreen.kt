package com.adamaho.goho.ui.main

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.zIndex
import com.adamaho.goho.R
import com.adamaho.goho.theme.*
import com.adamaho.goho.ui.components.*

/** Top-level sections in navigation bar order. */
enum class Section(@StringRes val title: Int, @DrawableRes val icon: Int) {
    Home(R.string.home_title, R.drawable.ic_home),
    Receipts(R.string.receipts_title, R.drawable.ic_receipt),
    Books(R.string.books_title, R.drawable.ic_book),
    Recipes(R.string.recipes_title, R.drawable.ic_meals),
}

/**
 * Section root shared by every section: the plain section heading (with an optional live
 * [titleCount] beside the title, as on Books), safe-area layout, floating bottom navigation pill
 * and round Add button stay mounted while [content] changes with [section]. Each section's saveable
 * state, such as its filter page and scroll positions, is kept while another section is shown.
 * [content] receives whether the Add menu is open, so it can pause paging and pull-to-refresh. A
 * modal overlay that owns the screen fades the bottom bar and Add with [addAlpha]; at 0 both are
 * hidden from touch, focus and accessibility. Add offers Add recipe ([onAddRecipe]), Scan book and
 * Scan receipt, in that order on every section; choosing one closes the menu first.
 *
 * A section with a [search] shows its button at the end of the title row while [canSearch]. Open
 * search replaces the title row with Close search and the field, and the navigation pill and Add
 * give way together; [content] filters its list in place. Focus returns to the search button on
 * exit.
 */
@Composable
fun SectionScreen(
    section: Section,
    onSectionChange: (Section) -> Unit,
    isOpeningScanner: Boolean,
    onAddRecipe: () -> Unit,
    onScanBook: () -> Unit,
    onScanReceipt: () -> Unit,
    modifier: Modifier = Modifier,
    titleCount: Int? = null,
    addAlpha: () -> Float = { 1f },
    search: SectionSearch? = null,
    canSearch: Boolean = false,
    content: @Composable (menuOpen: Boolean) -> Unit,
) {
    val reduced = rememberReducedMotion()
    var addMenuOpen by rememberSaveable { mutableStateOf(false) }
    val addHidden by remember(addAlpha) { derivedStateOf { addAlpha() == 0f } }
    val addButtonFocus = remember { FocusRequester() }
    val searchButtonFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val searching = search?.open == true
    val axisShift =
        with(LocalDensity.current) { GohoMotion.searchAxisShift.roundToPx() }
            .let { if (LocalLayoutDirection.current == LayoutDirection.Rtl) -it else it }
    // The navigation pill and Add shrink away together as search opens and return once the title
    // row has landed.
    val searchBottomAlpha =
        animateFloatAsState(
            if (searching) 0f else 1f,
            when {
                reduced -> snap()
                searching -> tween(GohoMotion.SEARCH_ADD_OUT_MILLIS, easing = GohoMotion.standard)
                else ->
                    tween(
                        GohoMotion.SEARCH_ADD_IN_MILLIS,
                        GohoMotion.SEARCH_ADD_IN_DELAY_MILLIS,
                        GohoMotion.emphasizedDecelerate,
                    )
            },
            label = "Search bottom bar",
        )
    // Both bottom controls take no taps, focus or accessibility from the moment search opens or
    // an overlay hides them; the nav pill is also inert while the Add menu is open.
    val bottomBarInactive = addHidden || searching
    val navBarInactive = addMenuOpen || bottomBarInactive
    val navItems = remember { Section.entries.map { SectionNavItem(it.title, it.icon) } }
    var wasSearching by remember { mutableStateOf(searching) }
    LaunchedEffect(searching) {
        if (wasSearching && !searching) {
            focusManager.clearFocus()
            if (canSearch) searchButtonFocus.requestFocus()
        }
        wasSearching = searching
    }
    fun closeAddMenu() {
        addMenuOpen = false
        addButtonFocus.requestFocus()
    }
    fun Modifier.bottomBarReveal(): Modifier = graphicsLayer {
        val shown = searchBottomAlpha.value
        alpha = addAlpha() * shown
        scaleX = GohoMotion.SEARCH_ADD_SCALE + (1f - GohoMotion.SEARCH_ADD_SCALE) * shown
        scaleY = scaleX
        // While fading, keep the blurred backdrop, tint and hairline together.
        if (alpha < 1f) compositingStrategy = CompositingStrategy.Offscreen
    }
    LaunchedEffect(isOpeningScanner) { if (isOpeningScanner) addMenuOpen = false }
    val sections = rememberSaveableStateHolder()
    val backdrop = rememberBackdrop()
    // Ignore keyboard insets so the navigation pill and Add stay anchored to the window, including
    // during cold start before an outgoing launcher keyboard finishes hiding. A searched list pads
    // for the keyboard.
    Box(modifier.fillMaxSize().background(GohoTheme.colors.background)) {
        Column(
            Modifier.fillMaxSize()
                // Leave the bottom inset to each page so lists scroll behind the navigation bar.
                .windowInsetsPadding(
                    WindowInsets.systemBars
                        .union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                )
                .focusProperties { onEnter = { if (addMenuOpen) cancelFocusChange() } }
                .focusGroup()
                .then(if (addMenuOpen) Modifier.clearAndSetSemantics {} else Modifier),
        ) {
            // The title row and the search header share a horizontal axis; only the incoming one
            // is interactive.
            AnimatedContent(
                searching,
                modifier = Modifier.zIndex(1f),
                transitionSpec = {
                    searchHeaderTransform(targetState, axisShift, reduced).using(null)
                },
                label = "Section header",
            ) { open ->
                val leaving = open != searching
                if (open && search != null) SearchHeader(search, Modifier.leaving(leaving))
                else
                    Row(
                        Modifier.leaving(leaving)
                            .fillMaxWidth()
                            .padding(horizontal = GohoSpacing.screenMargin)
                            .padding(top = GohoSpacing.headerTop),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionTitle(
                            title = stringResource(section.title),
                            count = titleCount,
                            modifier =
                                Modifier.weight(1f)
                                    .padding(start = GohoSpacing.textInsetFromMargin)
                                    .then(
                                        if (search != null && canSearch)
                                            Modifier.padding(end = GohoSpacing.searchCloseGap)
                                        else Modifier,
                                    ),
                        )
                        if (search != null && canSearch)
                            IconButton(
                                contentDescription = stringResource(search.label),
                                onClick = search::open,
                                enabled = !addMenuOpen,
                                modifier = Modifier.focusRequester(searchButtonFocus),
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_search),
                                    contentDescription = null,
                                    modifier = Modifier.size(GohoSpacing.searchIcon),
                                )
                            }
                    }
            }
            // Only the section content is the glass backdrop, never the glass controls themselves.
            // Painting the page background inside the recorded layer keeps it opaque around
            // uncarded rows so blurred glass occludes the sharp pixels beneath.
            Box(
                Modifier.weight(1f)
                    .fillMaxWidth()
                    .backdropSource(backdrop)
                    .background(GohoTheme.colors.background),
            ) {
                sections.SaveableStateProvider(section.name) { content(addMenuOpen) }
            }
        }
        // Drawn below AddMenu so its scrim covers the pill, while Add stays above it.
        // The pill fills the bottom row up to the gap before Add.
        SectionNavBar(
            items = navItems,
            selected = section.ordinal,
            onSelect = { onSectionChange(Section.entries[it]) },
            backdrop = backdrop,
            // Disabled tabs take no taps or focus, and touches pass through to the list.
            enabled = !navBarInactive,
            modifier =
                Modifier.align(Alignment.BottomStart)
                    .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
                    .padding(
                        start = GohoSpacing.navBarMargin,
                        end =
                            GohoSpacing.navBarMargin +
                                GohoSpacing.addButton +
                                GohoSpacing.navBarAddGap,
                        bottom = GohoSpacing.navBarBottom,
                    )
                    .fillMaxWidth()
                    .bottomBarReveal()
                    .then(if (navBarInactive) Modifier.clearAndSetSemantics {} else Modifier),
        )
        // One persistent action belongs to every section, outside section and page transitions. Its
        // actions keep the same order on every section.
        AddMenu(
            open = addMenuOpen,
            actions =
                listOf(
                    AddMenuAction(R.string.recipe_add, R.drawable.ic_meals, onAddRecipe),
                    AddMenuAction(R.string.scan_book, R.drawable.ic_book, onScanBook),
                    AddMenuAction(R.string.scan_receipt, R.drawable.ic_receipt, onScanReceipt),
                ),
            onDismiss = ::closeAddMenu,
        )
        AddButton(
            open = addMenuOpen,
            enabled = !isOpeningScanner && !bottomBarInactive,
            onClick = { if (addMenuOpen) closeAddMenu() else addMenuOpen = true },
            backdrop = backdrop,
            modifier =
                Modifier.align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
                    .padding(end = GohoSpacing.navBarMargin, bottom = GohoSpacing.navBarBottom)
                    .bottomBarReveal()
                    .focusRequester(addButtonFocus)
                    .focusProperties { canFocus = !bottomBarInactive }
                    .then(if (bottomBarInactive) Modifier.clearAndSetSemantics {} else Modifier),
        )
    }
}

/**
 * Bottom system-bar and cutout inset left unconsumed by [SectionScreen] so section lists can draw
 * behind the navigation bar; each page pads its list content and status states with it.
 */
@Composable
internal fun sectionBottomInsets(): WindowInsets =
    WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Bottom)

/**
 * Bottom padding from [sectionBottomInsets], excluding [WindowInsets.ime] when the caller already
 * applies `imePadding()` so the navigation bar isn't counted twice above the keyboard.
 */
@Composable
internal fun sectionBottomPadding(excludeIme: Boolean = false): Dp {
    val insets = sectionBottomInsets()
    return (if (excludeIme) insets.exclude(WindowInsets.ime) else insets)
        .asPaddingValues()
        .calculateBottomPadding()
}

/**
 * Content leaving a crossfade while the incoming content takes over: it takes no touches, focus or
 * accessibility actions.
 */
internal fun Modifier.leaving(leaving: Boolean): Modifier = focusProperties {
    onEnter = { if (leaving) cancelFocusChange() }
}
    .focusGroup()
    .then(
        if (leaving)
            Modifier.clearAndSetSemantics {}
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach {
                            it.consume()
                        }
                    }
                }
        else Modifier,
    )
