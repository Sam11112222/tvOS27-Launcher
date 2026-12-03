package com.tvos27.launcher.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap

object BuiltinApps {
    const val TVOS_SETTINGS = "builtin:tvos_settings"
}

enum class AppCategory {
    MEDIA,
    GAMING,
    UTILITIES,
    SYSTEM
}

data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val isTvApp: Boolean,
    val isSystemApp: Boolean,
    val dominantColor: Color,
    val secondaryColor: Color,
    val category: AppCategory,
    val hasBanner: Boolean
)

data class AppArtwork(
    val banner: ImageBitmap?,
    val icon: ImageBitmap?
)

sealed class HomeItem {
    abstract val id: String

    data class App(val packageName: String) : HomeItem() {
        override val id: String get() = "app:$packageName"
    }

    data class Folder(
        override val id: String,
        val name: String,
        val appPackages: List<String>
    ) : HomeItem()
}

enum class AppLanguage {
    AUTO,
    ZH_CN,
    EN
}

enum class GlassIntensity(val label: String, val description: String) {
    LIQUID_GLASS("Liquid Glass", "Full optical refraction, blur, and specular highlights"),
    REDUCE_TRANSPARENCY("Reduce Transparency", "Denser smoked glass for calmer backgrounds"),
    INCREASE_CONTRAST("Increase Contrast", "Crisp opaque edges and maximum text legibility")
}

enum class TextScaleMode(val label: String, val scaleFactor: Float) {
    STANDARD("Standard", 1.0f),
    LARGE("Large", 1.15f),
    EXTRA_LARGE("Extra Large", 1.30f)
}

enum class IconGridDensity(val label: String, val columns: Int) {
    STANDARD_6("Default (6 per row)", 6),
    LARGE_5("Large (5 per row)", 5)
}

enum class AppearanceMode(val label: String) {
    AUTO_AMBIENT("Automatic"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class AerialTheme(val label: String, val locationTitle: String, val subtitle: String) {
    EARTH_HORIZON("Earth Horizon", "Low Earth Orbit", "Pacific Terminator · 410 km"),
    MIDNIGHT_AURORA("Midnight Aurora", "Tromsø, Norway", "Solar Wind · 69.6° N"),
    DEEP_OCEAN("Deep Ocean", "Monterey Canyon", "Bioluminescent Drift · 1,200 m"),
    SOLAR_MIST("Solar Mist", "Dolomites, Italy", "Alpine Dawn · 2,840 m")
}

enum class TopShelfStyle(val label: String) {
    CINEMATIC_SHOWCASE("Cinematic Showcase"),
    QUICK_LAUNCH("Quick Launch"),
    MINIMAL("Minimal Clock")
}

data class TvProfile(
    val id: String,
    val name: String,
    val avatarInitials: String,
    val accentColorHex: Long
)

data class LauncherSettings(
    val language: AppLanguage = AppLanguage.AUTO,
    val appearanceMode: AppearanceMode = AppearanceMode.AUTO_AMBIENT,
    val gridDensity: IconGridDensity = IconGridDensity.STANDARD_6,
    val textScaleMode: TextScaleMode = TextScaleMode.STANDARD,
    val glassIntensity: GlassIntensity = GlassIntensity.LIQUID_GLASS,
    val topShelfStyle: TopShelfStyle = TopShelfStyle.CINEMATIC_SHOWCASE,
    val aerialTheme: AerialTheme = AerialTheme.EARTH_HORIZON,
    val screensaverIdleMinutes: Int = 5,
    val posterSlideshowSeconds: Int = 15,
    val showScreensaverClock: Boolean = true,
    val showStartupProfilePicker: Boolean = false
)

enum class TopShelfActionType {
    LAUNCH_APP,
    OPEN_SETTINGS,
    OPEN_CONTROL_CENTER,
    START_SCREENSAVER,
    OPEN_SEARCH
}

data class TopShelfCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val targetPackage: String? = null,
    val actionType: TopShelfActionType = TopShelfActionType.LAUNCH_APP
)

data class SystemStatus(
    val timeText: String = "12:00",
    val dateText: String = "Thu, Dec 3",
    val networkLabel: String = "Wi-Fi",
    val isNetworkConnected: Boolean = true,
    val isEthernet: Boolean = false,
    val volumePercent: Int = 65,
    val isMuted: Boolean = false,
    val storageSummary: String = "—",
    val isDefaultHomeLauncher: Boolean = false
)

object GridLayoutEngine {

    fun reconcile(
        savedItems: List<HomeItem>,
        installedPackages: Set<String>,
        hiddenPackages: Set<String>,
        priorityTopPackages: List<String> = emptyList()
    ): List<HomeItem> {
        val visibleInstalled = installedPackages - hiddenPackages
        val result = mutableListOf<HomeItem>()
        val seenPackages = mutableSetOf<String>()

        for (item in savedItems) {
            when (item) {
                is HomeItem.App -> {
                    if (item.packageName in visibleInstalled && seenPackages.add(item.packageName)) {
                        result += item
                    }
                }
                is HomeItem.Folder -> {
                    val validChildren = item.appPackages
                        .filter { it in visibleInstalled && seenPackages.add(it) }
                    if (validChildren.size >= 2) {
                        result += item.copy(appPackages = validChildren)
                    } else if (validChildren.size == 1) {
                        result += HomeItem.App(validChildren.first())
                    }
                }
            }
        }

        val missing = visibleInstalled - seenPackages
        val prioritizedMissing = missing.sortedWith(
            compareBy<String>(
                { pkg ->
                    val idx = priorityTopPackages.indexOf(pkg)
                    if (idx >= 0) idx else Int.MAX_VALUE
                },
                { it }
            )
        )
        for (pkg in prioritizedMissing) {
            result += HomeItem.App(pkg)
        }
        return result
    }

    fun moveItem(items: List<HomeItem>, itemId: String, delta: Int): List<HomeItem> {
        val index = items.indexOfFirst { it.id == itemId }
        if (index < 0) return items
        val target = (index + delta).coerceIn(0, items.lastIndex)
        if (target == index) return items
        val mutable = items.toMutableList()
        val moved = mutable.removeAt(index)
        mutable.add(target, moved)
        return mutable
    }

    fun pinToTopRow(items: List<HomeItem>, itemId: String): List<HomeItem> {
        val index = items.indexOfFirst { it.id == itemId }
        if (index <= 0) return items
        val mutable = items.toMutableList()
        val moved = mutable.removeAt(index)
        mutable.add(0, moved)
        return mutable
    }

    fun createFolderWith(
        items: List<HomeItem>,
        sourcePackage: String,
        targetPackage: String,
        folderId: String,
        folderName: String
    ): List<HomeItem> {
        if (sourcePackage == targetPackage) return items
        val targetIndex = items.indexOfFirst { it is HomeItem.App && it.packageName == targetPackage }
        val sourceExists = items.any { it is HomeItem.App && it.packageName == sourcePackage }
        if (targetIndex < 0 || !sourceExists) return items

        val folder = HomeItem.Folder(
            id = folderId,
            name = folderName.ifBlank { "Folder" },
            appPackages = listOf(targetPackage, sourcePackage)
        )
        return items.mapNotNull { item ->
            when {
                item is HomeItem.App && item.packageName == targetPackage -> folder
                item is HomeItem.App && item.packageName == sourcePackage -> null
                else -> item
            }
        }
    }

    fun addAppToFolder(items: List<HomeItem>, appPackage: String, folderId: String): List<HomeItem> {
        val folderExists = items.any { it is HomeItem.Folder && it.id == folderId }
        val appExists = items.any { it is HomeItem.App && it.packageName == appPackage }
        if (!folderExists || !appExists) return items
        return items.mapNotNull { item ->
            when {
                item is HomeItem.App && item.packageName == appPackage -> null
                item is HomeItem.Folder && item.id == folderId ->
                    if (appPackage in item.appPackages) item
                    else item.copy(appPackages = item.appPackages + appPackage)
                else -> item
            }
        }
    }

    fun removeAppFromFolder(items: List<HomeItem>, appPackage: String, folderId: String): List<HomeItem> {
        val folderIndex = items.indexOfFirst { it is HomeItem.Folder && it.id == folderId }
        if (folderIndex < 0) return items
        val folder = items[folderIndex] as HomeItem.Folder
        if (appPackage !in folder.appPackages) return items

        val remaining = folder.appPackages.filterNot { it == appPackage }
        val mutable = items.toMutableList()
        when {
            remaining.size >= 2 -> {
                mutable[folderIndex] = folder.copy(appPackages = remaining)
                mutable.add(folderIndex + 1, HomeItem.App(appPackage))
            }
            remaining.size == 1 -> {
                mutable[folderIndex] = HomeItem.App(remaining.first())
                mutable.add(folderIndex + 1, HomeItem.App(appPackage))
            }
            else -> {
                mutable[folderIndex] = HomeItem.App(appPackage)
            }
        }
        return mutable
    }

    fun renameFolder(items: List<HomeItem>, folderId: String, newName: String): List<HomeItem> {
        val clean = newName.trim().ifEmpty { return items }
        return items.map { item ->
            if (item is HomeItem.Folder && item.id == folderId) item.copy(name = clean) else item
        }
    }
}
