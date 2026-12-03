package com.tvos27.launcher.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tvos27.launcher.data.HomeItem
import com.tvos27.launcher.data.UpdateUiState
import com.tvos27.launcher.state.ActiveOverlay
import com.tvos27.launcher.state.LauncherController
import com.tvos27.launcher.ui.components.AmbientBackdrop
import com.tvos27.launcher.ui.components.AppContextMenu
import com.tvos27.launcher.ui.components.FolderModal
import com.tvos27.launcher.ui.components.HeroPosterBackdrop
import com.tvos27.launcher.ui.components.PosterEditorialHeader
import com.tvos27.launcher.ui.components.TopBar
import com.tvos27.launcher.ui.components.TvOsHomeCard
import com.tvos27.launcher.ui.overlays.AerialScreensaver
import com.tvos27.launcher.ui.overlays.ControlCenterOverlay
import com.tvos27.launcher.ui.overlays.ProfilePickerOverlay
import com.tvos27.launcher.ui.overlays.SearchOverlay
import com.tvos27.launcher.ui.overlays.SettingsOverlay
import com.tvos27.launcher.ui.theme.LiquidGlassSurface
import com.tvos27.launcher.ui.theme.LocalTvOsStrings
import com.tvos27.launcher.ui.theme.LocalTvOsTokens
import com.tvos27.launcher.ui.theme.TvOsTheme
import com.tvos27.launcher.ui.theme.tvOsBackdropBlur
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TvOsHomeScreen(controller: LauncherController) {
    val state by controller.uiState.collectAsState()
    val firstAppFocus = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var hasAppliedInitialFocus by remember { mutableStateOf(false) }

    val isScrolledDown by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 1 || listState.firstVisibleItemScrollOffset > 40 }
    }

    val scrollFraction by remember {
        derivedStateOf {
            when {
                listState.firstVisibleItemIndex >= 2 -> 1f
                listState.firstVisibleItemIndex == 1 -> 0.55f
                else -> (listState.firstVisibleItemScrollOffset / 320f).coerceIn(0f, 1f)
            }
        }
    }

    // Pressing Back while scrolled down in All Apps smoothly returns to Dock icon 1
    BackHandler(enabled = state.activeOverlay == ActiveOverlay.None && !state.isJiggleMode && isScrolledDown) {
        coroutineScope.launch {
            listState.animateScrollToItem(0)
            delay(50)
            runCatching { firstAppFocus.requestFocus() }
        }
    }

    var lastOverlay by remember { mutableStateOf(state.activeOverlay) }

    LaunchedEffect(state.isLoading, state.homeItems.size, state.activeOverlay) {
        if (!state.isLoading && state.homeItems.isNotEmpty() && state.activeOverlay == ActiveOverlay.None) {
            if (!hasAppliedInitialFocus || lastOverlay != ActiveOverlay.None) {
                delay(90)
                if (runCatching { firstAppFocus.requestFocus() }.isSuccess) {
                    hasAppliedInitialFocus = true
                }
            }
        }
        lastOverlay = state.activeOverlay
    }

    TvOsTheme(settings = state.settings) {
        val tokens = LocalTvOsTokens.current
        val s = LocalTvOsStrings.current
        val columns = state.topRowColumns
        val topRow = state.topRowItems
        val libraryRows = remember(state.libraryItems, columns) {
            state.libraryItems.chunked(columns)
        }

        val overlay = state.activeOverlay
        val shouldBlurHome = overlay != ActiveOverlay.None && overlay != ActiveOverlay.Screensaver

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val screenH = maxHeight
            val heroBackdropHeight = (screenH * 0.85f).coerceAtLeast(360.dp)
            val topBarEstHeight = 68.dp
            val posterHeaderHeight = (screenH * 0.50f - topBarEstHeight).coerceAtLeast(145.dp)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .tvOsBackdropBlur(active = shouldBlurHome)
            ) {
                AmbientBackdrop(
                    primaryColor = state.activePoster?.accentColor ?: state.ambientPrimaryColor,
                    secondaryColor = state.activePoster?.secondaryColor ?: state.ambientSecondaryColor
                )

                if (!state.isLoading) {
                    HeroPosterBackdrop(
                        activePoster = state.activePoster,
                        getPosterBitmap = controller::getPosterBitmap,
                        backdropHeight = heroBackdropHeight,
                        scrollFraction = scrollFraction
                    )
                }

                if (state.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(28.dp),
                            elevated = true,
                            contentPadding = PaddingValues(28.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                CircularProgressIndicator(color = Color(0xFF38BDF8))
                                Text(s.loadingHome, style = tokens.titleMedium)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 56.dp)
                    ) {
                        // Zone 1: Top-right unclipped Time + Avatar Pill
                        item(key = "top_bar") {
                            TopBar(
                                profile = state.activeProfile,
                                systemStatus = state.systemStatus,
                                isJiggleMode = state.isJiggleMode,
                                onDoneJiggle = { controller.setJiggleMode(false) },
                                onOpenControlCenter = { controller.openOverlay(ActiveOverlay.ControlCenter) }
                            )
                        }

                        // Zone 2: Poster Title & Compact Chevron Switcher
                        item(key = "poster_header") {
                            PosterEditorialHeader(
                                posters = state.posters,
                                activePoster = state.activePoster,
                                onPrevPoster = controller::prevPoster,
                                onNextPoster = controller::nextPoster,
                                height = posterHeaderHeight
                            )
                        }

                        // Zone 3: Floating Frosted Liquid Glass Dock Capsule (unclipped foreground cards!)
                        item(key = "floating_dock") {
                            val dockShape = RoundedCornerShape(28.dp)
                            val activePoster = state.activePoster
                            val posterBmp = remember(activePoster?.id) {
                                activePoster?.let { controller.getPosterBitmap(it) }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 40.dp, vertical = 6.dp)
                            ) {
                                // Clipped Frosted Glass & Blurred Poster Refraction Lens behind the Dock icons
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clip(dockShape)
                                ) {
                                    if (posterBmp != null) {
                                        Image(
                                            bitmap = posterBmp,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            alignment = Alignment.BottomCenter,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .then(
                                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                        Modifier.blur(26.dp, BlurredEdgeTreatment.Rectangle)
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.White.copy(alpha = 0.22f),
                                                        Color(0xFF141C2B).copy(alpha = 0.24f),
                                                        Color.White.copy(alpha = 0.14f)
                                                    )
                                                )
                                            )
                                            .border(
                                                BorderStroke(
                                                    width = 1.dp,
                                                    brush = Brush.linearGradient(
                                                        colors = listOf(
                                                            Color.White.copy(alpha = 0.56f),
                                                            Color.White.copy(alpha = 0.12f),
                                                            Color.White.copy(alpha = 0.34f)
                                                        )
                                                    )
                                                ),
                                                dockShape
                                            )
                                    )
                                }

                                // Unclipped Dock App Cards so focused cards scale & glow cleanly over the Dock edge
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    for (col in 0 until columns) {
                                        val item = topRow.getOrNull(col)
                                        if (item != null) {
                                            TvOsHomeCard(
                                                item = item,
                                                appsByPackage = state.appsByPackage,
                                                getArtwork = controller::getArtwork,
                                                isJiggleMode = state.isJiggleMode,
                                                columnIndex = col,
                                                totalColumns = columns,
                                                showLabelAlways = false,
                                                onFocused = { controller.onItemFocused(item, isTopRow = true) },
                                                onClick = { controller.launchItem(item) },
                                                onLongPressOrMenu = { controller.openContextMenu(item.id) },
                                                onJiggleMove = { delta -> controller.moveItem(item.id, delta) },
                                                onFinishJiggle = { controller.setJiggleMode(false) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .then(if (col == 0) Modifier.focusRequester(firstAppFocus) else Modifier)
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        // Zone 4: All Apps Grid (Row 1 peeks cleanly right below the Dock)
                        if (libraryRows.isNotEmpty()) {
                            itemsIndexed(
                                items = libraryRows,
                                key = { idx, row -> "row_${idx}_${row.firstOrNull()?.id}" }
                            ) { idx, rowItems ->
                                if (idx == 1) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 56.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = s.allApps,
                                            style = tokens.labelSmall.copy(
                                                color = tokens.textSecondary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                        Text(
                                            text = s.holdOkOrMenuHint,
                                            style = tokens.labelSmall.copy(color = tokens.textTertiary)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 56.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                                ) {
                                    for (col in 0 until columns) {
                                        val item = rowItems.getOrNull(col)
                                        if (item != null) {
                                            TvOsHomeCard(
                                                item = item,
                                                appsByPackage = state.appsByPackage,
                                                getArtwork = controller::getArtwork,
                                                isJiggleMode = state.isJiggleMode,
                                                columnIndex = col,
                                                totalColumns = columns,
                                                showLabelAlways = true,
                                                onFocused = { controller.onItemFocused(item, isTopRow = false) },
                                                onClick = { controller.launchItem(item) },
                                                onLongPressOrMenu = { controller.openContextMenu(item.id) },
                                                onJiggleMove = { delta -> controller.moveItem(item.id, delta) },
                                                onFinishJiggle = { controller.setJiggleMode(false) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Overlays
            AnimatedVisibility(
                visible = overlay is ActiveOverlay.FolderModal,
                enter = fadeIn() + scaleIn(initialScale = 0.94f),
                exit = fadeOut() + scaleOut(targetScale = 0.94f)
            ) {
                val folderId = (overlay as? ActiveOverlay.FolderModal)?.folderId
                val folder = state.homeItems.filterIsInstance<HomeItem.Folder>()
                    .firstOrNull { it.id == folderId }
                if (folder != null) {
                    FolderModal(
                        folder = folder,
                        appsByPackage = state.appsByPackage,
                        getArtwork = controller::getArtwork,
                        onLaunchApp = controller::launchPackage,
                        onAppContextMenu = { pkg ->
                            controller.openContextMenu("app:$pkg", parentFolderId = folder.id)
                        },
                        onRenameFolder = { newName -> controller.renameFolder(folder.id, newName) },
                        onDismiss = controller::closeOverlay
                    )
                }
            }

            AnimatedVisibility(
                visible = overlay is ActiveOverlay.ContextMenu,
                enter = fadeIn() + scaleIn(initialScale = 0.94f),
                exit = fadeOut() + scaleOut(targetScale = 0.94f)
            ) {
                val ctx = overlay as? ActiveOverlay.ContextMenu
                if (ctx != null) {
                    val targetItem = if (ctx.parentFolderId != null) {
                        val pkg = ctx.itemId.removePrefix("app:")
                        HomeItem.App(pkg)
                    } else {
                        state.homeItems.firstOrNull { it.id == ctx.itemId }
                    }
                    if (targetItem != null) {
                        AppContextMenu(
                            item = targetItem,
                            parentFolderId = ctx.parentFolderId,
                            allItems = state.homeItems,
                            appsByPackage = state.appsByPackage,
                            isJiggleMode = state.isJiggleMode,
                            onOpen = {
                                controller.closeOverlay()
                                controller.launchItem(targetItem)
                            },
                            onMoveLeft = { controller.moveItem(targetItem.id, -1) },
                            onMoveRight = { controller.moveItem(targetItem.id, +1) },
                            onPinToTop = {
                                controller.pinToTopRow(targetItem.id)
                                controller.closeOverlay()
                            },
                            onToggleJiggle = {
                                controller.setJiggleMode(!state.isJiggleMode)
                                controller.closeOverlay()
                            },
                            onCreateFolderWithNext = { nextPkg ->
                                if (targetItem is HomeItem.App) {
                                    controller.createFolderWithNext(
                                        sourcePackage = nextPkg,
                                        targetPackage = targetItem.packageName,
                                        folderName = s.defaultMediaFolderName
                                    )
                                }
                            },
                            onAddToFolder = { folderId ->
                                if (targetItem is HomeItem.App) {
                                    controller.addAppToFolder(targetItem.packageName, folderId)
                                }
                            },
                            onRemoveFromFolder = {
                                if (targetItem is HomeItem.App && ctx.parentFolderId != null) {
                                    controller.removeAppFromFolder(targetItem.packageName, ctx.parentFolderId)
                                }
                            },
                            onHideApp = {
                                if (targetItem is HomeItem.App) {
                                    controller.hidePackage(targetItem.packageName)
                                }
                            },
                            onAppInfo = {
                                if (targetItem is HomeItem.App) {
                                    controller.openAppInfo(targetItem.packageName)
                                    controller.closeOverlay()
                                }
                            },
                            onUninstallApp = {
                                if (targetItem is HomeItem.App) {
                                    controller.uninstallApp(targetItem.packageName)
                                    controller.closeOverlay()
                                }
                            },
                            onDismiss = {
                                if (ctx.parentFolderId != null) {
                                    controller.openOverlay(ActiveOverlay.FolderModal(ctx.parentFolderId))
                                } else {
                                    controller.closeOverlay()
                                }
                            }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = overlay == ActiveOverlay.ControlCenter,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                ControlCenterOverlay(
                    profiles = state.profiles,
                    activeProfile = state.activeProfile,
                    systemStatus = state.systemStatus,
                    sleepTimerRemainingSeconds = state.sleepTimerRemainingSeconds,
                    onSwitchProfile = controller::switchProfile,
                    onVolumeStep = controller::adjustVolume,
                    onToggleMute = controller::toggleMute,
                    onSetSleepTimer = controller::setSleepTimerMinutes,
                    onOpenWifiSettings = controller::openWifiSettings,
                    onOpenBluetoothSettings = controller::openBluetoothSettings,
                    onStartScreensaver = { controller.openOverlay(ActiveOverlay.Screensaver) },
                    onToggleEditMode = {
                        controller.setJiggleMode(!state.isJiggleMode)
                        controller.closeOverlay()
                    },
                    onOpenSearch = { controller.openOverlay(ActiveOverlay.Search) },
                    onOpenSettings = { controller.openOverlay(ActiveOverlay.Settings) },
                    hasUpdateAvailable = state.updateState is UpdateUiState.Available ||
                        state.updateState is UpdateUiState.ReadyToInstall,
                    onDismiss = controller::closeOverlay
                )
            }

            AnimatedVisibility(
                visible = overlay == ActiveOverlay.Settings,
                enter = fadeIn() + scaleIn(initialScale = 0.96f),
                exit = fadeOut() + scaleOut(targetScale = 0.96f)
            ) {
                SettingsOverlay(
                    settings = state.settings,
                    profiles = state.profiles,
                    activeProfile = state.activeProfile,
                    hiddenPackages = state.hiddenPackages,
                    appsByPackage = state.appsByPackage,
                    systemStatus = state.systemStatus,
                    posters = state.posters,
                    activePosterId = state.activePosterId,
                    webServerRunning = state.webServerRunning,
                    webServerUrls = state.webServerUrls,
                    updateState = state.updateState,
                    onCheckUpdates = { controller.checkForUpdates(silent = false) },
                    onDownloadUpdate = controller::downloadAndInstallUpdate,
                    onCancelDownload = controller::cancelUpdateDownload,
                    onInstallUpdate = controller::installDownloadedUpdate,
                    getPosterBitmap = controller::getPosterBitmap,
                    onToggleWebUploadServer = controller::toggleWebUploadServer,
                    onImportPosterUri = controller::importPosterFromUri,
                    onSelectPoster = controller::selectPoster,
                    onDeletePoster = controller::deleteCustomPoster,
                    onSetPosterSlideshowSeconds = controller::setPosterSlideshowSeconds,
                    onSetLanguage = controller::setLanguage,
                    onSetAppearance = controller::setAppearanceMode,
                    onSetGridDensity = controller::setGridDensity,
                    onSetTextScale = controller::setTextScaleMode,
                    onSetGlassIntensity = controller::setGlassIntensity,
                    onSetAerialTheme = controller::setAerialTheme,
                    onSetIdleMinutes = controller::setScreensaverIdleMinutes,
                    onSetShowScreensaverClock = controller::setShowScreensaverClock,
                    onSetStartupProfilePicker = controller::setStartupProfilePicker,
                    onSwitchProfile = controller::switchProfile,
                    onAddProfile = controller::addProfile,
                    onUnhidePackage = controller::unhidePackage,
                    onOpenHomeLauncherSettings = controller::openHomeLauncherSettings,
                    onOpenAndroidSettings = controller::openSystemSettings,
                    onStartScreensaverNow = { controller.openOverlay(ActiveOverlay.Screensaver) },
                    onDismiss = controller::closeOverlay
                )
            }

            AnimatedVisibility(
                visible = overlay == ActiveOverlay.Search,
                enter = fadeIn() + scaleIn(initialScale = 0.96f),
                exit = fadeOut() + scaleOut(targetScale = 0.96f)
            ) {
                SearchOverlay(
                    allApps = state.allInstalledApps,
                    appsByPackage = state.appsByPackage,
                    getArtwork = controller::getArtwork,
                    onLaunchApp = controller::launchPackage,
                    onDismiss = controller::closeOverlay
                )
            }

            AnimatedVisibility(
                visible = overlay == ActiveOverlay.ProfilePicker,
                enter = fadeIn() + scaleIn(initialScale = 0.96f),
                exit = fadeOut() + scaleOut(targetScale = 0.96f)
            ) {
                ProfilePickerOverlay(
                    profiles = state.profiles,
                    activeProfileId = state.activeProfileId,
                    onSelectProfile = controller::switchProfile,
                    onDismiss = controller::closeOverlay
                )
            }

            AnimatedVisibility(
                visible = overlay == ActiveOverlay.Screensaver,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                AerialScreensaver(
                    theme = state.settings.aerialTheme,
                    showClock = state.settings.showScreensaverClock,
                    systemStatus = state.systemStatus,
                    onWake = controller::closeOverlay
                )
            }

            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp)
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(999.dp),
                    elevated = true,
                    accentTint = Color(0xFF38BDF8),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = state.toastMessage.orEmpty(),
                        style = tokens.titleMedium
                    )
                }
            }
        }
    }
}
