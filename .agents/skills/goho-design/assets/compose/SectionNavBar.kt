package com.adamaho.goho.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.adamaho.goho.theme.*
import kotlin.math.roundToInt

/** One top-level destination in [SectionNavBar]. */
data class SectionNavItem(@StringRes val label: Int, @DrawableRes val icon: Int)

/**
 * Floating pill of icon-only section tabs. A rounded highlight sits behind the selected tab and
 * slides to the next one, or moves at once with reduced motion. Tapping the selected tab does
 * nothing. Disabled tabs take no taps or focus and let touches through to content beneath. The
 * caller sets the width; tabs share it evenly. The pill is [frostedGlass] over [backdrop].
 */
@Composable
fun SectionNavBar(
    items: List<SectionNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = GohoTheme.colors
    val reduced = rememberReducedMotion()
    val haptics = LocalHapticFeedback.current
    val spec =
        if (reduced) snap()
        else tween<Float>(GohoMotion.SHEET_CONTENT_MILLIS, easing = GohoMotion.emphasizedDecelerate)
    val highlight by animateFloatAsState(selected.toFloat(), spec, label = "Section highlight")
    Box(
        modifier
            .height(GohoSpacing.navBarHeight)
            .frostedGlass(backdrop, GohoShapes.navBar, colors)
            .padding(GohoSpacing.navBarPadding),
    ) {
        Box(
            Modifier.fillMaxHeight()
                .fillMaxWidth(1f / items.size)
                .layout { measurable, constraints ->
                    val tab = measurable.measure(constraints)
                    layout(tab.width, tab.height) {
                        tab.placeRelative((tab.width * highlight).roundToInt(), 0)
                    }
                }
                .clip(GohoShapes.navBar)
                .background(colors.glassSelected),
        )
        Row(Modifier.fillMaxSize().selectableGroup()) {
            items.forEachIndexed { index, item ->
                val isSelected = index == selected
                val interaction = remember { MutableInteractionSource() }
                val press by pressProgress(interaction)
                val tint by
                    animateColorAsState(
                        if (isSelected) colors.textPrimary else colors.textSecondary,
                        if (reduced) snap()
                        else
                            tween(
                                GohoMotion.SHEET_CONTENT_MILLIS,
                                easing = GohoMotion.emphasizedDecelerate,
                            ),
                        label = "Section tab tint",
                    )
                val label = stringResource(item.label)
                Box(
                    Modifier.weight(1f)
                        .fillMaxHeight()
                        // Even a disabled selectable takes hits, so a hidden pill would block taps
                        // on the list beneath; disabled tabs have no pointer input at all.
                        .then(
                            if (enabled)
                                Modifier.selectable(
                                    selected = isSelected,
                                    interactionSource = interaction,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = {
                                        if (!isSelected) {
                                            haptics.performHapticFeedback(
                                                HapticFeedbackType.SegmentTick,
                                            )
                                            onSelect(index)
                                        }
                                    },
                                )
                            else Modifier,
                        )
                        .semantics { contentDescription = label },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(item.icon),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(GohoSpacing.navBarIcon).pressFeedback { press },
                    )
                }
            }
        }
    }
}
