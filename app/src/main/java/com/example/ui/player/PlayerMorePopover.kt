package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.GlassPreset
import com.example.data.model.EpisodeEntity
import com.example.ui.components.sharePodcastText
import com.example.ui.glass.LocalAppearanceSettings
import com.example.ui.glass.icastsGlass
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.IcastsTextPrimary
import com.example.ui.theme.IcastsTextSecondary
import com.example.ui.theme.iosPressScale
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.launch

/**
 * Floating dark frosted popover menu anchored top-right inside FullPlayerSheet.
 * Uses fluid iOS spring reveal AND smooth reverse spring shrink on dismiss.
 */
@Composable
fun PlayerMorePopover(
    episode: EpisodeEntity,
    voiceBoostEnabled: Boolean,
    playbackSpeed: Float,
    sleepTimerRemainingSec: Int,
    backdrop: Backdrop?,
    dynamicAccent: Color,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onToggleFavourite: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onGoToShow: () -> Unit,
    onToggleVoiceBoost: () -> Unit,
    onOpenTranscript: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenAudioDevices: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenMoreSheet: () -> Unit,
    onTogglePlayed: (() -> Unit)? = null,
    onOpenEpisodeInfo: (() -> Unit)? = null,
    glassTint: Color = Color(0xFF1A1D23),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val settings = LocalAppearanceSettings.current
    val scope = rememberCoroutineScope()
    val anim = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }

    fun dismissWithAnimation(after: () -> Unit = {}) {
        if (isDismissing) return
        isDismissing = true
        scope.launch {
            if (settings.reduceMotion) {
                anim.snapTo(0f)
            } else {
                anim.animateTo(
                    targetValue = 0f,
                    animationSpec = IcastsMotion.iosInteractiveSpring(),
                )
            }
            onDismiss()
            after()
        }
    }

    LaunchedEffect(Unit) {
        if (settings.reduceMotion) {
            anim.snapTo(1f)
        } else {
            anim.animateTo(
                targetValue = 1f,
                animationSpec = IcastsMotion.iosOverlaySpring(),
            )
        }
    }

    BackHandler { dismissWithAnimation() }

    val clampedAlpha = anim.value.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f * clampedAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { dismissWithAnimation() },
            )
            .testTag("player_more_popover_scrim"),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 64.dp, end = 18.dp)
                .width(272.dp)
                .graphicsLayer {
                    val s = 0.80f + 0.20f * anim.value
                    scaleX = s
                    scaleY = s
                    translationY = (1f - clampedAlpha) * -18f
                    alpha = clampedAlpha
                    transformOrigin = TransformOrigin(0.92f, 0.04f)
                }
                .icastsGlass(
                    backdrop = backdrop,
                    shape = RoundedCornerShape(26.dp),
                    preset = GlassPreset.FLOATING,
                    customTint = glassTint.copy(alpha = 0.88f),
                    overrideTintAlpha = 0.66f,
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(vertical = 8.dp)
                .testTag("player_more_popover"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val isDownloaded = episode.localFilePath != null
                PopoverGridAction(
                    icon = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Outlined.CloudDownload,
                    label = if (isDownloaded) "Saved" else "Save",
                    tint = if (isDownloaded) dynamicAccent else Color.White,
                    onClick = {
                        IcastsHaptics.tick(haptics)
                        dismissWithAnimation { onDownload() }
                    },
                    modifier = Modifier.weight(1f),
                )
                PopoverGridActionRes(
                    iconRes = if (episode.isFavourite) R.drawable.ic_sf_star_fill else R.drawable.ic_sf_star,
                    label = if (episode.isFavourite) "Starred" else "Favourite",
                    tint = if (episode.isFavourite) dynamicAccent else Color.White,
                    onClick = {
                        IcastsHaptics.tick(haptics)
                        dismissWithAnimation { onToggleFavourite() }
                    },
                    modifier = Modifier.weight(1f),
                )
                PopoverGridAction(
                    icon = Icons.Outlined.Share,
                    label = "Share",
                    tint = Color.White,
                    onClick = {
                        IcastsHaptics.tick(haptics)
                        dismissWithAnimation {
                            sharePodcastText(
                                context,
                                episode.title,
                                "${episode.title} — ${episode.podcastTitle}\n${episode.audioUrl}",
                            )
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.12f), modifier = Modifier.padding(vertical = 4.dp))

            PopoverMenuRow(
                icon = Icons.Outlined.PlaylistPlay,
                label = "Play Next",
                onClick = {
                    IcastsHaptics.tick(haptics)
                    dismissWithAnimation { onPlayNext() }
                },
            )
            PopoverMenuRow(
                icon = Icons.Outlined.PlaylistAdd,
                label = "Add to Queue",
                onClick = {
                    IcastsHaptics.tick(haptics)
                    dismissWithAnimation { onAddToQueue() }
                },
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.12f), modifier = Modifier.padding(vertical = 4.dp))

            PopoverMenuRow(
                icon = Icons.Outlined.Podcasts,
                label = "Go to Show",
                onClick = {
                    IcastsHaptics.tick(haptics)
                    dismissWithAnimation { onGoToShow() }
                },
            )
            PopoverMenuRow(
                icon = Icons.Outlined.GraphicEq,
                label = "Voice Boost",
                trailingText = if (voiceBoostEnabled) "ON" else null,
                trailingColor = dynamicAccent,
                onClick = {
                    IcastsHaptics.tick(haptics)
                    dismissWithAnimation { onToggleVoiceBoost() }
                },
            )
            PopoverMenuRowRes(
                iconRes = R.drawable.ic_sf_quote_bubble,
                label = "Transcript",
                onClick = {
                    IcastsHaptics.tick(haptics)
                    dismissWithAnimation { onOpenTranscript() }
                },
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.12f), modifier = Modifier.padding(vertical = 4.dp))

            PopoverMenuRow(
                icon = Icons.Outlined.Speed,
                label = "Playback Speed",
                trailingText = "${if (playbackSpeed % 1f == 0f) playbackSpeed.toInt() else playbackSpeed}×",
                trailingColor = if (playbackSpeed != 1f) dynamicAccent else IcastsTextSecondary,
                onClick = {
                    IcastsHaptics.tick(haptics)
                    dismissWithAnimation { onOpenSpeed() }
                },
            )
            PopoverMenuRow(
                icon = Icons.Outlined.Timer,
                label = "Sleep timer",
                trailingText = if (sleepTimerRemainingSec > 0) "${(sleepTimerRemainingSec + 59) / 60}m" else null,
                trailingColor = dynamicAccent,
                onClick = {
                    IcastsHaptics.tick(haptics)
                    dismissWithAnimation { onOpenSleepTimer() }
                },
            )
            PopoverMenuRowRes(
                iconRes = R.drawable.ic_sf_airplay_audio,
                label = "Audio devices",
                onClick = {
                    IcastsHaptics.tick(haptics)
                    dismissWithAnimation { onOpenAudioDevices() }
                },
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.12f), modifier = Modifier.padding(vertical = 4.dp))

            if (onTogglePlayed != null) {
                PopoverMenuRow(
                    icon = if (episode.isPlayed) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                    label = if (episode.isPlayed) "Mark as Unplayed" else "Mark as Played",
                    trailingText = if (episode.isPlayed) "PLAYED" else null,
                    trailingColor = dynamicAccent,
                    onClick = {
                        IcastsHaptics.tick(haptics)
                        dismissWithAnimation { onTogglePlayed() }
                    },
                )
            }
            if (onOpenEpisodeInfo != null) {
                PopoverMenuRow(
                    icon = Icons.Outlined.Info,
                    label = "Episode Details",
                    onClick = {
                        IcastsHaptics.tick(haptics)
                        dismissWithAnimation { onOpenEpisodeInfo() }
                    },
                )
            }
            PopoverMenuRow(
                icon = Icons.Outlined.MoreHoriz,
                label = "More...",
                onClick = {
                    IcastsHaptics.tick(haptics)
                    dismissWithAnimation { onOpenMoreSheet() }
                },
            )
        }
    }
}

@Composable
private fun PopoverGridAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .iosPressScale(interaction, pressedScale = 0.92f, reduceMotion = reduceMotion)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
            color = IcastsTextPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun PopoverGridActionRes(
    @DrawableRes iconRes: Int,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .iosPressScale(interaction, pressedScale = 0.92f, reduceMotion = reduceMotion)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(painter = painterResource(iconRes), contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
            color = IcastsTextPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun PopoverMenuRow(
    icon: ImageVector,
    label: String,
    trailingText: String? = null,
    trailingColor: Color = IcastsTextSecondary,
    onClick: () -> Unit,
) {
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .iosPressScale(interaction, pressedScale = 0.97f, reduceMotion = reduceMotion)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = IcastsTextPrimary,
            )
        }
        if (trailingText != null) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = trailingColor,
            )
        }
    }
}

@Composable
private fun PopoverMenuRowRes(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .iosPressScale(interaction, pressedScale = 0.97f, reduceMotion = reduceMotion)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(painter = painterResource(iconRes), contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = IcastsTextPrimary,
        )
    }
}
