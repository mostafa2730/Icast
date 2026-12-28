package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppearanceSettings
import com.example.data.local.FullPlayerStyle
import com.example.data.local.GlassPreset
import com.example.data.local.GlassQuality
import com.example.data.local.GlassTintPreset
import com.example.data.local.MiniPlayerStyle
import com.example.data.local.NavBarStyle
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import com.example.ui.glass.GlassIconButton
import com.example.ui.glass.GlassSlider
import com.example.ui.glass.GlassSwitch
import com.example.ui.glass.LiveMeshGradientBackground
import com.example.ui.glass.StickyGlassTopBar
import com.example.ui.glass.icastsSurfaceGlass
import com.example.ui.theme.ArtworkColors
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.IcastsVoid
import com.example.ui.theme.LocalIcastsColors
import com.example.ui.theme.iosPressScale
import com.example.ui.theme.readableOnAccent

@Composable
fun AppearanceSettingsScreen(
    settings: AppearanceSettings,
    artworkColors: ArtworkColors,
    dynamicAccent: Color = Color.White,
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    onFullPlayerStyle: (FullPlayerStyle) -> Unit,
    onMiniPlayerStyle: (MiniPlayerStyle) -> Unit,
    onNavBarStyle: (NavBarStyle) -> Unit,
    onBlurIntensity: (Float) -> Unit,
    onRefractionStrength: (Float) -> Unit,
    onGlassTransparency: (Float) -> Unit,
    onGlassTint: (GlassTintPreset) -> Unit,
    onHighlightIntensity: (Float) -> Unit,
    onDynamicArtworkColors: (Boolean) -> Unit,
    onGradientAnimation: (Boolean) -> Unit,
    onGlassQuality: (GlassQuality) -> Unit,
    onReduceMotion: (Boolean) -> Unit,
    onBatterySaver: (Boolean) -> Unit,
    onApplyGlassPreset: (GlassPreset) -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val haptics = LocalHapticFeedback.current
    val palette = LocalIcastsColors.current
    val accent by animateColorAsState(
        targetValue = dynamicAccent,
        animationSpec = IcastsMotion.iosMorphSpring(),
        label = "appearance_accent",
    )

    val listState = rememberLazyListState()
    val showStickyHeader by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 140
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.void),
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "appearance_header", contentType = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = {
                            IcastsHaptics.tick(haptics)
                            onBack()
                        },
                    )
                    val resetInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .iosPressScale(resetInteraction, pressedScale = 0.94f, reduceMotion = settings.reduceMotion)
                            .icastsSurfaceGlass(
                                shape = RoundedCornerShape(50),
                                accentTint = accent,
                                borderColor = accent.copy(alpha = 0.45f),
                            )
                            .clickable(interactionSource = resetInteraction, indication = null) {
                                IcastsHaptics.confirm(haptics)
                                onResetDefaults()
                            }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "Reset",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                        )
                    }
                }
                Text(
                    text = "Player Appearance",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp,
                    ),
                    color = palette.textPrimary,
                )
            }
        }

        // Live independent visual preview
        item(key = "appearance_preview", contentType = "preview") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Full player preview tile
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(148.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(0.85.dp, palette.rimBright.takeIf { !palette.isLight } ?: palette.hairline, RoundedCornerShape(22.dp)),
                ) {
                    when (settings.fullPlayerStyle) {
                        FullPlayerStyle.LIVE_MESH_GRADIENT -> LiveMeshGradientBackground(
                            colors = artworkColors,
                            animate = settings.gradientAnimation && !settings.reduceMotion && !settings.batterySaverOptimization,
                        )
                        FullPlayerStyle.ALBUM_GRADIENT -> Box(
                            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(artworkColors.primary, artworkColors.secondary, IcastsVoid)))
                        )
                        FullPlayerStyle.SOLID_COLOR -> Box(Modifier.fillMaxSize().background(IcastsVoid))
                        else -> Box(
                            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(artworkColors.primary.copy(alpha = 0.68f), Color(0xFF0A0C12))))
                        )
                    }
                    Column(
                        modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
                    ) {
                        Text("FULL PLAYER", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                        Text(settings.fullPlayerStyle.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    }
                }

                // Mini player preview tile
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(148.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(artworkColors.primary.copy(alpha = 0.45f), artworkColors.secondary.copy(alpha = 0.35f), Color(0xFF141618))))
                        .border(0.85.dp, palette.rimBright.takeIf { !palette.isLight } ?: palette.hairline, RoundedCornerShape(22.dp))
                        .padding(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                when (settings.miniPlayerStyle) {
                                    MiniPlayerStyle.SOLID_COLOR -> Color(0xFF141618)
                                    MiniPlayerStyle.TRANSPARENT_GLASS -> Color.White.copy(alpha = 0.14f)
                                    MiniPlayerStyle.ALBUM_GRADIENT -> artworkColors.primary.copy(alpha = 0.85f)
                                    else -> settings.glassTint.color.copy(alpha = (1f - settings.glassTransparency * 0.55f).coerceIn(0.25f, 0.88f))
                                }
                            )
                            .border(0.75.dp, Color.White.copy(alpha = 0.35f * settings.highlightIntensity + 0.1f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text("Mini Preview", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                    Column(modifier = Modifier.align(Alignment.BottomStart)) {
                        Text("MINI PLAYER", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                        Text(settings.miniPlayerStyle.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    }
                }
            }
        }

        // Independent Full Player Style
        item(key = "appearance_full_style", contentType = "style_row") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "FULL PLAYER STYLE",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(FullPlayerStyle.entries, key = { it.name }) { style ->
                        AppearanceAccentPill(
                            label = style.label,
                            selected = style == settings.fullPlayerStyle,
                            accent = accent,
                            reduceMotion = settings.reduceMotion,
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                onFullPlayerStyle(style)
                            },
                        )
                    }
                }
            }
        }

        // Independent Mini Player Style
        item(key = "appearance_mini_style", contentType = "style_row") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "MINI PLAYER STYLE",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(MiniPlayerStyle.entries, key = { it.name }) { style ->
                        AppearanceAccentPill(
                            label = style.label,
                            selected = style == settings.miniPlayerStyle,
                            accent = accent,
                            reduceMotion = settings.reduceMotion,
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                onMiniPlayerStyle(style)
                            },
                        )
                    }
                }
            }
        }

        // Navigation Bar Style (Floating Capsule vs Docked Glass)
        item(key = "appearance_nav_style", contentType = "nav_row") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "NAVIGATION BAR STYLE",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    NavBarStyle.entries.forEach { style ->
                        AppearanceAccentPill(
                            label = style.label,
                            selected = style == settings.navBarStyle,
                            accent = accent,
                            reduceMotion = settings.reduceMotion,
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                onNavBarStyle(style)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("nav_style_chip_${style.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        // One-tap Liquid Glass Presets
        item(key = "appearance_presets", contentType = "style_row") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "GLASS PRESETS",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(GlassPreset.entries, key = { it.name }) { preset ->
                        AppearanceAccentPill(
                            label = preset.label,
                            selected = false,
                            accent = accent,
                            reduceMotion = settings.reduceMotion,
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                onApplyGlassPreset(preset)
                            },
                        )
                    }
                }
            }
        }

        // Glass Tuning Sliders
        item(key = "appearance_material", contentType = "group_card") {
            SettingsGroupCard(title = "LIQUID GLASS MATERIAL") {
                SliderSettingRow("Blur Intensity", "${(settings.blurIntensity * 100).toInt()}%", settings.blurIntensity, accent, onBlurIntensity)
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                SliderSettingRow("Refraction Strength", "${(settings.refractionStrength * 100).toInt()}%", settings.refractionStrength, accent, onRefractionStrength)
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                SliderSettingRow("Glass Transparency", "${(settings.glassTransparency * 100).toInt()}%", settings.glassTransparency, accent, onGlassTransparency)
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                SliderSettingRow("Highlight Intensity", "${(settings.highlightIntensity * 100).toInt()}%", settings.highlightIntensity, accent, onHighlightIntensity)
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Glass Tint", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassTintPreset.entries.forEach { preset ->
                            val selected = preset == settings.glassTint
                            val interaction = remember(preset) { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .iosPressScale(interaction, pressedScale = 0.90f, reduceMotion = settings.reduceMotion)
                                    .clickable(interactionSource = interaction, indication = null) {
                                        IcastsHaptics.tick(haptics)
                                        onGlassTint(preset)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(preset.color)
                                        .border(
                                            width = if (selected) 2.2.dp else 0.8.dp,
                                            color = if (selected) accent else palette.rimBright,
                                            shape = CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) Icon(Icons.Rounded.Check, contentDescription = preset.label, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Glass Quality
        item(key = "appearance_quality", contentType = "quality_row") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "GLASS QUALITY",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassQuality.entries.forEach { q ->
                        AppearanceAccentPill(
                            label = q.label,
                            selected = q == settings.glassQuality,
                            accent = accent,
                            reduceMotion = settings.reduceMotion,
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                onGlassQuality(q)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Toggles
        item(key = "appearance_toggles", contentType = "group_card") {
            SettingsGroupCard(title = "EFFECTS & MOTION") {
                SimpleToggleRow("Dynamic Artwork Colours", settings.dynamicArtworkColors, onDynamicArtworkColors)
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                SimpleToggleRow("Gradient Animation", settings.gradientAnimation, onGradientAnimation)
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                SimpleToggleRow("Reduce Motion", settings.reduceMotion, onReduceMotion)
                HorizontalDivider(color = palette.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                SimpleToggleRow("Battery Saver Optimisation", settings.batterySaverOptimization, onBatterySaver)
            }
        }
    }
    StickyGlassTopBar(
        visible = showStickyHeader,
        title = "Player Appearance",
        leadingContent = {
            GlassIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = {
                    IcastsHaptics.tick(haptics)
                    onBack()
                },
                visualSize = 36.dp,
                iconSize = 20.dp,
            )
        },
        modifier = Modifier.align(Alignment.TopCenter),
    )
    }
}

@Composable
private fun AppearanceAccentPill(
    label: String,
    selected: Boolean,
    accent: Color,
    reduceMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    val interaction = remember(label) { MutableInteractionSource() }
    val selectedInk = remember(accent) { readableOnAccent(accent) }
    val bg by animateColorAsState(
        targetValue = if (selected) accent else palette.surfaceElevated,
        animationSpec = IcastsMotion.iosInteractiveSpring(),
        label = "app_pill_bg",
    )
    val borderCol by animateColorAsState(
        targetValue = if (selected) accent else palette.hairline,
        animationSpec = IcastsMotion.iosInteractiveSpring(),
        label = "app_pill_border",
    )
    val ink by animateColorAsState(
        targetValue = if (selected) selectedInk else palette.textPrimary.copy(alpha = 0.90f),
        animationSpec = IcastsMotion.iosInteractiveSpring(),
        label = "app_pill_ink",
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .iosPressScale(interaction, pressedScale = 0.93f, reduceMotion = reduceMotion)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(bg)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = if (selected) 0.24f else if (palette.isLight) 0.42f else 0.08f),
                        0.55f to Color.Transparent,
                    )
                )
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(
                        if (selected) listOf(Color.White.copy(alpha = 0.42f), borderCol)
                        else listOf(Color.White.copy(alpha = if (palette.isLight) 0.85f else 0.22f), borderCol)
                    ),
                    shape = RoundedCornerShape(50),
                )
                .padding(horizontal = 16.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = ink,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SliderSettingRow(
    label: String,
    valueText: String,
    value: Float,
    accent: Color,
    onValueChange: (Float) -> Unit,
) {
    val palette = LocalIcastsColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(
                valueText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = accent,
            )
        }
        GlassSlider(
            value = value,
            onValueChange = onValueChange,
            activeColor = accent,
            inactiveColor = palette.chipFill,
            showThumb = true,
        )
    }
}

@Composable
private fun SimpleToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = LocalIcastsColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        GlassSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
