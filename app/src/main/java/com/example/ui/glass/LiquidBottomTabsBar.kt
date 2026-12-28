package com.example.ui.glass

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.local.GlassPreset
import com.example.data.local.NavBarStyle
import com.example.data.model.AppTab
import com.example.player.PlayerUiState
import com.example.ui.components.PodcastArtwork
import com.example.ui.theme.ApplePodcastsPurple
import com.example.ui.theme.ArtworkColors
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.IcastsTextPrimary
import com.example.ui.theme.LocalIcastsColors
import com.example.ui.theme.iosPressScale
import com.kyant.backdrop.Backdrop
import com.kyant.shapes.Capsule
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private data class TabItemSpec(
    val tab: AppTab,
    @DrawableRes val selectedIconRes: Int,
    @DrawableRes val unselectedIconRes: Int,
)

private val IcastsNavTabs = listOf(
    TabItemSpec(AppTab.HOME, R.drawable.ic_sf_house_fill, R.drawable.ic_sf_house),
    TabItemSpec(AppTab.EXPLORE, R.drawable.ic_sf_square_grid_fill, R.drawable.ic_sf_square_grid),
    TabItemSpec(AppTab.LIBRARY, R.drawable.ic_sf_podcasts_stack_fill, R.drawable.ic_sf_podcasts_stack),
    TabItemSpec(AppTab.SEARCH, R.drawable.ic_sf_magnifyingglass, R.drawable.ic_sf_magnifyingglass),
)

/**
 * icasts Liquid Glass bottom navigation bar matching the Apple Podcasts / BitChord reference:
 * - Floating frosted Liquid Glass capsule with strong blur & specular rim lighting
 * - Pure neutral frosted Interactive Glass Lens pill that expands on Long-Press & scrubs fluidly with touch
 * - Purple accent applied strictly to the active icon (labels stay crisp primary/secondary ink)
 */
@Composable
fun LiquidBottomTabsBar(
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    backdrop: Backdrop,
    navBarStyle: NavBarStyle = NavBarStyle.FLOATING_CAPSULE,
    dynamicAccent: Color = ApplePodcastsPurple,
    pillTint: Color = ApplePodcastsPurple.copy(alpha = 0.22f),
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    val settings = LocalAppearanceSettings.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()

    val selectedIndex = IcastsNavTabs.indexOfFirst { it.tab == selectedTab }.coerceAtLeast(0)
    val animatedIndex = remember { Animatable(selectedIndex.toFloat()) }
    var isLensActive by remember { mutableStateOf(false) }
    var lensTargetIndex by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var dragVelocity by remember { mutableFloatStateOf(0f) }
    var lastHapticTab by remember { mutableIntStateOf(selectedIndex) }

    LaunchedEffect(selectedIndex, isLensActive, lensTargetIndex, settings.reduceMotion) {
        val target = if (isLensActive) lensTargetIndex else selectedIndex.toFloat()
        if (settings.reduceMotion) {
            animatedIndex.snapTo(target)
        } else if (isLensActive) {
            animatedIndex.animateTo(
                targetValue = target,
                animationSpec = IcastsMotion.iosInteractiveSpring(),
            )
        } else {
            dragVelocity = 0f
            animatedIndex.animateTo(
                targetValue = target,
                animationSpec = IcastsMotion.iosLensSpring(),
            )
        }
    }

    val capsuleShape = Capsule()
    val isDocked = navBarStyle == NavBarStyle.DOCKED_GLASS
    val barShape = if (isDocked) RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp) else capsuleShape
    val navBlurDp = (30f + settings.blurIntensity * 22f).dp
    val navTintAlpha = if (isDocked) {
        (0.46f + (1f - settings.glassTransparency) * 0.28f).coerceIn(0.42f, 0.76f)
    } else {
        (0.32f + (1f - settings.glassTransparency) * 0.26f).coerceIn(0.26f, 0.62f)
    }

    val activeIconPurple by animateColorAsState(
        targetValue = dynamicAccent,
        animationSpec = IcastsMotion.iosMorphSpring(),
        label = "nav_active_purple",
    )

    val barHeight = if (isDocked) 58.dp else 64.dp

    val containerBgModifier = if (isDocked) {
        Modifier
            .fillMaxWidth()
            .icastsGlass(
                backdrop = backdrop,
                shape = barShape,
                preset = GlassPreset.FLOATING,
                settings = settings,
                overrideBlurDp = navBlurDp,
                overrideTintAlpha = navTintAlpha,
                drawSpecularEdge = false,
                enableLens = false,
            )
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f * settings.highlightIntensity + 0.08f),
                        Color.Transparent,
                    )
                ),
                shape = barShape,
            )
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .height(barHeight)
    } else {
        Modifier
            .fillMaxWidth()
            .height(barHeight)
            .icastsGlass(
                backdrop = backdrop,
                shape = capsuleShape,
                preset = GlassPreset.FLOATING,
                settings = settings,
                overrideBlurDp = navBlurDp,
                overrideTintAlpha = navTintAlpha,
                drawSpecularEdge = true,
            )
            .padding(4.dp)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("liquid_bottom_tabs_bar"),
    ) {
        BoxWithConstraints(modifier = containerBgModifier) {
            val tabsCount = IcastsNavTabs.size
            val innerWidthPx = with(density) { maxWidth.toPx() }
            val tabWidthDp = maxWidth / tabsCount
            val tabWidthPx = with(density) { tabWidthDp.toPx() }

            val fractionalDelta = abs(animatedIndex.value - selectedIndex.toFloat()).coerceIn(0f, 1f)
            val velocityStretch = (abs(dragVelocity) * 0.007f).coerceIn(0f, 0.14f)
            val lensLeanDeg by animateFloatAsState(
                targetValue = if (isLensActive && !settings.reduceMotion) {
                    (dragVelocity * 0.14f).coerceIn(-3.2f, 3.2f)
                } else 0f,
                animationSpec = IcastsMotion.iosInteractiveSpring(),
                label = "nav_lens_lean",
            )
            val lensScaleX by animateFloatAsState(
                targetValue = when {
                    settings.reduceMotion -> 1f
                    isLensActive -> 1.18f + velocityStretch * 0.45f
                    else -> 1f + fractionalDelta * 0.06f
                },
                animationSpec = IcastsMotion.iosLensSpring(),
                label = "nav_lens_scale_x",
            )
            val lensScaleY by animateFloatAsState(
                targetValue = when {
                    settings.reduceMotion -> 1f
                    isLensActive -> 1.15f - velocityStretch * 0.12f
                    else -> 1f + fractionalDelta * 0.04f
                },
                animationSpec = IcastsMotion.iosLensSpring(),
                label = "nav_lens_scale_y",
            )
            val lensLiftPx by animateFloatAsState(
                targetValue = if (isLensActive && !settings.reduceMotion) -4f else 0f,
                animationSpec = IcastsMotion.iosLensSpring(),
                label = "nav_lens_lift",
            )

            val indicatorOffsetPx = (animatedIndex.value * tabWidthPx).let { raw ->
                if (isRtl) (innerWidthPx - tabWidthPx - raw) else raw
            }

            // Neutral translucent Liquid Glass lens pill matching reference screenshots (no purple fill!)
            val pillGradientColors = when {
                palette.isLight && isLensActive -> listOf(
                    Color.White.copy(alpha = 0.92f),
                    Color.White.copy(alpha = 0.72f),
                    Color.White.copy(alpha = 0.84f),
                )
                palette.isLight -> listOf(
                    Color.White.copy(alpha = 0.84f),
                    Color.White.copy(alpha = 0.62f),
                    Color.White.copy(alpha = 0.74f),
                )
                isLensActive -> listOf(
                    Color.White.copy(alpha = 0.28f),
                    Color.White.copy(alpha = 0.16f),
                    Color.White.copy(alpha = 0.22f),
                )
                else -> listOf(
                    Color.White.copy(alpha = 0.20f),
                    Color.White.copy(alpha = 0.11f),
                    Color.White.copy(alpha = 0.14f),
                )
            }
            val pillBorderColors = if (palette.isLight) {
                listOf(
                    Color.White.copy(alpha = 0.98f),
                    Color.Black.copy(alpha = if (isLensActive) 0.12f else 0.06f),
                    Color.Black.copy(alpha = if (isLensActive) 0.16f else 0.10f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = if (isLensActive) 0.72f else 0.42f),
                    Color.White.copy(alpha = if (isLensActive) 0.20f else 0.10f),
                    Color.White.copy(alpha = if (isLensActive) 0.40f else 0.22f),
                )
            }
            val pillGlassModifier = Modifier
                .zIndex(if (isLensActive) 0.5f else 0f)
                .width(tabWidthDp)
                .fillMaxHeight()
                .padding(horizontal = if (isDocked) 4.dp else 2.dp, vertical = if (isDocked) 2.dp else 1.dp)
                .graphicsLayer {
                    translationX = indicatorOffsetPx
                    translationY = lensLiftPx
                    scaleX = lensScaleX
                    scaleY = lensScaleY
                    rotationZ = lensLeanDeg
                }
                .clip(capsuleShape)
                .background(Brush.verticalGradient(colors = pillGradientColors))
                .border(
                    width = if (isLensActive) 1.15.dp else 0.9.dp,
                    brush = Brush.verticalGradient(colors = pillBorderColors),
                    shape = capsuleShape,
                )

            Box(modifier = pillGlassModifier) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (palette.isLight) 0.72f else if (isLensActive) 0.34f else 0.22f),
                                    Color.Transparent,
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = if (palette.isLight) 0.30f else if (isLensActive) 0.12f else 0.08f),
                                )
                            )
                        )
                )
            }

            Row(
                modifier = Modifier
                    .zIndex(1f)
                    .fillMaxSize()
                    .pointerInput(tabsCount, tabWidthPx, isRtl, selectedIndex) {
                        val touchSlop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downX = down.position.x
                            val downTime = down.uptimeMillis
                            val rawStartTab = (downX / tabWidthPx).toInt().coerceIn(0, tabsCount - 1)
                            val startTab = if (isRtl) (tabsCount - 1 - rawStartTab) else rawStartTab
                            var prevX = downX
                            var activatedLens = false

                            try {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    val pointer = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                    if (pointer == null || !pointer.pressed) {
                                        if (activatedLens) {
                                            pointer?.consume()
                                        }
                                        break
                                    }

                                    val curX = pointer.position.x
                                    val totalDx = curX - downX
                                    val elapsed = pointer.uptimeMillis - downTime

                                    if (!activatedLens && (elapsed >= 150L || abs(totalDx) > touchSlop)) {
                                        activatedLens = true
                                        isLensActive = true
                                        dragVelocity = 0f
                                        lastHapticTab = startTab
                                        lensTargetIndex = startTab.toFloat()
                                        IcastsHaptics.tick(haptics)
                                    }

                                    if (activatedLens) {
                                        pointer.consume()
                                        val stepDx = curX - prevX
                                        val signedStep = if (isRtl) -stepDx else stepDx
                                        dragVelocity = dragVelocity * 0.55f + signedStep * 0.45f
                                        val signedTotal = if (isRtl) -totalDx else totalDx
                                        val nextPos = (startTab.toFloat() + signedTotal / tabWidthPx)
                                            .coerceIn(0f, (tabsCount - 1).toFloat())
                                        lensTargetIndex = nextPos
                                        val hovered = nextPos.roundToInt().coerceIn(0, tabsCount - 1)
                                        if (hovered != lastHapticTab) {
                                            lastHapticTab = hovered
                                            IcastsHaptics.tick(haptics)
                                        }
                                    }
                                    prevX = curX
                                }
                            } finally {
                                if (activatedLens) {
                                    isLensActive = false
                                    dragVelocity = 0f
                                    val settled = lensTargetIndex.roundToInt().coerceIn(0, tabsCount - 1)
                                    IcastsHaptics.tick(haptics)
                                    onTabSelected(IcastsNavTabs[settled].tab)
                                }
                            }
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val lensHoveredIdx = animatedIndex.value.roundToInt().coerceIn(0, tabsCount - 1)
                val indicatorPos = animatedIndex.value
                IcastsNavTabs.forEachIndexed { idx, spec ->
                    val distanceFromLens = abs(indicatorPos - idx.toFloat()).coerceIn(0f, 1f)
                    val lensFocus = 1f - distanceFromLens
                    val isHighlighted = if (isLensActive) idx == lensHoveredIdx else spec.tab == selectedTab

                    // ONLY icons take purple when active; labels remain crisp white / primary ink!
                    val iconTint by animateColorAsState(
                        targetValue = if (isHighlighted || lensFocus > 0.55f) activeIconPurple else palette.textSecondary,
                        animationSpec = IcastsMotion.iosInteractiveSpring(),
                        label = "tab_icon_tint_${spec.tab.name}",
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (isHighlighted || lensFocus > 0.55f) palette.textPrimary else palette.textSecondary,
                        animationSpec = IcastsMotion.iosInteractiveSpring(),
                        label = "tab_label_color_${spec.tab.name}",
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = when {
                            settings.reduceMotion -> 1f
                            isLensActive && idx == lensHoveredIdx -> 1.24f
                            isHighlighted -> 1.09f
                            else -> 0.98f + (0.10f * lensFocus)
                        },
                        animationSpec = IcastsMotion.iosLensSpring(),
                        label = "tab_icon_scale_${spec.tab.name}",
                    )
                    val iconLiftPx by animateFloatAsState(
                        targetValue = if (!settings.reduceMotion && (isHighlighted || (isLensActive && idx == lensHoveredIdx))) -2.4f else 0f,
                        animationSpec = IcastsMotion.iosInteractiveSpring(),
                        label = "tab_icon_lift_${spec.tab.name}",
                    )
                    val labelScale by animateFloatAsState(
                        targetValue = if (!settings.reduceMotion && isHighlighted) 1.04f else 0.97f,
                        animationSpec = IcastsMotion.iosInteractiveSpring(),
                        label = "tab_label_scale_${spec.tab.name}",
                    )
                    val labelAlpha by animateFloatAsState(
                        targetValue = if (isHighlighted || lensFocus > 0.45f) 1f else 0.80f,
                        animationSpec = IcastsMotion.iosInteractiveSpring(),
                        label = "tab_label_alpha_${spec.tab.name}",
                    )
                    val tabLabel = spec.tab.localizedLabel()

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("nav_tab_${spec.tab.name.lowercase()}")
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    if (!isLensActive) {
                                        IcastsHaptics.tick(haptics)
                                        onTabSelected(spec.tab)
                                    }
                                },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isHighlighted) spec.selectedIconRes else spec.unselectedIconRes
                            ),
                            contentDescription = tabLabel,
                            tint = iconTint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                    translationY = iconLiftPx
                                },
                        )
                        Text(
                            text = tabLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = labelColor,
                            maxLines = 1,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .graphicsLayer {
                                    scaleX = labelScale
                                    scaleY = labelScale
                                    alpha = labelAlpha
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppTab.localizedLabel(): String = when (this) {
    AppTab.HOME -> stringResource(R.string.nav_home)
    AppTab.EXPLORE -> stringResource(R.string.nav_explore)
    AppTab.LIBRARY -> stringResource(R.string.nav_library)
    AppTab.SEARCH -> stringResource(R.string.nav_search)
}

@Composable
fun CollapsedNavCircleButton(
    selectedTab: AppTab,
    backdrop: Backdrop,
    dynamicAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp,
) {
    val settings = LocalAppearanceSettings.current
    val haptics = LocalHapticFeedback.current
    val activeTabSpec = IcastsNavTabs.firstOrNull { it.tab == selectedTab } ?: IcastsNavTabs.first()
    val blurDp = (28f + settings.blurIntensity * 20f).dp
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(size)
            .iosPressScale(interaction, pressedScale = 0.88f, reduceMotion = settings.reduceMotion)
            .icastsGlass(
                backdrop = backdrop,
                shape = CircleShape,
                preset = GlassPreset.FLOATING,
                settings = settings,
                overrideBlurDp = blurDp,
                overrideTintAlpha = 0.44f,
            )
            .testTag("collapsed_expand_nav_button")
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    IcastsHaptics.tick(haptics)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(activeTabSpec.selectedIconRes),
            contentDescription = "Expand navigation bar",
            tint = dynamicAccent,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun CollapsedSearchCircleButton(
    selectedTab: AppTab,
    backdrop: Backdrop,
    dynamicAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp,
) {
    val palette = LocalIcastsColors.current
    val settings = LocalAppearanceSettings.current
    val haptics = LocalHapticFeedback.current
    val blurDp = (28f + settings.blurIntensity * 20f).dp
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(size)
            .iosPressScale(interaction, pressedScale = 0.88f, reduceMotion = settings.reduceMotion)
            .icastsGlass(
                backdrop = backdrop,
                shape = CircleShape,
                preset = GlassPreset.FLOATING,
                settings = settings,
                overrideBlurDp = blurDp,
                overrideTintAlpha = 0.44f,
            )
            .testTag("collapsed_search_button")
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    IcastsHaptics.tick(haptics)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_sf_magnifyingglass),
            contentDescription = stringResource(R.string.nav_search),
            tint = if (selectedTab == AppTab.SEARCH) dynamicAccent else palette.textPrimary,
            modifier = Modifier.size(21.dp),
        )
    }
}

/**
 * Compact single-row collapsed bottom chrome morphing smoothly in as you scroll down:
 * [Circular Glass Active Tab]  [Compact MiniPlayer Capsule]  [Circular Glass Search Button]
 */
@Composable
fun CompactCollapsedChromeRow(
    selectedTab: AppTab,
    playerState: PlayerUiState,
    artworkColors: ArtworkColors,
    backdrop: Backdrop,
    dynamicAccent: Color,
    onExpandNav: () -> Unit,
    onSearchClick: () -> Unit,
    onExpandPlayer: () -> Unit,
    onArtworkClick: ((Rect?) -> Unit)? = null,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = LocalAppearanceSettings.current
    val haptics = LocalHapticFeedback.current
    val episode = playerState.currentEpisode
    val capsuleShape = Capsule()
    val warmTint = if (settings.dynamicArtworkColors && episode != null) {
        artworkColors.playerGradientTop()
    } else {
        settings.glassTint.color
    }
    val blurDp = (26f + settings.blurIntensity * 20f).dp
    var artBounds by remember { mutableStateOf<Rect?>(null) }
    val playInteraction = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(56.dp)
            .testTag("compact_collapsed_chrome_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CollapsedNavCircleButton(
            selectedTab = selectedTab,
            backdrop = backdrop,
            dynamicAccent = dynamicAccent,
            onClick = onExpandNav,
        )

        if (episode != null) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .icastsGlass(
                        backdrop = backdrop,
                        shape = capsuleShape,
                        preset = GlassPreset.FLOATING,
                        settings = settings,
                        customTint = warmTint.copy(alpha = 0.92f),
                        overrideBlurDp = blurDp,
                        overrideTintAlpha = 0.52f,
                    )
                    .testTag("collapsed_mini_player_pill")
                    .clickable(onClick = {
                        IcastsHaptics.tick(haptics)
                        onExpandPlayer()
                    })
                    .padding(start = 7.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                PodcastArtwork(
                    url = episode.artworkUrl,
                    contentDescription = episode.title,
                    cornerRadius = 11.dp,
                    modifier = Modifier
                        .size(40.dp)
                        .onGloballyPositioned { artBounds = it.boundsInWindow() }
                        .border(0.5.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(11.dp))
                        .then(
                            if (onArtworkClick != null) Modifier.clickable { onArtworkClick(artBounds) }
                            else Modifier
                        ),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = episode.title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = IcastsTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = episode.podcastTitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .iosPressScale(playInteraction, pressedScale = 0.84f, reduceMotion = settings.reduceMotion)
                        .testTag("collapsed_play_pause_button")
                        .clickable(
                            interactionSource = playInteraction,
                            indication = null,
                            onClick = {
                                IcastsHaptics.tick(haptics)
                                onTogglePlayPause()
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (playerState.isBuffering) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Icon(
                            painter = painterResource(
                                if (playerState.isPlaying) R.drawable.ic_sf_pause_fill else R.drawable.ic_sf_play_fill
                            ),
                            contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }

        CollapsedSearchCircleButton(
            selectedTab = selectedTab,
            backdrop = backdrop,
            dynamicAccent = dynamicAccent,
            onClick = onSearchClick,
        )
    }
}
