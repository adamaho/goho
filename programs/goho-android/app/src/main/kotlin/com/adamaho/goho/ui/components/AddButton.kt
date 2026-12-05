package com.adamaho.goho.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.adamaho.goho.R
import com.adamaho.goho.theme.*

/**
 * Persistent round action in the same [frostedGlass] as the section navigation pill, with the
 * shared press feedback. It stays pressed while its menu is [open].
 */
@Composable
fun AddButton(
    open: Boolean,
    onClick: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = GohoTheme.colors
    val reduced = rememberReducedMotion()
    val haptics = LocalHapticFeedback.current
    val rotation by
        animateFloatAsState(
            if (open) 45f else 0f,
            tween(
                if (reduced) 0
                else if (open) GohoMotion.ADD_MENU_ENTER_MILLIS
                else GohoMotion.ADD_MENU_EXIT_MILLIS,
            ),
            label = "Add icon rotation",
        )
    val interaction = remember { MutableInteractionSource() }
    val progress by pressProgress(interaction, pressed = open && enabled)
    val description = stringResource(if (open) R.string.add_menu_close else R.string.add)
    Box(
        modifier
            .size(GohoSpacing.addButton)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClickLabel = description,
                onClick = {
                    if (!open) haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onClick()
                },
            )
            .semantics { contentDescription = description }
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .pressFeedback { if (enabled) progress else 0f }
            .frostedGlass(backdrop, GohoShapes.pill, colors),
        contentAlignment = Alignment.Center,
    ) {
        // Turning the plus 45 degrees makes the close cross.
        Icon(
            painterResource(R.drawable.ic_plus),
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(GohoSpacing.addIcon).graphicsLayer { rotationZ = rotation },
        )
    }
}
