package com.tvos27.launcher.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import com.tvos27.launcher.ui.theme.LiquidGlassPillButton
import com.tvos27.launcher.ui.theme.LiquidGlassSurface
import com.tvos27.launcher.ui.theme.LocalTvOsStrings
import com.tvos27.launcher.ui.theme.LocalTvOsTokens
import com.tvos27.launcher.ui.theme.ModalBackdropScrim
import com.tvos27.launcher.ui.theme.consumePointerTap

@Composable
fun FolderModal(
    folder: HomeItem.Folder,
    appsByPackage: Map<String, AppEntry>,
    getArtwork: (String) -> AppArtwork?,
    onLaunchApp: (String) -> Unit,
    onAppContextMenu: (String) -> Unit,
    onRenameFolder: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalTvOsTokens.current
    val s = LocalTvOsStrings.current
    var editingName by remember(folder.id, folder.name) { mutableStateOf(folder.name) }
    var isRenaming by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(folder.id) {
        runCatching { focusRequester.requestFocus() }
    }

    ModalBackdropScrim(onDismiss = onDismiss) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .consumePointerTap(),
            shape = RoundedCornerShape(36.dp),
            elevated = true,
            contentPadding = PaddingValues(30.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (isRenaming) {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            focused = true,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            BasicTextField(
                                value = editingName,
                                onValueChange = { editingName = it },
                                textStyle = tokens.headlineMedium,
                                cursorBrush = SolidColor(Color(0xFF7DD3FC)),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onPreviewKeyEvent { event ->
                                        if (event.type == KeyEventType.KeyDown &&
                                            (event.key == Key.Enter || event.key == Key.NumPadEnter)
                                        ) {
                                            onRenameFolder(editingName)
                                            isRenaming = false
                                            true
                                        } else {
                                            false
                                        }
                                    }
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        LiquidGlassPillButton(
                            onClick = {
                                onRenameFolder(editingName)
                                isRenaming = false
                            },
                            selected = true
                        ) {
                            Text(s.save, style = tokens.titleMedium)
                        }
                    } else {
                        Text(
                            text = folder.name,
                            style = tokens.displayLarge
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiquidGlassPillButton(onClick = { isRenaming = true }) {
                                Text(s.rename, style = tokens.labelSmall.copy(color = tokens.textPrimary))
                            }
                            LiquidGlassPillButton(onClick = onDismiss) {
                                Text(s.close, style = tokens.labelSmall.copy(color = tokens.textPrimary))
                            }
                        }
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    contentPadding = PaddingValues(8.dp)
                ) {
                    itemsIndexed(folder.appPackages, key = { _, pkg -> pkg }) { index, pkg ->
                        val appItem = HomeItem.App(pkg)
                        TvOsHomeCard(
                            item = appItem,
                            appsByPackage = appsByPackage,
                            getArtwork = getArtwork,
                            isJiggleMode = false,
                            columnIndex = index % 4,
                            totalColumns = 4,
                            showLabelAlways = true,
                            onFocused = {},
                            onClick = { onLaunchApp(pkg) },
                            onLongPressOrMenu = { onAppContextMenu(pkg) },
                            modifier = if (index == 0) Modifier.focusRequester(focusRequester) else Modifier
                        )
                    }
                }

                Text(
                    text = s.folderTip,
                    style = tokens.labelSmall
                )
            }
        }
    }
}
