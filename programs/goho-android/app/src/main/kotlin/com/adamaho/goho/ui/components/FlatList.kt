package com.adamaho.goho.ui.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.adamaho.goho.theme.*
import kotlinx.coroutines.delay

/*
 * The flat list shared by Receipts, Books and Recipes: one lazy column directly on the page background, no
 * card, rows at the text inset with a leading picture slot, then the text `flatRowGap` after it,
 * and quiet dividers starting under the text. Each section supplies its own row content.
 */

/**
 * A flat list's lazy column below the section header: it starts below the header fade, which it
 * draws over its top edge, and ends [bottomPadding] above the bottom. The top gap is an item, so a
 * row arriving first while the list is at the top shows rather than lands above it; [content]'s
 * items start at index 1.
 */
@Composable
fun FlatList(
    state: LazyListState,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(
        state = state,
        modifier = modifier.fillMaxSize().headerFade(GohoTheme.colors.background),
        contentPadding = PaddingValues(bottom = bottomPadding),
    ) {
        item("top", contentType = "top") { Spacer(Modifier.height(GohoSpacing.headerFadeHeight)) }
        content()
    }
}

/**
 * The divider above a flat list row whose leading slot is [leadingWidth] wide: from under the row's
 * text to the text inset at the end.
 */
@Composable
fun FlatListDivider(leadingWidth: Dp) {
    ListDivider(
        start = GohoSpacing.textInset + leadingWidth + GohoSpacing.flatRowGap,
        end = GohoSpacing.textInset,
    )
}

/**
 * One flat list row. [content] lays out a leading picture, `flatRowGap`, then the text, centred
 * vertically, on the modifier it's given: the row's input, at least `rowMinHeight` tall, with the
 * text inset and `flatRowVertical` padding. Apply it to the content's outermost node, which also
 * merges the row's semantics, so the row reads as one button with its full text. With [onClick], a
 * tap calls it and a hold calls [onLongClick] (labelled [longClickLabel]) with one platform
 * long-press haptic, both with the shared flat row press and hold feedback and no ripple; without
 * it the row is display-only. When [selected] ends, such as the row's options sheet closing, focus
 * returns to the row. A row [leaving] the list, such as one fading out, can't open anything or take
 * back focus.
 */
@Composable
fun FlatListRow(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    longClickLabel: String? = null,
    selected: Boolean = false,
    leaving: () -> Boolean = { false },
    content: @Composable (Modifier) -> Unit,
) {
    val input =
        if (onClick != null)
            Modifier.flatRowInput(
                onClick,
                onLongClick,
                longClickLabel,
                selected,
                leaving,
            )
        else Modifier
    content(
        modifier
            .fillMaxWidth()
            .then(input)
            .heightIn(min = GohoSpacing.rowMinHeight)
            .padding(horizontal = GohoSpacing.textInset, vertical = GohoSpacing.flatRowVertical),
    )
}

@Composable
private fun Modifier.flatRowInput(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    longClickLabel: String?,
    selected: Boolean,
    leaving: () -> Boolean,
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
    var wasSelected by remember { mutableStateOf(false) }
    LaunchedEffect(selected) {
        if (wasSelected && !selected && !leaving()) focus.requestFocus()
        wasSelected = selected
    }
    val c = GohoTheme.colors
    return focusRequester(focus)
        .combinedClickable(
            interactionSource = interaction,
            indication = null,
            role = Role.Button,
            onClick = { if (!leaving()) onClick() },
            onLongClickLabel = longClickLabel,
            // combinedClickable supplies exactly one platform long-press haptic.
            onLongClick =
                onLongClick?.let { hold ->
                    {
                        held = false
                        if (!leaving()) hold()
                    }
                },
        )
        .listRowPressFeedback(
            interaction,
            held,
            base = c.background,
            pressed = c.surfaceMutedPressed,
        )
}
