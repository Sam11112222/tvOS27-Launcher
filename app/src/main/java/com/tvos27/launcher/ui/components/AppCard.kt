package com.tvos27.launcher.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.tvos27.launcher.data.AppArtwork
import com.tvos27.launcher.data.AppEntry
import com.tvos27.launcher.data.BuiltinApps
import com.tvos27.launcher.data.HomeItem
import com.tvos27.launcher.ui.theme.LiquidGlassSurface
import com.tvos27.launcher.ui.theme.LocalTvOsTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TvOsHomeCard(
    item: HomeItem,
    appsByPackage: Map<String, AppEntry>,
    getArtwork: (String) -> AppArtwork?,
    isJiggleMode: Boolean,
    columnIndex: Int,
    totalColumns: Int,
    showLabelAlways: Boolean = false,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    onLongPressOrMenu: () -> Unit,
    onJiggleMove: ((Int) -> Unit)? = null,
    onFinishJiggle: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTvOsTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(isFocused) {
        if (isFocused) onFocused()
    }

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.95f
            isFocused -> 1.12f
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cardScale"
    )

    val normalizedCol = if (totalColumns > 1) {
        (columnIndex.toFloat() / (totalColumns - 1).toFloat()) * 2f - 1f
    } else 0f

    val tiltY by animateFloatAsState(
        targetValue = if (isFocused) -normalizedCol * 5.5f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tiltY"
    )
    val tiltX by animateFloatAsState(
        targetValue = if (isFocused) 3.5f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tiltX"
    )
    val parallaxOffsetX by animateFloatAsState(
        targetValue = if (isFocused) -normalizedCol * 7f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "parallaxX"
    )

    val jiggleTransition = rememberInfiniteTransition(label = "jiggle")
    val jiggleAngle by jiggleTransition.animateFloat(
        initialValue = -1.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 150, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jiggleAngle"
    )

    val primaryApp = when (item) {
        is HomeItem.App -> appsByPackage[item.packageName]
        is HomeItem.Folder -> item.appPackages.firstNotNullOfOrNull { appsByPackage[it] }
    }
    val glowColor = primaryApp?.dominantColor ?: Color(0xFF38BDF8)
    val labelText = when (item) {
        is HomeItem.App -> appsByPackage[item.packageName]?.label ?: item.packageName
        is HomeItem.Folder -> item.name
    }

    val shape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier.zIndex(if (isFocused) 10f else 0f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.66f)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationY = tiltY
                    rotationX = tiltX
                    rotationZ = if (isJiggleMode) jiggleAngle else 0f
                    cameraDistance = 14f * density
                }
                // Hollow outer-only focus glow & drop shadow (never bleeds behind translucent cards)
                .drawBehind {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    val path = Path().apply { addOutline(outline) }
                    clipPath(path, clipOp = ClipOp.Difference) {
                        if (isFocused) {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.42f),
                                        glowColor.copy(alpha = 0.36f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width / 2f, size.height / 2f),
                                    radius = size.maxDimension * 0.78f
                                )
                            )
                        } else {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.28f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width / 2f, size.height * 0.56f),
                                    radius = size.maxDimension * 0.62f
                                )
                            )
                        }
                    }
                }
                .clip(shape)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        if (isJiggleMode && onJiggleMove != null) {
                            when (event.key) {
                                Key.DirectionLeft -> {
                                    onJiggleMove(-1)
                                    true
                                }
                                Key.DirectionRight -> {
                                    onJiggleMove(+1)
                                    true
                                }
                                Key.DirectionUp -> {
                                    onJiggleMove(-totalColumns)
                                    true
                                }
                                Key.DirectionDown -> {
                                    onJiggleMove(+totalColumns)
                                    true
                                }
                                Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                    onFinishJiggle?.invoke()
                                    true
                                }
                                else -> false
                            }
                        } else if (event.key == Key.Menu || event.key == Key.Bookmark || event.key == Key.Info) {
                            onLongPressOrMenu()
                            true
                        } else {
                            false
                        }
                    } else {
                        false
                    }
                }
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongPressOrMenu
                )
        ) {
            when (item) {
                is HomeItem.App -> {
                    if (item.packageName == BuiltinApps.TVOS_SETTINGS) {
                        AppleTvOsSettingsIconArtwork(
                            isFocused = isFocused,
                            parallaxOffsetX = parallaxOffsetX
                        )
                    } else {
                        AppCardArtwork(
                            app = appsByPackage[item.packageName],
                            artwork = getArtwork(item.packageName),
                            isFocused = isFocused,
                            parallaxOffsetX = parallaxOffsetX
                        )
                    }
                }
                is HomeItem.Folder -> {
                    FolderCardPreview(
                        folder = item,
                        appsByPackage = appsByPackage,
                        getArtwork = getArtwork,
                        isFocused = isFocused
                    )
                }
            }

            // Silky Apple tvOS 27 Liquid Glass specular rim + upper spotlight caustic
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        BorderStroke(
                            width = if (isFocused) 2.2.dp else 0.75.dp,
                            brush = Brush.linearGradient(
                                colors = if (isFocused) {
                                    listOf(
                                        Color.White.copy(alpha = 0.98f),
                                        Color(0xFFBAE6FD).copy(alpha = 0.52f),
                                        Color.White.copy(alpha = 0.85f)
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.34f),
                                        Color.White.copy(alpha = 0.08f),
                                        Color.White.copy(alpha = 0.18f)
                                    )
                                }
                            )
                        ),
                        shape
                    )
                    .drawBehind {
                        if (isFocused) {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.28f),
                                        Color.Transparent
                                    ),
                                    center = Offset(
                                        x = size.width * (0.30f - normalizedCol * 0.14f),
                                        y = size.height * 0.08f
                                    ),
                                    radius = size.maxDimension * 0.78f
                                )
                            )
                        }
                    }
            )
        }

        if (showLabelAlways) {
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = labelText,
                style = tokens.labelSmall.copy(
                    fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isFocused) Color.White else tokens.textSecondary.copy(alpha = 0.78f),
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.75f),
                        offset = Offset(0f, 2f),
                        blurRadius = 6f
                    )
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}

@Composable
private fun AppleTvOsSettingsIconArtwork(
    isFocused: Boolean,
    parallaxOffsetX: Float
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF8E95A0),
                        Color(0xFF515863),
                        Color(0xFF2B303A)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = parallaxOffsetX
                }
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = size.minDimension * 0.38f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF14171C), Color(0xFF282D36)),
                    center = Offset(cx, cy),
                    radius = outerR * 1.06f
                ),
                radius = outerR * 1.05f,
                center = Offset(cx, cy)
            )

            val teethCount = 24
            val toothOuter = outerR * 0.98f
            val toothInner = outerR * 0.84f
            val gearPath = Path()
            for (i in 0 until teethCount) {
                val a0 = (2.0 * PI * i / teethCount).toFloat()
                val step = (2.0 * PI / teethCount).toFloat()
                val a1 = a0 + step * 0.22f
                val a2 = a0 + step * 0.48f
                val a3 = a0 + step * 0.72f
                if (i == 0) {
                    gearPath.moveTo(cx + toothInner * cos(a0), cy + toothInner * sin(a0))
                } else {
                    gearPath.lineTo(cx + toothInner * cos(a0), cy + toothInner * sin(a0))
                }
                gearPath.lineTo(cx + toothOuter * cos(a1), cy + toothOuter * sin(a1))
                gearPath.lineTo(cx + toothOuter * cos(a2), cy + toothOuter * sin(a2))
                gearPath.lineTo(cx + toothInner * cos(a3), cy + toothInner * sin(a3))
            }
            gearPath.close()

            drawPath(
                path = gearPath,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFF1F5F9), Color(0xFF94A3B8), Color(0xFFCBD5E1)),
                    start = Offset(cx - outerR, cy - outerR),
                    end = Offset(cx + outerR, cy + outerR)
                )
            )

            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFFE2E8F0),
                        Color(0xFF64748B),
                        Color(0xFFF8FAFC),
                        Color(0xFF475569),
                        Color(0xFFE2E8F0)
                    ),
                    center = Offset(cx, cy)
                ),
                radius = outerR * 0.70f,
                center = Offset(cx, cy)
            )

            drawCircle(
                color = Color(0xFF1E242D),
                radius = outerR * 0.56f,
                center = Offset(cx, cy)
            )

            for (s in 0 until 3) {
                val angle = (s * 2.0 * PI / 3.0 - PI / 2.0).toFloat()
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFE2E8F0), Color(0xFF64748B))
                    ),
                    start = Offset(cx, cy),
                    end = Offset(cx + outerR * 0.58f * cos(angle), cy + outerR * 0.58f * sin(angle)),
                    strokeWidth = outerR * 0.14f
                )
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFF334155)),
                    center = Offset(cx - outerR * 0.08f, cy - outerR * 0.08f),
                    radius = outerR * 0.34f
                ),
                radius = outerR * 0.30f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color(0xFF1F242D),
                radius = outerR * 0.12f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color.White.copy(alpha = if (isFocused) 0.5f else 0.25f),
                radius = outerR * 0.70f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.5f)
            )
        }
    }
}

@Composable
private fun AppCardArtwork(
    app: AppEntry?,
    artwork: AppArtwork?,
    isFocused: Boolean,
    parallaxOffsetX: Float
) {
    val primary = app?.dominantColor ?: Color(0xFF1E3A8A)
    val secondary = app?.secondaryColor ?: Color(0xFF0F172A)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.96f),
                        secondary.copy(alpha = 0.99f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isFocused) 0.22f else 0.11f),
                            Color.Transparent
                        )
                    )
                )
        )

        when {
            artwork?.banner != null -> {
                Image(
                    bitmap = artwork.banner,
                    contentDescription = app?.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = if (isFocused) 1.04f else 1.0f
                            scaleY = if (isFocused) 1.04f else 1.0f
                            translationX = parallaxOffsetX * 0.5f
                        }
                )
            }
            artwork?.icon != null -> {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = parallaxOffsetX
                            translationY = if (isFocused) -2f else 0f
                        }
                        .size(if (isFocused) 64.dp else 58.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = artwork.icon,
                        contentDescription = app?.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }
            else -> {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = app?.label,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(44.dp)
                )
            }
        }
    }
}

@Composable
private fun FolderCardPreview(
    folder: HomeItem.Folder,
    appsByPackage: Map<String, AppEntry>,
    getArtwork: (String) -> AppArtwork?,
    isFocused: Boolean
) {
    LiquidGlassSurface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(18.dp),
        focused = isFocused,
        elevated = true
    ) {
        val previewPackages = folder.appPackages.take(6)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val rows = previewPackages.chunked(3)
            rows.forEach { rowPkgs ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rowPkgs.forEach { pkg ->
                        val art = getArtwork(pkg)
                        val app = appsByPackage[pkg]
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    (app?.dominantColor ?: Color(0xFF334155)).copy(alpha = 0.88f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (art?.icon != null) {
                                Image(
                                    bitmap = art.icon,
                                    contentDescription = app?.label,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(25.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
