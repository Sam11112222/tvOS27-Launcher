package com.tvos27.launcher.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tvos27.launcher.data.PosterItem
import com.tvos27.launcher.ui.theme.LiquidGlassSurface
import com.tvos27.launcher.ui.theme.LocalTvOsStrings
import com.tvos27.launcher.ui.theme.LocalTvOsTokens

/**
 * Pure non-focusable full-bleed Hero Poster visual backdrop behind the top of the home screen.
 * Scrolls and fades cleanly as the user navigates down into All Apps.
 */
@Composable
fun HeroPosterBackdrop(
    activePoster: PosterItem?,
    getPosterBitmap: (PosterItem) -> ImageBitmap?,
    backdropHeight: Dp,
    scrollFraction: Float,
    modifier: Modifier = Modifier
) {
    val kenBurns = rememberInfiniteTransition(label = "posterKenBurns")
    val bgScale by kenBurns.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "posterScale"
    )

    val fadeAlpha = (1f - scrollFraction * 1.15f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(backdropHeight)
            .graphicsLayer {
                alpha = fadeAlpha
                translationY = -scrollFraction * 80f
            }
    ) {
        if (activePoster != null) {
            AnimatedContent(
                targetState = activePoster,
                transitionSpec = { fadeIn(tween(520)) togetherWith fadeOut(tween(420)) },
                label = "posterCrossfade"
            ) { poster ->
                val bmp = remember(poster.id) { getPosterBitmap(poster) }
                Box(modifier = Modifier.fillMaxSize()) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = poster.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = bgScale
                                    scaleY = bgScale
                                }
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(poster.accentColor, poster.secondaryColor)
                                    )
                                )
                        )
                    }

                    // Gentle editorial scrim + bottom dissolve behind Dock
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.28f),
                                        Color.Transparent,
                                        Color.Transparent,
                                        Color(0xFF050811).copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )
                }
            }
        }
    }
}

/**
 * Dedicated non-overlapping foreground zone above the Dock:
 * - Top-left editorial poster title & subtitle (1:1 Apple tvOS reference layout)
 * - Bottom-center compact focusable chevron pill (`^`) to switch posters via Left/Right or OK
 */
@Composable
fun PosterEditorialHeader(
    posters: List<PosterItem>,
    activePoster: PosterItem?,
    onPrevPoster: () -> Unit,
    onNextPoster: () -> Unit,
    height: Dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTvOsTokens.current
    val s = LocalTvOsStrings.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val pillScale by animateFloatAsState(
        targetValue = if (isFocused) 1.08f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "chevronScale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .padding(horizontal = 44.dp)
    ) {
        if (activePoster != null) {
            val displayTitle = if (s.isChinese) activePoster.titleZh else activePoster.title
            val displaySub = if (s.isChinese) activePoster.subtitleZh else activePoster.subtitle

            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 6.dp, end = 240.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = displayTitle,
                    style = tokens.displayLarge.copy(
                        fontSize = tokens.spScaled(34f),
                        lineHeight = tokens.spScaled(38f),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.72f),
                            offset = Offset(0f, 3f),
                            blurRadius = 12f
                        )
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = displaySub,
                    style = tokens.bodyMedium.copy(
                        color = Color.White.copy(alpha = 0.90f),
                        fontWeight = FontWeight.Medium,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.75f),
                            offset = Offset(0f, 1f),
                            blurRadius = 6f
                        )
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Compact non-overlapping poster switcher pill right above the Dock
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
                .graphicsLayer {
                    scaleX = pillScale
                    scaleY = pillScale
                }
                .clip(RoundedCornerShape(999.dp))
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        when (event.key) {
                            Key.DirectionLeft -> {
                                onPrevPoster()
                                true
                            }
                            Key.DirectionRight -> {
                                onNextPoster()
                                true
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onNextPoster
                )
        ) {
            if (isFocused) {
                val activeIndex = posters.indexOfFirst { it.id == activePoster?.id }.coerceAtLeast(0)
                LiquidGlassSurface(
                    shape = RoundedCornerShape(999.dp),
                    focused = true,
                    elevated = true,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            posters.forEachIndexed { idx, _ ->
                                Box(
                                    modifier = Modifier
                                        .size(if (idx == activeIndex) 7.dp else 5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (idx == activeIndex) Color.White else Color.White.copy(alpha = 0.4f)
                                        )
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                AnimatedVisibility(visible = true) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
