package com.tvos27.launcher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.tvos27.launcher.ui.theme.LocalTvOsTokens
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AmbientBackdrop(
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTvOsTokens.current
    val animatedPrimary by animateColorAsState(
        targetValue = primaryColor,
        animationSpec = tween(durationMillis = 900),
        label = "ambientPrimary"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = secondaryColor,
        animationSpec = tween(durationMillis = 900),
        label = "ambientSecondary"
    )

    val transition = rememberInfiniteTransition(label = "ambientDrift")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambientPhase"
    )

    val baseBg = if (tokens.isDark) Color(0xFF04070E) else Color(0xFFDCE6F4)

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = baseBg)

        val w = size.width
        val h = size.height

        // Top-left atmospheric color bloom
        val c1 = Offset(
            x = w * (0.28f + 0.08f * cos(phase)),
            y = h * (0.20f + 0.06f * sin(phase))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    animatedPrimary.copy(alpha = if (tokens.isDark) 0.56f else 0.42f),
                    animatedPrimary.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = c1,
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = c1
        )

        // Right-hand deep horizon glow
        val c2 = Offset(
            x = w * (0.78f + 0.07f * sin(phase * 0.8f)),
            y = h * (0.36f + 0.08f * cos(phase * 0.8f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    animatedSecondary.copy(alpha = if (tokens.isDark) 0.65f else 0.35f),
                    Color(0xFF38BDF8).copy(alpha = if (tokens.isDark) 0.14f else 0.18f),
                    Color.Transparent
                ),
                center = c2,
                radius = w * 0.58f
            ),
            radius = w * 0.58f,
            center = c2
        )

        // Bottom subtle cyan-indigo floor reflection
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    (if (tokens.isDark) Color(0xFF070B14) else Color(0xFFC5D5EA)).copy(alpha = 0.72f)
                ),
                startY = h * 0.35f,
                endY = h
            )
        )
    }
}
