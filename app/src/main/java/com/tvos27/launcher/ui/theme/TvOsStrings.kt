package com.tvos27.launcher.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import com.tvos27.launcher.data.AerialTheme
import com.tvos27.launcher.data.AppCategory
import com.tvos27.launcher.data.AppLanguage
import com.tvos27.launcher.data.AppearanceMode
import com.tvos27.launcher.data.GlassIntensity
import com.tvos27.launcher.data.IconGridDensity
import com.tvos27.launcher.data.TextScaleMode
import com.tvos27.launcher.data.TopShelfStyle
import java.util.Locale

@Immutable
data class TvOsStrings(
    val isChinese: Boolean,
    val loadingHome: String,
    val doneEditing: String,
    val setAsDefaultHome: String,
    val allApps: String,
    val holdOkOrMenuHint: String,
    val open: String,
    val moreDetails: String,
    val topRowBadge: String,
    val tvAppBadge: String,
    val upNextBadge: String,
    val aerialBadge: String,
    val systemBadge: String,
    val settingsBadge: String,
    val welcomeBack: (String) -> String,
    val subtitleMedia: String,
    val subtitleGaming: String,
    val subtitleSystem: String,
    val subtitleUtility: String,
    val subtitleContinue: (String) -> String,
    val subtitleAerial: (String) -> String,
    val subtitleWelcomeCc: String,
    val subtitleWelcomeSettings: String,
    val titleWelcomeCc: String,
    val titleWelcomeSettings: String,
    // Control Center
    val controlCenter: String,
    val profilesTitle: String,
    val audioOutput: String,
    val muted: String,
    val audioDevices: String,
    val pairSpeakers: String,
    val connected: String,
    val offline: String,
    val openWifi: String,
    val sleepTimer: String,
    val off: String,
    val minShort: (Int) -> String,
    val hourShort: (Int) -> String,
    val aerial: String,
    val settings: String,
    val editHome: String,
    val active: String,
    val switchAction: String,
    // Context Menu
    val openApp: String,
    val openFolder: String,
    val moveOutOfFolder: String,
    val moveLeft: String,
    val moveRight: String,
    val pinToTopRow: String,
    val enterEditMode: String,
    val exitEditMode: String,
    val newFolderWith: (String) -> String,
    val addToFolder: (String) -> String,
    val hideFromHome: String,
    val appInfo: String,
    val uninstallApp: String,
    val cancel: String,
    val defaultMediaFolderName: String,
    // Folder Modal
    val rename: String,
    val save: String,
    val close: String,
    val folderTip: String,
    // Search
    val searchPlaceholder: String,
    val appsCount: (Int) -> String,
    // Profile Picker
    val whosWatching: String,
    // Settings
    val settingsSubtitle: String,
    val backToHome: String,
    val tabAppearance: String,
    val tabTopShelf: String,
    val tabScreensaver: String,
    val tabProfiles: String,
    val tabSystem: String,
    val sectionLanguage: String,
    val sectionThemeMode: String,
    val sectionGridSize: String,
    val sectionDynamicText: String,
    val sectionGlassMaterial: String,
    val sectionTopShelfLayout: String,
    val topShelfHint: String,
    val tabPostersUpload: String,
    val sectionWebUpload: String,
    val webUploadDesc: String,
    val startWebUploadServer: String,
    val stopWebUploadServer: String,
    val uploadFromDevice: String,
    val sectionPosterSlideshow: String,
    val secondsLabel: (Int) -> String,
    val sectionPosterLibrary: String,
    val activeCoverBadge: String,
    val setAsCover: String,
    val deletePoster: String,
    val sectionAerialScene: String,
    val sectionIdleTimeout: String,
    val never: String,
    val minutesLabel: (Int) -> String,
    val sectionScreensaverClock: String,
    val showClockAndInfo: String,
    val aerialOnly: String,
    val previewScreensaverNow: String,
    val sectionStartup: String,
    val goDirectlyHome: String,
    val askProfileStartup: String,
    val sectionSwitchProfile: String,
    val sectionCreateProfile: String,
    val profileNameHint: String,
    val add: String,
    val sectionLauncherIntegration: String,
    val defaultHomeActiveDesc: String,
    val defaultHomeInactiveDesc: String,
    val chooseDefaultHome: String,
    val sectionDeviceStatus: String,
    val sectionOnlineUpdate: String,
    val checkForUpdates: String,
    val checkingUpdates: String,
    val upToDateText: (String) -> String,
    val updateAvailableText: (String) -> String,
    val downloadAndInstall: (String) -> String,
    val downloadingProgress: (Int) -> String,
    val cancelDownload: String,
    val installNow: String,
    val grantInstallPermissionToast: String,
    val updateFoundToast: (String) -> String,
    val updateCheckFailed: (String) -> String,
    val versionLabel: (String, Int) -> String,
    val networkLabel: (String) -> String,
    val storageLabel: (String) -> String,
    val openAndroidSettings: String,
    val hiddenAppsHeader: (Int) -> String,
    val restoreApp: (String) -> String,
    // Toasts
    val toastUnableLaunch: (String) -> String,
    val toastPinnedTop: String,
    val toastCreatedFolder: (String) -> String,
    val toastAppHidden: String,
    val toastSwitchedProfile: (String) -> String,
    val toastSleepOff: String,
    val toastSleepSet: (Int) -> String
) {
    fun languageLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.AUTO -> if (isChinese) "跟随系统" else "Follow System"
        AppLanguage.ZH_CN -> "简体中文"
        AppLanguage.EN -> "English"
    }

    fun appearanceLabel(mode: AppearanceMode): String = when (mode) {
        AppearanceMode.AUTO_AMBIENT -> if (isChinese) "自动随动" else "Automatic"
        AppearanceMode.DARK -> if (isChinese) "深色" else "Dark"
        AppearanceMode.LIGHT -> if (isChinese) "浅色" else "Light"
    }

    fun gridDensityLabel(density: IconGridDensity): String = when (density) {
        IconGridDensity.STANDARD_6 -> if (isChinese) "标准（每行 6 个）" else "Default (6 per row)"
        IconGridDensity.LARGE_5 -> if (isChinese) "大图标（每行 5 个）" else "Large (5 per row)"
    }

    fun textScaleLabel(mode: TextScaleMode): String = when (mode) {
        TextScaleMode.STANDARD -> if (isChinese) "标准" else "Standard"
        TextScaleMode.LARGE -> if (isChinese) "大号" else "Large"
        TextScaleMode.EXTRA_LARGE -> if (isChinese) "超大号" else "Extra Large"
    }

    fun glassLabel(intensity: GlassIntensity): String = when (intensity) {
        GlassIntensity.LIQUID_GLASS -> if (isChinese) "液态玻璃（Liquid Glass）" else "Liquid Glass"
        GlassIntensity.REDUCE_TRANSPARENCY -> if (isChinese) "降低透明度" else "Reduce Transparency"
        GlassIntensity.INCREASE_CONTRAST -> if (isChinese) "增强对比度" else "Increase Contrast"
    }

    fun glassDescription(intensity: GlassIntensity): String = when (intensity) {
        GlassIntensity.LIQUID_GLASS -> if (isChinese) "完整光学折射、实时弥散模糊与高光边缘" else intensity.description
        GlassIntensity.REDUCE_TRANSPARENCY -> if (isChinese) "更高密度的磨砂玻璃，减少动态背景干扰" else intensity.description
        GlassIntensity.INCREASE_CONTRAST -> if (isChinese) "锐利清晰的边框与最高文字对比度" else intensity.description
    }

    fun topShelfLabel(style: TopShelfStyle): String = when (style) {
        TopShelfStyle.CINEMATIC_SHOWCASE -> if (isChinese) "影院级巨幕预览" else "Cinematic Showcase"
        TopShelfStyle.QUICK_LAUNCH -> if (isChinese) "快捷横向卡片" else "Quick Launch"
        TopShelfStyle.MINIMAL -> if (isChinese) "极简时钟欢迎栏" else "Minimal Clock"
    }

    fun aerialLabel(theme: AerialTheme): String = when (theme) {
        AerialTheme.EARTH_HORIZON -> if (isChinese) "地球地平线" else theme.label
        AerialTheme.MIDNIGHT_AURORA -> if (isChinese) "午夜极光" else theme.label
        AerialTheme.DEEP_OCEAN -> if (isChinese) "深海微光" else theme.label
        AerialTheme.SOLAR_MIST -> if (isChinese) "高山晨雾" else theme.label
    }

    fun aerialLocation(theme: AerialTheme): String = when (theme) {
        AerialTheme.EARTH_HORIZON -> if (isChinese) "近地轨道" else theme.locationTitle
        AerialTheme.MIDNIGHT_AURORA -> if (isChinese) "挪威 · 特罗姆瑟" else theme.locationTitle
        AerialTheme.DEEP_OCEAN -> if (isChinese) "蒙特雷海底峡谷" else theme.locationTitle
        AerialTheme.SOLAR_MIST -> if (isChinese) "意大利 · 多洛米蒂" else theme.locationTitle
    }

    fun aerialSubtitle(theme: AerialTheme): String = when (theme) {
        AerialTheme.EARTH_HORIZON -> if (isChinese) "太平洋晨昏线 · 410 千米" else theme.subtitle
        AerialTheme.MIDNIGHT_AURORA -> if (isChinese) "太阳风极光 · 北纬 69.6°" else theme.subtitle
        AerialTheme.DEEP_OCEAN -> if (isChinese) "生物荧光洋流 · 水下 1,200 米" else theme.subtitle
        AerialTheme.SOLAR_MIST -> if (isChinese) "阿尔卑斯破晓 · 海拔 2,840 米" else theme.subtitle
    }

    fun categorySubtitle(category: AppCategory): String = when (category) {
        AppCategory.MEDIA -> subtitleMedia
        AppCategory.GAMING -> subtitleGaming
        AppCategory.SYSTEM -> subtitleSystem
        AppCategory.UTILITIES -> subtitleUtility
    }

    fun networkStatusLabel(rawLabel: String): String {
        if (!isChinese) return rawLabel
        return when (rawLabel) {
            "Offline" -> "未连接"
            "Ethernet" -> "有线网络"
            "Wi-Fi" -> "无线局域网"
            "Cellular" -> "移动网络"
            "Connected" -> "已连接"
            else -> rawLabel
        }
    }
}

val ChineseStrings = TvOsStrings(
    isChinese = true,
    loadingHome = "正在载入 tvOS 27 桌面…",
    doneEditing = "完成编辑",
    setAsDefaultHome = "设为系统默认桌面",
    allApps = "全部应用",
    holdOkOrMenuHint = "长按确认键或按菜单键可整理应用",
    open = "打开",
    moreDetails = "更多操作",
    topRowBadge = "置顶行",
    tvAppBadge = "电视应用",
    upNextBadge = "继续观看",
    aerialBadge = "航拍屏保",
    systemBadge = "系统",
    settingsBadge = "设置",
    welcomeBack = { "欢迎回来，$it" },
    subtitleMedia = "大屏影音就绪 · 点击立即进入",
    subtitleGaming = "客厅主机级体验 · 立即启动",
    subtitleSystem = "电视系统组件与设备偏好设置",
    subtitleUtility = "已安装应用 · 快速继续",
    subtitleContinue = { "在 $it 中继续" },
    subtitleAerial = { "空中航拍屏保 · $it" },
    subtitleWelcomeCc = "按控制中心管理睡眠定时、音量与多用户切换",
    subtitleWelcomeSettings = "自定义每行 5/6 图标、动态字体与液态玻璃效果",
    titleWelcomeCc = "tvOS 27 液态玻璃控制中心",
    titleWelcomeSettings = "外观与主屏幕设置",
    controlCenter = "控制中心",
    profilesTitle = "用户资料",
    audioOutput = "音频输出",
    muted = "已静音",
    audioDevices = "蓝牙音频",
    pairSpeakers = "配对音箱与耳机",
    connected = "已连接",
    offline = "未连接",
    openWifi = "打开网络设置",
    sleepTimer = "睡眠定时",
    off = "关闭",
    minShort = { "${it}分钟" },
    hourShort = { "${it}小时" },
    aerial = "屏保",
    settings = "设置",
    editHome = "编辑桌面",
    active = "当前使用",
    switchAction = "点击切换",
    openApp = "打开应用",
    openFolder = "打开文件夹",
    moveOutOfFolder = "移出文件夹",
    moveLeft = "向左移动",
    moveRight = "向右移动",
    pinToTopRow = "固定到顶部推荐行",
    enterEditMode = "编辑主屏幕（抖动模式）",
    exitEditMode = "退出编辑模式",
    newFolderWith = { "与「$it」合并为文件夹" },
    addToFolder = { "添加到「$it」" },
    hideFromHome = "从主屏幕隐藏",
    appInfo = "应用详情",
    uninstallApp = "卸载应用",
    cancel = "取消",
    defaultMediaFolderName = "影音娱乐",
    rename = "重命名",
    save = "保存",
    close = "关闭",
    folderTip = "提示：长按确认键或按遥控器菜单键可将应用移出文件夹。",
    searchPlaceholder = "搜索已安装的电视应用或包名…",
    appsCount = { "共 $it 个应用" },
    whosWatching = "谁在观看？",
    settingsSubtitle = "tvOS 27 桌面系统偏好",
    backToHome = "返回主屏幕",
    tabAppearance = "外观与液态玻璃",
    tabTopShelf = "顶部推荐栏",
    tabScreensaver = "空中航拍屏保",
    tabProfiles = "用户资料",
    tabSystem = "系统与默认桌面",
    sectionLanguage = "界面语言 (Language)",
    sectionThemeMode = "外观模式",
    sectionGridSize = "主屏幕图标布局",
    sectionDynamicText = "动态字体大小 (tvOS 27)",
    sectionGlassMaterial = "液态玻璃材质与辅助功能",
    sectionTopShelfLayout = "顶部推荐栏样式",
    topShelfHint = "第一行（Dock）中的应用与顶部巨幕海报共同构成 tvOS 27 主视觉。",
    tabPostersUpload = "顶部海报与上传",
    sectionWebUpload = "内置网页无线上传 (Wi-Fi)",
    webUploadDesc = "手机或电脑连接同一局域网，浏览器打开下方网址即可上传海报并实时更新电视封面：",
    startWebUploadServer = "开启网页上传服务",
    stopWebUploadServer = "停止网页上传服务",
    uploadFromDevice = "从本机 / U盘选择图片",
    sectionPosterSlideshow = "海报自动轮播间隔",
    secondsLabel = { "${it} 秒" },
    sectionPosterLibrary = "海报库（预载与自定义）",
    activeCoverBadge = "当前封面",
    setAsCover = "设为封面",
    deletePoster = "删除",
    sectionAerialScene = "航拍场景主题",
    sectionIdleTimeout = "无操作自动进入屏保",
    never = "从不",
    minutesLabel = { "$it 分钟" },
    sectionScreensaverClock = "液态玻璃时钟浮层",
    showClockAndInfo = "显示时间与地点信息",
    aerialOnly = "仅显示航拍画面",
    previewScreensaverNow = "立即预览空中航拍屏保",
    sectionStartup = "开机启动体验",
    goDirectlyHome = "直接进入主屏幕",
    askProfileStartup = "启动时询问用户",
    sectionSwitchProfile = "切换当前用户",
    sectionCreateProfile = "新建用户资料",
    profileNameHint = "输入名称（例如：客厅、儿童）",
    add = "添加",
    sectionLauncherIntegration = "系统默认桌面设置",
    defaultHomeActiveDesc = "「tvOS 27 桌面」已是当前电视默认主屏幕，按遥控器 Home 键将直接返回本桌面。",
    defaultHomeInactiveDesc = "将「tvOS 27 桌面」设为默认主屏幕，即可替代系统自带桌面。",
    chooseDefaultHome = "选择系统默认主屏幕应用",
    sectionDeviceStatus = "设备运行状态",
    sectionOnlineUpdate = "在线更新 (GitHub Releases)",
    checkForUpdates = "检查在线更新",
    checkingUpdates = "正在检查 GitHub 最新版本…",
    upToDateText = { "当前已是最新版本（v$it）" },
    updateAvailableText = { "发现新版本：v$it" },
    downloadAndInstall = { "下载并安装 v$it" },
    downloadingProgress = { "正在下载更新包：$it%" },
    cancelDownload = "取消下载",
    installNow = "立即安装更新",
    grantInstallPermissionToast = "请在系统设置中允许安装未知来源应用，完成后返回点击「立即安装更新」",
    updateFoundToast = { "发现新版本 v$it，可前往 tvOS 设置 → 系统与默认桌面更新" },
    updateCheckFailed = { "检查/下载失败：$it" },
    versionLabel = { name, code -> "桌面版本：v$name (Build $code)" },
    networkLabel = { "网络连接：$it" },
    storageLabel = { "存储空间：$it" },
    openAndroidSettings = "打开 Android 系统设置",
    hiddenAppsHeader = { "已隐藏的应用（$it）" },
    restoreApp = { "恢复显示「$it」" },
    toastUnableLaunch = { "无法启动 $it" },
    toastPinnedTop = "已固定到顶部推荐行",
    toastCreatedFolder = { "已创建文件夹「$it」" },
    toastAppHidden = "已隐藏应用（可在设置中恢复）",
    toastSwitchedProfile = { "已切换至「$it」" },
    toastSleepOff = "睡眠定时已关闭",
    toastSleepSet = { "睡眠定时已设为 $it 分钟" }
)

val EnglishStrings = TvOsStrings(
    isChinese = false,
    loadingHome = "Loading tvOS 27 Home…",
    doneEditing = "Done Editing",
    setAsDefaultHome = "Set as System Home",
    allApps = "All Apps",
    holdOkOrMenuHint = "Hold OK or Press Menu for Options",
    open = "Open",
    moreDetails = "Options",
    topRowBadge = "TOP ROW",
    tvAppBadge = "TV APP",
    upNextBadge = "UP NEXT",
    aerialBadge = "AERIAL",
    systemBadge = "SYSTEM",
    settingsBadge = "SETTINGS",
    welcomeBack = { "Welcome back, $it" },
    subtitleMedia = "Ready to stream · Top Shelf Preview",
    subtitleGaming = "Game Ready · Launch on Big Screen",
    subtitleSystem = "System Experience & Device Control",
    subtitleUtility = "Installed Application · Quick Resume",
    subtitleContinue = { "Continue in $it" },
    subtitleAerial = { "Aerial Screensaver · $it" },
    subtitleWelcomeCc = "Open Control Center for Sleep Timer, Audio & Profiles",
    subtitleWelcomeSettings = "Customize 5 or 6 apps per row, Dynamic Text & Liquid Glass",
    titleWelcomeCc = "tvOS 27 Liquid Glass",
    titleWelcomeSettings = "Appearance & Grid Settings",
    controlCenter = "Control Center",
    profilesTitle = "PROFILES",
    audioOutput = "AUDIO OUTPUT",
    muted = "Muted",
    audioDevices = "Audio Devices",
    pairSpeakers = "Pair Speakers",
    connected = "Connected",
    offline = "Offline",
    openWifi = "Open Wi-Fi",
    sleepTimer = "SLEEP TIMER",
    off = "Off",
    minShort = { "${it}m" },
    hourShort = { "${it}h" },
    aerial = "Aerial",
    settings = "Settings",
    editHome = "Edit Home",
    active = "Active",
    switchAction = "Switch",
    openApp = "Open App",
    openFolder = "Open Folder",
    moveOutOfFolder = "Move Out of Folder",
    moveLeft = "Move Left",
    moveRight = "Move Right",
    pinToTopRow = "Pin to Top Shelf Row",
    enterEditMode = "Edit Home Screen (Jiggle)",
    exitEditMode = "Exit Edit Mode",
    newFolderWith = { "New Folder with $it" },
    addToFolder = { "Add to \"$it\"" },
    hideFromHome = "Hide from Home Screen",
    appInfo = "App Info",
    uninstallApp = "Uninstall App",
    cancel = "Cancel",
    defaultMediaFolderName = "Media",
    rename = "Rename",
    save = "Save",
    close = "Close",
    folderTip = "Tip: Long-press OK or press Menu on any app to move it out of this folder.",
    searchPlaceholder = "Search installed TV apps & packages…",
    appsCount = { "$it Apps" },
    whosWatching = "Who's Watching?",
    settingsSubtitle = "tvOS 27 System Preferences",
    backToHome = "Back to Home",
    tabAppearance = "Appearance & Liquid Glass",
    tabTopShelf = "Top Shelf",
    tabScreensaver = "Aerial Screensaver",
    tabProfiles = "Profiles",
    tabSystem = "System & Home Launcher",
    sectionLanguage = "Language / 语言",
    sectionThemeMode = "Theme Mode",
    sectionGridSize = "Home Screen Grid Size",
    sectionDynamicText = "Dynamic Text Size (tvOS 27)",
    sectionGlassMaterial = "Liquid Glass Material & Accessibility",
    sectionTopShelfLayout = "Top Shelf Layout",
    topShelfHint = "The floating Dock and edge-to-edge cinema poster define the tvOS 27 home experience.",
    tabPostersUpload = "Posters & Web Upload",
    sectionWebUpload = "Built-in Web Upload Server (LAN)",
    webUploadDesc = "Open this URL on any phone or computer on the same Wi-Fi to upload custom posters:",
    startWebUploadServer = "Start Web Upload Server",
    stopWebUploadServer = "Stop Web Upload Server",
    uploadFromDevice = "Pick Image from Device / USB",
    sectionPosterSlideshow = "Poster Auto-Slideshow",
    secondsLabel = { "${it}s" },
    sectionPosterLibrary = "Poster Gallery (Preloaded & Custom)",
    activeCoverBadge = "Active",
    setAsCover = "Set Active",
    deletePoster = "Delete",
    sectionAerialScene = "Aerial Scene",
    sectionIdleTimeout = "Start After Inactivity",
    never = "Never",
    minutesLabel = { "$it min" },
    sectionScreensaverClock = "Liquid Glass Clock Overlay",
    showClockAndInfo = "Show Clock & Scene Info",
    aerialOnly = "Aerial Only",
    previewScreensaverNow = "Preview Aerial Screensaver Now",
    sectionStartup = "Startup Experience",
    goDirectlyHome = "Go Directly to Home",
    askProfileStartup = "Ask Profile on Startup",
    sectionSwitchProfile = "Switch Active Profile",
    sectionCreateProfile = "Create New Profile",
    profileNameHint = "Profile name (e.g. Guest)",
    add = "Add",
    sectionLauncherIntegration = "System Launcher Integration",
    defaultHomeActiveDesc = "tvOS 27 Home is currently set as your default system desktop.",
    defaultHomeInactiveDesc = "Set tvOS 27 Home as your default Android Home app so pressing Home always returns here.",
    chooseDefaultHome = "Choose Default Home App",
    sectionDeviceStatus = "Device Status",
    sectionOnlineUpdate = "Online Update (GitHub Releases)",
    checkForUpdates = "Check for Updates",
    checkingUpdates = "Checking GitHub for updates…",
    upToDateText = { "Up to date (v$it)" },
    updateAvailableText = { "New version available: v$it" },
    downloadAndInstall = { "Download & Install v$it" },
    downloadingProgress = { "Downloading update: $it%" },
    cancelDownload = "Cancel Download",
    installNow = "Install Update Now",
    grantInstallPermissionToast = "Allow installing apps from this source, then return and press Install Update Now",
    updateFoundToast = { "New version v$it available in tvOS Settings → System" },
    updateCheckFailed = { "Update failed: $it" },
    versionLabel = { name, code -> "Version: v$name (Build $code)" },
    networkLabel = { "Network: $it" },
    storageLabel = { "Storage: $it" },
    openAndroidSettings = "Open Android System Settings",
    hiddenAppsHeader = { "Hidden Apps ($it)" },
    restoreApp = { "Restore \"$it\"" },
    toastUnableLaunch = { "Unable to launch $it" },
    toastPinnedTop = "Pinned to Top Shelf Row",
    toastCreatedFolder = { "Created folder \"$it\"" },
    toastAppHidden = "App hidden (restore anytime in Settings)",
    toastSwitchedProfile = { "Switched to $it" },
    toastSleepOff = "Sleep Timer turned off",
    toastSleepSet = { "Sleep Timer set for $it min" }
)

fun resolveStrings(language: AppLanguage, locale: Locale = Locale.getDefault()): TvOsStrings {
    val useZh = when (language) {
        AppLanguage.ZH_CN -> true
        AppLanguage.EN -> false
        AppLanguage.AUTO -> locale.language.startsWith("zh", ignoreCase = true)
    }
    return if (useZh) ChineseStrings else EnglishStrings
}

val LocalTvOsStrings = compositionLocalOf { ChineseStrings }
