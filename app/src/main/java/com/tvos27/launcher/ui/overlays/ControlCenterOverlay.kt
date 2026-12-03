package com.tvos27.launcher.ui.overlays

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tvos27.launcher.data.SystemStatus
import com.tvos27.launcher.data.TvProfile
import com.tvos27.launcher.ui.theme.LiquidGlassPillButton
import com.tvos27.launcher.ui.theme.LiquidGlassSurface
import com.tvos27.launcher.ui.theme.LocalTvOsStrings
import com.tvos27.launcher.ui.theme.LocalTvOsTokens
import com.tvos27.launcher.ui.theme.ModalBackdropScrim
import com.tvos27.launcher.ui.theme.consumePointerTap

@Composable
fun ControlCenterOverlay(
    profiles: List<TvProfile>,
    activeProfile: TvProfile,
    systemStatus: SystemStatus,
    sleepTimerRemainingSeconds: Int?,
    onSwitchProfile: (String) -> Unit,
    onVolumeStep: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onOpenWifiSettings: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onStartScreensaver: () -> Unit,
    onToggleEditMode: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    hasUpdateAvailable: Boolean = false,
    onDismiss: () -> Unit
) {
    val tokens = LocalTvOsTokens.current
    val s = LocalTvOsStrings.current
    val initialFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { initialFocus.requestFocus() }
    }

    ModalBackdropScrim(
        onDismiss = onDismiss,
        scrimAlpha = 0.14f,
        contentAlignment = Alignment.CenterEnd
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .padding(end = 26.dp, top = 22.dp, bottom = 22.dp)
                .width(410.dp)
                .consumePointerTap(),
            shape = RoundedCornerShape(34.dp),
            elevated = true,
            contentPadding = PaddingValues(22.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = systemStatus.timeText,
                            style = tokens.displayLarge
                        )
                        Text(
                            text = "${systemStatus.dateText} · ${s.controlCenter}",
                            style = tokens.bodyMedium
                        )
                    }
                    LiquidGlassPillButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = s.close,
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Quick Profile Switcher
                LiquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = s.profilesTitle,
                            style = tokens.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            profiles.take(3).forEachIndexed { idx, profile ->
                                val isActive = profile.id == activeProfile.id
                                LiquidGlassPillButton(
                                    onClick = { onSwitchProfile(profile.id) },
                                    selected = isActive,
                                    accentTint = Color(profile.accentColorHex),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(if (idx == 0) Modifier.focusRequester(initialFocus) else Modifier)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(Color(profile.accentColorHex)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = profile.avatarInitials,
                                                style = tokens.labelSmall.copy(
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                        Text(
                                            text = profile.name,
                                            style = tokens.labelSmall.copy(color = tokens.textPrimary),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2-Column Glass Control Tiles (Wi-Fi + Bluetooth)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassPillButton(
                        onClick = onOpenWifiSettings,
                        selected = systemStatus.isNetworkConnected,
                        accentTint = Color(0xFF38BDF8),
                        shape = RoundedCornerShape(22.dp),
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                imageVector = when {
                                    !systemStatus.isNetworkConnected -> Icons.Rounded.WifiOff
                                    systemStatus.isEthernet -> Icons.Rounded.Lan
                                    else -> Icons.Rounded.Wifi
                                },
                                contentDescription = null,
                                tint = tokens.textPrimary
                            )
                            Text(
                                text = s.networkStatusLabel(systemStatus.networkLabel),
                                style = tokens.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (systemStatus.isNetworkConnected) s.connected else s.openWifi,
                                style = tokens.labelSmall
                            )
                        }
                    }

                    LiquidGlassPillButton(
                        onClick = onOpenBluetoothSettings,
                        shape = RoundedCornerShape(22.dp),
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Bluetooth,
                                contentDescription = null,
                                tint = tokens.textPrimary
                            )
                            Text(
                                text = s.audioDevices,
                                style = tokens.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = s.pairSpeakers,
                                style = tokens.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Audio Output & Volume Control
                LiquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.audioOutput,
                                style = tokens.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (systemStatus.isMuted) s.muted else "${systemStatus.volumePercent}%",
                                style = tokens.titleMedium
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                        ) {
                            val fraction = if (systemStatus.isMuted) 0f else systemStatus.volumePercent / 100f
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFF38BDF8))
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LiquidGlassPillButton(
                                onClick = { onVolumeStep(-10) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Volume Down",
                                    tint = tokens.textPrimary,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                            LiquidGlassPillButton(
                                onClick = onToggleMute,
                                selected = systemStatus.isMuted,
                                accentTint = if (systemStatus.isMuted) Color(0xFFF87171) else null,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (systemStatus.isMuted) {
                                        Icons.AutoMirrored.Rounded.VolumeMute
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    },
                                    contentDescription = s.muted,
                                    tint = tokens.textPrimary,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                            LiquidGlassPillButton(
                                onClick = { onVolumeStep(10) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Volume Up",
                                    tint = tokens.textPrimary,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }
                    }
                }

                // Sleep Timer
                LiquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = null,
                                    tint = Color(0xFF93C5FD),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = s.sleepTimer,
                                    style = tokens.labelSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            if (sleepTimerRemainingSeconds != null) {
                                val min = sleepTimerRemainingSeconds / 60
                                val sec = sleepTimerRemainingSeconds % 60
                                Text(
                                    text = "%02d:%02d".format(min, sec),
                                    style = tokens.titleMedium.copy(color = Color(0xFF93C5FD))
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val options = listOf<Pair<String, Int?>>(
                                s.off to null,
                                s.minShort(15) to 15,
                                s.minShort(30) to 30,
                                s.hourShort(1) to 60
                            )
                            options.forEach { (label, mins) ->
                                val active = if (mins == null) {
                                    sleepTimerRemainingSeconds == null
                                } else {
                                    sleepTimerRemainingSeconds != null &&
                                        (sleepTimerRemainingSeconds + 59) / 60 in (mins - 1)..mins
                                }
                                LiquidGlassPillButton(
                                    onClick = { onSetSleepTimer(mins) },
                                    selected = active,
                                    accentTint = Color(0xFF60A5FA),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = label,
                                        style = tokens.labelSmall.copy(color = tokens.textPrimary),
                                        maxLines = 1,
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Quick Action Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassPillButton(
                        onClick = onStartScreensaver,
                        accentTint = Color(0xFF38BDF8),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = s.aerial,
                                tint = tokens.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = s.aerial,
                                style = tokens.labelSmall.copy(color = tokens.textPrimary),
                                maxLines = 1
                            )
                        }
                    }

                    LiquidGlassPillButton(
                        onClick = onToggleEditMode,
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = s.editHome,
                                tint = tokens.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = s.editHome,
                                style = tokens.labelSmall.copy(color = tokens.textPrimary),
                                maxLines = 1
                            )
                        }
                    }

                    LiquidGlassPillButton(
                        onClick = onOpenSearch,
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search",
                                tint = tokens.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (s.isChinese) "搜索" else "Search",
                                style = tokens.labelSmall.copy(color = tokens.textPrimary),
                                maxLines = 1
                            )
                        }
                    }

                    LiquidGlassPillButton(
                        onClick = onOpenSettings,
                        accentTint = if (hasUpdateAvailable) Color(0xFF38BDF8) else null,
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = s.settings,
                                    tint = tokens.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                if (hasUpdateAvailable) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF38BDF8))
                                    )
                                }
                            }
                            Text(
                                text = s.settings,
                                style = tokens.labelSmall.copy(color = tokens.textPrimary),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
