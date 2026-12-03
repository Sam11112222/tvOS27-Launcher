package com.tvos27.launcher.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.ColorUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class AppRepository(private val context: Context) {

    private val pm: PackageManager = context.packageManager
    private val artworkCache = ConcurrentHashMap<String, AppArtwork>()

    suspend fun loadInstalledApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        val leanbackIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        }
        val standardIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val leanbackResolved = queryActivities(leanbackIntent)
        val standardResolved = queryActivities(standardIntent)

        val merged = LinkedHashMap<String, Pair<ResolveInfo, Boolean>>()
        for (info in leanbackResolved) {
            if (!info.activityInfo.enabled || !info.activityInfo.exported) continue
            val pkg = info.activityInfo.packageName
            if (pkg == context.packageName) continue
            merged.putIfAbsent(pkg, info to true)
        }
        for (info in standardResolved) {
            if (!info.activityInfo.enabled || !info.activityInfo.exported) continue
            val pkg = info.activityInfo.packageName
            if (pkg == context.packageName) continue
            merged.putIfAbsent(pkg, info to false)
        }

        merged.values.map { (resolveInfo, isTv) ->
            buildAppEntry(resolveInfo, isTv)
        }.sortedWith(
            compareByDescending<AppEntry> { it.isTvApp }
                .thenByDescending { it.hasBanner }
                .thenBy { it.label.lowercase() }
        )
    }

    fun getArtwork(packageName: String): AppArtwork? = artworkCache[packageName]

    private fun queryActivities(intent: Intent): List<ResolveInfo> {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
    }

    private fun buildAppEntry(resolveInfo: ResolveInfo, isTvApp: Boolean): AppEntry {
        val activityInfo = resolveInfo.activityInfo
        val appInfo = activityInfo.applicationInfo
        val packageName = activityInfo.packageName
        val label = resolveInfo.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() }
            ?: appInfo.loadLabel(pm).toString()

        val bannerDrawable = runCatching {
            activityInfo.loadBanner(pm) ?: appInfo.loadBanner(pm)
        }.getOrNull()

        val iconDrawable = runCatching {
            activityInfo.loadIcon(pm)
        }.getOrNull()

        val bannerBitmap = bannerDrawable?.let { drawableToBitmap(it, 480, 270) }
        val iconBitmap = iconDrawable?.let { drawableToBitmap(it, 192, 192) }

        val (dominant, secondary) = extractPalette(bannerBitmap ?: iconBitmap)

        artworkCache[packageName] = AppArtwork(
            banner = bannerBitmap?.asImageBitmap(),
            icon = iconBitmap?.asImageBitmap()
        )

        val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val category = inferCategory(packageName, appInfo)

        return AppEntry(
            packageName = packageName,
            activityName = activityInfo.name,
            label = label,
            isTvApp = isTvApp,
            isSystemApp = isSystem,
            dominantColor = dominant,
            secondaryColor = secondary,
            category = category,
            hasBanner = bannerBitmap != null
        )
    }

    private fun inferCategory(packageName: String, appInfo: ApplicationInfo): AppCategory {
        val lower = packageName.lowercase()
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMING
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_AUDIO -> return AppCategory.MEDIA
            }
        }
        return when {
            listOf("tv", "video", "youtube", "netflix", "disney", "plex", "kodi", "bilibili", "iqiyi", "youku", "music", "spotify", "media", "vlc", "player", "hbo", "prime")
                .any { it in lower } -> AppCategory.MEDIA
            listOf("game", "retroarch", "steam", "moonlight", "nvidia", "xbox", "play")
                .any { it in lower } -> AppCategory.GAMING
            listOf("settings", "android.tv", "com.android.")
                .any { it in lower } -> AppCategory.SYSTEM
            else -> AppCategory.UTILITIES
        }
    }

    private fun drawableToBitmap(drawable: Drawable, targetWidth: Int, targetHeight: Int): Bitmap {
        val width = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(targetWidth) ?: targetWidth
        val height = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(targetHeight) ?: targetHeight
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun extractPalette(bitmap: Bitmap?): Pair<Color, Color> {
        if (bitmap == null) {
            return Color(0xFF1F3B6D) to Color(0xFF0E1B33)
        }
        val scaled = Bitmap.createScaledBitmap(bitmap, 20, 20, true)
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0L
        var bestVibrant = 0
        var bestScore = -1f
        val hsl = FloatArray(3)

        for (y in 0 until scaled.height) {
            for (x in 0 until scaled.width) {
                val px = scaled.getPixel(x, y)
                val alpha = (px ushr 24) and 0xFF
                if (alpha < 100) continue
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF
                rSum += r
                gSum += g
                bSum += b
                count++

                ColorUtils.RGBToHSL(r, g, b, hsl)
                val sat = hsl[1]
                val light = hsl[2]
                val score = sat * 2.0f + (1f - kotlin.math.abs(light - 0.48f))
                if (score > bestScore && light in 0.16f..0.82f) {
                    bestScore = score
                    bestVibrant = px
                }
            }
        }
        if (scaled !== bitmap) scaled.recycle()

        if (count == 0L) {
            return Color(0xFF284B7E) to Color(0xFF111D35)
        }

        val avgColorInt = android.graphics.Color.rgb(
            (rSum / count).toInt(),
            (gSum / count).toInt(),
            (bSum / count).toInt()
        )
        val primaryInt = if (bestVibrant != 0) bestVibrant else avgColorInt

        val primaryHsl = FloatArray(3)
        ColorUtils.colorToHSL(primaryInt, primaryHsl)
        primaryHsl[1] = primaryHsl[1].coerceIn(0.35f, 0.85f)
        primaryHsl[2] = primaryHsl[2].coerceIn(0.28f, 0.56f)
        val vibrantColor = Color(ColorUtils.HSLToColor(primaryHsl))

        val darkHsl = primaryHsl.copyOf()
        darkHsl[0] = (darkHsl[0] + 18f) % 360f
        darkHsl[1] = (darkHsl[1] * 0.85f).coerceIn(0.22f, 0.72f)
        darkHsl[2] = (darkHsl[2] * 0.42f).coerceIn(0.10f, 0.24f)
        val secondaryColor = Color(ColorUtils.HSLToColor(darkHsl))

        return vibrantColor to secondaryColor
    }

    fun launchApp(packageName: String): Boolean {
        val leanback = pm.getLeanbackLaunchIntentForPackage(packageName)
        val normal = pm.getLaunchIntentForPackage(packageName)
        val intent = (leanback ?: normal)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        } ?: return false
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun uninstallApp(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openSystemSettings() {
        val intent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openWifiSettings() {
        val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openBluetoothSettings() {
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openHomeLauncherSettings() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            openSystemSettings()
        }
    }

    fun registerPackageChangeReceiver(onChanged: () -> Unit): BroadcastReceiver {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                onChanged()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        return receiver
    }
}
