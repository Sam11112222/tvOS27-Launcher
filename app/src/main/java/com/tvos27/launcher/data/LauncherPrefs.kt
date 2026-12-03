package com.tvos27.launcher.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class LauncherPrefs(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("tvos27_launcher_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): LauncherSettings {
        return LauncherSettings(
            language = enumValueOrDefault(
                prefs.getString("app_language", null),
                AppLanguage.AUTO
            ),
            appearanceMode = enumValueOrDefault(
                prefs.getString("appearance_mode", null),
                AppearanceMode.AUTO_AMBIENT
            ),
            gridDensity = enumValueOrDefault(
                prefs.getString("grid_density", null),
                IconGridDensity.STANDARD_6
            ),
            textScaleMode = enumValueOrDefault(
                prefs.getString("text_scale", null),
                TextScaleMode.STANDARD
            ),
            glassIntensity = enumValueOrDefault(
                prefs.getString("glass_intensity", null),
                GlassIntensity.LIQUID_GLASS
            ),
            topShelfStyle = enumValueOrDefault(
                prefs.getString("top_shelf_style", null),
                TopShelfStyle.CINEMATIC_SHOWCASE
            ),
            aerialTheme = enumValueOrDefault(
                prefs.getString("aerial_theme", null),
                AerialTheme.EARTH_HORIZON
            ),
            screensaverIdleMinutes = prefs.getInt("screensaver_idle_minutes", 5),
            posterSlideshowSeconds = prefs.getInt("poster_slideshow_seconds", 15),
            showScreensaverClock = prefs.getBoolean("show_screensaver_clock", true),
            showStartupProfilePicker = prefs.getBoolean("show_startup_profile_picker", false)
        )
    }

    fun saveSettings(settings: LauncherSettings) {
        prefs.edit()
            .putString("app_language", settings.language.name)
            .putString("appearance_mode", settings.appearanceMode.name)
            .putString("grid_density", settings.gridDensity.name)
            .putString("text_scale", settings.textScaleMode.name)
            .putString("glass_intensity", settings.glassIntensity.name)
            .putString("top_shelf_style", settings.topShelfStyle.name)
            .putString("aerial_theme", settings.aerialTheme.name)
            .putInt("screensaver_idle_minutes", settings.screensaverIdleMinutes)
            .putInt("poster_slideshow_seconds", settings.posterSlideshowSeconds)
            .putBoolean("show_screensaver_clock", settings.showScreensaverClock)
            .putBoolean("show_startup_profile_picker", settings.showStartupProfilePicker)
            .apply()
    }

    fun loadProfiles(): List<TvProfile> {
        val raw = prefs.getString("profiles_json", null)
        if (raw.isNullOrBlank()) {
            return defaultProfiles()
        }
        return runCatching {
            val arr = JSONArray(raw)
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        TvProfile(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            avatarInitials = obj.getString("initials"),
                            accentColorHex = obj.getLong("accent")
                        )
                    )
                }
            }
            list.ifEmpty { defaultProfiles() }
        }.getOrElse { defaultProfiles() }
    }

    fun saveProfiles(profiles: List<TvProfile>) {
        val arr = JSONArray()
        profiles.forEach { profile ->
            arr.put(
                JSONObject().apply {
                    put("id", profile.id)
                    put("name", profile.name)
                    put("initials", profile.avatarInitials)
                    put("accent", profile.accentColorHex)
                }
            )
        }
        prefs.edit().putString("profiles_json", arr.toString()).apply()
    }

    fun loadActiveProfileId(): String =
        prefs.getString("active_profile_id", "profile_primary") ?: "profile_primary"

    fun saveActiveProfileId(profileId: String) {
        prefs.edit().putString("active_profile_id", profileId).apply()
    }

    fun loadHomeItems(profileId: String): List<HomeItem> {
        val raw = prefs.getString("home_items_$profileId", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    when (obj.optString("type")) {
                        "app" -> {
                            val pkg = obj.optString("pkg")
                            if (pkg.isNotBlank()) add(HomeItem.App(pkg))
                        }
                        "folder" -> {
                            val id = obj.optString("id")
                            val name = obj.optString("name", "Folder")
                            val pkgsJson = obj.optJSONArray("pkgs") ?: JSONArray()
                            val pkgs = buildList {
                                for (j in 0 until pkgsJson.length()) {
                                    val p = pkgsJson.optString(j)
                                    if (p.isNotBlank()) add(p)
                                }
                            }
                            if (id.isNotBlank() && pkgs.isNotEmpty()) {
                                add(HomeItem.Folder(id = id, name = name, appPackages = pkgs))
                            }
                        }
                    }
                }
            }
        }.getOrElse { emptyList() }
    }

    fun saveHomeItems(profileId: String, items: List<HomeItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
            when (item) {
                is HomeItem.App -> {
                    obj.put("type", "app")
                    obj.put("pkg", item.packageName)
                }
                is HomeItem.Folder -> {
                    obj.put("type", "folder")
                    obj.put("id", item.id)
                    obj.put("name", item.name)
                    obj.put("pkgs", JSONArray(item.appPackages))
                }
            }
            arr.put(obj)
        }
        prefs.edit().putString("home_items_$profileId", arr.toString()).apply()
    }

    fun loadHiddenPackages(profileId: String): Set<String> =
        prefs.getStringSet("hidden_pkgs_$profileId", emptySet())?.toSet() ?: emptySet()

    fun saveHiddenPackages(profileId: String, hidden: Set<String>) {
        prefs.edit().putStringSet("hidden_pkgs_$profileId", hidden).apply()
    }

    private fun defaultProfiles(): List<TvProfile> {
        val isZh = java.util.Locale.getDefault().language.startsWith("zh", ignoreCase = true)
        return listOf(
            TvProfile(
                id = "profile_primary",
                name = if (isZh) "客厅" else "Living Room",
                avatarInitials = if (isZh) "客" else "LR",
                accentColorHex = 0xFF38BDF8
            ),
            TvProfile(
                id = "profile_kids",
                name = if (isZh) "家庭" else "Family",
                avatarInitials = if (isZh) "家" else "FM",
                accentColorHex = 0xFFA78BFA
            )
        )
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
