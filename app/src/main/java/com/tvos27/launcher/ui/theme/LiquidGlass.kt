package com.tvos27.launcher.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.tvos27.launcher.data.GlassIntensity

/**
 * Blurs the underlying home canvas when a tvOS 27 modal/Control Center overlay is active
 * (hardware RenderEffect on Android 12+; smooth no-op on older APIs to keep 60fps).
 */
fun Modifier.tvOsBackdropBlur(active: Boolean): Modifier = composed {
    val tokens = LocalTvOsTokens.current
    val targetRadius = if (active && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        when (tokens.glassIntensity) {
            GlassIntensity.LIQUID_GLASS -> 24.dp
            GlassIntensity.REDUCE_TRANSPARENCY -> 18.dp
            GlassIntensity.INCREASE_CONTRAST -> 12.dp
        }
    } else {
        0.dp
    }
    val animatedRadius by animateDpAsState(
        targetValue = targetRadius,
        animationSpec = tween(260),
        label = "backdropBlur"
    )
    if (animatedRadius > 0.dp) {
        this.blur(radius = animatedRadius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else {
        this
    }
}

/**
 * Non-focusable modal backdrop scrim: touch/mouse outside taps dismiss the overlay,
 * while TV remote D-pad focus stays cleanly inside the modal content.
 */
@Composable
fun ModalBackdropScrim(
    onDismiss: () -> Unit,
    scrimAlpha: Float = 0.44f,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha))
            .pointerInput(onDismiss) {
                detectTapGestures { onDismiss() }
            },
        contentAlignment = contentAlignment,
        content = content
    )
}

/**
 * Consumes pointer taps on the modal surface itself without creating a stray focus node.
 */
fun Modifier.consumePointerTap(): Modifier = this.pointerInput(Unit) {
    detectTapGestures { /* absorb tap inside modal */ }
}

/**
 * Apple tvOS 27 Liquid Glass surface container:
 * - Outer darkened separation rim for legibility over motion-heavy video/art
 * - Translucent refractive gradient fill adapting to Liquid Glass / Reduce Transparency / High Contrast
 * - Diagonal specular rim + subtle inner top caustic reflection
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    focused: Boolean = false,
    elevated: Boolean = false,
    accentTint: Color? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalTvOsTokens.current

    val targetFill = when {
        focused -> tokens.glassSurfaceFocused
        elevated -> tokens.glassSurfaceElevated
        else -> tokens.glassSurfaceBase
    }
    val fill by animateColorAsState(targetFill, tween(200), label = "glassFill")

    val tintAlpha = when (tokens.glassIntensity) {
        GlassIntensity.LIQUID_GLASS -> if (focused) 0.28f else 0.12f
        GlassIntensity.REDUCE_TRANSPARENCY -> if (focused) 0.20f else 0.08f
        GlassIntensity.INCREASE_CONTRAST -> if (focused) 0.24f else 0.06f
    }

    val specularTopAlpha by animateFloatAsState(
        targetValue = if (focused) 0.90f else if (elevated) 0.48f else 0.34f,
        animationSpec = tween(200),
        label = "specularAlpha"
    )

    val shadowElevation by animateDpAsState(
        targetValue = if (focused) 22.dp else if (elevated) 14.dp else 4.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassElevation"
    )

    val specularBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = specularTopAlpha),
            Color(0xFFBAE6FD).copy(alpha = specularTopAlpha * 0.36f),
            tokens.specularHighlightSoft,
            Color.White.copy(alpha = specularTopAlpha * 0.60f)
        )
    )

    val glassBrush = Brush.verticalGradient(
        colors = listOf(
            (accentTint ?: Color.White).copy(alpha = tintAlpha * 0.72f),
            fill,
            fill.copy(alpha = (fill.alpha + 0.16f).coerceAtMost(0.96f))
        )
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = (accentTint ?: Color.Black).copy(alpha = 0.55f),
                spotColor = (accentTint ?: Color.Black).copy(alpha = 0.65f)
            )
            .clip(shape)
            .background(glassBrush, shape)
            .border(BorderStroke(1.dp, tokens.outerRimColor), shape)
            .padding(1.dp)
            .border(BorderStroke(if (focused) 2.dp else 1.dp, specularBrush), shape)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (focused) 0.25f else 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.18f, 0f),
                        radius = size.maxDimension * 0.76f
                    )
                )
            }
            .padding(contentPadding),
        content = content
    )
}

/**
 * Interactive tvOS 27 Liquid Glass Pill / Button with spring focus & press physics.
 * Uses clickable's single built-in focus target so TV remote OK/Enter always fires reliably.
 */
@Composable
fun LiquidGlassPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentTint: Color? = null,
    selected: Boolean = false,
    shape: Shape = RoundedCornerShape(999.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
    onFocusedChanged: ((Boolean) -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(isFocused) {
        onFocusedChanged?.invoke(isFocused)
    }

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.96f
            isFocused -> 1.07f
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pillScale"
    )

    LiquidGlassSurface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = shape,
        focused = isFocused,
        elevated = selected,
        accentTint = accentTint,
        contentPadding = contentPadding,
        content = content
    )
}
