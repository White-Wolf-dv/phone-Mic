package com.phonemic.android.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

object NeonColors {
    val BgTop = Color(0xFF0A0F2C)
    val BgMid = Color(0xFF06091A)
    val BgBottom = Color(0xFF0E1336)
    val CardBg = Color(0xB812183C)
    val CardBorder = Color(0xFF33417E)
    val Cyan = Color(0xFF00F0FF)
    val Blue = Color(0xFF3B82F6)
    val Purple = Color(0xFFA855F7)
    val Magenta = Color(0xFFD946EF)
    val Green = Color(0xFF00F5A0)
    val RedStart = Color(0xFFFF4D79)
    val RedEnd = Color(0xFFE11D48)
    val TextPrimary = Color(0xFFF1F5FF)
    val TextSecondary = Color(0xFF8C97BD)
    val StudioSlate = Color(0xFF1A1E29)
    val StudioIvory = Color(0xFFF0EFEA)
    val StudioSilver = Color(0xFF9EA7B5)
    val StudioCoral = Color(0xFFE34A3B)
}

@Composable
fun PhoneMicLogo(modifier: Modifier = Modifier.size(46.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRoundRect(
            color = NeonColors.StudioSlate,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
        )

        drawRoundRect(
            color = NeonColors.StudioIvory,
            topLeft = Offset(w * 0.29f, h * 0.14f),
            size = Size(w * 0.42f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
            style = Stroke(width = w * 0.042f)
        )

        drawCircle(
            color = NeonColors.StudioCoral,
            radius = w * 0.042f,
            center = Offset(w * 0.61f, h * 0.24f)
        )

        drawRoundRect(
            color = NeonColors.StudioIvory,
            topLeft = Offset(w * 0.42f, h * 0.31f),
            size = Size(w * 0.16f, h * 0.27f),
            cornerRadius = CornerRadius(w * 0.075f, w * 0.075f)
        )
        drawArc(
            color = NeonColors.StudioSilver,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.36f, h * 0.42f),
            size = Size(w * 0.28f, h * 0.24f),
            style = Stroke(width = w * 0.036f, cap = StrokeCap.Round)
        )
        drawLine(
            color = NeonColors.StudioSilver,
            start = Offset(w * 0.50f, h * 0.66f),
            end = Offset(w * 0.50f, h * 0.76f),
            strokeWidth = w * 0.036f,
            cap = StrokeCap.Round
        )

        drawArc(
            color = NeonColors.StudioIvory,
            startAngle = 140f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = Offset(w * 0.10f, h * 0.31f),
            size = Size(w * 0.22f, h * 0.38f),
            style = Stroke(width = w * 0.036f, cap = StrokeCap.Round)
        )
        drawArc(
            color = NeonColors.StudioIvory,
            startAngle = -40f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = Offset(w * 0.68f, h * 0.31f),
            size = Size(w * 0.22f, h * 0.38f),
            style = Stroke(width = w * 0.036f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun NeonSideWaveform(
    level: Float,
    isActive: Boolean,
    isRightSide: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val brush = if (isRightSide) {
        Brush.verticalGradient(listOf(NeonColors.Magenta, NeonColors.Purple))
    } else {
        Brush.verticalGradient(listOf(NeonColors.Cyan, NeonColors.Blue))
    }

    Canvas(modifier = modifier) {
        val barCount = 9
        val spacing = size.width / barCount
        val barWidth = (spacing * 0.42f).coerceAtLeast(4f)
        val centerY = size.height / 2f
        val safeLevel = if (isActive) level.coerceIn(0f, 1f) else 0f

        for (i in 0 until barCount) {
            val normX = i.toFloat() / (barCount - 1)
            val bell = sin(normX * PI).toFloat()
            val osc = 0.55f + 0.45f * sin(phase + i * 0.8f + if (isRightSide) 1.5f else 0f)
            val floor = if (isActive) 0.14f * bell else 0.08f * bell
            val ratio = (floor + safeLevel * bell * osc * 0.86f).coerceIn(0.06f, 1f)
            val barH = (ratio * size.height).coerceAtLeast(6f)

            val x = i * spacing + (spacing - barWidth) / 2f
            val y = centerY - barH / 2f

            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
