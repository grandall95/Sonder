package com.example.ui.components

import android.provider.Settings
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalIsPowerSaveMode
import kotlinx.coroutines.CancellationException

/**
 * Android 17-inspired snappy, fluid, unintrusive spring specs used across Sonder transitions.
 */
object SonderMotion {
    val FastSpringFloat = spring<Float>(
        dampingRatio = 0.84f,
        stiffness = 540f
    )
    val SpatialSpringFloat = spring<Float>(
        dampingRatio = 0.88f,
        stiffness = 400f
    )
    val SpatialSpringIntOffset = spring<IntOffset>(
        dampingRatio = 0.88f,
        stiffness = 400f
    )
    val GentleSpringFloat = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 290f
    )
}

/**
 * Signals to nested screens (e.g., SettingsDetailScaffold) that an enclosing
 * [PredictiveBackOverlayContainer] is already handling back gestures & peek animation.
 */
val LocalOverlayHandlesBack = staticCompositionLocalOf { false }

@Composable
fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    val powerSave = LocalIsPowerSaveMode.current
    val animatorDisabled = remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale <= 0.01f
        }.getOrDefault(false)
    }
    return powerSave || animatorDisabled
}

/**
 * Wraps any full-screen overlay/sub-menu with Android's Predictive Back gesture peek animation.
 * As the user drags from the left/right screen edge, this container scales, slides, and rounds
 * its corners to reveal the live underlying screen underneath at its exact scrolled position.
 * On release, it commits [onBack]; on cancel, it springs smoothly back to full screen.
 */
@Composable
fun PredictiveBackOverlayContainer(
    enabled: Boolean = true,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val backProgress = remember { Animatable(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    var touchYOffset by remember { mutableFloatStateOf(0f) }

    PredictiveBackHandler(enabled = enabled) { progressFlow ->
        try {
            progressFlow.collect { event ->
                swipeEdge = event.swipeEdge
                touchYOffset = (event.touchY - 500f).coerceIn(-600f, 600f) / 600f
                val target = if (reducedMotion) event.progress * 0.25f else event.progress
                backProgress.snapTo(target.coerceIn(0f, 1f))
            }
            // Gesture committed — invoke back immediately so state transitions feel instant and snappy
            backProgress.snapTo(0f)
            onBack()
        } catch (_: CancellationException) {
            // User cancelled predictive back gesture — spring smoothly back to full screen
            backProgress.animateTo(
                targetValue = 0f,
                animationSpec = SonderMotion.FastSpringFloat
            )
        }
    }

    val p = backProgress.value
    val direction = if (swipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f

    Box(modifier = modifier.fillMaxSize()) {
        // Subtle dimming scrim behind the peeking overlay card
        if (p > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (0.28f * (1f - p)).coerceIn(0f, 0.28f)))
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (p > 0.001f) {
                        val scale = 1f - (0.10f * p)
                        scaleX = scale
                        scaleY = scale
                        translationX = direction * size.width * 0.14f * p
                        translationY = touchYOffset * 24.dp.toPx() * p
                        shape = RoundedCornerShape((28f * p).dp)
                        clip = true
                        shadowElevation = (16f * p).dp.toPx()
                    }
                }
        ) {
            CompositionLocalProvider(LocalOverlayHandlesBack provides enabled) {
                content()
            }
        }
    }
}
