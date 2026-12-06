package com.adamaho.goho.ui.main

import androidx.annotation.StringRes
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import com.adamaho.goho.R
import com.adamaho.goho.theme.*
import com.adamaho.goho.ui.components.*

/**
 * A section's search, shared by the header that edits it and the content that it filters: whether
 * it is open, its [query] and the [focus] of its field. [label] names the search button,
 * [placeholder] fills the empty field, and [emptyTitle] (with the query) and [emptyBody] describe
 * no matches. [focusOnShow] is false from [leave] until the next [open].
 */
@Stable
class SectionSearch(
    @StringRes val label: Int,
    @StringRes val placeholder: Int,
    @StringRes val emptyTitle: Int,
    @StringRes val emptyBody: Int,
    open: Boolean = false,
    val query: TextFieldState = TextFieldState(),
    focusOnShow: Boolean = true,
) {
    var open by mutableStateOf(open)
        private set

    val focus = FocusRequester()

    /**
     * Whether the field takes focus as the search header appears: on opening, but not after
     * [leave], however often the header returns, until search opens again. It's saved with the
     * search, since the screen [leave] opens disposes the header and this state.
     */
    internal var focusOnShow = focusOnShow
        private set

    /** Each search starts empty; closing keeps the query so the outgoing field doesn't change. */
    fun open() {
        query.clearText()
        focusOnShow = true
        open = true
    }

    /**
     * Puts the keyboard away before a result opens a screen over the section, which leaves the
     * header's composition; returning keeps it away, as when a result opens over the list.
     */
    fun leave(focusManager: FocusManager) {
        focusManager.clearFocus()
        focusOnShow = false
    }

    fun close() {
        open = false
    }

    /**
     * Empties the query and returns to the field with the [keyboard] up, for its clear control and
     * Clear search. The field can keep focus after Back hides the keyboard, so showing it is
     * explicit.
     */
    fun clear(keyboard: SoftwareKeyboardController?) {
        query.clearText()
        focus.requestFocus()
        keyboard?.show()
    }
}

/** Keeps a [SectionSearch] and its query with the screen's other saveable state. */
@Composable
fun rememberSectionSearch(
    @StringRes label: Int,
    @StringRes placeholder: Int,
    @StringRes emptyTitle: Int,
    @StringRes emptyBody: Int,
): SectionSearch =
    rememberSaveable(
        saver =
            listSaver(
                save = { listOf(it.open, it.query.text.toString(), it.focusOnShow) },
                restore = {
                    SectionSearch(
                        label,
                        placeholder,
                        emptyTitle,
                        emptyBody,
                        it[0] as Boolean,
                        TextFieldState(it[1] as String),
                        // State saved before this flag existed has no third value.
                        it.getOrNull(2) as? Boolean ?: true,
                    )
                },
            ),
    ) {
        SectionSearch(label, placeholder, emptyTitle, emptyBody)
    }

/**
 * Close search and the field in place of the title row; entering focuses the field, except after a
 * result opened a screen over the section.
 */
@Composable
internal fun SearchHeader(search: SectionSearch, modifier: Modifier) {
    LaunchedEffect(Unit) { if (search.focusOnShow) search.focus.requestFocus() }
    val keyboard = LocalSoftwareKeyboardController.current
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = GohoSpacing.screenMargin)
            .padding(top = GohoSpacing.headerTop),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(stringResource(R.string.search_close), search::close) {
            // The drawable mirrors itself in right-to-left layouts.
            Icon(
                painterResource(R.drawable.ic_chevron_left),
                contentDescription = null,
                modifier = Modifier.size(GohoSpacing.detailBackIcon),
            )
        }
        SearchField(
            state = search.query,
            placeholder = stringResource(search.placeholder),
            clearLabel = stringResource(R.string.search_clear),
            onClear = { search.clear(keyboard) },
            focusRequester = search.focus,
            modifier = Modifier.weight(1f).padding(start = GohoSpacing.searchCloseGap),
        )
    }
}

/**
 * Shared-axis motion between the title row and the search header. Opening, the title row leaves
 * toward the start as the search header arrives from the end; closing reverses it. [shift] is the
 * distance in pixels, positive toward the end in the current layout direction.
 */
internal fun searchHeaderTransform(
    opening: Boolean,
    shift: Int,
    reduced: Boolean,
): ContentTransform {
    if (reduced) return EnterTransition.None togetherWith ExitTransition.None
    val toward = if (opening) -shift else shift
    val delay =
        if (opening) GohoMotion.SEARCH_HEADER_OPEN_DELAY_MILLIS
        else GohoMotion.SEARCH_HEADER_CLOSE_DELAY_MILLIS
    val duration =
        if (opening) GohoMotion.SEARCH_HEADER_OPEN_MILLIS else GohoMotion.SEARCH_HEADER_CLOSE_MILLIS
    val exit = GohoMotion.SEARCH_EXIT_MILLIS
    return (fadeIn(tween(duration, delay, GohoMotion.emphasizedDecelerate)) +
        slideInHorizontally(tween(duration, delay, GohoMotion.emphasizedDecelerate)) {
            -toward
        }) togetherWith
        (fadeOut(tween(exit, easing = GohoMotion.emphasizedAccelerate)) +
            slideOutHorizontally(tween<IntOffset>(exit, easing = GohoMotion.emphasizedAccelerate)) {
                toward
            })
}
