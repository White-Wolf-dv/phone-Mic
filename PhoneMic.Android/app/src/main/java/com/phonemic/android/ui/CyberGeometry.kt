package com.phonemic.android.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.min

object ChamferTokens {
    val Sm: Dp = 8.dp
    val Btn: Dp = 10.dp
    val Md: Dp = 14.dp
    val Hairline: Dp = 1.dp
}

/**
 * 45-degree polygonal chamfer shape matching W3C DTCG chamfer tokens.
 * Corner cuts mirror cleanly in RTL layouts.
 */
class ChamferShape(
    private val cutStartTop: Dp = 0.dp,
    private val cutEndTop: Dp = 0.dp,
    private val cutEndBottom: Dp = 0.dp,
    private val cutStartBottom: Dp = 0.dp
) : Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val w = size.width
        val h = size.height
        val maxCut = min(w, h) * 0.48f

        val stPx = with(density) { cutStartTop.toPx() }.coerceIn(0f, maxCut)
        val etPx = with(density) { cutEndTop.toPx() }.coerceIn(0f, maxCut)
        val ebPx = with(density) { cutEndBottom.toPx() }.coerceIn(0f, maxCut)
        val sbPx = with(density) { cutStartBottom.toPx() }.coerceIn(0f, maxCut)

        val lt = if (layoutDirection == LayoutDirection.Ltr) stPx else etPx
        val rt = if (layoutDirection == LayoutDirection.Ltr) etPx else stPx
        val rb = if (layoutDirection == LayoutDirection.Ltr) ebPx else sbPx
        val lb = if (layoutDirection == LayoutDirection.Ltr) sbPx else ebPx

        val path = Path().apply {
            moveTo(lt, 0f)
            lineTo(w - rt, 0f)
            if (rt > 0f) lineTo(w, rt)
            lineTo(w, h - rb)
            if (rb > 0f) lineTo(w - rb, h)
            lineTo(lb, h)
            if (lb > 0f) lineTo(0f, h - lb)
            lineTo(0f, lt)
            close()
        }
        return Outline.Generic(path)
    }

    companion object {
        fun diag(cut: Dp): ChamferShape = ChamferShape(
            cutStartTop = 0.dp,
            cutEndTop = cut,
            cutEndBottom = 0.dp,
            cutStartBottom = cut
        )

        fun all(cut: Dp): ChamferShape = ChamferShape(
            cutStartTop = cut,
            cutEndTop = cut,
            cutEndBottom = cut,
            cutStartBottom = cut
        )
    }
}

/**
 * Draws a crisp chamfered panel with a full closed hairline border (never one-sided
 * thick accent borders), clips inner content to the exact polygon, and optionally
 * paints a sharp top-end bracket notch.
 */
fun Modifier.chamferSurface(
    shape: ChamferShape,
    backgroundColor: Color,
    borderColor: Color,
    borderWidth: Dp = ChamferTokens.Hairline,
    cornerNotchColor: Color? = null,
    notchSize: Dp = 6.dp
): Modifier = this
    .clip(shape)
    .drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val path = when (outline) {
            is Outline.Generic -> outline.path
            else -> Path()
        }
        val strokePx = borderWidth.toPx()
        val stroke = Stroke(width = strokePx, join = StrokeJoin.Miter)
        val notchPx = notchSize.toPx().coerceAtMost(min(size.width, size.height) * 0.4f)
        val notchPath = if (cornerNotchColor != null) {
            Path().apply {
                if (layoutDirection == LayoutDirection.Ltr) {
                    moveTo(size.width - notchPx * 1.4f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width, notchPx * 1.4f)
                } else {
                    moveTo(0f, 0f)
                    lineTo(notchPx * 1.4f, 0f)
                    lineTo(0f, notchPx * 1.4f)
                }
                close()
            }
        } else {
            null
        }

        onDrawWithContent {
            drawPath(path = path, color = backgroundColor)
            drawContent()
            if (notchPath != null && cornerNotchColor != null) {
                drawPath(path = notchPath, color = cornerNotchColor)
            }
            if (strokePx > 0f && borderColor.alpha > 0f) {
                drawPath(path = path, color = borderColor, style = stroke)
            }
        }
    }

/**
 * Diagonal -45deg hazard yellow/obsidian stripe bar.
 * Allocations hoisted inside drawWithCache; optional drift reads animated phase
 * strictly inside the draw scope for zero recompositions.
 */
@Composable
fun HazardStripeBar(
    modifier: Modifier = Modifier,
    height: Dp = 4.dp,
    fxEnabled: Boolean = false
) {
    val palette = CyberTheme.colors
    val effectiveFx = rememberEffectiveFxEnabled(fxEnabled)

    val driftState = if (effectiveFx) {
        val transition = rememberInfiniteTransition(label = "hazardStripe")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "hazardDrift"
        )
    } else {
        null
    }

    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .drawWithCache {
                val period = 16.dp.toPx()
                val stripeW = 8.dp.toPx()
                val h = size.height
                val w = size.width
                val extra = period * 2f

                val stripePath = Path().apply {
                    var x = -h - extra
                    val limit = w + h + extra
                    while (x < limit) {
                        moveTo(x, h)
                        lineTo(x + h, 0f)
                        lineTo(x + h + stripeW, 0f)
                        lineTo(x + stripeW, h)
                        close()
                        x += period
                    }
                }

                onDrawBehind {
                    val shift = if (driftState != null) driftState.value * period else 0f
                    drawRect(color = palette.hazardDark)
                    clipRect {
                        withTransform({ translate(left = shift) }) {
                            drawPath(path = stripePath, color = palette.hazardYellow)
                        }
                    }
                }
            }
    )
}

/**
 * Ambient drifting HUD grid and subtle CRT scanlines.
 * Fully pauses when fxEnabled is false or OS reduced motion is active.
 */
@Composable
fun CyberGridBackdrop(
    fxEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = CyberTheme.colors
    val effectiveFx = rememberEffectiveFxEnabled(fxEnabled)

    val driftState = if (effectiveFx) {
        val transition = rememberInfiniteTransition(label = "cyberGrid")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "gridDrift"
        )
    } else {
        null
    }

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val cell = 36.dp.toPx()
                val scanStep = 4.dp.toPx()
                val gridColor = palette.gridLine
                val scanColor = if (palette.isDark) {
                    Color.Black.copy(alpha = palette.scanlineAlpha)
                } else {
                    Color(0xFF0A0E16).copy(alpha = palette.scanlineAlpha)
                }
                val accentCross = palette.cyan.copy(alpha = if (palette.isDark) 0.09f else 0.07f)
                val gridPath = Path()
                val w = size.width
                val h = size.height

                var x = -cell
                while (x <= w + cell) {
                    gridPath.moveTo(x, -cell)
                    gridPath.lineTo(x, h + cell)
                    x += cell
                }
                var y = -cell
                while (y <= h + cell) {
                    gridPath.moveTo(-cell, y)
                    gridPath.lineTo(w + cell, y)
                    y += cell
                }

                val scanPath = Path()
                var sy = 0f
                while (sy < h) {
                    scanPath.moveTo(0f, sy)
                    scanPath.lineTo(w, sy)
                    sy += scanStep
                }

                val gridStroke = Stroke(width = 1f)
                val scanStroke = Stroke(width = 1f)

                onDrawBehind {
                    drawRect(color = palette.bg)
                    val offset = if (driftState != null) driftState.value * cell else 0f
                    clipRect {
                        withTransform({ translate(left = 0f, top = offset) }) {
                            drawPath(path = gridPath, color = gridColor, style = gridStroke)
                        }
                        if (palette.isDark) {
                            drawLine(
                                color = accentCross,
                                start = Offset(0f, h * 0.28f),
                                end = Offset(w, h * 0.28f),
                                strokeWidth = 1f
                            )
                            drawLine(
                                color = accentCross,
                                start = Offset(0f, h * 0.72f),
                                end = Offset(w, h * 0.72f),
                                strokeWidth = 1f
                            )
                        }
                        drawPath(path = scanPath, color = scanColor, style = scanStroke)
                    }
                }
            }
    )
}
