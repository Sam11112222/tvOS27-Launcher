package com.tvos27.launcher.ui.overlays

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvos27.launcher.data.AerialTheme
import com.tvos27.launcher.data.SystemStatus
import com.tvos27.launcher.ui.theme.LiquidGlassSurface
import com.tvos27.launcher.ui.theme.LocalTvOsStrings
import com.tvos27.launcher.ui.theme.LocalTvOsTokens
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AerialScreensaver(
    theme: AerialTheme,
    showClock: Boolean,
    systemStatus: SystemStatus,
    onWake: () -> Unit
) {
    val tokens = LocalTvOsTokens.current
    val s = LocalTvOsStrings.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val transition = rememberInfiniteTransition(label = "aerial")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 30000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aerialPhase"
    )

    val palette = when (theme) {
        AerialTheme.EARTH_HORIZON -> Triple(Color(0xFF020617), Color(0xFF0EA5E9), Color(0xFF1E3A8A))
        AerialTheme.MIDNIGHT_AURORA -> Triple(Color(0xFF030B14), Color(0xFF10B981), Color(0xFF6366F1))
        AerialTheme.DEEP_OCEAN -> Triple(Color(0xFF020A17), Color(0xFF06B6D4), Color(0xFF0F766E))
        AerialTheme.SOLAR_MIST -> Triple(Color(0xFF140B1A), Color(0xFFF59E0B), Color(0xFFBE185D))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    onWake()
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onWake
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(palette.first)
            val w = size.width
            val h = size.height

            val c1 = Offset(w * (0.4f + 0.18f * cos(t)), h * (0.45f + 0.12f * sin(t)))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.second.copy(alpha = 0.55f), Color.Transparent),
                    center = c1,
                    radius = w * 0.65f
                ),
                center = c1,
                radius = w * 0.65f
            )

            val c2 = Offset(w * (0.72f + 0.15f * sin(t * 0.7f)), h * (0.62f + 0.10f * cos(t * 0.7f)))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.third.copy(alpha = 0.62f), Color.Transparent),
                    center = c2,
                    radius = w * 0.60f
                ),
                center = c2,
                radius = w * 0.60f
            )

            val ribbon = Path().apply {
                val baseY = h * 0.68f
                moveTo(0f, baseY)
                cubicTo(
                    w * 0.3f,
                    baseY - h * 0.18f * sin(t),
                    w * 0.68f,
                    baseY + h * 0.18f * cos(t),
                    w,
                    baseY - h * 0.08f * sin(t * 1.3f)
                )
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = ribbon,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.second.copy(alpha = 0.24f),
                        palette.first.copy(alpha = 0.92f)
                    )
                )
            )

            for (i in 0 until 36) {
                val sx = ((i * 197 + 43) % 1000) / 1000f * w
                val sy = ((i * 313 + 79) % 720) / 1000f * h
                val twinkle = 0.25f + 0.45f * (0.5f + 0.5f * sin(t * 2f + i))
                drawCircle(
                    color = Color.White.copy(alpha = twinkle),
                    radius = if (i % 5 == 0) 2.2f else 1.3f,
                    center = Offset(sx, sy)
                )
            }
        }

        if (showClock) {
            LiquidGlassSurface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(52.dp),
                shape = RoundedCornerShape(30.dp),
                elevated = true,
                accentTint = palette.second,
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Text(
                        text = systemStatus.timeText,
                        style = tokens.displayLarge.copy(
                            fontSize = 54.sp,
                            lineHeight = 58.sp,
                            fontWeight = FontWeight.Light,
                            color = Color.White
                        )
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = systemStatus.dateText,
                            style = tokens.titleMedium.copy(color = Color.White)
                        )
                        Text(
                            text = "${s.aerialLocation(theme)} · ${s.aerialSubtitle(theme)}",
                            style = tokens.bodyMedium.copy(color = Color.White.copy(alpha = 0.80f))
                        )
                    }
                }
            }
        }
    }
}
