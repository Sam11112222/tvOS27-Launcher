package com.tvos27.launcher.ui.overlays

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tvos27.launcher.BuildConfig
import com.tvos27.launcher.data.AerialTheme
import com.tvos27.launcher.data.AppEntry
import com.tvos27.launcher.data.AppLanguage
import com.tvos27.launcher.data.AppearanceMode
import com.tvos27.launcher.data.GlassIntensity
import com.tvos27.launcher.data.IconGridDensity
import com.tvos27.launcher.data.LauncherSettings
import com.tvos27.launcher.data.PosterItem
import com.tvos27.launcher.data.ReleaseInfo
import com.tvos27.launcher.data.SystemStatus
import com.tvos27.launcher.data.TextScaleMode
import com.tvos27.launcher.data.TvProfile
import com.tvos27.launcher.data.UpdateUiState
import java.io.File
import com.tvos27.launcher.ui.theme.LiquidGlassPillButton
import com.tvos27.launcher.ui.theme.LiquidGlassSurface
import com.tvos27.launcher.ui.theme.LocalTvOsStrings
import com.tvos27.launcher.ui.theme.LocalTvOsTokens
import com.tvos27.launcher.ui.theme.ModalBackdropScrim
import com.tvos27.launcher.ui.theme.consumePointerTap

private enum class SettingsTab {
    APPEARANCE,
    POSTERS,
    SCREENSAVER,
    PROFILES,
    SYSTEM
}

@Composable
fun SettingsOverlay(
    settings: LauncherSettings,
    profiles: List<TvProfile>,
    activeProfile: TvProfile,
    hiddenPackages: Set<String>,
    appsByPackage: Map<String, AppEntry>,
    systemStatus: SystemStatus,
    posters: List<PosterItem>,
    activePosterId: String?,
    webServerRunning: Boolean,
    webServerUrls: List<String>,
    updateState: UpdateUiState,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (ReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallUpdate: (File) -> Unit,
    getPosterBitmap: (PosterItem) -> ImageBitmap?,
    onToggleWebUploadServer: () -> Unit,
    onImportPosterUri: (Uri) -> Unit,
    onSelectPoster: (String) -> Unit,
    onDeletePoster: (String) -> Unit,
    onSetPosterSlideshowSeconds: (Int) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetAppearance: (AppearanceMode) -> Unit,
    onSetGridDensity: (IconGridDensity) -> Unit,
    onSetTextScale: (TextScaleMode) -> Unit,
    onSetGlassIntensity: (GlassIntensity) -> Unit,
    onSetAerialTheme: (AerialTheme) -> Unit,
    onSetIdleMinutes: (Int) -> Unit,
    onSetShowScreensaverClock: (Boolean) -> Unit,
    onSetStartupProfilePicker: (Boolean) -> Unit,
    onSwitchProfile: (String) -> Unit,
    onAddProfile: (String) -> Unit,
    onUnhidePackage: (String) -> Unit,
    onOpenHomeLauncherSettings: () -> Unit,
    onOpenAndroidSettings: () -> Unit,
    onStartScreensaverNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalTvOsTokens.current
    val s = LocalTvOsStrings.current
    var selectedTab by remember { mutableStateOf(SettingsTab.APPEARANCE) }
    var newProfileName by remember { mutableStateOf("") }
    val firstFocus = remember { FocusRequester() }
    val rightPaneFocus = remember { FocusRequester() }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportPosterUri(uri)
        }
    }

    LaunchedEffect(Unit) {
        runCatching { firstFocus.requestFocus() }
    }

    val tabTitle = { tab: SettingsTab ->
        when (tab) {
            SettingsTab.APPEARANCE -> s.tabAppearance
            SettingsTab.POSTERS -> s.tabPostersUpload
            SettingsTab.SCREENSAVER -> s.tabScreensaver
            SettingsTab.PROFILES -> s.tabProfiles
            SettingsTab.SYSTEM -> s.tabSystem
        }
    }

    ModalBackdropScrim(onDismiss = onDismiss) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .fillMaxHeight(0.88f)
                .consumePointerTap(),
            shape = RoundedCornerShape(34.dp),
            elevated = true,
            contentPadding = PaddingValues(26.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // Left Sidebar
                Column(
                    modifier = Modifier
                        .width(250.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text(
                        text = s.settings,
                        style = tokens.displayLarge
                    )
                    Text(
                        text = s.settingsSubtitle,
                        style = tokens.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    SettingsTab.entries.forEachIndexed { idx, tab ->
                        LiquidGlassPillButton(
                            onClick = {
                                selectedTab = tab
                                runCatching { rightPaneFocus.requestFocus() }
                            },
                            onFocusedChanged = { focused ->
                                if (focused) selectedTab = tab
                            },
                            selected = selectedTab == tab,
                            accentTint = if (selectedTab == tab) Color(0xFF38BDF8) else null,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onPreviewKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionRight) {
                                        runCatching { rightPaneFocus.requestFocus() }
                                        true
                                    } else {
                                        false
                                    }
                                }
                                .then(if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = tabTitle(tab),
                                    style = tokens.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (tab == SettingsTab.SYSTEM &&
                                    (updateState is UpdateUiState.Available || updateState is UpdateUiState.ReadyToInstall)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF38BDF8))
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    LiquidGlassPillButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(s.backToHome, style = tokens.titleMedium)
                    }
                }

                // Right Detail Pane
                LiquidGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(26.dp),
                    contentPadding = PaddingValues(22.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (selectedTab) {
                            SettingsTab.APPEARANCE -> {
                                SectionHeader(s.sectionLanguage)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    AppLanguage.entries.forEachIndexed { idx, lang ->
                                        ChoicePill(
                                            label = s.languageLabel(lang),
                                            selected = settings.language == lang,
                                            onClick = { onSetLanguage(lang) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .then(if (idx == 0) Modifier.focusRequester(rightPaneFocus) else Modifier)
                                        )
                                    }
                                }

                                SectionHeader(s.sectionThemeMode)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    AppearanceMode.entries.forEach { mode ->
                                        ChoicePill(
                                            label = s.appearanceLabel(mode),
                                            selected = settings.appearanceMode == mode,
                                            onClick = { onSetAppearance(mode) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                SectionHeader(s.sectionGridSize)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    IconGridDensity.entries.forEach { density ->
                                        ChoicePill(
                                            label = s.gridDensityLabel(density),
                                            selected = settings.gridDensity == density,
                                            onClick = { onSetGridDensity(density) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                SectionHeader(s.sectionDynamicText)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    TextScaleMode.entries.forEach { scale ->
                                        ChoicePill(
                                            label = s.textScaleLabel(scale),
                                            selected = settings.textScaleMode == scale,
                                            onClick = { onSetTextScale(scale) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                SectionHeader(s.sectionGlassMaterial)
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    GlassIntensity.entries.forEach { intensity ->
                                        LiquidGlassPillButton(
                                            onClick = { onSetGlassIntensity(intensity) },
                                            selected = settings.glassIntensity == intensity,
                                            accentTint = Color(0xFF38BDF8),
                                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column {
                                                Text(s.glassLabel(intensity), style = tokens.titleMedium)
                                                Text(s.glassDescription(intensity), style = tokens.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }

                            SettingsTab.POSTERS -> {
                                SectionHeader(s.sectionWebUpload)
                                LiquidGlassSurface(
                                    shape = RoundedCornerShape(22.dp),
                                    accentTint = if (webServerRunning) Color(0xFF38BDF8) else null,
                                    contentPadding = PaddingValues(16.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text(
                                            text = s.webUploadDesc,
                                            style = tokens.bodyMedium
                                        )

                                        if (webServerRunning && webServerUrls.isNotEmpty()) {
                                            LiquidGlassSurface(
                                                shape = RoundedCornerShape(16.dp),
                                                elevated = true,
                                                accentTint = Color(0xFF38BDF8),
                                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    webServerUrls.forEach { url ->
                                                        Text(
                                                            text = url,
                                                            style = tokens.headlineMedium.copy(
                                                                color = Color(0xFF7DD3FC),
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            LiquidGlassPillButton(
                                                onClick = onToggleWebUploadServer,
                                                selected = webServerRunning,
                                                accentTint = if (webServerRunning) Color(0xFF38BDF8) else Color(0xFF10B981),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .focusRequester(rightPaneFocus)
                                            ) {
                                                Text(
                                                    text = if (webServerRunning) s.stopWebUploadServer else s.startWebUploadServer,
                                                    style = tokens.titleMedium,
                                                    modifier = Modifier.align(Alignment.Center)
                                                )
                                            }

                                            LiquidGlassPillButton(
                                                onClick = { runCatching { imagePicker.launch("image/*") } },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = s.uploadFromDevice,
                                                    style = tokens.titleMedium,
                                                    modifier = Modifier.align(Alignment.Center)
                                                )
                                            }
                                        }
                                    }
                                }

                                SectionHeader(s.sectionPosterSlideshow)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    listOf(0, 15, 30, 60).forEach { secs ->
                                        ChoicePill(
                                            label = if (secs == 0) s.off else s.secondsLabel(secs),
                                            selected = settings.posterSlideshowSeconds == secs,
                                            onClick = { onSetPosterSlideshowSeconds(secs) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                SectionHeader(s.sectionPosterLibrary)
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    posters.chunked(2).forEach { rowPosters ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            rowPosters.forEach { poster ->
                                                val isActive = poster.id == activePosterId
                                                val bmp = remember(poster.id) { getPosterBitmap(poster) }
                                                LiquidGlassSurface(
                                                    shape = RoundedCornerShape(20.dp),
                                                    focused = isActive,
                                                    elevated = isActive,
                                                    accentTint = poster.accentColor,
                                                    contentPadding = PaddingValues(12.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .aspectRatio(16f / 9f)
                                                                .clip(RoundedCornerShape(14.dp))
                                                                .background(poster.secondaryColor)
                                                        ) {
                                                            if (bmp != null) {
                                                                Image(
                                                                    bitmap = bmp,
                                                                    contentDescription = poster.title,
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier.fillMaxSize()
                                                                )
                                                            }
                                                            if (isActive) {
                                                                LiquidGlassSurface(
                                                                    shape = RoundedCornerShape(999.dp),
                                                                    accentTint = Color(0xFF38BDF8),
                                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                                    modifier = Modifier
                                                                        .align(Alignment.TopEnd)
                                                                        .padding(8.dp)
                                                                ) {
                                                                    Text(
                                                                        text = s.activeCoverBadge,
                                                                        style = tokens.labelSmall.copy(
                                                                            color = Color.White,
                                                                            fontWeight = FontWeight.Bold
                                                                        )
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        Text(
                                                            text = if (s.isChinese) poster.titleZh else poster.title,
                                                            style = tokens.titleMedium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )

                                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                            LiquidGlassPillButton(
                                                                onClick = { onSelectPoster(poster.id) },
                                                                selected = isActive,
                                                                accentTint = Color(0xFF38BDF8),
                                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                                                modifier = Modifier.weight(1f)
                                                            ) {
                                                                Text(
                                                                    text = if (isActive) s.activeCoverBadge else s.setAsCover,
                                                                    style = tokens.labelSmall.copy(color = tokens.textPrimary),
                                                                    modifier = Modifier.align(Alignment.Center)
                                                                )
                                                            }

                                                            if (!poster.isBuiltIn) {
                                                                LiquidGlassPillButton(
                                                                    onClick = { onDeletePoster(poster.id) },
                                                                    accentTint = Color(0xFFF87171),
                                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                                                ) {
                                                                    Text(
                                                                        text = s.deletePoster,
                                                                        style = tokens.labelSmall.copy(color = Color(0xFFFCA5A5))
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            if (rowPosters.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }

                            SettingsTab.SCREENSAVER -> {
                                SectionHeader(s.sectionAerialScene)
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    AerialTheme.entries.forEachIndexed { idx, theme ->
                                        LiquidGlassPillButton(
                                            onClick = { onSetAerialTheme(theme) },
                                            selected = settings.aerialTheme == theme,
                                            accentTint = Color(0xFF38BDF8),
                                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(if (idx == 0) Modifier.focusRequester(rightPaneFocus) else Modifier)
                                        ) {
                                            Column {
                                                Text(s.aerialLabel(theme), style = tokens.titleMedium)
                                                Text(
                                                    "${s.aerialLocation(theme)} · ${s.aerialSubtitle(theme)}",
                                                    style = tokens.labelSmall
                                                )
                                            }
                                        }
                                    }
                                }

                                SectionHeader(s.sectionIdleTimeout)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    listOf(0, 2, 5, 10).forEach { mins ->
                                        ChoicePill(
                                            label = if (mins == 0) s.never else s.minutesLabel(mins),
                                            selected = settings.screensaverIdleMinutes == mins,
                                            onClick = { onSetIdleMinutes(mins) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                SectionHeader(s.sectionScreensaverClock)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    ChoicePill(
                                        label = s.showClockAndInfo,
                                        selected = settings.showScreensaverClock,
                                        onClick = { onSetShowScreensaverClock(true) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ChoicePill(
                                        label = s.aerialOnly,
                                        selected = !settings.showScreensaverClock,
                                        onClick = { onSetShowScreensaverClock(false) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                LiquidGlassPillButton(
                                    onClick = onStartScreensaverNow,
                                    accentTint = Color(0xFF38BDF8),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(s.previewScreensaverNow, style = tokens.titleMedium)
                                }
                            }

                            SettingsTab.PROFILES -> {
                                SectionHeader(s.sectionStartup)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    ChoicePill(
                                        label = s.goDirectlyHome,
                                        selected = !settings.showStartupProfilePicker,
                                        onClick = { onSetStartupProfilePicker(false) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .focusRequester(rightPaneFocus)
                                    )
                                    ChoicePill(
                                        label = s.askProfileStartup,
                                        selected = settings.showStartupProfilePicker,
                                        onClick = { onSetStartupProfilePicker(true) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                SectionHeader(s.sectionSwitchProfile)
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    profiles.forEach { profile ->
                                        ChoicePill(
                                            label = "${profile.name} (${profile.avatarInitials})",
                                            selected = profile.id == activeProfile.id,
                                            onClick = { onSwitchProfile(profile.id) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                SectionHeader(s.sectionCreateProfile)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LiquidGlassSurface(
                                        shape = RoundedCornerShape(16.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box {
                                            if (newProfileName.isEmpty()) {
                                                Text(s.profileNameHint, style = tokens.bodyMedium)
                                            }
                                            BasicTextField(
                                                value = newProfileName,
                                                onValueChange = { newProfileName = it },
                                                textStyle = tokens.titleMedium,
                                                cursorBrush = SolidColor(Color(0xFF7DD3FC)),
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                    LiquidGlassPillButton(
                                        onClick = {
                                            onAddProfile(newProfileName)
                                            newProfileName = ""
                                        },
                                        accentTint = Color(0xFF38BDF8)
                                    ) {
                                        Text(s.add, style = tokens.titleMedium)
                                    }
                                }
                            }

                            SettingsTab.SYSTEM -> {
                                SectionHeader(s.sectionOnlineUpdate)
                                LiquidGlassSurface(
                                    shape = RoundedCornerShape(22.dp),
                                    accentTint = if (updateState is UpdateUiState.Available || updateState is UpdateUiState.ReadyToInstall) {
                                        Color(0xFF38BDF8)
                                    } else null,
                                    contentPadding = PaddingValues(18.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text(
                                            text = s.versionLabel(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                                            style = tokens.titleMedium
                                        )

                                        when (updateState) {
                                            UpdateUiState.Idle -> {
                                                Text(
                                                    text = s.upToDateText(BuildConfig.VERSION_NAME),
                                                    style = tokens.bodyMedium
                                                )
                                                LiquidGlassPillButton(
                                                    onClick = onCheckUpdates,
                                                    accentTint = Color(0xFF38BDF8),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .focusRequester(rightPaneFocus)
                                                ) {
                                                    Text(s.checkForUpdates, style = tokens.titleMedium)
                                                }
                                            }
                                            UpdateUiState.Checking -> {
                                                Text(
                                                    text = s.checkingUpdates,
                                                    style = tokens.bodyMedium
                                                )
                                                LiquidGlassPillButton(
                                                    onClick = {},
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .focusRequester(rightPaneFocus)
                                                ) {
                                                    Text(s.checkingUpdates, style = tokens.titleMedium)
                                                }
                                            }
                                            is UpdateUiState.UpToDate -> {
                                                Text(
                                                    text = s.upToDateText(updateState.currentVersion),
                                                    style = tokens.bodyMedium.copy(color = Color(0xFF6EE7B7))
                                                )
                                                LiquidGlassPillButton(
                                                    onClick = onCheckUpdates,
                                                    accentTint = Color(0xFF38BDF8),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .focusRequester(rightPaneFocus)
                                                ) {
                                                    Text(s.checkForUpdates, style = tokens.titleMedium)
                                                }
                                            }
                                            is UpdateUiState.Available -> {
                                                Text(
                                                    text = s.updateAvailableText(updateState.release.versionName),
                                                    style = tokens.titleMedium.copy(color = Color(0xFF7DD3FC))
                                                )
                                                if (updateState.release.releaseNotes.isNotBlank()) {
                                                    Text(
                                                        text = updateState.release.releaseNotes,
                                                        style = tokens.bodyMedium,
                                                        maxLines = 4,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                LiquidGlassPillButton(
                                                    onClick = { onDownloadUpdate(updateState.release) },
                                                    selected = true,
                                                    accentTint = Color(0xFF38BDF8),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .focusRequester(rightPaneFocus)
                                                ) {
                                                    Text(
                                                        s.downloadAndInstall(updateState.release.versionName),
                                                        style = tokens.titleMedium
                                                    )
                                                }
                                            }
                                            is UpdateUiState.Downloading -> {
                                                Text(
                                                    text = s.downloadingProgress(updateState.percent),
                                                    style = tokens.titleMedium.copy(color = Color(0xFF7DD3FC))
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(8.dp)
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(Color.White.copy(alpha = 0.16f))
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxHeight()
                                                            .fillMaxWidth((updateState.percent / 100f).coerceIn(0f, 1f))
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .background(Color(0xFF38BDF8))
                                                    )
                                                }
                                                LiquidGlassPillButton(
                                                    onClick = onCancelDownload,
                                                    accentTint = Color(0xFFF87171),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .focusRequester(rightPaneFocus)
                                                ) {
                                                    Text(s.cancelDownload, style = tokens.titleMedium)
                                                }
                                            }
                                            is UpdateUiState.ReadyToInstall -> {
                                                Text(
                                                    text = s.updateAvailableText(updateState.release.versionName),
                                                    style = tokens.titleMedium.copy(color = Color(0xFF6EE7B7))
                                                )
                                                LiquidGlassPillButton(
                                                    onClick = { onInstallUpdate(updateState.apkFile) },
                                                    selected = true,
                                                    accentTint = Color(0xFF10B981),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .focusRequester(rightPaneFocus)
                                                ) {
                                                    Text(s.installNow, style = tokens.titleMedium)
                                                }
                                            }
                                            is UpdateUiState.Error -> {
                                                Text(
                                                    text = s.updateCheckFailed(updateState.message),
                                                    style = tokens.bodyMedium.copy(color = Color(0xFFFCA5A5))
                                                )
                                                LiquidGlassPillButton(
                                                    onClick = onCheckUpdates,
                                                    accentTint = Color(0xFF38BDF8),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .focusRequester(rightPaneFocus)
                                                ) {
                                                    Text(s.checkForUpdates, style = tokens.titleMedium)
                                                }
                                            }
                                        }
                                    }
                                }

                                SectionHeader(s.sectionLauncherIntegration)
                                Text(
                                    text = if (systemStatus.isDefaultHomeLauncher) {
                                        s.defaultHomeActiveDesc
                                    } else {
                                        s.defaultHomeInactiveDesc
                                    },
                                    style = tokens.bodyMedium
                                )
                                LiquidGlassPillButton(
                                    onClick = onOpenHomeLauncherSettings,
                                    accentTint = Color(0xFF38BDF8),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(s.chooseDefaultHome, style = tokens.titleMedium)
                                }

                                SectionHeader(s.sectionDeviceStatus)
                                LiquidGlassSurface(
                                    shape = RoundedCornerShape(20.dp),
                                    contentPadding = PaddingValues(16.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            s.networkLabel(s.networkStatusLabel(systemStatus.networkLabel)),
                                            style = tokens.titleMedium
                                        )
                                        Text(
                                            s.storageLabel(systemStatus.storageSummary),
                                            style = tokens.bodyMedium
                                        )
                                    }
                                }

                                LiquidGlassPillButton(
                                    onClick = onOpenAndroidSettings,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(s.openAndroidSettings, style = tokens.titleMedium)
                                }

                                if (hiddenPackages.isNotEmpty()) {
                                    SectionHeader(s.hiddenAppsHeader(hiddenPackages.size))
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        hiddenPackages.forEach { pkg ->
                                            val label = appsByPackage[pkg]?.label ?: pkg
                                            LiquidGlassPillButton(
                                                onClick = { onUnhidePackage(pkg) },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    s.restoreApp(label),
                                                    style = tokens.bodyMedium.copy(color = tokens.textPrimary)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    val tokens = LocalTvOsTokens.current
    Text(
        text = title.uppercase(),
        style = tokens.labelSmall.copy(
            color = Color(0xFF7DD3FC),
            fontWeight = FontWeight.Bold
        )
    )
}

@Composable
private fun ChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTvOsTokens.current
    LiquidGlassPillButton(
        onClick = onClick,
        selected = selected,
        accentTint = if (selected) Color(0xFF38BDF8) else null,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = tokens.titleMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
