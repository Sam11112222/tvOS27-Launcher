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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.tvos27.launcher.data.GlassIntensity

/**
 * Blurs the underlying home canvas when a tvOS 27 modal/Control Center overlay is active.
 */
fun Modifier.tvOsBackdropBlur(active: Boolean): Modifier = composed {
    val tokens = LocalTvOsTokens.current
    val targetRadius = if (active && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        when (tokens.glassIntensity) {
            GlassIntensity.LIQUID_GLASS -> 28.dp
            GlassIntensity.REDUCE_TRANSPARENCY -> 20.dp
            GlassIntensity.INCREASE_CONTRAST -> 12.dp
        }
    } else {
        0.dp
    }
    val animatedRadius by animateDpAsState(
        targetValue = targetRadius,
        animationSpec = tween(240),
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
    scrimAlpha: Float = 0.18f,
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

fun Modifier.consumePointerTap(): Modifier = this.pointerInput(Unit) {
    detectTapGestures { /* absorb tap inside modal */ }
}

/**
 * Apple tvOS 27 Crystal Liquid Glass container:
 * - Zero Android opaque RenderNode shadows (never creates muddy dark rectangles inside glass!)
 * - Hollow outer perimeter aura only when focused/elevated
 * - Luminous crystal gradient fill + directional top-to-bottom specular highlight rim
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
    val fill by animateColorAsState(targetFill, tween(180), label = "glassFill")

    val whiteSheenTop = when (tokens.glassIntensity) {
        GlassIntensity.LIQUID_GLASS -> if (focused) 0.30f else if (elevated) 0.20f else 0.14f
        GlassIntensity.REDUCE_TRANSPARENCY -> if (focused) 0.20f else 0.12f
        GlassIntensity.INCREASE_CONTRAST -> if (focused) 0.22f else 0.08f
    }

    val specularTopAlpha by animateFloatAsState(
        targetValue = if (focused) 0.88f else if (elevated) 0.46f else 0.34f,
        animationSpec = tween(180),
        label = "specularAlpha"
    )

    val specularBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = specularTopAlpha),
            Color.White.copy(alpha = specularTopAlpha * 0.24f),
            Color.White.copy(alpha = specularTopAlpha * 0.12f),
            Color.White.copy(alpha = specularTopAlpha * 0.46f)
        )
    )

    val glassBrush = Brush.verticalGradient(
        colors = listOf(
            (accentTint ?: Color.White).copy(alpha = whiteSheenTop),
            fill,
            (accentTint ?: Color.White).copy(alpha = whiteSheenTop * 0.42f)
        )
    )

    Box(
        modifier = modifier
            // Outer-only soft halo clipped OUTSIDE the glass shape so the interior stays 100% pure & translucent
            .drawBehind {
                if (focused || elevated) {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    val path = Path().apply { addOutline(outline) }
                    clipPath(path, clipOp = ClipOp.Difference) {
                        val glowColor = if (focused) {
                            (accentTint ?: Color(0xFFBAE6FD)).copy(alpha = 0.28f)
                        } else {
                            Color.Black.copy(alpha = 0.24f)
                        }
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(glowColor, Color.Transparent),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.maxDimension * 0.72f
                            )
                        )
                    }
                }
            }
            .clip(shape)
            .background(glassBrush, shape)
            .border(BorderStroke(if (focused) 1.7.dp else 0.9.dp, specularBrush), shape)
            .drawBehind {
                // Top-left refractive optical lens caustic
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (focused) 0.22f else 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.16f, 0f),
                        radius = size.maxDimension * 0.65f
                    )
                )
            }
            .padding(contentPadding),
        content = content
    )
}

/**
 * Interactive tvOS 27 Liquid Glass Pill / Button with spring focus & press physics.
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
            isPressed -> 0.95f
            isFocused -> 1.06f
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
