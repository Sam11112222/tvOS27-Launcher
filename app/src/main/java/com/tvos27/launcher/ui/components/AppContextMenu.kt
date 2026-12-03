package com.tvos27.launcher.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tvos27.launcher.data.AppEntry
import com.tvos27.launcher.data.BuiltinApps
import com.tvos27.launcher.data.HomeItem
import com.tvos27.launcher.ui.theme.LiquidGlassPillButton
import com.tvos27.launcher.ui.theme.LiquidGlassSurface
import com.tvos27.launcher.ui.theme.LocalTvOsStrings
import com.tvos27.launcher.ui.theme.LocalTvOsTokens
import com.tvos27.launcher.ui.theme.ModalBackdropScrim
import com.tvos27.launcher.ui.theme.consumePointerTap

@Composable
fun AppContextMenu(
    item: HomeItem,
    parentFolderId: String?,
    allItems: List<HomeItem>,
    appsByPackage: Map<String, AppEntry>,
    isJiggleMode: Boolean,
    onOpen: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onPinToTop: () -> Unit,
    onToggleJiggle: () -> Unit,
    onCreateFolderWithNext: (String) -> Unit,
    onAddToFolder: (String) -> Unit,
    onRemoveFromFolder: () -> Unit,
    onHideApp: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstallApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalTvOsTokens.current
    val s = LocalTvOsStrings.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(item.id) {
        runCatching { focusRequester.requestFocus() }
    }

    val title = when (item) {
        is HomeItem.App -> appsByPackage[item.packageName]?.label ?: item.packageName
        is HomeItem.Folder -> item.name
    }

    val appEntry = (item as? HomeItem.App)?.let { appsByPackage[it.packageName] }
    val itemIndex = allItems.indexOfFirst { it.id == item.id }
    val nextAppInGrid = if (item is HomeItem.App && itemIndex >= 0) {
        allItems.drop(itemIndex + 1).firstOrNull { it is HomeItem.App } as? HomeItem.App
            ?: allItems.take(itemIndex).lastOrNull { it is HomeItem.App } as? HomeItem.App
    } else null
    val existingFolders = allItems.filterIsInstance<HomeItem.Folder>()

    ModalBackdropScrim(onDismiss = onDismiss) {
        LiquidGlassSurface(
            modifier = Modifier
                .width(440.dp)
                .consumePointerTap(),
            shape = RoundedCornerShape(32.dp),
            elevated = true,
            accentTint = appEntry?.dominantColor,
            contentPadding = PaddingValues(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = title,
                    style = tokens.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (appEntry != null) {
                    Text(
                        text = appEntry.packageName,
                        style = tokens.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                MenuActionButton(
                    label = if (item is HomeItem.Folder) s.openFolder else s.openApp,
                    onClick = onOpen,
                    accent = Color(0xFF38BDF8),
                    modifier = Modifier.focusRequester(focusRequester)
                )

                if (parentFolderId != null) {
                    MenuActionButton(
                        label = s.moveOutOfFolder,
                        onClick = onRemoveFromFolder
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MenuActionButton(
                            label = s.moveLeft,
                            onClick = onMoveLeft,
                            modifier = Modifier.weight(1f)
                        )
                        MenuActionButton(
                            label = s.moveRight,
                            onClick = onMoveRight,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    MenuActionButton(
                        label = s.pinToTopRow,
                        onClick = onPinToTop
                    )

                    MenuActionButton(
                        label = if (isJiggleMode) s.exitEditMode else s.enterEditMode,
                        onClick = onToggleJiggle
                    )

                    if (item is HomeItem.App && nextAppInGrid != null) {
                        val nextLabel = appsByPackage[nextAppInGrid.packageName]?.label ?: nextAppInGrid.packageName
                        MenuActionButton(
                            label = s.newFolderWith(nextLabel),
                            onClick = { onCreateFolderWithNext(nextAppInGrid.packageName) }
                        )
                    }

                    if (item is HomeItem.App && existingFolders.isNotEmpty()) {
                        existingFolders.take(2).forEach { folder ->
                            MenuActionButton(
                                label = s.addToFolder(folder.name),
                                onClick = { onAddToFolder(folder.id) }
                            )
                        }
                    }
                }

                if (item is HomeItem.App && item.packageName != BuiltinApps.TVOS_SETTINGS) {
                    MenuActionButton(
                        label = s.hideFromHome,
                        onClick = onHideApp
                    )
                    MenuActionButton(
                        label = s.appInfo,
                        onClick = onAppInfo
                    )
                    if (appEntry?.isSystemApp == false) {
                        MenuActionButton(
                            label = s.uninstallApp,
                            onClick = onUninstallApp,
                            accent = Color(0xFFF87171)
                        )
                    }
                }

                MenuActionButton(
                    label = s.cancel,
                    onClick = onDismiss
                )
            }
        }
    }
}

@Composable
private fun MenuActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color? = null
) {
    val tokens = LocalTvOsTokens.current
    LiquidGlassPillButton(
        onClick = onClick,
        accentTint = accent,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = tokens.titleMedium.copy(
                color = accent ?: tokens.textPrimary,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}
