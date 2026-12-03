package com.tvos27.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Environment
import android.os.StatFs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SystemStatusMonitor(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    fun snapshot(): SystemStatus {
        val now = Date()
        val locale = Locale.getDefault()
        val timeFmt = SimpleDateFormat("HH:mm", locale)
        val datePattern = if (locale.language.startsWith("zh", ignoreCase = true)) {
            "M月d日 EEEE"
        } else {
            "EEE, MMM d"
        }
        val dateFmt = SimpleDateFormat(datePattern, locale)

        val (connected, isEthernet, networkLabel) = readNetworkState()
        val (volumePercent, isMuted) = readVolumeState()
        val storageSummary = readStorageSummary()
        val isDefaultHome = checkDefaultHomeLauncher()

        return SystemStatus(
            timeText = timeFmt.format(now),
            dateText = dateFmt.format(now),
            networkLabel = networkLabel,
            isNetworkConnected = connected,
            isEthernet = isEthernet,
            volumePercent = volumePercent,
            isMuted = isMuted,
            storageSummary = storageSummary,
            isDefaultHomeLauncher = isDefaultHome
        )
    }

    fun setMediaVolumePercent(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((clamped / 100f) * max).toInt().coerceIn(0, max)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
    }

    fun adjustVolumeByStep(deltaPercent: Int) {
        val (current, _) = readVolumeState()
        setMediaVolumePercent(current + deltaPercent)
    }

    fun toggleMute() {
        val isMuted = audioManager.isStreamMute(AudioManager.STREAM_MUSIC)
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            if (isMuted) AudioManager.ADJUST_UNMUTE else AudioManager.ADJUST_MUTE,
            0
        )
    }

    private fun readVolumeState(): Pair<Int, Boolean> {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val pct = ((cur.toFloat() / max.toFloat()) * 100f).toInt().coerceIn(0, 100)
        val muted = audioManager.isStreamMute(AudioManager.STREAM_MUSIC) || cur == 0
        return pct to muted
    }

    private fun readNetworkState(): Triple<Boolean, Boolean, String> {
        val activeNetwork = connectivityManager.activeNetwork ?: return Triple(false, false, "Offline")
        val caps = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return Triple(false, false, "Offline")
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> Triple(true, true, "Ethernet")
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Triple(true, false, "Wi-Fi")
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Triple(true, false, "Cellular")
            else -> Triple(true, false, "Connected")
        }
    }

    private fun readStorageSummary(): String {
        return runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val totalGb = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)
            val freeGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
            String.format(Locale.US, "%.1f GB free of %.0f GB", freeGb, totalGb)
        }.getOrDefault("Unavailable")
    }

    private fun checkDefaultHomeLauncher(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolved = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.resolveActivity(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolved?.activityInfo?.packageName == context.packageName
    }
}
