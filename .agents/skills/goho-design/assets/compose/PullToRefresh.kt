package com.adamaho.goho.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import com.adamaho.goho.R
import com.adamaho.goho.theme.*
import kotlinx.coroutines.delay

/** The loader's opacity as a pull starts; it reaches full opacity at the threshold. */
private const val PULL_MIN_ALPHA = 0.4f

/**
 * Uses the platform nested-scroll gesture with Goho's own indicator and accessibility action.
 * [refreshLabel] names the action and [progressLabel] announces a running refresh.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PullToRefresh(
    refreshing: Boolean,
    failed: Boolean,
    enabled: Boolean,
    onRefresh: () -> Unit,
    refreshLabel: String,
    progressLabel: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = rememberPullToRefreshState()
    val colors = GohoTheme.colors
    val reduced = rememberReducedMotion()
    val haptics = LocalHapticFeedback.current
    var wasRefreshing by remember { mutableStateOf(false) }
    var refreshStartedAt by remember { mutableLongStateOf(0L) }
    var showFailure by remember { mutableStateOf(false) }
    var dismissing by remember { mutableStateOf(false) }
    var dismissDistance by remember { mutableFloatStateOf(0f) }
    val exitScale = remember { Animatable(1f) }
    val exitAlpha = remember { Animatable(1f) }
    val currentReduced by rememberUpdatedState(reduced)
    // Capture the outcome of manual work. Background polling must not show or dismiss this cue.
    LaunchedEffect(refreshing) {
        if (refreshing) {
            refreshStartedAt = SystemClock.elapsedRealtime()
            dismissing = false
            exitScale.snapTo(1f)
            exitAlpha.snapTo(1f)
            showFailure = false
            wasRefreshing = true
        } else if (wasRefreshing) {
            // Keep only the presentation open; receipt data can update as soon as it arrives.
            val outcomeFailed = failed
            val elapsed = SystemClock.elapsedRealtime() - refreshStartedAt
            delay((GohoMotion.REFRESH_MIN_VISIBLE_MILLIS - elapsed).coerceAtLeast(0L))
            if (outcomeFailed) {
                wasRefreshing = false
                showFailure = true
                delay(GohoMotion.REFRESH_FAILURE_MILLIS)
            }
            // Keep the indicator pinned until it is invisible; only then settle the list.
            dismissDistance = state.distanceFraction.coerceIn(0f, 1f)
            dismissing = true
            wasRefreshing = false
            if (!currentReduced) {
                exitScale.animateTo(
                    0f,
                    GohoMotion.refreshExit,
                )
            }
            exitAlpha.snapTo(0f)
            showFailure = false
            dismissing = false
        }
    }
    val spinning = refreshing || wasRefreshing
    val failure = showFailure
    val pinned = spinning || failure || dismissing
    val drawSpinner = spinning || (dismissing && !failure)
    LaunchedEffect(pinned, state.distanceFraction == 0f) {
        if (!pinned && state.distanceFraction == 0f) {
            exitScale.snapTo(1f)
            exitAlpha.snapTo(1f)
        }
    }
    val currentEnabled by rememberUpdatedState(enabled && !pinned)
    LaunchedEffect(state, haptics) {
        var ticked = false
        snapshotFlow { Triple(state.distanceFraction, state.isAnimating, currentEnabled) }
            .collect { (distance, animating, canPull) ->
                if (distance <= 0f) ticked = false
                if (canPull && !animating && distance >= 1f && !ticked) {
                    haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                    ticked = true
                }
            }
    }
    val warning by
        animateFloatAsState(
            if (failure) 1f else 0f,
            tween(if (reduced) 0 else GohoMotion.REFRESH_MORPH_MILLIS),
            label = "Refresh warning fade",
        )
    val rotation = remember { Animatable(0f) }
    // Keep rotating while the spinner is visible, including its dismissal.
    LaunchedEffect(drawSpinner, reduced) {
        if (drawSpinner && !reduced) {
            rotation.snapTo(0f)
            rotation.animateTo(
                360f,
                infiniteRepeatable(tween(GohoMotion.LOADING_SPIN_MILLIS, easing = LinearEasing)),
            )
        }
    }
    val failureLabel = stringResource(R.string.refresh_failed_indicator)
    val pullLabel = stringResource(R.string.pull_to_refresh)
    val releaseLabel = stringResource(R.string.release_to_refresh)
    // Material retains the drag position while running, including the brief failure outcome.
    val distance = state.distanceFraction.coerceIn(0f, 1f)
    val offset = GohoSpacing.refreshThreshold * distance
    Box(
        modifier
            .clipToBounds()
            .pullToRefresh(
                isRefreshing = pinned,
                state = state,
                enabled = enabled && !pinned,
                threshold = GohoSpacing.refreshThreshold,
                onRefresh = onRefresh,
            )
            .semantics {
                isTraversalGroup = true
                if (enabled && !pinned)
                    customActions =
                        listOf(
                            CustomAccessibilityAction(refreshLabel) {
                                onRefresh()
                                true
                            },
                        )
            },
    ) {
        // Reserve space instead of painting the indicator over a receipt. The footer stays
        // anchored.
        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(offset))
            Box(Modifier.weight(1f)) { content() }
        }
        if (pinned || distance > 0f) {
            val enterScale = remember { Animatable(if (reduced) 1f else 0f) }
            LaunchedEffect(reduced) {
                if (reduced) enterScale.snapTo(1f)
                else enterScale.animateTo(1f, GohoMotion.refreshEnter)
            }
            Box(
                Modifier.align(Alignment.TopCenter)
                    .graphicsLayer {
                        val indicatorOffset =
                            if (dismissing) GohoSpacing.refreshThreshold * dismissDistance
                            else offset
                        translationY =
                            (indicatorOffset.toPx() - GohoSpacing.refreshIndicator.toPx()) / 2f
                        scaleX = enterScale.value * exitScale.value
                        scaleY = scaleX
                        alpha = exitAlpha.value * exitScale.value.coerceIn(0f, 1f)
                    }
                    .size(GohoSpacing.refreshIndicator)
                    .shadow(GohoSpacing.buttonShadowRadius, GohoShapes.pill)
                    .background(colors.surface, GohoShapes.pill)
                    .semantics {
                        contentDescription =
                            when {
                                failure -> failureLabel
                                drawSpinner -> progressLabel
                                distance >= 1f -> releaseLabel
                                else -> pullLabel
                            }
                        if (spinning || failure) liveRegion = LiveRegionMode.Polite
                        if (spinning) progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                    },
                contentAlignment = Alignment.Center,
            ) {
                // The loader turns a full revolution over the pull, so it is upright at the
                // threshold where the refresh spin picks up, and fades in as the pull nears it.
                // A failure cross-fades it to the warning.
                Icon(
                    painterResource(R.drawable.ic_loader),
                    contentDescription = null,
                    tint = colors.accent,
                    modifier =
                        Modifier.size(GohoSpacing.loadingIcon).graphicsLayer {
                            rotationZ =
                                when {
                                    reduced -> 0f
                                    // Holds the last spin angle while the failure fades in.
                                    pinned -> rotation.value
                                    else -> 360f * distance
                                }
                            alpha =
                                (1f - warning) *
                                    if (pinned) 1f
                                    else PULL_MIN_ALPHA + (1f - PULL_MIN_ALPHA) * distance
                        },
                )
                if (failure || warning > 0f)
                    Icon(
                        painterResource(R.drawable.ic_warning),
                        contentDescription = null,
                        tint = colors.attention,
                        modifier =
                            Modifier.size(GohoSpacing.loadingIcon).graphicsLayer {
                                alpha = warning
                            },
                    )
            }
        }
    }
}
