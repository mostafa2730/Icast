package com.example.ui.glass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.GlassPreset
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.LocalIcastsColors
import com.kyant.backdrop.Backdrop
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle

/**
 * GlassButton modeled after Kyant0 LiquidButton reference:
 * Capsule glass surface with backdrop blur, specular edge, and fluid spring press feedback.
 */
@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalBackdrop.current,
    preset: GlassPreset = GlassPreset.INTERACTIVE,
    tint: Color? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val settings = LocalAppearanceSettings.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !settings.reduceMotion) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "glass_btn_scale",
    )
    val shape = Capsule()
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
            }
            .icastsGlass(
                backdrop = backdrop,
                shape = shape,
                preset = preset,
                customTint = tint,
                overrideBlurDp = if (preset == GlassPreset.INTERACTIVE) 22.dp else null,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalBackdrop.current,
    tint: Color = LocalIcastsColors.current.textPrimary,
    containerTint: Color? = null,
    visualSize: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    selected: Boolean = false,
) {
    val palette = LocalIcastsColors.current
    val settings = LocalAppearanceSettings.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !settings.reduceMotion) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 520f),
        label = "glass_icon_btn",
    )
    val effectiveTint = if (selected) palette.textPrimary else containerTint
    val effectiveIconTint = if (selected) palette.surface else tint

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(visualSize)
                .then(
                    if (selected) {
                        Modifier
                            .clip(CircleShape)
                            .background(palette.textPrimary)
                    } else {
                        Modifier.icastsGlass(
                            backdrop = backdrop,
                            shape = CircleShape,
                            preset = GlassPreset.INTERACTIVE,
                            customTint = effectiveTint,
                            overrideTintAlpha = if (containerTint != null) 0.42f else null,
                        )
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = effectiveIconTint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalBackdrop.current,
    cornerRadius: Dp = 24.dp,
    preset: GlassPreset = GlassPreset.DARK,
    useBackdropCapture: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalIcastsColors.current
    val shape: Shape = RoundedRectangle(cornerRadius)
    Column(
        modifier = modifier
            .then(
                if (useBackdropCapture && backdrop != null) {
                    Modifier.icastsGlass(backdrop = backdrop, shape = shape, preset = preset)
                } else {
                    Modifier
                        .clip(shape)
                        .background(palette.surfaceElevated.copy(alpha = 0.94f), shape)
                        .border(0.6.dp, palette.hairline, shape)
                }
            )
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
) {
    val palette = LocalIcastsColors.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.textPrimary else palette.chipFill.copy(alpha = 0.90f),
        label = "chip_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) palette.surface else palette.textPrimary,
        label = "chip_fg",
    )
    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(bgColor)
                .border(
                    width = 0.65.dp,
                    color = if (selected) palette.textPrimary else palette.hairline,
                    shape = RoundedCornerShape(50),
                )
                .padding(horizontal = 16.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIcastsColors.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) Color(0xFF30D158) else palette.surfaceHighest,
        label = "switch_track",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "switch_thumb",
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(50))
                .background(trackColor)
                .border(
                    width = 0.65.dp,
                    color = if (checked) Color.Transparent else palette.hairline,
                    shape = RoundedCornerShape(50),
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(0.5.dp, Color.Black.copy(alpha = 0.10f), CircleShape)
            )
        }
    }
}

@Composable
fun GlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    trackHeight: Dp = 5.dp,
    activeColor: Color = Color.White,
    inactiveColor: Color = Color.White.copy(alpha = 0.24f),
    showThumb: Boolean = false,
    chapterMarkers: List<Float> = emptyList(),
    bookmarkMarkers: List<Float> = emptyList(),
    bookmarkColor: Color = Color.White,
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    val clamped = value.coerceIn(0f, 1f)
    val animatedActiveColor by animateColorAsState(
        targetValue = activeColor,
        label = "slider_active_color",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onValueChange((offset.x / widthPx).coerceIn(0f, 1f))
                    onValueChangeFinished?.invoke()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = { onValueChangeFinished?.invoke() },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        onValueChange((change.position.x / widthPx).coerceIn(0f, 1f))
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val markerHeight = if (showThumb || bookmarkMarkers.isNotEmpty() || chapterMarkers.isNotEmpty()) 16.dp else trackHeight
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(markerHeight)
        ) {
            val h = trackHeight.toPx()
            val y = (size.height - h) / 2f
            drawRoundRect(
                color = inactiveColor,
                topLeft = Offset(0f, y),
                size = Size(size.width, h),
                cornerRadius = CornerRadius(h / 2f, h / 2f),
            )
            val fillW = (size.width * clamped).coerceAtLeast(0f)
            if (fillW > 0f) {
                drawRoundRect(
                    color = animatedActiveColor,
                    topLeft = Offset(0f, y),
                    size = Size(fillW, h),
                    cornerRadius = CornerRadius(h / 2f, h / 2f),
                )
            }
            chapterMarkers.forEach { rawRatio ->
                val ratio = rawRatio.coerceIn(0f, 1f)
                if (ratio > 0.01f && ratio < 0.99f) {
                    val x = size.width * ratio
                    drawLine(
                        color = Color.Black.copy(alpha = 0.45f),
                        start = Offset(x, y - 1.5.dp.toPx()),
                        end = Offset(x, y + h + 1.5.dp.toPx()),
                        strokeWidth = 2.dp.toPx(),
                    )
                }
            }
            bookmarkMarkers.forEach { rawRatio ->
                val ratio = rawRatio.coerceIn(0f, 1f)
                val x = (size.width * ratio).coerceIn(4.dp.toPx(), size.width - 4.dp.toPx())
                drawCircle(
                    color = bookmarkColor,
                    radius = 4.dp.toPx(),
                    center = Offset(x, size.height / 2f),
                )
            }
            if (showThumb) {
                drawCircle(
                    color = animatedActiveColor,
                    radius = 7.dp.toPx(),
                    center = Offset(fillW.coerceIn(7.dp.toPx(), size.width - 7.dp.toPx()), size.height / 2f),
                )
            }
        }
    }
}

@Composable
fun GlassSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val palette = LocalIcastsColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = palette.textPrimary,
        )
        if (actionLabel != null && onActionClick != null) {
            GlassButton(
                onClick = onActionClick,
                preset = GlassPreset.STANDARD,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textPrimary,
                )
            }
        }
    }
}

@Composable
fun EmptyGlassState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val palette = LocalIcastsColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(palette.chipFill)
                .border(0.75.dp, palette.hairline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(28.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = palette.textPrimary,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
        )
        if (actionLabel != null && onActionClick != null) {
            GlassButton(
                onClick = onActionClick,
                modifier = Modifier.padding(top = 6.dp),
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
            }
        }
    }
}

/**
 * Lightweight frosted Liquid Glass surface modifier safe to use inside backdrop capture layers
 * (cards, search bars, stacked library containers, pills) with vertical specular sheen and crisp rim.
 */
fun Modifier.icastsSurfaceGlass(
    shape: Shape,
    accentTint: Color? = null,
    borderColor: Color? = null,
    elevation: Dp = 0.dp,
    highlightScale: Float = 1f,
): Modifier = composed {
    val palette = LocalIcastsColors.current
    val settings = LocalAppearanceSettings.current
    val hi = (settings.highlightIntensity * highlightScale).coerceIn(0.15f, 1.2f)
    val baseSurface = if (palette.isLight) {
        palette.surface.copy(alpha = 0.94f)
    } else {
        palette.surfaceElevated.copy(alpha = 0.86f)
    }
    val blendedBase = if (accentTint != null) {
        lerp(baseSurface, accentTint, if (palette.isLight) 0.08f else 0.14f)
    } else {
        baseSurface
    }
    val borderBrush = if (borderColor != null) {
        Brush.verticalGradient(listOf(borderColor, borderColor.copy(alpha = 0.72f)))
    } else if (palette.isLight) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.95f),
                Color.Black.copy(alpha = 0.06f),
                Color.Black.copy(alpha = 0.11f),
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = (0.24f * hi).coerceAtMost(0.40f)),
                Color.White.copy(alpha = 0.06f),
                Color.White.copy(alpha = (0.14f * hi).coerceAtMost(0.24f)),
            )
        )
    }

    this
        .then(
            if (elevation > 0.dp) {
                Modifier.shadow(
                    elevation = elevation,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = if (palette.isLight) 0.10f else 0.45f),
                    spotColor = Color.Black.copy(alpha = if (palette.isLight) 0.14f else 0.50f),
                )
            } else Modifier
        )
        .clip(shape)
        .background(blendedBase, shape)
        .background(
            brush = Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = (if (palette.isLight) 0.48f else 0.085f) * hi),
                0.42f to Color.Transparent,
                1.0f to Color.White.copy(alpha = (if (palette.isLight) 0.10f else 0.03f) * hi),
            ),
            shape = shape,
        )
        .border(width = 0.75.dp, brush = borderBrush, shape = shape)
}

/**
 * Scroll-reactive Apple Podcasts frosted sticky header bar for primary browse tabs.
 */
@Composable
fun StickyGlassTopBar(
    visible: Boolean,
    title: String,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    val palette = LocalIcastsColors.current
    val settings = LocalAppearanceSettings.current
    val hi = settings.highlightIntensity.coerceIn(0.2f, 1f)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(IcastsMotion.iosInteractiveSpring()) +
            slideInVertically(IcastsMotion.iosIntOffsetSpring()) { -it / 3 },
        exit = fadeOut(IcastsMotion.iosInteractiveSpring()) +
            slideOutVertically(IcastsMotion.iosIntOffsetSpring()) { -it / 3 },
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0.0f to palette.surface.copy(alpha = if (palette.isLight) 0.94f else 0.88f),
                        1.0f to palette.surface.copy(alpha = if (palette.isLight) 0.86f else 0.78f),
                    )
                )
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = (if (palette.isLight) 0.35f else 0.08f) * hi),
                        1.0f to Color.Transparent,
                    )
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(52.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    leadingContent?.invoke()
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                        ),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (trailingContent != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        content = trailingContent,
                    )
                }
            }
            HorizontalDivider(color = palette.hairline, thickness = 0.6.dp)
        }
    }
}

