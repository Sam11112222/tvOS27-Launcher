package com.tvos27.launcher.state

import android.content.BroadcastReceiver
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.tvos27.launcher.BuildConfig
import com.tvos27.launcher.data.AerialTheme
import com.tvos27.launcher.data.AppArtwork
import com.tvos27.launcher.data.AppCategory
import com.tvos27.launcher.data.AppEntry
import com.tvos27.launcher.data.AppLanguage
import com.tvos27.launcher.data.AppRepository
import com.tvos27.launcher.data.AppUpdater
import com.tvos27.launcher.data.AppearanceMode
import com.tvos27.launcher.data.BuiltinApps
import com.tvos27.launcher.data.GlassIntensity
import com.tvos27.launcher.data.GridLayoutEngine
import com.tvos27.launcher.data.HomeItem
import com.tvos27.launcher.data.IconGridDensity
import com.tvos27.launcher.data.LauncherPrefs
import com.tvos27.launcher.data.LauncherSettings
import com.tvos27.launcher.data.PosterItem
import com.tvos27.launcher.data.PosterRepository
import com.tvos27.launcher.data.ReleaseInfo
import com.tvos27.launcher.data.SystemStatus
import com.tvos27.launcher.data.SystemStatusMonitor
import com.tvos27.launcher.data.TextScaleMode
import com.tvos27.launcher.data.TopShelfActionType
import com.tvos27.launcher.data.TopShelfCard
import com.tvos27.launcher.data.TopShelfStyle
import com.tvos27.launcher.data.TvProfile
import com.tvos27.launcher.data.UpdateUiState
import com.tvos27.launcher.data.UpdateVersionParser
import com.tvos27.launcher.ui.theme.TvOsStrings
import com.tvos27.launcher.ui.theme.resolveStrings
import com.tvos27.launcher.web.PosterWebServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed class ActiveOverlay {
    data object None : ActiveOverlay()
    data object ControlCenter : ActiveOverlay()
    data object Settings : ActiveOverlay()
    data object Search : ActiveOverlay()
    data object ProfilePicker : ActiveOverlay()
    data class FolderModal(val folderId: String) : ActiveOverlay()
    data class ContextMenu(val itemId: String, val parentFolderId: String? = null) : ActiveOverlay()
    data object Screensaver : ActiveOverlay()
}

@Stable
data class LauncherUiState(
    val isLoading: Boolean = true,
    val settings: LauncherSettings = LauncherSettings(),
    val profiles: List<TvProfile> = emptyList(),
    val activeProfileId: String = "profile_primary",
    val appsByPackage: Map<String, AppEntry> = emptyMap(),
    val homeItems: List<HomeItem> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val focusedItemId: String? = null,
    val isTopRowFocused: Boolean = true,
    val isJiggleMode: Boolean = false,
    val activeOverlay: ActiveOverlay = ActiveOverlay.None,
    val systemStatus: SystemStatus = SystemStatus(),
    val sleepTimerRemainingSeconds: Int? = null,
    val ambientPrimaryColor: Color = Color(0xFF1D4ED8),
    val ambientSecondaryColor: Color = Color(0xFF0A1628),
    val posters: List<PosterItem> = emptyList(),
    val activePosterId: String? = null,
    val webServerRunning: Boolean = false,
    val webServerUrls: List<String> = emptyList(),
    val updateState: UpdateUiState = UpdateUiState.Idle,
    val toastMessage: String? = null
) {
    val activePoster: PosterItem?
        get() = posters.firstOrNull { it.id == activePosterId } ?: posters.firstOrNull()
    val activeProfile: TvProfile
        get() = profiles.firstOrNull { it.id == activeProfileId }
            ?: profiles.firstOrNull()
            ?: TvProfile("profile_primary", "Living Room", "LR", 0xFF38BDF8)

    val topRowColumns: Int
        get() = settings.gridDensity.columns

    val topRowItems: List<HomeItem>
        get() = homeItems.take(topRowColumns)

    val libraryItems: List<HomeItem>
        get() = homeItems.drop(topRowColumns)

    val allInstalledApps: List<AppEntry>
        get() = appsByPackage.values.sortedBy { it.label.lowercase() }
}

class LauncherController(context: Context) {

    private val appContext = context.applicationContext
    private val repository = AppRepository(appContext)
    private val posterRepository = PosterRepository(appContext)
    private val updater = AppUpdater(appContext)
    private val prefs = LauncherPrefs(appContext)
    private val statusMonitor = SystemStatusMonitor(appContext)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private var packageReceiver: BroadcastReceiver? = null
    private var posterWebServer: PosterWebServer? = null
    private var updateJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var idleSeconds = 0
    private var slideshowSecondsElapsed = 0
    private var toastJob: Job? = null

    init {
        val initialSettings = prefs.loadSettings()
        val profiles = prefs.loadProfiles()
        val activeProfileId = prefs.loadActiveProfileId()
            .takeIf { id -> profiles.any { it.id == id } }
            ?: profiles.first().id

        val initialPosters = posterRepository.loadAllPosters()
        val initialActivePosterId = posterRepository.getActivePosterId()
            ?.takeIf { id -> initialPosters.any { it.id == id } }
            ?: initialPosters.firstOrNull()?.id

        _uiState.update {
            it.copy(
                settings = initialSettings,
                profiles = profiles,
                activeProfileId = activeProfileId,
                hiddenPackages = prefs.loadHiddenPackages(activeProfileId),
                systemStatus = statusMonitor.snapshot(),
                posters = initialPosters,
                activePosterId = initialActivePosterId,
                activeOverlay = if (initialSettings.showStartupProfilePicker) {
                    ActiveOverlay.ProfilePicker
                } else {
                    ActiveOverlay.None
                }
            )
        }

        packageReceiver = repository.registerPackageChangeReceiver {
            refreshApps()
        }

        refreshApps()
        startTicker()
        scope.launch {
            delay(4000L)
            checkForUpdates(silent = true)
        }
    }

    fun dispose() {
        packageReceiver?.let {
            runCatching { appContext.unregisterReceiver(it) }
        }
        stopWebUploadServer()
        updateJob?.cancel()
        sleepTimerJob?.cancel()
        toastJob?.cancel()
    }

    fun onUserInteraction() {
        idleSeconds = 0
    }

    fun refreshApps() {
        scope.launch {
            val installed = repository.loadInstalledApps()
            val s = strings()
            val builtinSettingsEntry = AppEntry(
                packageName = BuiltinApps.TVOS_SETTINGS,
                activityName = "TvOsSettings",
                label = if (s.isChinese) "tvOS 设置" else "tvOS Settings",
                isTvApp = true,
                isSystemApp = false,
                dominantColor = Color(0xFF475569),
                secondaryColor = Color(0xFF1E293B),
                category = AppCategory.SYSTEM,
                hasBanner = false
            )
            val byPkg = (listOf(builtinSettingsEntry) + installed).associateBy { it.packageName }
            val state = _uiState.value
            val saved = prefs.loadHomeItems(state.activeProfileId)
            val hidden = prefs.loadHiddenPackages(state.activeProfileId)
            val priorityPkgs = listOf(BuiltinApps.TVOS_SETTINGS) + installed
                .filter { it.isTvApp || it.category == AppCategory.MEDIA }
                .map { it.packageName }

            val reconciled = GridLayoutEngine.reconcile(
                savedItems = saved,
                installedPackages = byPkg.keys,
                hiddenPackages = hidden,
                priorityTopPackages = priorityPkgs
            )
            prefs.saveHomeItems(state.activeProfileId, reconciled)

            val firstId = state.focusedItemId
                ?.takeIf { fid -> reconciled.any { it.id == fid } }
                ?: reconciled.firstOrNull()?.id

            val focusedApp = resolvePrimaryApp(reconciled.firstOrNull { it.id == firstId }, byPkg)

            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    appsByPackage = byPkg,
                    homeItems = reconciled,
                    hiddenPackages = hidden,
                    focusedItemId = firstId,
                    ambientPrimaryColor = focusedApp?.dominantColor ?: current.ambientPrimaryColor,
                    ambientSecondaryColor = focusedApp?.secondaryColor ?: current.ambientSecondaryColor
                )
            }
        }
    }

    fun getArtwork(packageName: String): AppArtwork? = repository.getArtwork(packageName)

    fun onItemFocused(item: HomeItem, isTopRow: Boolean) {
        onUserInteraction()
        val app = resolvePrimaryApp(item, _uiState.value.appsByPackage)
        _uiState.update { current ->
            current.copy(
                focusedItemId = item.id,
                isTopRowFocused = isTopRow,
                ambientPrimaryColor = app?.dominantColor ?: current.ambientPrimaryColor,
                ambientSecondaryColor = app?.secondaryColor ?: current.ambientSecondaryColor
            )
        }
    }

    private fun strings(): TvOsStrings = resolveStrings(_uiState.value.settings.language)

    fun buildTopShelfCards(): List<TopShelfCard> {
        val state = _uiState.value
        val s = strings()
        val focusedItem = state.homeItems.firstOrNull { it.id == state.focusedItemId }
            ?: state.topRowItems.firstOrNull()
        val focusedApp = resolvePrimaryApp(focusedItem, state.appsByPackage)

        if (focusedApp != null) {
            val heroCard = TopShelfCard(
                id = "hero_${focusedApp.packageName}",
                title = focusedApp.label,
                subtitle = s.categorySubtitle(focusedApp.category),
                badge = if (focusedApp.isTvApp) s.tvAppBadge else s.topRowBadge,
                primaryColor = focusedApp.dominantColor,
                secondaryColor = focusedApp.secondaryColor,
                targetPackage = focusedApp.packageName,
                actionType = TopShelfActionType.LAUNCH_APP
            )

            val relatedApps = state.topRowItems
                .mapNotNull { resolvePrimaryApp(it, state.appsByPackage) }
                .filter { it.packageName != focusedApp.packageName }
                .take(3)
                .map { app ->
                    TopShelfCard(
                        id = "quick_${app.packageName}",
                        title = app.label,
                        subtitle = s.subtitleContinue(app.label),
                        badge = s.upNextBadge,
                        primaryColor = app.dominantColor,
                        secondaryColor = app.secondaryColor,
                        targetPackage = app.packageName,
                        actionType = TopShelfActionType.LAUNCH_APP
                    )
                }

            val utilityCard = TopShelfCard(
                id = "shelf_aerial",
                title = s.aerialLocation(state.settings.aerialTheme),
                subtitle = s.subtitleAerial(s.aerialSubtitle(state.settings.aerialTheme)),
                badge = s.aerialBadge,
                primaryColor = Color(0xFF0EA5E9),
                secondaryColor = Color(0xFF0B1F3A),
                actionType = TopShelfActionType.START_SCREENSAVER
            )

            return listOf(heroCard) + relatedApps + listOf(utilityCard)
        }

        return listOf(
            TopShelfCard(
                id = "welcome_tvos27",
                title = s.titleWelcomeCc,
                subtitle = s.subtitleWelcomeCc,
                badge = s.systemBadge,
                primaryColor = Color(0xFF38BDF8),
                secondaryColor = Color(0xFF0F172A),
                actionType = TopShelfActionType.OPEN_CONTROL_CENTER
            ),
            TopShelfCard(
                id = "welcome_aerial",
                title = s.aerialLocation(state.settings.aerialTheme),
                subtitle = s.subtitleAerial(s.aerialSubtitle(state.settings.aerialTheme)),
                badge = s.aerialBadge,
                primaryColor = Color(0xFF6366F1),
                secondaryColor = Color(0xFF111827),
                actionType = TopShelfActionType.START_SCREENSAVER
            ),
            TopShelfCard(
                id = "welcome_settings",
                title = s.titleWelcomeSettings,
                subtitle = s.subtitleWelcomeSettings,
                badge = s.settingsBadge,
                primaryColor = Color(0xFF14B8A6),
                secondaryColor = Color(0xFF0F172A),
                actionType = TopShelfActionType.OPEN_SETTINGS
            )
        )
    }

    fun launchItem(item: HomeItem) {
        onUserInteraction()
        if (_uiState.value.isJiggleMode) {
            openContextMenu(item.id)
            return
        }
        when (item) {
            is HomeItem.App -> launchPackage(item.packageName)
            is HomeItem.Folder -> _uiState.update { it.copy(activeOverlay = ActiveOverlay.FolderModal(item.id)) }
        }
    }

    fun launchPackage(packageName: String) {
        onUserInteraction()
        if (packageName == BuiltinApps.TVOS_SETTINGS) {
            openOverlay(ActiveOverlay.Settings)
            return
        }
        val ok = repository.launchApp(packageName)
        if (!ok) {
            showToast(strings().toastUnableLaunch(packageName))
        }
    }

    fun executeTopShelfCard(card: TopShelfCard) {
        onUserInteraction()
        when (card.actionType) {
            TopShelfActionType.LAUNCH_APP -> card.targetPackage?.let(::launchPackage)
            TopShelfActionType.OPEN_SETTINGS -> openOverlay(ActiveOverlay.Settings)
            TopShelfActionType.OPEN_CONTROL_CENTER -> openOverlay(ActiveOverlay.ControlCenter)
            TopShelfActionType.START_SCREENSAVER -> openOverlay(ActiveOverlay.Screensaver)
            TopShelfActionType.OPEN_SEARCH -> openOverlay(ActiveOverlay.Search)
        }
    }

    fun openOverlay(overlay: ActiveOverlay) {
        onUserInteraction()
        _uiState.update { it.copy(activeOverlay = overlay) }
    }

    fun openContextMenu(itemId: String, parentFolderId: String? = null) {
        onUserInteraction()
        _uiState.update {
            it.copy(activeOverlay = ActiveOverlay.ContextMenu(itemId, parentFolderId))
        }
    }

    fun closeOverlay() {
        onUserInteraction()
        _uiState.update { it.copy(activeOverlay = ActiveOverlay.None) }
    }

    fun handleBackPressed(): Boolean {
        onUserInteraction()
        val state = _uiState.value
        if (state.activeOverlay != ActiveOverlay.None) {
            val nextOverlay = when (val current = state.activeOverlay) {
                is ActiveOverlay.ContextMenu ->
                    if (current.parentFolderId != null) ActiveOverlay.FolderModal(current.parentFolderId)
                    else ActiveOverlay.None
                else -> ActiveOverlay.None
            }
            _uiState.update { it.copy(activeOverlay = nextOverlay) }
            return true
        }
        if (state.isJiggleMode) {
            _uiState.update { it.copy(isJiggleMode = false) }
            return true
        }
        return false
    }

    fun setJiggleMode(enabled: Boolean) {
        onUserInteraction()
        _uiState.update { it.copy(isJiggleMode = enabled) }
    }

    fun moveItem(itemId: String, delta: Int) {
        val state = _uiState.value
        val updated = GridLayoutEngine.moveItem(state.homeItems, itemId, delta)
        persistHomeItems(updated)
    }

    fun pinToTopRow(itemId: String) {
        val state = _uiState.value
        val updated = GridLayoutEngine.pinToTopRow(state.homeItems, itemId)
        persistHomeItems(updated)
        showToast(strings().toastPinnedTop)
    }

    fun createFolderWithNext(sourcePackage: String, targetPackage: String, folderName: String) {
        val folderId = "folder_${UUID.randomUUID().toString().take(8)}"
        val updated = GridLayoutEngine.createFolderWith(
            items = _uiState.value.homeItems,
            sourcePackage = sourcePackage,
            targetPackage = targetPackage,
            folderId = folderId,
            folderName = folderName
        )
        persistHomeItems(updated)
        _uiState.update { it.copy(activeOverlay = ActiveOverlay.None) }
        showToast(strings().toastCreatedFolder(folderName))
    }

    fun addAppToFolder(appPackage: String, folderId: String) {
        val updated = GridLayoutEngine.addAppToFolder(_uiState.value.homeItems, appPackage, folderId)
        persistHomeItems(updated)
        _uiState.update { it.copy(activeOverlay = ActiveOverlay.None) }
    }

    fun removeAppFromFolder(appPackage: String, folderId: String) {
        val updated = GridLayoutEngine.removeAppFromFolder(_uiState.value.homeItems, appPackage, folderId)
        persistHomeItems(updated)
        val folderStillExists = updated.any { it is HomeItem.Folder && it.id == folderId }
        _uiState.update {
            it.copy(
                activeOverlay = if (folderStillExists) ActiveOverlay.FolderModal(folderId) else ActiveOverlay.None
            )
        }
    }

    fun renameFolder(folderId: String, newName: String) {
        val updated = GridLayoutEngine.renameFolder(_uiState.value.homeItems, folderId, newName)
        persistHomeItems(updated)
    }

    fun hidePackage(packageName: String) {
        val state = _uiState.value
        val newHidden = state.hiddenPackages + packageName
        prefs.saveHiddenPackages(state.activeProfileId, newHidden)
        _uiState.update { it.copy(hiddenPackages = newHidden, activeOverlay = ActiveOverlay.None) }
        refreshApps()
        showToast(strings().toastAppHidden)
    }

    fun unhidePackage(packageName: String) {
        val state = _uiState.value
        val newHidden = state.hiddenPackages - packageName
        prefs.saveHiddenPackages(state.activeProfileId, newHidden)
        _uiState.update { it.copy(hiddenPackages = newHidden) }
        refreshApps()
    }

    fun openAppInfo(packageName: String) = repository.openAppInfo(packageName)

    fun uninstallApp(packageName: String) = repository.uninstallApp(packageName)

    fun openSystemSettings() = repository.openSystemSettings()

    fun openWifiSettings() = repository.openWifiSettings()

    fun openBluetoothSettings() = repository.openBluetoothSettings()

    fun openHomeLauncherSettings() = repository.openHomeLauncherSettings()

    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        onUserInteraction()
        val updated = transform(_uiState.value.settings)
        prefs.saveSettings(updated)
        _uiState.update { it.copy(settings = updated) }
    }

    fun setLanguage(language: AppLanguage) {
        updateSettings { it.copy(language = language) }
        refreshApps()
    }
    fun setAppearanceMode(mode: AppearanceMode) = updateSettings { it.copy(appearanceMode = mode) }
    fun setGridDensity(density: IconGridDensity) = updateSettings { it.copy(gridDensity = density) }
    fun setTextScaleMode(mode: TextScaleMode) = updateSettings { it.copy(textScaleMode = mode) }
    fun setGlassIntensity(intensity: GlassIntensity) = updateSettings { it.copy(glassIntensity = intensity) }
    fun setTopShelfStyle(style: TopShelfStyle) = updateSettings { it.copy(topShelfStyle = style) }
    fun setAerialTheme(theme: AerialTheme) = updateSettings { it.copy(aerialTheme = theme) }
    fun setScreensaverIdleMinutes(minutes: Int) = updateSettings { it.copy(screensaverIdleMinutes = minutes) }
    fun setPosterSlideshowSeconds(seconds: Int) = updateSettings { it.copy(posterSlideshowSeconds = seconds) }
    fun setShowScreensaverClock(show: Boolean) = updateSettings { it.copy(showScreensaverClock = show) }
    fun setStartupProfilePicker(show: Boolean) = updateSettings { it.copy(showStartupProfilePicker = show) }

    fun getPosterBitmap(poster: PosterItem): ImageBitmap? = posterRepository.getPosterBitmap(poster)

    fun refreshPosters() {
        val all = posterRepository.loadAllPosters()
        val activeId = posterRepository.getActivePosterId()
            ?.takeIf { id -> all.any { it.id == id } }
            ?: all.firstOrNull()?.id
        _uiState.update { it.copy(posters = all, activePosterId = activeId) }
    }

    fun selectPoster(posterId: String) {
        onUserInteraction()
        slideshowSecondsElapsed = 0
        posterRepository.setActivePosterId(posterId)
        _uiState.update { it.copy(activePosterId = posterId) }
    }

    fun nextPoster() {
        val list = _uiState.value.posters
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == _uiState.value.activePosterId }
        val next = list[(idx + 1) % list.size]
        selectPoster(next.id)
    }

    fun prevPoster() {
        val list = _uiState.value.posters
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == _uiState.value.activePosterId }.coerceAtLeast(0)
        val prev = list[(idx - 1 + list.size) % list.size]
        selectPoster(prev.id)
    }

    fun importPosterFromUri(uri: Uri) {
        scope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val added = posterRepository.addPosterFromUri(uri)
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                if (added != null) {
                    refreshPosters()
                    showToast(if (strings().isChinese) "海报已上传并设为当前封面" else "Poster uploaded & activated")
                } else {
                    showToast(if (strings().isChinese) "读取图片失败" else "Failed to load image")
                }
            }
        }
    }

    fun deleteCustomPoster(id: String) {
        if (posterRepository.deleteCustomPoster(id)) {
            refreshPosters()
            showToast(if (strings().isChinese) "已删除自定义海报" else "Custom poster deleted")
        }
    }

    fun startWebUploadServer() {
        if (posterWebServer != null) return
        var startedPort = 8088
        var server: PosterWebServer? = null
        for (port in 8088..8095) {
            val candidate = PosterWebServer(
                posterRepository = posterRepository,
                onPostersChanged = {
                    scope.launch {
                        refreshPosters()
                        showToast(if (strings().isChinese) "网页上传成功，海报已更新" else "Poster updated via Web")
                    }
                },
                port = port
            )
            val ok = runCatching { candidate.start(5000, false) }.isSuccess
            if (ok) {
                server = candidate
                startedPort = port
                break
            } else {
                runCatching { candidate.stop() }
            }
        }
        if (server != null) {
            posterWebServer = server
            val ips = PosterWebServer.getLocalIpv4Addresses()
            val urls = if (ips.isEmpty()) {
                listOf("http://127.0.0.1:$startedPort")
            } else {
                ips.map { "http://$it:$startedPort" }
            }
            _uiState.update { it.copy(webServerRunning = true, webServerUrls = urls) }
        } else {
            showToast(if (strings().isChinese) "启动网页服务失败" else "Unable to start upload server")
        }
    }

    fun stopWebUploadServer() {
        runCatching { posterWebServer?.stop() }
        posterWebServer = null
        _uiState.update { it.copy(webServerRunning = false, webServerUrls = emptyList()) }
    }

    fun toggleWebUploadServer() {
        if (_uiState.value.webServerRunning) stopWebUploadServer() else startWebUploadServer()
    }

    fun checkForUpdates(silent: Boolean = false) {
        if (_uiState.value.updateState is UpdateUiState.Downloading) return
        if (!silent) {
            _uiState.update { it.copy(updateState = UpdateUiState.Checking) }
        }
        scope.launch {
            val result = updater.fetchLatestRelease()
            result.onSuccess { release ->
                val current = BuildConfig.VERSION_NAME
                if (release != null && UpdateVersionParser.isNewerVersion(current, release.versionName)) {
                    _uiState.update { it.copy(updateState = UpdateUiState.Available(release)) }
                    if (silent) {
                        showToast(strings().updateFoundToast(release.versionName))
                    }
                } else {
                    _uiState.update {
                        if (silent) it
                        else it.copy(updateState = UpdateUiState.UpToDate(current))
                    }
                }
            }.onFailure { err ->
                if (!silent) {
                    _uiState.update {
                        it.copy(updateState = UpdateUiState.Error(err.message ?: "Network error"))
                    }
                }
            }
        }
    }

    fun downloadAndInstallUpdate(release: ReleaseInfo) {
        updateJob?.cancel()
        _uiState.update {
            it.copy(updateState = UpdateUiState.Downloading(release, 0, 0L, release.apkSizeBytes))
        }
        updateJob = scope.launch {
            val res = updater.downloadApk(release) { pct, downloaded, total ->
                _uiState.update {
                    it.copy(updateState = UpdateUiState.Downloading(release, pct, downloaded, total))
                }
            }
            res.onSuccess { file ->
                _uiState.update { it.copy(updateState = UpdateUiState.ReadyToInstall(release, file)) }
                installDownloadedUpdate(file)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(updateState = UpdateUiState.Error(err.message ?: "Download failed"))
                }
            }
        }
    }

    fun cancelUpdateDownload() {
        val current = _uiState.value.updateState
        updateJob?.cancel()
        if (current is UpdateUiState.Downloading) {
            _uiState.update { it.copy(updateState = UpdateUiState.Available(current.release)) }
        }
    }

    fun installDownloadedUpdate(apkFile: java.io.File) {
        if (!updater.canRequestPackageInstalls()) {
            showToast(strings().grantInstallPermissionToast)
            updater.openInstallPermissionSettings()
            return
        }
        if (!updater.launchApkInstaller(apkFile)) {
            showToast(strings().updateCheckFailed("Installer launch failed"))
        }
    }

    fun switchProfile(profileId: String) {
        onUserInteraction()
        prefs.saveActiveProfileId(profileId)
        _uiState.update {
            it.copy(
                activeProfileId = profileId,
                hiddenPackages = prefs.loadHiddenPackages(profileId),
                activeOverlay = ActiveOverlay.None
            )
        }
        refreshApps()
        val name = _uiState.value.profiles.firstOrNull { it.id == profileId }?.name ?: ""
        showToast(strings().toastSwitchedProfile(name))
    }

    fun addProfile(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val initials = clean.split(" ").filter { it.isNotEmpty() }.take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { clean.take(2).uppercase() }
        val palette = listOf(0xFF38BDF8L, 0xFFA78BFAL, 0xFF34D399L, 0xFFFB7185L, 0xFFFBBF24L)
        val existing = _uiState.value.profiles
        val newProfile = TvProfile(
            id = "profile_${UUID.randomUUID().toString().take(8)}",
            name = clean,
            avatarInitials = initials,
            accentColorHex = palette[existing.size % palette.size]
        )
        val updated = existing + newProfile
        prefs.saveProfiles(updated)
        _uiState.update { it.copy(profiles = updated) }
        switchProfile(newProfile.id)
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        onUserInteraction()
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _uiState.update { it.copy(sleepTimerRemainingSeconds = null) }
            showToast(strings().toastSleepOff)
            return
        }
        val totalSeconds = minutes * 60
        _uiState.update { it.copy(sleepTimerRemainingSeconds = totalSeconds) }
        showToast(strings().toastSleepSet(minutes))
        sleepTimerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _uiState.update { it.copy(sleepTimerRemainingSeconds = remaining) }
            }
            _uiState.update {
                it.copy(
                    sleepTimerRemainingSeconds = null,
                    activeOverlay = ActiveOverlay.Screensaver
                )
            }
        }
    }

    fun setMediaVolume(percent: Int) {
        statusMonitor.setMediaVolumePercent(percent)
        refreshSystemStatus()
    }

    fun adjustVolume(delta: Int) {
        statusMonitor.adjustVolumeByStep(delta)
        refreshSystemStatus()
    }

    fun toggleMute() {
        statusMonitor.toggleMute()
        refreshSystemStatus()
    }

    fun refreshSystemStatus() {
        _uiState.update { it.copy(systemStatus = statusMonitor.snapshot()) }
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = scope.launch {
            delay(2800L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    private fun persistHomeItems(items: List<HomeItem>) {
        val state = _uiState.value
        prefs.saveHomeItems(state.activeProfileId, items)
        _uiState.update { it.copy(homeItems = items) }
    }

    private fun resolvePrimaryApp(item: HomeItem?, map: Map<String, AppEntry>): AppEntry? {
        return when (item) {
            is HomeItem.App -> map[item.packageName]
            is HomeItem.Folder -> item.appPackages.firstNotNullOfOrNull { map[it] }
            null -> null
        }
    }

    private fun startTicker() {
        scope.launch {
            while (true) {
                delay(1000L)
                idleSeconds++
                slideshowSecondsElapsed++
                val state = _uiState.value
                val slideSec = state.settings.posterSlideshowSeconds
                if (slideSec > 0 &&
                    state.activeOverlay == ActiveOverlay.None &&
                    state.posters.size > 1 &&
                    slideshowSecondsElapsed >= slideSec
                ) {
                    slideshowSecondsElapsed = 0
                    val idx = state.posters.indexOfFirst { it.id == state.activePosterId }
                    val next = state.posters[(idx + 1) % state.posters.size]
                    posterRepository.setActivePosterId(next.id)
                    _uiState.update { it.copy(activePosterId = next.id) }
                }
                val idleLimitMin = state.settings.screensaverIdleMinutes
                if (idleLimitMin > 0 &&
                    state.activeOverlay == ActiveOverlay.None &&
                    idleSeconds >= idleLimitMin * 60
                ) {
                    _uiState.update { it.copy(activeOverlay = ActiveOverlay.Screensaver) }
                }
                if (idleSeconds % 10 == 0) {
                    refreshSystemStatus()
                }
            }
        }
    }
}
