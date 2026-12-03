package com.tvos27.launcher

import com.tvos27.launcher.data.AppLanguage
import com.tvos27.launcher.data.AppearanceMode
import com.tvos27.launcher.data.GlassIntensity
import com.tvos27.launcher.data.GridLayoutEngine
import com.tvos27.launcher.data.HomeItem
import com.tvos27.launcher.data.UpdateVersionParser
import com.tvos27.launcher.ui.theme.buildTokens
import com.tvos27.launcher.ui.theme.resolveStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class LauncherStateTests {

    @Test
    fun reconcile_preservesSavedOrderAndAppendsNewInstalledApps() {
        val saved = listOf(
            HomeItem.App("com.netflix.ninja"),
            HomeItem.App("com.google.android.youtube.tv")
        )
        val installed = setOf(
            "com.netflix.ninja",
            "com.google.android.youtube.tv",
            "org.xbmc.kodi",
            "com.plexapp.android"
        )
        val result = GridLayoutEngine.reconcile(
            savedItems = saved,
            installedPackages = installed,
            hiddenPackages = setOf("org.xbmc.kodi"),
            priorityTopPackages = listOf("com.plexapp.android")
        )

        assertEquals(
            listOf(
                HomeItem.App("com.netflix.ninja"),
                HomeItem.App("com.google.android.youtube.tv"),
                HomeItem.App("com.plexapp.android")
            ),
            result
        )
    }

    @Test
    fun reconcile_collapsesSingleItemFolderWhenAppUninstalled() {
        val saved = listOf(
            HomeItem.Folder("f1", "Streaming", listOf("com.app.a", "com.app.b"))
        )
        val result = GridLayoutEngine.reconcile(
            savedItems = saved,
            installedPackages = setOf("com.app.a"),
            hiddenPackages = emptySet()
        )
        assertEquals(listOf(HomeItem.App("com.app.a")), result)
    }

    @Test
    fun createFolder_andRemoveAppFromFolder_worksCleanly() {
        val initial = listOf(
            HomeItem.App("a"),
            HomeItem.App("b"),
            HomeItem.App("c")
        )
        val withFolder = GridLayoutEngine.createFolderWith(
            items = initial,
            sourcePackage = "b",
            targetPackage = "a",
            folderId = "f_media",
            folderName = "Media"
        )
        assertEquals(2, withFolder.size)
        val folder = withFolder.first() as HomeItem.Folder
        assertEquals("Media", folder.name)
        assertEquals(listOf("a", "b"), folder.appPackages)

        val renamed = GridLayoutEngine.renameFolder(withFolder, "f_media", "Cinema")
        assertEquals("Cinema", (renamed.first() as HomeItem.Folder).name)

        val added = GridLayoutEngine.addAppToFolder(renamed, "c", "f_media")
        assertEquals(1, added.size)
        assertEquals(listOf("a", "b", "c"), (added.first() as HomeItem.Folder).appPackages)

        val removed = GridLayoutEngine.removeAppFromFolder(added, "b", "f_media")
        assertEquals(2, removed.size)
        assertEquals(listOf("a", "c"), (removed.first() as HomeItem.Folder).appPackages)
        assertEquals(HomeItem.App("b"), removed[1])
    }

    @Test
    fun moveAndPinToTopRow_updatesIndicesCorrectly() {
        val items = listOf(HomeItem.App("a"), HomeItem.App("b"), HomeItem.App("c"))
        val movedRight = GridLayoutEngine.moveItem(items, "app:a", +1)
        assertEquals(listOf(HomeItem.App("b"), HomeItem.App("a"), HomeItem.App("c")), movedRight)

        val pinned = GridLayoutEngine.pinToTopRow(movedRight, "app:c")
        assertEquals(listOf(HomeItem.App("c"), HomeItem.App("b"), HomeItem.App("a")), pinned)
    }

    @Test
    fun liquidGlassTokens_increaseContrastRaisesSurfaceAlphaAndScale() {
        val standard = buildTokens(AppearanceMode.AUTO_AMBIENT, GlassIntensity.LIQUID_GLASS, 1.0f)
        val highContrast = buildTokens(AppearanceMode.DARK, GlassIntensity.INCREASE_CONTRAST, 1.3f)

        assertTrue(highContrast.glassSurfaceBase.alpha > standard.glassSurfaceBase.alpha)
        assertEquals(1.3f, highContrast.textScaleFactor, 0.001f)
    }

    @Test
    fun resolveStrings_supportsChineseEnglishAndSystemLocale() {
        val zhExplicit = resolveStrings(AppLanguage.ZH_CN, Locale.US)
        val enExplicit = resolveStrings(AppLanguage.EN, Locale.SIMPLIFIED_CHINESE)
        val autoZh = resolveStrings(AppLanguage.AUTO, Locale.CHINA)
        val autoEn = resolveStrings(AppLanguage.AUTO, Locale.US)

        assertTrue(zhExplicit.isChinese)
        assertEquals("全部应用", zhExplicit.allApps)
        assertFalse(enExplicit.isChinese)
        assertEquals("All Apps", enExplicit.allApps)
        assertTrue(autoZh.isChinese)
        assertFalse(autoEn.isChinese)
    }

    @Test
    fun updateVersionParser_comparesVersionsAndParsesGitHubRelease() {
        assertTrue(UpdateVersionParser.isNewerVersion("27.0.5", "v27.0.6"))
        assertTrue(UpdateVersionParser.isNewerVersion("27.0.5", "27.1.0"))
        assertFalse(UpdateVersionParser.isNewerVersion("27.0.5", "v27.0.5"))
        assertFalse(UpdateVersionParser.isNewerVersion("27.0.6", "27.0.5"))

        val sampleJson = """
            {
              "tag_name": "v27.0.6",
              "name": "tvOS 27 Home v27.0.6",
              "body": "Added OTA update support",
              "assets": [
                {
                  "name": "tvOS27Home-v27.0.6-debug.apk",
                  "size": 17123456,
                  "browser_download_url": "https://github.com/Sam11112222/tvOS27-Launcher/releases/download/v27.0.6/tvOS27Home-v27.0.6-debug.apk"
                }
              ]
            }
        """.trimIndent()

        val release = UpdateVersionParser.parseGitHubReleaseJson(sampleJson)
        assertEquals("27.0.6", release?.versionName)
        assertEquals("tvOS27Home-v27.0.6-debug.apk", release?.apkFileName)
        assertEquals(17123456L, release?.apkSizeBytes)
    }
}
