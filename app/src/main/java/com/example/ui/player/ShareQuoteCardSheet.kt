package com.example.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.PodcastArtwork
import com.example.ui.components.containsArabic
import com.example.ui.glass.LocalAppearanceSettings
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsMotion
import com.example.ui.theme.LocalIcastsColors
import com.example.ui.theme.iosPressScale
import com.example.ui.theme.readableOnAccent
import kotlinx.coroutines.launch

@Composable
fun ShareQuoteCardSheet(
    data: QuoteCardData,
    onDismiss: () -> Unit,
    onError: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val palette = LocalIcastsColors.current
    val scope = rememberCoroutineScope()

    var selectedTheme by remember { mutableStateOf(QuoteCardTheme.COVER_GLOW) }
    var isRendering by remember { mutableStateOf(false) }
    val normalizedQuote = remember(data.quoteText) { normalizeQuoteText(data.quoteText, 280) }
    val isRtl = remember(normalizedQuote) { containsArabic(normalizedQuote) }

    val cardBgBrush = remember(selectedTheme, data.primaryColor, data.secondaryColor) {
        when (selectedTheme) {
            QuoteCardTheme.COVER_GLOW -> Brush.verticalGradient(
                listOf(
                    data.primaryColor.copy(alpha = 0.72f),
                    data.secondaryColor.copy(alpha = 0.45f),
                    Color(0xFF0A0C10),
                )
            )
            QuoteCardTheme.OBSIDIAN_GLASS -> Brush.verticalGradient(
                listOf(
                    Color(0xFF141618),
                    Color(0xFF0A0B0D),
                    Color(0xFF000000),
                )
            )
        }
    }

    GlassSheetContainer(title = "Share quote card", accent = data.accentColor, onDismiss = onDismiss) {
        // Live card preview (4:5 aspect ratio matching exported PNG)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.84f)
                .clip(RoundedCornerShape(26.dp))
                .background(cardBgBrush)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (selectedTheme == QuoteCardTheme.COVER_GLOW) 0.42f else 0.24f),
                            Color.White.copy(alpha = if (selectedTheme == QuoteCardTheme.COVER_GLOW) 0.14f else 0.08f),
                        )
                    ),
                    shape = RoundedCornerShape(26.dp),
                )
                .padding(18.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        if (selectedTheme == QuoteCardTheme.COVER_GLOW) Color.White.copy(alpha = 0.14f)
                        else Color(0xFF141618).copy(alpha = 0.92f)
                    )
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = 0.12f),
                            0.45f to Color.Transparent,
                        )
                    )
                    .border(
                        width = 0.75.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f))
                        ),
                        shape = RoundedCornerShape(20.dp),
                    )
                    .padding(18.dp)
                    .align(Alignment.Center),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PodcastArtwork(
                            url = data.artworkUrl,
                            contentDescription = data.podcastTitle,
                            cornerRadius = 11.dp,
                            modifier = Modifier.size(46.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = data.podcastTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = data.episodeTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Text(
                        text = "“",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 32.sp,
                        ),
                        color = data.accentColor,
                    )

                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        Text(
                            text = normalizedQuote,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = if (normalizedQuote.length > 150) 17.sp else 20.sp,
                                lineHeight = if (normalizedQuote.length > 150) 24.sp else 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = Color.White,
                            maxLines = 7,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = if (isRtl) TextAlign.Right else TextAlign.Left,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val meta = listOfNotNull(
                            data.speaker?.takeIf { it.isNotBlank() },
                            data.timestampLabel?.takeIf { it.isNotBlank() },
                        ).joinToString(" • ")
                        if (meta.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = data.accentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            Box(Modifier.size(1.dp))
                        }
                        Text(
                            text = "icasts",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }

        // Theme selector pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuoteCardTheme.entries.forEach { theme ->
                val selected = selectedTheme == theme
                val bg by animateColorAsState(
                    targetValue = if (selected) data.accentColor else if (palette.isLight) Color(0xFFEBEBF3) else Color(0xFF181A1F),
                    animationSpec = IcastsMotion.iosInteractiveSpring(),
                    label = "quote_theme_bg",
                )
                val ink by animateColorAsState(
                    targetValue = if (selected) readableOnAccent(data.accentColor) else palette.textSecondary,
                    animationSpec = IcastsMotion.iosInteractiveSpring(),
                    label = "quote_theme_ink",
                )
                val unselectedBorder = if (palette.isLight) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.12f)
                val interaction = remember(theme) { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .iosPressScale(interaction, pressedScale = 0.94f, reduceMotion = reduceMotion)
                        .clickable(interactionSource = interaction, indication = null) {
                            IcastsHaptics.tick(haptics)
                            selectedTheme = theme
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(50))
                            .background(bg)
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.White.copy(alpha = if (selected) 0.22f else 0.08f),
                                    0.55f to Color.Transparent,
                                )
                            )
                            .border(
                                width = 0.75.dp,
                                color = if (selected) data.accentColor else unselectedBorder,
                                shape = RoundedCornerShape(50),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = theme.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ink,
                        )
                    }
                }
            }
        }

        // Primary Share Image action button
        val shareInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .iosPressScale(shareInteraction, pressedScale = 0.96f, reduceMotion = reduceMotion)
                .clip(RoundedCornerShape(50))
                .background(data.accentColor)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.24f),
                        0.55f to Color.Transparent,
                    )
                )
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.44f), Color.Transparent)
                    ),
                    shape = RoundedCornerShape(50),
                )
                .clickable(
                    interactionSource = shareInteraction,
                    indication = null,
                    enabled = !isRendering,
                ) {
                    IcastsHaptics.confirm(haptics)
                    isRendering = true
                    scope.launch {
                        val result = QuoteCardRenderer.renderAndShare(context, data, selectedTheme)
                        isRendering = false
                        result.onFailure {
                            onError(it.localizedMessage ?: "Couldn't export quote card")
                        }.onSuccess {
                            onDismiss()
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (isRendering) {
                CircularProgressIndicator(
                    color = readableOnAccent(data.accentColor),
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(22.dp),
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                        tint = readableOnAccent(data.accentColor),
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        text = "Share image",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = readableOnAccent(data.accentColor),
                    )
                }
            }
        }
    }
}
