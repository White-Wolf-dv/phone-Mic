package com.phonemic.android.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Edgerunners chamfered app badge: obsidian #0A0C12 body, hazard-yellow #FCEE0A
 * corner notch, angular mic silhouette in ivory/cyan, and crimson REC indicator.
 * All paths and strokes are cached inside drawWithCache (zero per-frame allocations).
 */
@Composable
fun PhoneMicLogo(modifier: Modifier = Modifier.size(46.dp)) {
    val palette = CyberTheme.colors
    val badgeBg = Color(0xFF0A0C12)
    val badgeYellow = Color(0xFFFCEE0A)
    val badgeIvory = Color(0xFFF3F6FB)
    val badgeCyan = Color(0xFF00F0FF)
    val badgeCrimson = Color(0xFFFF2A5F)
    val borderColor = if (palette.isDark) Color(0xFF5B6C8A) else Color(0xFF11141B)

    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val cut = w * 0.19f

            val framePath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w - cut, 0f)
                lineTo(w, cut)
                lineTo(w, h)
                lineTo(cut, h)
                lineTo(0f, h - cut)
                close()
            }

            val notchPath = Path().apply {
                moveTo(w - cut * 1.18f, 0f)
                lineTo(w, 0f)
                lineTo(w, cut * 1.18f)
                close()
            }

            val phonePath = Path().apply {
                val pCut = w * 0.06f
                val l = w * 0.30f
                val r = w * 0.70f
                val t = h * 0.15f
                val b = h * 0.85f
                moveTo(l, t)
                lineTo(r - pCut, t)
                lineTo(r, t + pCut)
                lineTo(r, b)
                lineTo(l + pCut, b)
                lineTo(l, b - pCut)
                close()
            }

            val capsulePath = Path().apply {
                val cCut = w * 0.032f
                val l = w * 0.425f
                val r = w * 0.575f
                val t = h * 0.30f
                val b = h * 0.56f
                moveTo(l + cCut, t)
                lineTo(r - cCut, t)
                lineTo(r, t + cCut)
                lineTo(r, b - cCut)
                lineTo(r - cCut, b)
                lineTo(l + cCut, b)
                lineTo(l, b - cCut)
                lineTo(l, t + cCut)
                close()
            }

            val cradlePath = Path().apply {
                moveTo(w * 0.36f, h * 0.46f)
                lineTo(w * 0.36f, h * 0.60f)
                lineTo(w * 0.41f, h * 0.65f)
                lineTo(w * 0.59f, h * 0.65f)
                lineTo(w * 0.64f, h * 0.60f)
                lineTo(w * 0.64f, h * 0.46f)
            }

            val leftWave = Path().apply {
                moveTo(w * 0.21f, h * 0.34f)
                lineTo(w * 0.14f, h * 0.41f)
                lineTo(w * 0.14f, h * 0.59f)
                lineTo(w * 0.21f, h * 0.66f)
            }

            val rightWave = Path().apply {
                moveTo(w * 0.79f, h * 0.34f)
                lineTo(w * 0.86f, h * 0.41f)
                lineTo(w * 0.86f, h * 0.59f)
                lineTo(w * 0.79f, h * 0.66f)
            }

            val frameStroke = Stroke(width = (w * 0.036f).coerceAtLeast(1.5f), join = StrokeJoin.Miter)
            val phoneStroke = Stroke(width = (w * 0.038f).coerceAtLeast(1.5f), join = StrokeJoin.Miter)
            val wireStroke = Stroke(
                width = (w * 0.034f).coerceAtLeast(1.3f),
                cap = StrokeCap.Square,
                join = StrokeJoin.Miter
            )
            val grilleStroke = Stroke(width = (w * 0.022f).coerceAtLeast(1f), cap = StrokeCap.Square)

            onDrawBehind {
                drawPath(path = framePath, color = badgeBg)
                drawPath(path = notchPath, color = badgeYellow)
                drawPath(path = framePath, color = borderColor, style = frameStroke)

                drawPath(path = leftWave, color = badgeCyan, style = wireStroke)
                drawPath(path = rightWave, color = badgeCyan, style = wireStroke)

                drawPath(path = phonePath, color = badgeIvory, style = phoneStroke)
                drawPath(path = capsulePath, color = badgeIvory)

                drawLine(
                    color = badgeBg,
                    start = Offset(w * 0.44f, h * 0.39f),
                    end = Offset(w * 0.56f, h * 0.39f),
                    strokeWidth = grilleStroke.width
                )
                drawLine(
                    color = badgeBg,
                    start = Offset(w * 0.44f, h * 0.46f),
                    end = Offset(w * 0.56f, h * 0.46f),
                    strokeWidth = grilleStroke.width
                )

                drawPath(path = cradlePath, color = badgeCyan, style = wireStroke)
                drawLine(
                    color = badgeCyan,
                    start = Offset(w * 0.50f, h * 0.65f),
                    end = Offset(w * 0.50f, h * 0.77f),
                    strokeWidth = wireStroke.width,
                    cap = StrokeCap.Square
                )
                drawLine(
                    color = badgeCyan,
                    start = Offset(w * 0.42f, h * 0.77f),
                    end = Offset(w * 0.58f, h * 0.77f),
                    strokeWidth = wireStroke.width,
                    cap = StrokeCap.Square
                )

                drawRect(
                    color = badgeCrimson,
                    topLeft = Offset(w * 0.58f, h * 0.21f),
                    size = Size(w * 0.07f, w * 0.07f)
                )
            }
        }
    )
}

/**
 * Segmented angular tactical waveform visualizer (9 columns x 7 vertical segments).
 * Colors shift cyan -> hazard yellow (>= 0.65) -> crimson (>= 0.85).
 * Freezes cleanly when fxEnabled is false or inactive; zero allocations per frame.
 */
@Composable
fun CyberSideWaveform(
    level: Float,
    isActive: Boolean,
    isRightSide: Boolean,
    fxEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = CyberTheme.colors
    val effectiveFx = rememberEffectiveFxEnabled(fxEnabled)

    val phaseState = if (effectiveFx && isActive) {
        val transition = rememberInfiniteTransition(label = "cyberWave")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "cyberWavePhase"
        )
    } else {
        null
    }

    val smoothLevel by animateFloatAsState(
        targetValue = if (isActive) level.coerceIn(0f, 1f) else 0f,
        animationSpec = if (effectiveFx) CyberMotion.SnappySpring else tween(durationMillis = 60),
        label = "cyberWaveLevel"
    )

    Spacer(
        modifier = modifier.drawWithCache {
            val barCount = 9
            val segCount = 7
            val colGap = 3.dp.toPx()
            val segGap = 2.dp.toPx()
            val totalColGap = colGap * (barCount - 1)
            val colW = ((size.width - totalColGap) / barCount).coerceAtLeast(2f)
            val totalSegGap = segGap * (segCount - 1)
            val segH = ((size.height - totalSegGap) / segCount).coerceAtLeast(2f)
            val centerSeg = (segCount - 1) / 2f
            val normalColor = palette.vuNormal
            val highColor = palette.vuHigh
            val peakColor = palette.vuPeak
            val inactiveColor = palette.vuInactive
            val outlineColor = if (palette.isDark) Color.Transparent else Color(0xFF11141B)
            val outlineStroke = Stroke(width = 1f)

            onDrawBehind {
                val phase = phaseState?.value ?: 0f
                val safeLevel = smoothLevel

                for (i in 0 until barCount) {
                    val normX = i.toFloat() / (barCount - 1)
                    val bell = sin(normX * PI).toFloat()
                    val osc = if (effectiveFx && isActive) {
                        0.60f + 0.40f * sin(phase + i * 0.85f + if (isRightSide) 1.4f else 0f)
                    } else {
                        0.85f
                    }
                    val base = if (isActive) 0.16f * bell else 0.10f * bell
                    val barRatio = (base + safeLevel * bell * osc * 0.90f).coerceIn(0f, 1f)
                    val x = i * (colW + colGap)

                    for (s in 0 until segCount) {
                        val distFromCenter = kotlin.math.abs(s - centerSeg) / centerSeg
                        val activeThreshold = distFromCenter * 0.92f
                        val isLit = isActive && barRatio >= activeThreshold
                        val isIdleCenter = !isActive && s == 3 && bell > 0.25f

                        val segColor = when {
                            isLit && distFromCenter >= 0.85f -> peakColor
                            isLit && distFromCenter >= 0.65f -> highColor
                            isLit -> normalColor
                            isIdleCenter -> normalColor.copy(alpha = 0.28f)
                            else -> inactiveColor.copy(alpha = if (palette.isDark) 0.35f else 0.45f)
                        }

                        val y = s * (segH + segGap)
                        drawRect(
                            color = segColor,
                            topLeft = Offset(x, y),
                            size = Size(colW, segH)
                        )
                        if (isLit && distFromCenter >= 0.65f && distFromCenter < 0.85f && !palette.isDark) {
                            drawRect(
                                color = outlineColor,
                                topLeft = Offset(x, y),
                                size = Size(colW, segH),
                                style = outlineStroke
                            )
                        }
                    }
                }
            }
        }
    )
}

/**
 * Authentic 20-segment Edgerunners VU meter:
 * Segments 0..12 = cyan, 13..16 = hazard yellow, 17..19 = overload crimson.
 */
@Composable
fun CyberVuMeter20(
    level: Float,
    isActive: Boolean,
    fxEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = CyberTheme.colors
    val effectiveFx = rememberEffectiveFxEnabled(fxEnabled)
    val clamped = if (isActive) level.coerceIn(0f, 1f) else 0f
    val smoothLevel by animateFloatAsState(
        targetValue = clamped,
        animationSpec = if (effectiveFx) CyberMotion.SnappySpring else tween(durationMillis = 60),
        label = "vuMeterLevel"
    )
    val percent = (level.coerceIn(0f, 1f) * 100f).roundToInt()

    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(18.dp)
            .semantics {
                contentDescription = "Microphone level $percent percent"
            }
            .drawWithCache {
                val totalSegs = 20
                val gap = 3.dp.toPx()
                val segW = ((size.width - gap * (totalSegs - 1)) / totalSegs).coerceAtLeast(2f)
                val segH = size.height
                val outlineStroke = Stroke(width = 1f)
                val yellowOutline = Color(0xFF11141B)
                val slant = 2.dp.toPx()
                val segPath = Path()

                onDrawBehind {
                    val litCount = (smoothLevel * totalSegs).roundToInt().coerceIn(0, totalSegs)
                    for (i in 0 until totalSegs) {
                        val x = i * (segW + gap)
                        val isLit = i < litCount
                        val baseColor = when {
                            i >= 17 -> palette.vuPeak
                            i >= 13 -> palette.vuHigh
                            else -> palette.vuNormal
                        }
                        val fillColor = if (isLit) baseColor else palette.vuInactive

                        segPath.reset()
                        segPath.moveTo(x + slant, 0f)
                        segPath.lineTo(x + segW, 0f)
                        segPath.lineTo(x + segW - slant, segH)
                        segPath.lineTo(x, segH)
                        segPath.close()

                        drawPath(path = segPath, color = fillColor)
                        if (isLit && i in 13..16 && !palette.isDark) {
                            drawPath(path = segPath, color = yellowOutline, style = outlineStroke)
                        }
                    }
                }
            }
    )
}

/**
 * Angular octagonal/chamfered core microphone reactor button with rotating
 * telemetry ticks, state-colored perimeter ring, and GPU breathing scale.
 */
@Composable
fun CyberMicReactor(
    isStreaming: Boolean,
    isConnected: Boolean,
    isPaused: Boolean,
    hasError: Boolean,
    micLevel: Float,
    fxEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = CyberTheme.colors
    val effectiveFx = rememberEffectiveFxEnabled(fxEnabled)
    val interactionSource = remember { MutableInteractionSource() }

    val targetRingColor = when {
        hasError || isPaused -> palette.crimson
        isConnected -> palette.lime
        isStreaming -> palette.cyan
        palette.isDark -> palette.yellow
        else -> palette.yellowSurfaceDark
    }
    val ringColor by animateColorAsState(
        targetValue = targetRingColor,
        animationSpec = tween(durationMillis = CyberMotion.DURATION_MED),
        label = "reactorRingColor"
    )

    val coreFillColor by animateColorAsState(
        targetValue = when {
            isConnected && !isPaused -> if (palette.isDark) Color(0xFF0C201C) else Color(0xFF0D211C)
            hasError || isPaused -> if (palette.isDark) Color(0xFF24101A) else Color(0xFF26121A)
            else -> if (palette.isDark) palette.panelElev else palette.yellowSurfaceDark
        },
        animationSpec = tween(durationMillis = CyberMotion.DURATION_MED),
        label = "reactorCoreColor"
    )

    val iconTint = when {
        hasError || isPaused -> if (palette.isDark) palette.crimson else Color(0xFFFF4D79)
        isConnected -> if (palette.isDark) palette.lime else Color(0xFF00FF9F)
        isStreaming -> if (palette.isDark) palette.cyan else Color(0xFF00F0FF)
        else -> Color(0xFFFCEE0A)
    }

    val spinState = if (effectiveFx && isStreaming && !isPaused) {
        val transition = rememberInfiniteTransition(label = "reactorSpin")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "reactorAngle"
        )
    } else {
        null
    }

    val smoothLevel by animateFloatAsState(
        targetValue = if (isStreaming && !isPaused) micLevel.coerceIn(0f, 1f) else 0f,
        animationSpec = if (effectiveFx) CyberMotion.SnappySpring else tween(durationMillis = 60),
        label = "reactorLevel"
    )

    val coreShape = remember { ChamferShape.all(24.dp) }
    val statusDescription = when {
        hasError -> "Microphone error. Tap to retry."
        isPaused -> "Microphone paused. Tap to stop."
        isConnected -> "Microphone live and streaming. Tap to stop."
        isStreaming -> "Connecting to PC. Tap to stop."
        else -> "Microphone ready. Tap to start streaming."
    }

    Box(
        modifier = modifier
            .size(148.dp)
            .cyberPressScale(
                interactionSource = interactionSource,
                enabled = true,
                fxEnabled = fxEnabled,
                pressedScale = 0.94f
            ),
        contentAlignment = Alignment.Center
    ) {
        // Outer rotating telemetry tick ring (GPU drawWithCache + transform)
        Spacer(
            modifier = Modifier
                .size(148.dp)
                .drawWithCache {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val outerR = min(cx, cy) - 3.dp.toPx()
                    val innerR = outerR - 8.dp.toPx()
                    val tickCount = 24
                    val majorStroke = 2.5.dp.toPx()
                    val minorStroke = 1.2.dp.toPx()
                    val octPath = Path().apply {
                        val r = outerR - 12.dp.toPx()
                        val diag = r * 0.42f
                        moveTo(cx - diag, cy - r)
                        lineTo(cx + diag, cy - r)
                        lineTo(cx + r, cy - diag)
                        lineTo(cx + r, cy + diag)
                        lineTo(cx + diag, cy + r)
                        lineTo(cx - diag, cy + r)
                        lineTo(cx - r, cy + diag)
                        lineTo(cx - r, cy - diag)
                        close()
                    }
                    val octStroke = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Miter)

                    onDrawBehind {
                        val angle = spinState?.value ?: 0f
                        withTransform({ rotate(degrees = angle, pivot = Offset(cx, cy)) }) {
                            for (i in 0 until tickCount) {
                                val rad = (i * (360.0 / tickCount)) * (PI / 180.0)
                                val isMajor = i % 3 == 0
                                val startR = if (isMajor) innerR else innerR + 3.dp.toPx()
                                val sx = cx + (cos(rad) * startR).toFloat()
                                val sy = cy + (sin(rad) * startR).toFloat()
                                val ex = cx + (cos(rad) * outerR).toFloat()
                                val ey = cy + (sin(rad) * outerR).toFloat()
                                drawLine(
                                    color = if (isMajor) ringColor else ringColor.copy(alpha = 0.42f),
                                    start = Offset(sx, sy),
                                    end = Offset(ex, ey),
                                    strokeWidth = if (isMajor) majorStroke else minorStroke,
                                    cap = StrokeCap.Square
                                )
                            }
                        }
                        drawPath(
                            path = octPath,
                            color = ringColor.copy(alpha = 0.45f),
                            style = octStroke
                        )
                    }
                }
        )

        // Core octagonal/chamfered clickable button with GPU breathing scale
        Box(
            modifier = Modifier
                .size(112.dp)
                .graphicsLayer {
                    val breathe = if (effectiveFx && isStreaming && !isPaused) {
                        1f + smoothLevel * 0.055f
                    } else {
                        1f
                    }
                    scaleX = breathe
                    scaleY = breathe
                }
                .chamferSurface(
                    shape = coreShape,
                    backgroundColor = coreFillColor,
                    borderColor = ringColor,
                    borderWidth = 2.dp,
                    cornerNotchColor = ringColor,
                    notchSize = 9.dp
                )
                .semantics { contentDescription = statusDescription }
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPaused) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(48.dp)
            )
        }
    }
}

/**
 * Chamfered angular HUD toggle switch with >= 48dp touch target.
 */
@Composable
fun CyberHudToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    fxEnabled: Boolean,
    enabled: Boolean = true,
    contentDescriptionText: String = "Toggle",
    modifier: Modifier = Modifier
) {
    val palette = CyberTheme.colors
    val effectiveFx = rememberEffectiveFxEnabled(fxEnabled)
    val trackShape = remember { ChamferShape.diag(5.dp) }
    val thumbShape = remember { ChamferShape.diag(3.dp) }

    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (effectiveFx) CyberMotion.SnappySpring else tween(durationMillis = 60),
        label = "hudToggleThumb"
    )
    val trackBg by animateColorAsState(
        targetValue = if (checked) palette.lime else palette.panelElev,
        animationSpec = tween(durationMillis = CyberMotion.DURATION_FAST),
        label = "hudToggleTrack"
    )
    val trackBorder by animateColorAsState(
        targetValue = if (checked) palette.lime else palette.lineStrong,
        animationSpec = tween(durationMillis = CyberMotion.DURATION_FAST),
        label = "hudToggleBorder"
    )
    val thumbColor = if (checked) palette.limeInk else palette.muted

    Box(
        modifier = modifier
            .size(width = 52.dp, height = 48.dp)
            .semantics { contentDescription = contentDescriptionText }
            .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 24.dp)
                .chamferSurface(
                    shape = trackShape,
                    backgroundColor = trackBg,
                    borderColor = trackBorder,
                    borderWidth = 1.dp
                )
                .padding(3.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(width = 18.dp, height = 18.dp)
                    .graphicsLayer {
                        translationX = thumbProgress * (24.dp.toPx())
                    }
                    .clip(thumbShape)
                    .background(thumbColor)
            )
        }
    }
}

/**
 * Single-line chamfered monospace status pill (never wraps).
 */
@Composable
fun HudStatusPill(
    text: String,
    fgColor: Color,
    bgColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    val shape = remember { ChamferShape.diag(5.dp) }
    Box(
        modifier = modifier
            .chamferSurface(
                shape = shape,
                backgroundColor = bgColor,
                borderColor = borderColor,
                borderWidth = 1.dp
            )
            .padding(horizontal = 7.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = CyberTypography.MonoCode,
            color = fgColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
    }
}

/**
 * Industrial section header with grounded monospace index code and hairline rule.
 */
@Composable
fun HudSectionHeader(
    code: String,
    title: String,
    modifier: Modifier = Modifier
) {
    val palette = CyberTheme.colors
    val codeBg = if (palette.isDark) palette.yellowSoft else palette.yellowSurfaceDark
    val codeFg = palette.yellow
    val codeBorder = if (palette.isDark) palette.yellow.copy(alpha = 0.55f) else palette.yellowSurfaceDark

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HudStatusPill(
            text = code,
            fgColor = codeFg,
            bgColor = codeBg,
            borderColor = codeBorder
        )
        Text(
            text = title.uppercase(),
            style = CyberTypography.SectionTitle,
            color = palette.textStrong,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(palette.lineStrong.copy(alpha = 0.55f))
        )
    }
}

/**
 * Compact 48dp minimum touch target chamfered utility icon button.
 */
@Composable
fun CyberUtilityButton(
    onClick: () -> Unit,
    contentDescription: String,
    fxEnabled: Boolean,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = CyberTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val shape = remember { ChamferShape.diag(7.dp) }
    val accessibilityLabel = contentDescription

    val bg by animateColorAsState(
        targetValue = when {
            selected && palette.isDark -> palette.yellow
            selected && !palette.isDark -> palette.yellowSurfaceDark
            else -> palette.panelElev
        },
        animationSpec = tween(durationMillis = CyberMotion.DURATION_FAST),
        label = "utilBtnBg"
    )
    val border by animateColorAsState(
        targetValue = when {
            selected && palette.isDark -> palette.yellow
            selected && !palette.isDark -> palette.yellowSurfaceDark
            else -> palette.lineStrong
        },
        animationSpec = tween(durationMillis = CyberMotion.DURATION_FAST),
        label = "utilBtnBorder"
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .cyberPressScale(
                interactionSource = interactionSource,
                enabled = true,
                fxEnabled = fxEnabled,
                pressedScale = 0.92f
            )
            .semantics { this.contentDescription = accessibilityLabel }
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .chamferSurface(
                    shape = shape,
                    backgroundColor = bg,
                    borderColor = border,
                    borderWidth = 1.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}
