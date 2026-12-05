package com.adamaho.goho.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import com.adamaho.goho.R
import com.adamaho.goho.theme.*
import kotlinx.coroutines.delay

@Composable
internal fun rememberLoadingVisible(loading: Boolean): Boolean {
    var visible by remember(loading) { mutableStateOf(false) }
    LaunchedEffect(loading) {
        if (loading) {
            delay(GohoMotion.LOADING_DELAY_MILLIS)
            visible = true
        }
    }
    return loading && visible
}

@Composable
fun LoadingIcon(
    modifier: Modifier = Modifier,
    description: String? = null,
    color: Color = GohoTheme.colors.textSecondary,
) {
    val rotation =
        if (rememberReducedMotion()) 0f
        else {
            val transition = rememberInfiniteTransition(label = "Loading")
            val angle by
                transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec =
                        infiniteRepeatable(
                            tween(GohoMotion.LOADING_SPIN_MILLIS, easing = LinearEasing),
                        ),
                    label = "Loading rotation",
                )
            angle
        }
    // The loader turns in place; reduced motion leaves it still.
    Icon(
        painterResource(R.drawable.ic_loader),
        contentDescription = null,
        tint = color,
        modifier =
            modifier
                .size(GohoSpacing.loadingIcon)
                .then(
                    if (description != null)
                        Modifier.semantics {
                            contentDescription = description
                            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                            liveRegion = LiveRegionMode.Polite
                        }
                    else Modifier,
                )
                .rotate(rotation),
    )
}
