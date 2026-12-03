package com.tvos27.launcher.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.tvos27.launcher.R
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class PosterItem(
    val id: String,
    val title: String,
    val titleZh: String,
    val subtitle: String,
    val subtitleZh: String,
    val drawableResId: Int? = null,
    val filePath: String? = null,
    val accentColor: Color = Color(0xFFD97706),
    val secondaryColor: Color = Color(0xFF1E293B),
    val isBuiltIn: Boolean = false
)

class PosterRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("tvos27_posters_prefs", Context.MODE_PRIVATE)
    private val postersDir = File(context.filesDir, "posters").apply { mkdirs() }
    private val bitmapCache = ConcurrentHashMap<String, ImageBitmap>()

    private val builtInPosters = listOf(
        PosterItem(
            id = "builtin_youth",
            title = "FOUNTAIN OF YOUTH",
            titleZh = "青春之泉 · 秘境远征",
            subtitle = "Apple Original Film · 4K Dolby Vision",
            subtitleZh = "精选电影海报 · 4K 杜比视界",
            drawableResId = R.drawable.poster_1_youth,
            accentColor = Color(0xFFD97706),
            secondaryColor = Color(0xFF2B2113),
            isBuiltIn = true
        ),
        PosterItem(
            id = "builtin_foundation",
            title = "FOUNDATION",
            titleZh = "基地 · 银河帝国",
            subtitle = "Sci-Fi Saga · New Season Streaming",
            subtitleZh = "科幻巨制 · 4K HDR 沉浸体验",
            drawableResId = R.drawable.poster_2_foundation,
            accentColor = Color(0xFF0EA5E9),
            secondaryColor = Color(0xFF09162E),
            isBuiltIn = true
        ),
        PosterItem(
            id = "builtin_aurora",
            title = "NORTHERN LIGHTS",
            titleZh = "极光之境 · 挪威航拍",
            subtitle = "Nature Documentary · Spatial Audio",
            subtitleZh = "自然探索纪录片 · 空间音频",
            drawableResId = R.drawable.poster_3_aurora,
            accentColor = Color(0xFF10B981),
            secondaryColor = Color(0xFF0A1F2B),
            isBuiltIn = true
        ),
        PosterItem(
            id = "builtin_metropolis",
            title = "TWILIGHT CITY",
            titleZh = "暮色都会 · 暗夜追影",
            subtitle = "Thriller Series · All Episodes Now",
            subtitleZh = "悬疑剧集 · 全集上线",
            drawableResId = R.drawable.poster_4_metropolis,
            accentColor = Color(0xFFF43F5E),
            secondaryColor = Color(0xFF1D132B),
            isBuiltIn = true
        ),
        PosterItem(
            id = "builtin_abyss",
            title = "DEEP HORIZON",
            titleZh = "深海微光 · 蔚蓝地球",
            subtitle = "4K Aerial & Ocean Collection",
            subtitleZh = "海洋纪录典藏 · 4K 超高清",
            drawableResId = R.drawable.poster_5_abyss,
            accentColor = Color(0xFF06B6D4),
            secondaryColor = Color(0xFF041C32),
            isBuiltIn = true
        )
    )

    fun loadAllPosters(): List<PosterItem> {
        val custom = loadCustomPosters()
        return custom + builtInPosters
    }

    fun getActivePosterId(): String? = prefs.getString("active_poster_id", null)

    fun setActivePosterId(id: String?) {
        prefs.edit().putString("active_poster_id", id).apply()
    }

    fun getPosterBitmap(poster: PosterItem): ImageBitmap? {
        bitmapCache[poster.id]?.let { return it }
        val decoded = when {
            poster.filePath != null -> {
                val f = File(poster.filePath)
                if (f.exists()) decodeSampledFile(f, 1920, 1080) else null
            }
            poster.drawableResId != null -> {
                decodeSampledResource(poster.drawableResId, 1920, 1080)
            }
            else -> null
        }
        return decoded?.asImageBitmap()?.also { bitmapCache[poster.id] = it }
    }

    fun getPosterJpegBytes(poster: PosterItem): ByteArray? {
        if (poster.filePath != null) {
            val f = File(poster.filePath)
            if (f.exists()) return f.readBytes()
        }
        if (poster.drawableResId != null) {
            return context.resources.openRawResource(poster.drawableResId).use { it.readBytes() }
        }
        return null
    }

    fun addPosterFromUri(uri: Uri, title: String? = null, subtitle: String? = null): PosterItem? {
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            addPosterFromStream(stream, title, subtitle)
        }
    }

    fun addPosterFromFile(sourceFile: File, title: String? = null, subtitle: String? = null): PosterItem? {
        if (!sourceFile.exists()) return null
        return sourceFile.inputStream().use { stream ->
            addPosterFromStream(stream, title, subtitle)
        }
    }

    fun addPosterFromStream(input: InputStream, title: String? = null, subtitle: String? = null): PosterItem? {
        val id = "custom_${UUID.randomUUID().toString().take(8)}"
        val destFile = File(postersDir, "$id.jpg")

        val rawBytes = input.readBytes()
        if (rawBytes.isEmpty()) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sampleSize = calculateInSampleSize(bounds, 1920, 1080)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts) ?: return null

        FileOutputStream(destFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
        }

        val (accent, secondary) = extractColors(bitmap)
        bitmap.recycle()

        val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() } ?: "Custom Poster"
        val cleanSubtitle = subtitle?.trim()?.takeIf { it.isNotEmpty() } ?: "Uploaded from Device / Web"

        val item = PosterItem(
            id = id,
            title = cleanTitle,
            titleZh = title?.trim()?.takeIf { it.isNotEmpty() } ?: "自定义海报",
            subtitle = cleanSubtitle,
            subtitleZh = subtitle?.trim()?.takeIf { it.isNotEmpty() } ?: "用户上传海报",
            filePath = destFile.absolutePath,
            accentColor = accent,
            secondaryColor = secondary,
            isBuiltIn = false
        )

        val updated = listOf(item) + loadCustomPosters()
        saveCustomPosters(updated)
        setActivePosterId(item.id)
        return item
    }

    fun deleteCustomPoster(id: String): Boolean {
        val existing = loadCustomPosters()
        val target = existing.firstOrNull { it.id == id } ?: return false
        target.filePath?.let { runCatching { File(it).delete() } }
        bitmapCache.remove(id)
        val remaining = existing.filterNot { it.id == id }
        saveCustomPosters(remaining)
        if (getActivePosterId() == id) {
            setActivePosterId(remaining.firstOrNull()?.id ?: builtInPosters.first().id)
        }
        return true
    }

    private fun loadCustomPosters(): List<PosterItem> {
        val raw = prefs.getString("custom_posters_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val path = obj.optString("filePath")
                    if (path.isNotBlank() && File(path).exists()) {
                        add(
                            PosterItem(
                                id = obj.getString("id"),
                                title = obj.optString("title", "Custom Poster"),
                                titleZh = obj.optString("titleZh", "自定义海报"),
                                subtitle = obj.optString("subtitle", "Uploaded Poster"),
                                subtitleZh = obj.optString("subtitleZh", "用户上传海报"),
                                filePath = path,
                                accentColor = Color(obj.optLong("accent", 0xFF38BDF8L)),
                                secondaryColor = Color(obj.optLong("secondary", 0xFF0F172AL)),
                                isBuiltIn = false
                            )
                        )
                    }
                }
            }
        }.getOrElse { emptyList() }
    }

    private fun saveCustomPosters(list: List<PosterItem>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("titleZh", p.titleZh)
                    put("subtitle", p.subtitle)
                    put("subtitleZh", p.subtitleZh)
                    put("filePath", p.filePath ?: "")
                    put("accent", p.accentColor.value.toLong())
                    put("secondary", p.secondaryColor.value.toLong())
                }
            )
        }
        prefs.edit().putString("custom_posters_json", arr.toString()).apply()
    }

    private fun decodeSampledFile(file: File, reqW: Int, reqH: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        opts.inSampleSize = calculateInSampleSize(opts, reqW, reqH)
        opts.inJustDecodeBounds = false
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    private fun decodeSampledResource(resId: Int, reqW: Int, reqH: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, opts)
        opts.inSampleSize = calculateInSampleSize(opts, reqW, reqH)
        opts.inJustDecodeBounds = false
        return BitmapFactory.decodeResource(context.resources, resId, opts)
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun extractColors(bitmap: Bitmap): Pair<Color, Color> {
        val tiny = Bitmap.createScaledBitmap(bitmap, 16, 9, true)
        var r = 0L
        var g = 0L
        var b = 0L
        var count = 0L
        for (y in 0 until tiny.height) {
            for (x in 0 until tiny.width) {
                val px = tiny.getPixel(x, y)
                r += (px ushr 16) and 0xFF
                g += (px ushr 8) and 0xFF
                b += px and 0xFF
                count++
            }
        }
        tiny.recycle()
        if (count == 0L) return Color(0xFF38BDF8) to Color(0xFF0F172A)
        val ri = (r / count).toInt().coerceIn(24, 230)
        val gi = (g / count).toInt().coerceIn(24, 230)
        val bi = (b / count).toInt().coerceIn(24, 230)
        return Color(ri, gi, bi) to Color((ri * 0.3f).toInt(), (gi * 0.3f).toInt(), (bi * 0.35f).toInt())
    }
}
