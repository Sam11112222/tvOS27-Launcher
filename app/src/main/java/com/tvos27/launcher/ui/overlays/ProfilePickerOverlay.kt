package com.tvos27.launcher.ui.overlays

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import com.tvos27.launcher.data.TvProfile
import com.tvos27.launcher.ui.theme.LiquidGlassPillButton
import com.tvos27.launcher.ui.theme.LiquidGlassSurface
import com.tvos27.launcher.ui.theme.LocalTvOsStrings
import com.tvos27.launcher.ui.theme.LocalTvOsTokens
import com.tvos27.launcher.ui.theme.ModalBackdropScrim
import com.tvos27.launcher.ui.theme.consumePointerTap

@Composable
fun ProfilePickerOverlay(
    profiles: List<TvProfile>,
    activeProfileId: String,
    onSelectProfile: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalTvOsTokens.current
    val s = LocalTvOsStrings.current
    val firstFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { firstFocus.requestFocus() }
    }

    ModalBackdropScrim(onDismiss = onDismiss, scrimAlpha = 0.52f) {
        LiquidGlassSurface(
            modifier = Modifier
                .padding(32.dp)
                .consumePointerTap(),
            shape = RoundedCornerShape(38.dp),
            elevated = true,
            contentPadding = PaddingValues(horizontal = 44.dp, vertical = 36.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Text(
                    text = s.whosWatching,
                    style = tokens.displayLarge
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    profiles.forEachIndexed { index, profile ->
                        val isActive = profile.id == activeProfileId
                        LiquidGlassPillButton(
                            onClick = { onSelectProfile(profile.id) },
                            selected = isActive,
                            accentTint = Color(profile.accentColorHex),
                            shape = RoundedCornerShape(28.dp),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 22.dp),
                            modifier = Modifier
                                .width(176.dp)
                                .then(if (index == 0) Modifier.focusRequester(firstFocus) else Modifier)
                        ) {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(Color(profile.accentColorHex)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = profile.avatarInitials,
                                        style = tokens.headlineMedium.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                                Text(
                                    text = profile.name,
                                    style = tokens.titleMedium
                                )
                                Text(
                                    text = if (isActive) s.active else s.switchAction,
                                    style = tokens.labelSmall
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                LiquidGlassPillButton(onClick = onDismiss) {
                    Text(s.cancel, style = tokens.titleMedium)
                }
            }
        }
    }
}
