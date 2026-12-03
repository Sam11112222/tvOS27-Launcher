package com.tvos27.launcher.ui.overlays

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import com.tvos27.launcher.data.AppArtwork
import com.tvos27.launcher.data.AppEntry
import com.tvos27.launcher.data.HomeItem
import com.tvos27.launcher.ui.components.TvOsHomeCard
import com.tvos27.launcher.ui.theme.LiquidGlassPillButton
import com.tvos27.launcher.ui.theme.LiquidGlassSurface
import com.tvos27.launcher.ui.theme.LocalTvOsStrings
import com.tvos27.launcher.ui.theme.LocalTvOsTokens
import com.tvos27.launcher.ui.theme.ModalBackdropScrim
import com.tvos27.launcher.ui.theme.consumePointerTap

@Composable
fun SearchOverlay(
    allApps: List<AppEntry>,
    appsByPackage: Map<String, AppEntry>,
    getArtwork: (String) -> AppArtwork?,
    onLaunchApp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalTvOsTokens.current
    val s = LocalTvOsStrings.current
    var query by remember { mutableStateOf("") }
    val searchFieldFocus = remember { FocusRequester() }
    val gridFirstFocus = remember { FocusRequester() }

    val filtered = remember(query, allApps) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) allApps
        else allApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    LaunchedEffect(Unit) {
        if (filtered.isNotEmpty()) {
            runCatching { gridFirstFocus.requestFocus() }
        } else {
            runCatching { searchFieldFocus.requestFocus() }
        }
    }

    ModalBackdropScrim(onDismiss = onDismiss) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .fillMaxHeight(0.84f)
                .consumePointerTap(),
            shape = RoundedCornerShape(36.dp),
            elevated = true,
            contentPadding = PaddingValues(28.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(999.dp),
                        focused = true,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = Color(0xFF7DD3FC),
                                modifier = Modifier.size(22.dp)
                            )
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = s.searchPlaceholder,
                                        style = tokens.titleMedium.copy(color = tokens.textTertiary)
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    textStyle = tokens.titleMedium,
                                    cursorBrush = SolidColor(Color(0xFF7DD3FC)),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(searchFieldFocus)
                                        .onPreviewKeyEvent { event ->
                                            if (event.type == KeyEventType.KeyDown &&
                                                event.key == Key.DirectionDown &&
                                                filtered.isNotEmpty()
                                            ) {
                                                runCatching { gridFirstFocus.requestFocus() }
                                                true
                                            } else {
                                                false
                                            }
                                        }
                                )
                            }
                        }
                    }

                    LiquidGlassPillButton(onClick = onDismiss) {
                        Text(s.close, style = tokens.titleMedium)
                    }
                }

                Text(
                    text = s.appsCount(filtered.size),
                    style = tokens.labelSmall
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(6.dp)
                ) {
                    itemsIndexed(filtered, key = { _, app -> app.packageName }) { index, app ->
                        TvOsHomeCard(
                            item = HomeItem.App(app.packageName),
                            appsByPackage = appsByPackage,
                            getArtwork = getArtwork,
                            isJiggleMode = false,
                            columnIndex = index % 4,
                            totalColumns = 4,
                            showLabelAlways = true,
                            onFocused = {},
                            onClick = { onLaunchApp(app.packageName) },
                            onLongPressOrMenu = {},
                            modifier = if (index == 0) Modifier.focusRequester(gridFirstFocus) else Modifier
                        )
                    }
                }
            }
        }
    }
}
