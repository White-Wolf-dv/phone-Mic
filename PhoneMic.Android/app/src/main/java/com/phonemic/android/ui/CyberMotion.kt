package com.phonemic.android.ui

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.sin

object CyberMotion {
    const val DURATION_FAST = 150
    const val DURATION_MED = 240
    const val DURATION_VIEW = 320

    val SnapEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    val SnappySpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    val ExpressiveSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
}

/**
 * Checks OS animator duration scale and refreshes whenever the Activity resumes.
 */
@Composable
fun rememberSystemAnimatorEnabled(): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    fun readScale(): Boolean {
        return try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) != 0f
        } catch (_: Exception) {
            true
        }
    }

    var enabled by remember(context) { mutableStateOf(readScale()) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                enabled = readScale()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return enabled
}

/**
 * Effective FX flag combining user HUD toggle and OS reduced-motion preference.
 */
@Composable
fun rememberEffectiveFxEnabled(fxEnabled: Boolean): Boolean {
    val systemEnabled = rememberSystemAnimatorEnabled()
    return fxEnabled && systemEnabled
}

/**
 * Interruptible spring press scale applied purely on the GPU graphicsLayer.
 */
fun Modifier.cyberPressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    fxEnabled: Boolean = true,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val effectiveFx = rememberEffectiveFxEnabled(fxEnabled)
    val target = if (enabled && isPressed && effectiveFx) pressedScale else 1f
    val scale by animateFloatAsState(
        targetValue = target,
        animationSpec = CyberMotion.SnappySpring,
        label = "cyberPressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * GPU-composited Sandevistan diagonal cyan/yellow sweep (~320ms) triggered on
 * tab switches, stream start/stop, and theme changes.
 * Non-interactive overlay; skips completely when FX is off or reduced motion is active.
 */
@Composable
fun SandevistanSweepOverlay(
    triggerKey: Any?,
    fxEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = CyberTheme.colors
    val effectiveFx = rememberEffectiveFxEnabled(fxEnabled)
    val progress = remember { Animatable(0f) }
    var hasInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(triggerKey, effectiveFx) {
        if (!hasInitialized) {
            hasInitialized = true
            return@LaunchedEffect
        }
        if (!effectiveFx) {
            progress.snapTo(0f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = CyberMotion.DURATION_VIEW,
                easing = CyberMotion.SnapEasing
            )
        )
        progress.snapTo(0f)
    }

    val cyanColor = palette.cyan
    val yellowColor = palette.hazardYellow

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = progress.value
                alpha = if (p <= 0f || p >= 1f) {
                    0f
                } else {
                    sin(p * Math.PI).toFloat() * if (palette.isDark) 0.42f else 0.24f
                }
                translationX = (p * 2.2f - 1.1f) * size.width
            }
            .drawWithCache {
                val skew = size.height * 0.28f
                val bandW = size.width * 0.38f
                val cx = (size.width - bandW) / 2f

                val cyanPath = Path().apply {
                    moveTo(cx + skew, 0f)
                    lineTo(cx + bandW + skew, 0f)
                    lineTo(cx + bandW, size.height)
                    lineTo(cx, size.height)
                    close()
                }
                val yellowPath = Path().apply {
                    val thin = bandW * 0.16f
                    val ox = cx + bandW * 0.72f
                    moveTo(ox + skew, 0f)
                    lineTo(ox + thin + skew, 0f)
                    lineTo(ox + thin, size.height)
                    lineTo(ox, size.height)
                    close()
                }
                val cyanBrush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, cyanColor, Color.Transparent),
                    startX = cx,
                    endX = cx + bandW + skew
                )
                val yellowBrush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, yellowColor, Color.Transparent),
                    startX = cx + bandW * 0.65f,
                    endX = cx + bandW + skew
                )

                onDrawBehind {
                    drawPath(path = cyanPath, brush = cyanBrush)
                    drawPath(path = yellowPath, brush = yellowBrush)
                    drawLine(
                        color = cyanColor.copy(alpha = 0.75f),
                        start = Offset(cx + bandW * 0.5f + skew, 0f),
                        end = Offset(cx + bandW * 0.5f, size.height),
                        strokeWidth = 2f
                    )
                }
            }
    )
}

/**
 * Chromatic cyan/crimson offset glitch title (~280ms burst) rendered purely
 * via GPU graphicsLayer translations (zero recompositions during burst).
 */
@Composable
fun GlitchTitleText(
    text: String,
    triggerKey: Any?,
    fxEnabled: Boolean,
    style: TextStyle,
    primaryColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = CyberTheme.colors
    val effectiveFx = rememberEffectiveFxEnabled(fxEnabled)
    val glitchProgress = remember { Animatable(0f) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(triggerKey, effectiveFx) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        if (!effectiveFx) {
            glitchProgress.snapTo(0f)
            return@LaunchedEffect
        }
        glitchProgress.snapTo(0f)
        glitchProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 280, easing = LinearEasing)
        )
        glitchProgress.snapTo(0f)
    }

    Box(modifier = modifier) {
        if (effectiveFx) {
            Text(
                text = text,
                style = style,
                color = palette.cyan,
                maxLines = 1,
                modifier = Modifier.graphicsLayer {
                    val p = glitchProgress.value
                    if (p <= 0f || p >= 1f) {
                        alpha = 0f
                        translationX = 0f
                        translationY = 0f
                    } else {
                        val env = sin(p * Math.PI).toFloat()
                        alpha = env * 0.78f
                        translationX = -sin(p * 26f) * 8f * env
                        translationY = -1.5f * env
                    }
                }
            )
            Text(
                text = text,
                style = style,
                color = palette.crimson,
                maxLines = 1,
                modifier = Modifier.graphicsLayer {
                    val p = glitchProgress.value
                    if (p <= 0f || p >= 1f) {
                        alpha = 0f
                        translationX = 0f
                        translationY = 0f
                    } else {
                        val env = sin(p * Math.PI).toFloat()
                        alpha = env * 0.78f
                        translationX = sin(p * 30f) * 8f * env
                        translationY = 1.5f * env
                    }
                }
            )
        }
        Text(
            text = text,
            style = style,
            color = primaryColor,
            maxLines = 1
        )
    }
}
