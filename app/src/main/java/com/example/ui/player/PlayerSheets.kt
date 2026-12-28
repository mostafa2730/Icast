package com.example.ui.player

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BluetoothAudio
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.PlaylistAddCheck
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.example.data.local.GlassPreset
import com.example.ui.glass.LocalBackdrop
import com.example.ui.glass.icastsGlass
import com.example.R
import com.example.data.model.AudioOutputDeviceInfo
import com.example.data.model.AudioOutputType
import com.example.data.model.ChapterItem
import com.example.data.model.EpisodeEntity
import com.example.data.model.ListeningInsights
import com.example.data.model.PlaybackPresetEntity
import com.example.data.model.PodcastSettingsEntity
import com.example.player.AudioEqPreset
import com.example.player.LoudnessBoostLevel
import com.example.player.SleepTimerOption
import com.example.ui.components.PodcastArtwork
import com.example.ui.components.SkipIntervalIcon
import com.example.ui.components.formatFileSize
import com.example.ui.components.formatSpeedLabel
import com.example.ui.components.formatTimeMs
import com.example.ui.glass.GlassButton
import com.example.ui.glass.GlassSlider
import com.example.ui.glass.GlassSwitch
import com.example.ui.glass.LocalAppearanceSettings
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.LocalIcastsColors
import com.example.ui.theme.iosPressScale
import com.example.ui.theme.readableOnAccent
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults

private data class AdaptiveSheetTokens(
    val isLight: Boolean,
    val surfaceTint: Color,
    val surfaceTintAlpha: Float,
    val scrimMaxAlpha: Float,
    val cardBg: Color,
    val cardBorder: Color,
    val wellBg: Color,
    val iconBadgeBg: Color,
    val sheenTop: Color,
    val rimTop: Color,
    val rimBottom: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val handleCenter: Color,
)

@Composable
private fun rememberSheetTokens(): AdaptiveSheetTokens {
    val palette = LocalIcastsColors.current
    return remember(palette.isLight, palette.textPrimary, palette.textSecondary) {
        if (palette.isLight) {
            AdaptiveSheetTokens(
                isLight = true,
                surfaceTint = Color(0xFFF6F6FC),
                surfaceTintAlpha = 0.80f,
                scrimMaxAlpha = 0.24f,
                cardBg = Color.White.copy(alpha = 0.72f),
                cardBorder = Color.Black.copy(alpha = 0.09f),
                wellBg = Color(0xFFEBEBF3),
                iconBadgeBg = Color.Black.copy(alpha = 0.06f),
                sheenTop = Color.White.copy(alpha = 0.56f),
                rimTop = Color.White.copy(alpha = 0.90f),
                rimBottom = Color.Black.copy(alpha = 0.09f),
                textPrimary = palette.textPrimary,
                textSecondary = palette.textSecondary,
                handleCenter = Color.Black.copy(alpha = 0.28f),
            )
        } else {
            AdaptiveSheetTokens(
                isLight = false,
                surfaceTint = Color(0xFF10131A),
                surfaceTintAlpha = 0.68f,
                scrimMaxAlpha = 0.46f,
                cardBg = Color(0xFF1A1E27).copy(alpha = 0.72f),
                cardBorder = Color.White.copy(alpha = 0.12f),
                wellBg = Color(0xFF101216),
                iconBadgeBg = Color.White.copy(alpha = 0.10f),
                sheenTop = Color.White.copy(alpha = 0.10f),
                rimTop = Color.White.copy(alpha = 0.24f),
                rimBottom = Color.White.copy(alpha = 0.08f),
                textPrimary = palette.textPrimary,
                textSecondary = palette.textSecondary,
                handleCenter = Color.White.copy(alpha = 0.50f),
            )
        }
    }
}

@Composable
fun GlassSheetContainer(
    title: String,
    accent: Color = Color.White,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val backdrop = LocalBackdrop.current
    val settings = LocalAppearanceSettings.current
    val tokens = rememberSheetTokens()
    val scope = rememberCoroutineScope()
    val reveal = remember { Animatable(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(900f) }
    var isDismissing by remember { mutableStateOf(false) }

    fun dismissAnimated() {
        if (isDismissing) return
        isDismissing = true
        scope.launch {
            if (settings.reduceMotion) {
                reveal.snapTo(0f)
            } else {
                reveal.animateTo(0f, IcastsMotion.iosInteractiveSpring())
            }
            onDismiss()
        }
    }

    LaunchedEffect(Unit) {
        if (settings.reduceMotion) {
            reveal.snapTo(1f)
        } else {
            reveal.animateTo(1f, IcastsMotion.iosOverlaySpring())
        }
    }

    BackHandler { dismissAnimated() }

    val clampedReveal = reveal.value.coerceIn(0f, 1f)
    val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    val scrimAlpha = (tokens.scrimMaxAlpha * clampedReveal * (1f - (dragOffsetY / sheetHeightPx.coerceAtLeast(1f)).coerceIn(0f, 0.85f)))

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { dismissAnimated() },
            ),
    ) {
        val maxSheetHeight = maxHeight * 0.88f
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .heightIn(max = maxSheetHeight)
                .onSizeChanged { if (it.height > 0) sheetHeightPx = it.height.toFloat() }
                .graphicsLayer {
                    val hiddenOffset = (1f - reveal.value) * sheetHeightPx.coerceAtLeast(420f)
                    translationY = (hiddenOffset + dragOffsetY).coerceAtLeast(0f)
                    alpha = (clampedReveal * 1.6f).coerceIn(0f, 1f)
                }
                .icastsGlass(
                    backdrop = backdrop,
                    shape = sheetShape,
                    preset = GlassPreset.FLOATING,
                    customTint = tokens.surfaceTint,
                    overrideTintAlpha = tokens.surfaceTintAlpha,
                    enableLens = false,
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            // Drag handle + title header area (supports pull-down to dismiss)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragOffsetY > 110f) {
                                    dismissAnimated()
                                } else {
                                    scope.launch {
                                        val start = dragOffsetY
                                        val snap = Animatable(start)
                                        snap.animateTo(0f, IcastsMotion.iosInteractiveSpring()) {
                                            dragOffsetY = value
                                        }
                                    }
                                }
                            },
                            onDragCancel = { dragOffsetY = 0f },
                            onVerticalDrag = { _, delta ->
                                dragOffsetY = (dragOffsetY + delta).coerceAtLeast(0f)
                            },
                        )
                    }
                    .padding(horizontal = 20.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 12.dp, bottom = 10.dp)
                        .width(42.dp)
                        .height(4.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    accent.copy(alpha = 0.34f),
                                    tokens.handleCenter,
                                    accent.copy(alpha = 0.34f),
                                )
                            )
                        )
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.45).sp,
                    ),
                    color = tokens.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                content()
            }
        }
    }
}

/**
 * Real Android Audio Output + Equalizer + LoudnessEnhancer bottom sheet:
 * - Displays actual AudioManager output devices with circular badges & dynamic-accent checkmark
 * - Launches the real Android system Output Switcher / Bluetooth Settings
 * - Controls real hardware STREAM_MUSIC volume
 * - Real 5-band Equalizer presets & LoudnessEnhancer boost bound to Media3's audio session ID
 * - Shows live AudioManager output sample rate & buffer pipeline details
 */
@Composable
fun AudioOutputSheet(
    devices: List<AudioOutputDeviceInfo>,
    volumeFraction: Float,
    playbackSpeed: Float = 1.0f,
    skipSilenceEnabled: Boolean = false,
    voiceBoostEnabled: Boolean = false,
    accent: Color = Color.White,
    eqPreset: AudioEqPreset = AudioEqPreset.FLAT,
    loudnessBoostMb: Int = 0,
    isEqualizerSupported: Boolean = true,
    onSelectEqPreset: (AudioEqPreset) -> Unit = {},
    onSelectLoudnessBoost: (Int) -> Unit = {},
    onToggleVoiceBoost: () -> Unit = {},
    onVolumeChange: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val tokens = rememberSheetTokens()
    var showPipelineDetails by remember { mutableStateOf(false) }

    val selectedBoostLevel = remember(loudnessBoostMb, voiceBoostEnabled) {
        when {
            loudnessBoostMb > 0 -> LoudnessBoostLevel.fromGainMb(loudnessBoostMb)
            voiceBoostEnabled -> LoudnessBoostLevel.STRONG
            else -> LoudnessBoostLevel.OFF
        }
    }

    val audioPipelineSummary = remember(context) {
        val manager = context.getSystemService(android.content.Context.AUDIO_SERVICE) as? android.media.AudioManager
        val sampleRateHz = manager?.getProperty(android.media.AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()
        val framesPerBuffer = manager?.getProperty(android.media.AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull()
        val khz = sampleRateHz?.let { String.format(java.util.Locale.US, "%.1f kHz", it / 1000.0).replace(".0 ", " ") }
        Triple(
            khz ?: "System output",
            framesPerBuffer,
            sampleRateHz,
        )
    }

    GlassSheetContainer(title = "Audio output", accent = accent, onDismiss = onDismiss) {
        // Real active & connected AudioManager output devices
        devices.forEach { device ->
            val icon = when (device.type) {
                AudioOutputType.SPEAKER -> Icons.Outlined.Smartphone
                AudioOutputType.WIRED_HEADSET -> Icons.Outlined.Headphones
                AudioOutputType.BLUETOOTH -> Icons.Outlined.BluetoothAudio
                AudioOutputType.USB -> Icons.Outlined.Usb
                AudioOutputType.OTHER -> Icons.Outlined.Smartphone
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (device.isActive) accent.copy(alpha = 0.14f) else tokens.cardBg)
                    .background(
                        Brush.verticalGradient(
                            0.0f to tokens.sheenTop.copy(alpha = if (device.isActive) tokens.sheenTop.alpha else tokens.sheenTop.alpha * 0.72f),
                            0.55f to Color.Transparent,
                        )
                    )
                    .border(
                        width = if (device.isActive) 0.95.dp else 0.7.dp,
                        brush = Brush.verticalGradient(
                            if (device.isActive) {
                                listOf(accent.copy(alpha = 0.65f), accent.copy(alpha = 0.25f))
                            } else {
                                listOf(tokens.rimTop, tokens.cardBorder)
                            }
                        ),
                        shape = RoundedCornerShape(20.dp),
                    )
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (device.isActive) accent.copy(alpha = 0.18f) else tokens.iconBadgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = if (device.isActive) accent else tokens.textPrimary,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = device.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textPrimary,
                    )
                    Text(
                        text = device.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                    )
                }
                if (device.isActive) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Active output",
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // System Output Switcher row
        val switcherInteraction = remember { MutableInteractionSource() }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .iosPressScale(switcherInteraction, pressedScale = 0.97f, reduceMotion = reduceMotion)
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.cardBg)
                .background(
                    Brush.verticalGradient(
                        0.0f to tokens.sheenTop.copy(alpha = tokens.sheenTop.alpha * 0.72f),
                        0.55f to Color.Transparent,
                    )
                )
                .border(
                    width = 0.7.dp,
                    brush = Brush.verticalGradient(
                        listOf(tokens.rimTop, tokens.cardBorder)
                    ),
                    shape = RoundedCornerShape(20.dp),
                )
                .clickable(interactionSource = switcherInteraction, indication = null) {
                    IcastsHaptics.tick(haptics)
                    val launched = runCatching {
                        val panelIntent = Intent("com.android.settings.panel.action.MEDIA_OUTPUT").apply {
                            putExtra("com.android.settings.panel.extra.PACKAGE_NAME", context.packageName)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(panelIntent)
                    }.isSuccess
                    if (!launched) {
                        runCatching {
                            context.startActivity(
                                Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                    onDismiss()
                }
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(tokens.iconBadgeBg)
                    .border(0.6.dp, tokens.cardBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_sf_airplay_audio),
                    contentDescription = "System audio outputs",
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(21.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Output Switcher",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.textPrimary,
                )
                Text(
                    text = "Bluetooth, speakers & system audio",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open output switcher",
                tint = tokens.textSecondary,
                modifier = Modifier.size(20.dp),
            )
        }

        // Sleek hardware volume slider row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.cardBg)
                .border(0.65.dp, tokens.cardBorder, RoundedCornerShape(20.dp))
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Volume",
                tint = accent.copy(alpha = 0.88f),
                modifier = Modifier.size(20.dp),
            )
            GlassSlider(
                value = volumeFraction,
                onValueChange = onVolumeChange,
                trackHeight = 5.dp,
                modifier = Modifier.weight(1f),
            )
        }

        // Real Hardware Equalizer Presets + LoudnessEnhancer Boost card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.cardBg)
                .border(0.65.dp, tokens.cardBorder, RoundedCornerShape(20.dp))
                .padding(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Equalizer",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary,
                    )
                    Text(
                        text = eqPreset.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = accent,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(AudioEqPreset.entries) { preset ->
                    val selected = preset == eqPreset
                    SheetAccentPill(
                        label = preset.label,
                        selected = selected,
                        accent = accent,
                        enabled = isEqualizerSupported || preset == AudioEqPreset.FLAT,
                        onClick = {
                            IcastsHaptics.tick(haptics)
                            onSelectEqPreset(preset)
                        },
                    )
                }
            }

            if (!isEqualizerSupported) {
                Text(
                    text = "Hardware Equalizer is unavailable on this output device.",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Loudness Boost",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textPrimary,
                    )
                    Text(
                        text = selectedBoostLevel.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = accent,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LoudnessBoostLevel.entries.forEach { level ->
                        val active = level == selectedBoostLevel
                        val interaction = remember(level) { MutableInteractionSource() }
                        val bg by animateColorAsState(
                            targetValue = if (active) accent else tokens.wellBg,
                            animationSpec = IcastsMotion.iosInteractiveSpring(),
                            label = "boost_bg",
                        )
                        val ink by animateColorAsState(
                            targetValue = if (active) readableOnAccent(accent) else tokens.textSecondary,
                            animationSpec = IcastsMotion.iosInteractiveSpring(),
                            label = "boost_ink",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .iosPressScale(interaction, pressedScale = 0.93f, reduceMotion = reduceMotion)
                                .clickable(interactionSource = interaction, indication = null) {
                                    IcastsHaptics.tick(haptics)
                                    onSelectLoudnessBoost(level.gainMb)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bg)
                                    .border(0.6.dp, if (active) accent else tokens.cardBorder, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = level.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = ink,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Real Audio Pipeline row
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.cardBg)
                .border(0.65.dp, tokens.cardBorder, RoundedCornerShape(20.dp))
                .clickable {
                    IcastsHaptics.tick(haptics)
                    showPipelineDetails = !showPipelineDetails
                }
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(tokens.iconBadgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Audio Pipeline",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textPrimary,
                    )
                    Text(
                        text = "Media3 ExoPlayer • ${audioPipelineSummary.first}",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Toggle pipeline details",
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (showPipelineDetails) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.wellBg)
                        .border(0.5.dp, tokens.cardBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    audioPipelineSummary.third?.let {
                        Text("Output Sample Rate: $it Hz", style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary.copy(alpha = 0.86f))
                    }
                    audioPipelineSummary.second?.let {
                        Text("Frames per Buffer: $it", style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary.copy(alpha = 0.86f))
                    }
                    Text("Playback Speed: ${if (playbackSpeed % 1f == 0f) "${playbackSpeed.toInt()}x" else "${playbackSpeed}x"}", style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary.copy(alpha = 0.86f))
                    Text("Skip Silence: ${if (skipSilenceEnabled) "Enabled" else "Off"}", style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary.copy(alpha = 0.86f))
                    Text("EQ Preset: ${eqPreset.label}", style = MaterialTheme.typography.bodySmall, color = accent)
                    Text("Loudness Boost: ${selectedBoostLevel.label}", style = MaterialTheme.typography.bodySmall, color = accent)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Voice Boost",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textPrimary,
                    )
                    Text(
                        text = "Quick toggle for quiet speech (+6.5 dB)",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                    )
                }
                GlassSwitch(
                    checked = selectedBoostLevel != LoudnessBoostLevel.OFF,
                    onCheckedChange = { enabled ->
                        IcastsHaptics.tick(haptics)
                        onSelectLoudnessBoost(if (enabled) LoudnessBoostLevel.STRONG.gainMb else 0)
                    },
                )
            }
        }
    }
}

@Composable
fun PlaybackSpeedSheet(
    currentSpeed: Float,
    showTitle: String? = null,
    rememberForShow: Boolean = false,
    playbackPresets: List<PlaybackPresetEntity> = emptyList(),
    accent: Color = Color.White,
    onSelectSpeed: (Float) -> Unit,
    onToggleRememberForShow: ((Boolean) -> Unit)? = null,
    onApplyPreset: ((PlaybackPresetEntity) -> Unit)? = null,
    onSavePreset: ((String) -> Unit)? = null,
    onDeletePreset: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val tokens = rememberSheetTokens()
    val presets = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
    val selectedInk = remember(accent) { readableOnAccent(accent) }
    var localSpeed by remember(currentSpeed) {
        mutableFloatStateOf(((currentSpeed * 10f).roundToInt() / 10f).coerceIn(0.5f, 3.0f))
    }
    var showSavePresetInput by remember { mutableStateOf(false) }
    var newPresetName by remember { mutableStateOf("") }

    GlassSheetContainer(title = "Playback speed", accent = accent, onDismiss = onDismiss) {
        // Fine-grained 0.1x readout + stepper + slider
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.cardBg)
                .border(0.65.dp, tokens.cardBorder, RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable {
                            val next = ((localSpeed - 0.1f) * 10f).roundToInt() / 10f
                            val clamped = next.coerceIn(0.5f, 3.0f)
                            if (clamped != localSpeed) {
                                localSpeed = clamped
                                IcastsHaptics.tick(haptics)
                                onSelectSpeed(clamped)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(tokens.iconBadgeBg)
                            .border(0.6.dp, tokens.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrease speed by 0.1x",
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatSpeedLabel(localSpeed),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = accent,
                    )
                    Text(
                        text = "Fine adjust (0.1× steps)",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable {
                            val next = ((localSpeed + 0.1f) * 10f).roundToInt() / 10f
                            val clamped = next.coerceIn(0.5f, 3.0f)
                            if (clamped != localSpeed) {
                                localSpeed = clamped
                                IcastsHaptics.tick(haptics)
                                onSelectSpeed(clamped)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(tokens.iconBadgeBg)
                            .border(0.6.dp, tokens.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Increase speed by 0.1x",
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Slider(
                value = localSpeed,
                onValueChange = { raw ->
                    val stepped = ((raw * 10f).roundToInt() / 10f).coerceIn(0.5f, 3.0f)
                    if (stepped != localSpeed) {
                        localSpeed = stepped
                        IcastsHaptics.tick(haptics)
                        onSelectSpeed(stepped)
                    }
                },
                valueRange = 0.5f..3.0f,
                steps = 24,
                colors = SliderDefaults.colors(
                    thumbColor = if (tokens.isLight) accent else Color.White,
                    activeTrackColor = accent,
                    inactiveTrackColor = tokens.textPrimary.copy(alpha = 0.16f),
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent,
                ),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("0.5×", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                Text("1.0×", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                Text("2.0×", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                Text("3.0×", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            }
        }

        // Quick preset chips
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            presets.chunked(3).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { speed ->
                        val active = abs(speed - currentSpeed) < 0.01f
                        val interaction = remember(speed) { MutableInteractionSource() }
                        val bg by animateColorAsState(
                            targetValue = if (active) accent else tokens.cardBg,
                            animationSpec = IcastsMotion.iosInteractiveSpring(),
                            label = "speed_bg",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .iosPressScale(interaction, pressedScale = 0.94f, reduceMotion = reduceMotion)
                                .clip(RoundedCornerShape(16.dp))
                                .background(bg)
                                .border(0.65.dp, if (active) accent else tokens.cardBorder, RoundedCornerShape(16.dp))
                                .clickable(interactionSource = interaction, indication = null) {
                                    IcastsHaptics.tick(haptics)
                                    localSpeed = speed
                                    onSelectSpeed(speed)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = formatSpeedLabel(speed),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (active) selectedInk else tokens.textPrimary,
                            )
                        }
                    }
                }
            }
        }

        // Per-show speed memory toggle
        if (showTitle != null && onToggleRememberForShow != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.cardBg)
                    .border(0.65.dp, tokens.cardBorder, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Remember speed for this show",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textPrimary,
                    )
                    Text(
                        text = showTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                GlassSwitch(
                    checked = rememberForShow,
                    onCheckedChange = { enabled ->
                        IcastsHaptics.tick(haptics)
                        onToggleRememberForShow(enabled)
                    },
                )
            }
        }

        // Saved Playback Presets (Speed + EQ + Boost + Skip Silence)
        if (onApplyPreset != null || onSavePreset != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.cardBg)
                    .border(0.65.dp, tokens.cardBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Playback Presets",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary,
                    )
                    if (onSavePreset != null) {
                        Text(
                            text = if (showSavePresetInput) "Cancel" else "+ Save Current",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    IcastsHaptics.tick(haptics)
                                    showSavePresetInput = !showSavePresetInput
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                if (showSavePresetInput && onSavePreset != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.wellBg)
                                .border(0.6.dp, tokens.cardBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            BasicTextField(
                                value = newPresetName,
                                onValueChange = { newPresetName = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.textPrimary),
                                cursorBrush = SolidColor(accent),
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { inner ->
                                    if (newPresetName.isEmpty()) Text("Preset name (e.g. Commute)", color = tokens.textSecondary)
                                    inner()
                                },
                            )
                        }
                        GlassButton(
                            onClick = {
                                val trimmed = newPresetName.trim()
                                if (trimmed.isNotEmpty()) {
                                    IcastsHaptics.confirm(haptics)
                                    onSavePreset(trimmed)
                                    newPresetName = ""
                                    showSavePresetInput = false
                                }
                            },
                            enabled = newPresetName.isNotBlank(),
                            tint = accent,
                        ) {
                            Text("Save", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = readableOnAccent(accent))
                        }
                    }
                }
                if (playbackPresets.isEmpty()) {
                    Text(
                        text = "Save your favorite speed, EQ & voice boost combination.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(playbackPresets, key = { it.id }) { preset ->
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(tokens.wellBg)
                                    .border(0.65.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(50))
                                    .clickable {
                                        IcastsHaptics.confirm(haptics)
                                        localSpeed = preset.speed
                                        onApplyPreset?.invoke(preset)
                                    }
                                    .padding(
                                        start = 12.dp,
                                        end = if (onDeletePreset != null) 6.dp else 12.dp,
                                        top = 7.dp,
                                        bottom = 7.dp,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "${preset.name} • ${formatSpeedLabel(preset.speed)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = tokens.textPrimary,
                                )
                                if (onDeletePreset != null) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable {
                                                IcastsHaptics.tick(haptics)
                                                onDeletePreset(preset.id)
                                            }
                                            .padding(4.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete preset ${preset.name}",
                                            tint = tokens.textSecondary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SleepTimerSheet(
    currentOption: SleepTimerOption,
    remainingSec: Int = 0,
    isFading: Boolean = false,
    accent: Color = Color.White,
    onSelect: (SleepTimerOption) -> Unit,
    onExtend5Min: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val tokens = rememberSheetTokens()
    GlassSheetContainer(title = "Sleep timer", accent = accent, onDismiss = onDismiss) {
        if (remainingSec > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(0.75.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (isFading) "Fading out..." else "Timer active",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary,
                    )
                    Text(
                        text = formatTimeMs(remainingSec * 1000L),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = accent,
                    )
                }
                GlassButton(
                    onClick = {
                        IcastsHaptics.confirm(haptics)
                        onExtend5Min()
                        onDismiss()
                    },
                    tint = accent,
                ) {
                    Text("+5 min", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = readableOnAccent(accent))
                }
            }
        }
        Text(
            text = "Audio smoothly fades out during the final 10 seconds.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
        )
        SleepTimerOption.entries.forEach { option ->
            val selected = option == currentOption
            SheetOptionRow(
                label = option.label,
                trailingCheck = selected,
                accent = accent,
                onClick = {
                    IcastsHaptics.tick(haptics)
                    onSelect(option)
                    onDismiss()
                },
            )
        }
    }
}

@Composable
fun BookmarkNoteSheet(
    episodeTitle: String,
    positionMs: Long,
    initialNote: String = "",
    accent: Color = Color.White,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val tokens = rememberSheetTokens()
    var note by remember(episodeTitle, positionMs, initialNote) { mutableStateOf(initialNote) }
    GlassSheetContainer(title = "Save bookmark", accent = accent, onDismiss = onDismiss) {
        Text(
            text = "$episodeTitle • ${formatTimeMs(positionMs)}",
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = accent,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(tokens.cardBg)
                .border(0.7.dp, tokens.cardBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
            BasicTextField(
                value = note,
                onValueChange = { note = it },
                maxLines = 3,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = tokens.textPrimary),
                cursorBrush = SolidColor(accent),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (note.isEmpty()) Text("Optional note about this moment...", color = tokens.textSecondary)
                    inner()
                },
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            GlassButton(
                onClick = {
                    IcastsHaptics.confirm(haptics)
                    onSave(note)
                    onDismiss()
                },
                tint = accent,
            ) {
                Text("Save moment", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = readableOnAccent(accent))
            }
        }
    }
}

@Composable
fun PodcastSettingsSheet(
    podcastTitle: String,
    initialSettings: PodcastSettingsEntity,
    accent: Color = Color.White,
    onSave: (PodcastSettingsEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val tokens = rememberSheetTokens()
    var selectedSpeed by remember(initialSettings) { mutableStateOf(initialSettings.customSpeed) }
    var skipIntro by remember(initialSettings) { mutableStateOf(initialSettings.skipIntroSec) }
    var skipOutro by remember(initialSettings) { mutableStateOf(initialSettings.skipOutroSec) }
    var voiceBoost by remember(initialSettings) { mutableStateOf(initialSettings.voiceBoostEnabled) }

    val speedOptions = listOf(null, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
    val trimPresets = listOf(0, 15, 30, 45, 60, 90)

    GlassSheetContainer(title = "Show settings", accent = accent, onDismiss = onDismiss) {
        Text(
            text = podcastTitle,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
        )
        Text(
            text = "Custom playback speed",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = tokens.textPrimary,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(
                count = speedOptions.size,
                key = { idx -> speedOptions[idx]?.toString() ?: "default" },
            ) { idx ->
                val speed = speedOptions[idx]
                SheetAccentPill(
                    label = speed?.let { if (it % 1f == 0f) "${it.toInt()}x" else "${it}x" } ?: "Default",
                    selected = speed == selectedSpeed,
                    accent = accent,
                    onClick = {
                        IcastsHaptics.tick(haptics)
                        selectedSpeed = speed
                    },
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.cardBg)
                .border(0.65.dp, tokens.cardBorder, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Skip intro", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                Text(
                    text = if (skipIntro == 0) "Off" else "${skipIntro}s",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
                    color = accent,
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(
                    count = trimPresets.size,
                    key = { idx -> "intro_${trimPresets[idx]}" },
                ) { idx ->
                    val sec = trimPresets[idx]
                    SheetAccentPill(
                        label = if (sec == 0) "Off" else "${sec}s",
                        selected = skipIntro == sec,
                        accent = accent,
                        onClick = {
                            IcastsHaptics.tick(haptics)
                            skipIntro = sec
                        },
                    )
                }
            }
            GlassSlider(
                value = (skipIntro / 180f).coerceIn(0f, 1f),
                onValueChange = { skipIntro = ((it * 180f).toInt() / 5) * 5 },
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Skip outro", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                Text(
                    text = if (skipOutro == 0) "Off" else "${skipOutro}s",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
                    color = accent,
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(
                    count = trimPresets.size,
                    key = { idx -> "outro_${trimPresets[idx]}" },
                ) { idx ->
                    val sec = trimPresets[idx]
                    SheetAccentPill(
                        label = if (sec == 0) "Off" else "${sec}s",
                        selected = skipOutro == sec,
                        accent = accent,
                        onClick = {
                            IcastsHaptics.tick(haptics)
                            skipOutro = sec
                        },
                    )
                }
            }
            GlassSlider(
                value = (skipOutro / 180f).coerceIn(0f, 1f),
                onValueChange = { skipOutro = ((it * 180f).toInt() / 5) * 5 },
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.cardBg)
                .border(0.65.dp, tokens.cardBorder, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Voice Boost for this show", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                Text("Auto-enables speech clarity boost", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }
            GlassSwitch(
                checked = voiceBoost,
                onCheckedChange = {
                    IcastsHaptics.tick(haptics)
                    voiceBoost = it
                },
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            GlassButton(
                onClick = {
                    IcastsHaptics.confirm(haptics)
                    onSave(
                        initialSettings.copy(
                            customSpeed = selectedSpeed,
                            skipIntroSec = skipIntro,
                            skipOutroSec = skipOutro,
                            voiceBoostEnabled = voiceBoost,
                        )
                    )
                    onDismiss()
                },
                tint = accent,
            ) {
                Text("Save settings", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = readableOnAccent(accent))
            }
        }
    }
}

@Composable
fun ChaptersSheet(
    chapters: List<ChapterItem>,
    positionMs: Long,
    accent: Color = Color.White,
    onSeek: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val tokens = rememberSheetTokens()
    GlassSheetContainer(title = "Chapters", accent = accent, onDismiss = onDismiss) {
        chapters.forEachIndexed { idx, chapter ->
            val nextStart = chapters.getOrNull(idx + 1)?.startMs ?: Long.MAX_VALUE
            val isCurrent = positionMs >= chapter.startMs && positionMs < nextStart
            val interaction = remember(idx) { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .iosPressScale(interaction, pressedScale = 0.98f, reduceMotion = reduceMotion)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isCurrent) accent.copy(alpha = 0.16f) else tokens.cardBg)
                    .border(0.65.dp, if (isCurrent) accent.copy(alpha = 0.44f) else tokens.cardBorder, RoundedCornerShape(16.dp))
                    .clickable(interactionSource = interaction, indication = null) {
                        IcastsHaptics.tick(haptics)
                        onSeek(chapter.startMs)
                        onDismiss()
                    }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    chapter.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = tokens.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    formatTimeMs(chapter.startMs),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = accent,
                )
            }
        }
    }
}

@Composable
fun EpisodeOptionsSheet(
    episode: EpisodeEntity,
    downloadProgress: Float?,
    accent: Color = Color.White,
    showPlaybackTools: Boolean = false,
    playbackSpeed: Float = 1.0f,
    skipBackSeconds: Int = 15,
    skipForwardSeconds: Int = 30,
    voiceBoostEnabled: Boolean = false,
    sleepTimerRemainingSec: Int = 0,
    isSleepTimerFading: Boolean = false,
    sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    bookmarkCount: Int = 0,
    chaptersCount: Int = 0,
    onOpenSpeed: (() -> Unit)? = null,
    onOpenSleepTimer: (() -> Unit)? = null,
    onExtendSleepTimer: (() -> Unit)? = null,
    onToggleVoiceBoost: (() -> Unit)? = null,
    onAddBookmark: (() -> Unit)? = null,
    onOpenChapters: (() -> Unit)? = null,
    onShareQuoteCard: (() -> Unit)? = null,
    onSkipBack: (() -> Unit)? = null,
    onSkipForward: (() -> Unit)? = null,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavourite: () -> Unit,
    onTogglePlayed: () -> Unit,
    onDownload: () -> Unit,
    onDeleteDownload: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = rememberSheetTokens()
    GlassSheetContainer(title = episode.title, accent = accent, onDismiss = onDismiss) {
        Text(
            text = buildString {
                append(episode.podcastTitle)
                if (episode.fileSizeBytes > 0L) append(" • ${formatFileSize(episode.fileSizeBytes)}")
            },
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
        )

        if (showPlaybackTools) {
            Text(
                text = "PLAYBACK TOOLS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = tokens.textSecondary,
                modifier = Modifier.padding(top = 4.dp),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onSkipBack != null) {
                    item {
                        SkipToolPillChip(
                            seconds = skipBackSeconds,
                            isForward = false,
                            accent = accent,
                            onClick = onSkipBack,
                        )
                    }
                }
                if (onSkipForward != null) {
                    item {
                        SkipToolPillChip(
                            seconds = skipForwardSeconds,
                            isForward = true,
                            accent = accent,
                            onClick = onSkipForward,
                        )
                    }
                }
                item {
                    ToolPillChip(
                        icon = Icons.Outlined.Speed,
                        label = formatSpeedLabel(playbackSpeed),
                        active = playbackSpeed != 1.0f,
                        accent = accent,
                        onClick = { onDismiss(); onOpenSpeed?.invoke() },
                    )
                }
                item {
                    ToolPillChip(
                        icon = Icons.Rounded.GraphicEq,
                        label = if (voiceBoostEnabled) "Boost On" else "Voice Boost",
                        active = voiceBoostEnabled,
                        accent = accent,
                        onClick = { onToggleVoiceBoost?.invoke() },
                    )
                }
                item {
                    val sleepLabel = when {
                        isSleepTimerFading -> "Fading ${sleepTimerRemainingSec}s"
                        sleepTimerRemainingSec > 0 -> formatTimeMs(sleepTimerRemainingSec * 1000L)
                        sleepTimerOption.minutes == -1 -> "End of ep"
                        else -> "Sleep"
                    }
                    ToolPillChip(
                        icon = Icons.Outlined.Bedtime,
                        label = sleepLabel,
                        active = sleepTimerRemainingSec > 0 || sleepTimerOption.minutes == -1,
                        accent = accent,
                        onClick = { onDismiss(); onOpenSleepTimer?.invoke() },
                    )
                }
                if (sleepTimerRemainingSec > 0) {
                    item {
                        ToolPillChip(
                            icon = Icons.Outlined.Bedtime,
                            label = "+5m",
                            active = isSleepTimerFading,
                            accent = accent,
                            onClick = { onExtendSleepTimer?.invoke() },
                        )
                    }
                }
                item {
                    ToolPillChipRes(
                        iconRes = R.drawable.ic_sf_bookmark,
                        label = if (bookmarkCount > 0) "Bookmark ($bookmarkCount)" else "Bookmark",
                        active = bookmarkCount > 0,
                        accent = accent,
                        onClick = { onDismiss(); onAddBookmark?.invoke() },
                    )
                }
                if (chaptersCount > 0) {
                    item {
                        ToolPillChipRes(
                            iconRes = R.drawable.ic_sf_list_bullet,
                            label = "$chaptersCount chapters",
                            active = false,
                            accent = accent,
                            onClick = { onDismiss(); onOpenChapters?.invoke() },
                        )
                    }
                }
            }
        }

        SheetActionItem(Icons.Rounded.QueuePlayNext, "Play next", accent) { onPlayNext(); onDismiss() }
        SheetActionItem(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to queue", accent) { onAddToQueue(); onDismiss() }
        SheetActionItemRes(
            if (episode.isFavourite) R.drawable.ic_sf_star_fill else R.drawable.ic_sf_star,
            if (episode.isFavourite) "Remove from Favourites" else "Add to Favourites",
            accent = if (episode.isFavourite) accent else tokens.textPrimary,
        ) { onToggleFavourite(); onDismiss() }
        SheetActionItem(
            Icons.Outlined.PlaylistAddCheck,
            if (episode.isPlayed) "Mark as unplayed" else "Mark as played",
            accent,
        ) { onTogglePlayed(); onDismiss() }

        if (episode.localFilePath != null) {
            SheetActionItem(Icons.Outlined.DeleteOutline, "Remove download", accent) { onDeleteDownload(); onDismiss() }
        } else {
            val label = if (downloadProgress != null) "Downloading ${(downloadProgress * 100).toInt()}%" else "Download episode"
            SheetActionItem(Icons.Outlined.Download, label, accent) { onDownload(); onDismiss() }
        }

        if (onShareQuoteCard != null) {
            SheetActionItem(Icons.Outlined.FormatQuote, "Share as quote card", accent) {
                onDismiss()
                onShareQuoteCard()
            }
        }

        SheetActionItem(Icons.Outlined.Share, "Share episode", accent) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "${episode.title} — ${episode.podcastTitle}\n${episode.audioUrl}")
            }
            context.startActivity(Intent.createChooser(intent, "Share episode"))
            onDismiss()
        }
    }
}

@Composable
private fun SheetAccentPill(
    label: String,
    selected: Boolean,
    accent: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val tokens = rememberSheetTokens()
    val interaction = remember(label) { MutableInteractionSource() }
    val selectedInk = remember(accent) { readableOnAccent(accent) }
    val bg by animateColorAsState(
        targetValue = if (selected) accent else tokens.wellBg,
        animationSpec = IcastsMotion.iosInteractiveSpring(),
        label = "sheet_pill_bg",
    )
    val ink by animateColorAsState(
        targetValue = when {
            selected -> selectedInk
            enabled -> tokens.textPrimary.copy(alpha = 0.90f)
            else -> tokens.textSecondary.copy(alpha = 0.45f)
        },
        animationSpec = IcastsMotion.iosInteractiveSpring(),
        label = "sheet_pill_ink",
    )
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .iosPressScale(interaction, pressedScale = 0.93f, reduceMotion = reduceMotion)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(bg)
                .border(0.7.dp, if (selected) accent else tokens.cardBorder, RoundedCornerShape(50))
                .padding(horizontal = 16.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = ink,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ToolPillChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val tokens = rememberSheetTokens()
    val interaction = remember(label) { MutableInteractionSource() }
    val fg = if (active) readableOnAccent(accent) else tokens.textPrimary
    Row(
        modifier = Modifier
            .height(48.dp)
            .iosPressScale(interaction, pressedScale = 0.93f, reduceMotion = reduceMotion)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) accent else tokens.cardBg)
            .border(0.65.dp, if (active) accent else tokens.cardBorder, RoundedCornerShape(14.dp))
            .clickable(interactionSource = interaction, indication = null) {
                IcastsHaptics.tick(haptics)
                onClick()
            }
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = fg,
        )
    }
}

@Composable
private fun SkipToolPillChip(
    seconds: Int,
    isForward: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val tokens = rememberSheetTokens()
    val interaction = remember(seconds, isForward) { MutableInteractionSource() }
    val label = if (isForward) "+${seconds}s" else "-${seconds}s"
    Row(
        modifier = Modifier
            .height(48.dp)
            .iosPressScale(interaction, pressedScale = 0.93f, reduceMotion = reduceMotion)
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.cardBg)
            .border(0.65.dp, tokens.cardBorder, RoundedCornerShape(14.dp))
            .clickable(interactionSource = interaction, indication = null) {
                IcastsHaptics.tick(haptics)
                onClick()
            }
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SkipIntervalIcon(
            seconds = seconds,
            isForward = isForward,
            tint = accent,
            size = 22.dp,
            contentDescription = null,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = tokens.textPrimary,
        )
    }
}

@Composable
private fun ToolPillChipRes(
    @DrawableRes iconRes: Int,
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val tokens = rememberSheetTokens()
    val interaction = remember(label) { MutableInteractionSource() }
    val fg = if (active) readableOnAccent(accent) else tokens.textPrimary
    Row(
        modifier = Modifier
            .height(48.dp)
            .iosPressScale(interaction, pressedScale = 0.93f, reduceMotion = reduceMotion)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) accent else tokens.cardBg)
            .border(0.65.dp, if (active) accent else tokens.cardBorder, RoundedCornerShape(14.dp))
            .clickable(interactionSource = interaction, indication = null) {
                IcastsHaptics.tick(haptics)
                onClick()
            }
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(painter = painterResource(iconRes), contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = fg,
        )
    }
}

@Composable
fun ListeningInsightsSheet(
    insights: ListeningInsights,
    accent: Color,
    onDismiss: () -> Unit,
) {
    val tokens = rememberSheetTokens()
    GlassSheetContainer(title = "Listening insights", accent = accent, onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            InsightMetricTile(
                label = "Minutes",
                value = insights.totalMinutesListened.toString(),
                accent = accent,
                modifier = Modifier.weight(1f),
            )
            InsightMetricTile(
                label = "Completed",
                value = insights.completedEpisodes.toString(),
                accent = accent,
                modifier = Modifier.weight(1f),
            )
            InsightMetricTile(
                label = "Bookmarks",
                value = insights.bookmarksCount.toString(),
                accent = accent,
                modifier = Modifier.weight(1f),
            )
        }

        if (insights.topShows.isNotEmpty()) {
            Text(
                text = "TOP SHOWS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = tokens.textSecondary,
                modifier = Modifier.padding(top = 6.dp),
            )
            insights.topShows.forEach { show ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.cardBg)
                        .border(0.65.dp, tokens.cardBorder, RoundedCornerShape(16.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PodcastArtwork(
                        url = show.artworkUrl,
                        contentDescription = show.title,
                        cornerRadius = 10.dp,
                        modifier = Modifier.size(44.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = show.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary,
                            maxLines = 1,
                        )
                        Text(
                            text = "${show.minutesListened}m • ${show.episodesTouched} ep",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = tokens.textSecondary,
                        )
                    }
                }
            }
        } else {
            Text(
                text = "Start listening to episodes and your stats will appear here automatically.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
            )
        }
    }
}

@Composable
private fun InsightMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val tokens = rememberSheetTokens()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.cardBg)
            .background(
                Brush.verticalGradient(
                    0.0f to tokens.sheenTop.copy(alpha = tokens.sheenTop.alpha * 0.75f),
                    0.5f to Color.Transparent,
                )
            )
            .border(
                width = 0.7.dp,
                brush = Brush.verticalGradient(
                    listOf(tokens.rimTop, tokens.cardBorder)
                ),
                shape = RoundedCornerShape(16.dp),
            )
            .padding(vertical = 14.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum",
            ),
            color = accent,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary,
        )
    }
}

@Composable
fun AddRssFeedSheet(
    accent: Color = Color.White,
    onAdd: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val tokens = rememberSheetTokens()
    var url by remember { mutableStateOf("") }
    GlassSheetContainer(title = "Add RSS feed", accent = accent, onDismiss = onDismiss) {
        Text(
            text = "Paste any public podcast RSS or Atom feed URL.",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(tokens.cardBg)
                .border(0.7.dp, tokens.cardBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
            BasicTextField(
                value = url,
                onValueChange = { url = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = tokens.textPrimary),
                cursorBrush = SolidColor(accent),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (url.isEmpty()) Text("https://example.com/feed.xml", color = tokens.textSecondary)
                    inner()
                },
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            GlassButton(
                onClick = {
                    IcastsHaptics.confirm(haptics)
                    onAdd(url)
                    onDismiss()
                },
                enabled = url.isNotBlank(),
                tint = accent,
            ) {
                Text(
                    "Subscribe",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = readableOnAccent(accent),
                )
            }
        }
    }
}

@Composable
private fun SheetOptionRow(
    label: String,
    trailingCheck: Boolean,
    accent: Color = Color.White,
    onClick: () -> Unit,
) {
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val tokens = rememberSheetTokens()
    val interaction = remember(label) { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .iosPressScale(interaction, pressedScale = 0.98f, reduceMotion = reduceMotion)
            .clip(RoundedCornerShape(16.dp))
            .background(if (trailingCheck) accent.copy(alpha = 0.14f) else tokens.cardBg)
            .background(
                Brush.verticalGradient(
                    0.0f to tokens.sheenTop.copy(alpha = if (trailingCheck) tokens.sheenTop.alpha else tokens.sheenTop.alpha * 0.7f),
                    0.55f to Color.Transparent,
                )
            )
            .border(
                width = 0.7.dp,
                brush = Brush.verticalGradient(
                    if (trailingCheck) {
                        listOf(accent.copy(alpha = 0.62f), accent.copy(alpha = 0.28f))
                    } else {
                        listOf(tokens.rimTop, tokens.cardBorder)
                    }
                ),
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (trailingCheck) FontWeight.Bold else FontWeight.Medium,
            ),
            color = tokens.textPrimary,
        )
        if (trailingCheck) Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SheetActionItem(
    icon: ImageVector,
    label: String,
    accent: Color = Color.White,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val tokens = rememberSheetTokens()
    val interaction = remember(label) { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .iosPressScale(interaction, pressedScale = 0.98f, reduceMotion = reduceMotion)
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.cardBg)
            .background(
                Brush.verticalGradient(
                    0.0f to tokens.sheenTop.copy(alpha = tokens.sheenTop.alpha * 0.7f),
                    0.55f to Color.Transparent,
                )
            )
            .border(
                width = 0.7.dp,
                brush = Brush.verticalGradient(
                    listOf(tokens.rimTop, tokens.cardBorder)
                ),
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(interactionSource = interaction, indication = null) {
                IcastsHaptics.tick(haptics)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = accent.copy(alpha = 0.92f), modifier = Modifier.size(21.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
    }
}

@Composable
private fun SheetActionItemRes(
    @DrawableRes iconRes: Int,
    label: String,
    accent: Color = Color.White,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val tokens = rememberSheetTokens()
    val interaction = remember(label) { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .iosPressScale(interaction, pressedScale = 0.98f, reduceMotion = reduceMotion)
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.cardBg)
            .background(
                Brush.verticalGradient(
                    0.0f to tokens.sheenTop.copy(alpha = tokens.sheenTop.alpha * 0.7f),
                    0.55f to Color.Transparent,
                )
            )
            .border(
                width = 0.7.dp,
                brush = Brush.verticalGradient(
                    listOf(tokens.rimTop, tokens.cardBorder)
                ),
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(interactionSource = interaction, indication = null) {
                IcastsHaptics.tick(haptics)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(painter = painterResource(iconRes), contentDescription = null, tint = accent.copy(alpha = 0.92f), modifier = Modifier.size(21.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
    }
}
