package com.tvos27.launcher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.tvos27.launcher.data.AppearanceMode
import com.tvos27.launcher.data.GlassIntensity
import com.tvos27.launcher.data.LauncherSettings

@Immutable
data class TvOsDesignTokens(
    val isDark: Boolean,
    val glassIntensity: GlassIntensity,
    val textScaleFactor: Float,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val glassSurfaceBase: Color,
    val glassSurfaceElevated: Color,
    val glassSurfaceFocused: Color,
    val outerRimColor: Color,
    val specularHighlightStrong: Color,
    val specularHighlightSoft: Color,
    val focusGlowColor: Color
) {
    fun spScaled(base: Float): TextUnit = (base * textScaleFactor).sp

    val displayLarge: TextStyle
        get() = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = spScaled(36f),
            lineHeight = spScaled(42f),
            letterSpacing = (-0.6).sp,
            color = textPrimary
        )

    val headlineMedium: TextStyle
        get() = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = spScaled(24f),
            lineHeight = spScaled(30f),
            letterSpacing = (-0.25).sp,
            color = textPrimary
        )

    val titleMedium: TextStyle
        get() = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = spScaled(17f),
            lineHeight = spScaled(22f),
            color = textPrimary
        )

    val bodyMedium: TextStyle
        get() = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = spScaled(14f),
            lineHeight = spScaled(19f),
            color = textSecondary
        )

    val labelSmall: TextStyle
        get() = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = spScaled(12f),
            lineHeight = spScaled(16f),
            letterSpacing = 0.4.sp,
            color = textSecondary
        )
}

val LocalTvOsTokens = compositionLocalOf {
    buildTokens(
        appearanceMode = AppearanceMode.AUTO_AMBIENT,
        glassIntensity = GlassIntensity.LIQUID_GLASS,
        textScaleFactor = 1.0f
    )
}

fun buildTokens(
    appearanceMode: AppearanceMode,
    glassIntensity: GlassIntensity,
    textScaleFactor: Float
): TvOsDesignTokens {
    val isDark = appearanceMode != AppearanceMode.LIGHT

    val (surfaceAlpha, elevatedAlpha, focusedAlpha) = when (glassIntensity) {
        GlassIntensity.LIQUID_GLASS -> Triple(0.16f, 0.24f, 0.34f)
        GlassIntensity.REDUCE_TRANSPARENCY -> Triple(0.58f, 0.68f, 0.78f)
        GlassIntensity.INCREASE_CONTRAST -> Triple(0.84f, 0.90f, 0.95f)
    }

    val baseTone = if (isDark) Color(0xFF0E1420) else Color(0xFFF3F7FD)
    val elevatedTone = if (isDark) Color(0xFF172133) else Color(0xFFFFFFFF)
    val focusedTone = if (isDark) Color(0xFF22304A) else Color(0xFFFFFFFF)

    return TvOsDesignTokens(
        isDark = isDark,
        glassIntensity = glassIntensity,
        textScaleFactor = textScaleFactor,
        textPrimary = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0B1324),
        textSecondary = if (isDark) Color(0xCCDBE4F0) else Color(0xCC27344A),
        textTertiary = if (isDark) Color(0x8CA6B5CC) else Color(0x8C4A5870),
        glassSurfaceBase = baseTone.copy(alpha = surfaceAlpha),
        glassSurfaceElevated = elevatedTone.copy(alpha = elevatedAlpha),
        glassSurfaceFocused = focusedTone.copy(alpha = focusedAlpha),
        outerRimColor = if (glassIntensity == GlassIntensity.INCREASE_CONTRAST) {
            Color.White.copy(alpha = 0.85f)
        } else {
            Color.Black.copy(alpha = if (isDark) 0.48f else 0.18f)
        },
        specularHighlightStrong = Color.White.copy(
            alpha = when (glassIntensity) {
                GlassIntensity.LIQUID_GLASS -> 0.58f
                GlassIntensity.REDUCE_TRANSPARENCY -> 0.42f
                GlassIntensity.INCREASE_CONTRAST -> 0.92f
            }
        ),
        specularHighlightSoft = Color.White.copy(
            alpha = if (isDark) 0.14f else 0.35f
        ),
        focusGlowColor = Color(0xFF7DD3FC)
    )
}

@Composable
fun TvOsTheme(
    settings: LauncherSettings,
    content: @Composable () -> Unit
) {
    val tokens = buildTokens(
        appearanceMode = settings.appearanceMode,
        glassIntensity = settings.glassIntensity,
        textScaleFactor = settings.textScaleMode.scaleFactor
    )
    val strings = resolveStrings(settings.language)

    CompositionLocalProvider(
        LocalTvOsTokens provides tokens,
        LocalTvOsStrings provides strings
    ) {
        content()
    }
}
