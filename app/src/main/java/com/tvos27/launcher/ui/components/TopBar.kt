package com.tvos27.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvos27.launcher.data.SystemStatus
import com.tvos27.launcher.data.TvProfile
import com.tvos27.launcher.ui.theme.LiquidGlassPillButton
import com.tvos27.launcher.ui.theme.LocalTvOsStrings
import com.tvos27.launcher.ui.theme.LocalTvOsTokens

/**
 * Matches the Apple tvOS 26/27 reference screenshot:
 * A single minimal Liquid Glass capsule in the top-right corner with time + profile avatar,
 * never vertically clipped.
 */
@Composable
fun TopBar(
    profile: TvProfile,
    systemStatus: SystemStatus,
    isJiggleMode: Boolean,
    onDoneJiggle: () -> Unit,
    onOpenControlCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTvOsTokens.current
    val s = LocalTvOsStrings.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .padding(horizontal = 36.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        AnimatedVisibility(
            visible = isJiggleMode,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            LiquidGlassPillButton(
                onClick = onDoneJiggle,
                accentTint = Color(0xFF38BDF8),
                selected = true,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = s.doneEditing,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = s.doneEditing,
                        style = tokens.labelSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        if (!isJiggleMode) {
            Box(modifier = Modifier)
        }

        // Single Apple tvOS top-right Time + Avatar Liquid Glass Pill (full unclipped height)
        LiquidGlassPillButton(
            onClick = onOpenControlCenter,
            contentPadding = PaddingValues(start = 15.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            modifier = Modifier.defaultMinSize(minHeight = 38.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    text = systemStatus.timeText,
                    style = tokens.labelSmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(profile.accentColorHex)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = profile.avatarInitials,
                        style = tokens.labelSmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}
