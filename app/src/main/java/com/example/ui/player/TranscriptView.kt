package com.example.ui.player

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.core.content.ContextCompat
import com.example.R
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PodcastExpansionHelpers
import com.example.data.model.TranscriptSegment
import com.example.data.model.UiState
import com.example.player.OnDeviceTranscriber
import com.example.ui.components.containsArabic
import com.example.ui.components.formatTimeMs
import com.example.ui.glass.EmptyGlassState
import com.example.ui.glass.LocalAppearanceSettings
import com.example.ui.theme.IcastsCyan
import com.example.ui.theme.IcastsHaptics
import com.example.ui.theme.IcastsTextPrimary
import com.example.data.local.GlassPreset
import com.example.ui.glass.icastsGlass
import com.example.ui.theme.iosPressScale
import com.example.ui.theme.readableOnAccent
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

internal fun findTranscriptMatchIndices(
    segments: List<TranscriptSegment>,
    query: String,
): List<Int> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return emptyList()
    return segments.mapIndexedNotNull { index, seg ->
        val matchesText = seg.text.lowercase().contains(q)
        val matchesSpeaker = seg.speaker?.lowercase()?.contains(q) == true
        if (matchesText || matchesSpeaker) index else null
    }
}

private fun buildHighlightedTranscriptText(
    seg: TranscriptSegment,
    positionMs: Long,
    isActiveSegment: Boolean,
    query: String,
    highlightColor: Color,
    spokenWordColor: Color,
    upcomingWordColor: Color,
): AnnotatedString {
    val q = query.trim()
    if (q.isNotEmpty()) {
        val text = seg.text
        return buildAnnotatedString {
            append(text)
            val lowerText = text.lowercase()
            val lowerQuery = q.lowercase()
            var startIndex = 0
            while (startIndex < lowerText.length) {
                val found = lowerText.indexOf(lowerQuery, startIndex)
                if (found < 0) break
                addStyle(
                    style = SpanStyle(
                        background = highlightColor.copy(alpha = 0.28f),
                        color = highlightColor,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    start = found,
                    end = (found + lowerQuery.length).coerceAtMost(text.length),
                )
                startIndex = found + lowerQuery.length.coerceAtLeast(1)
            }
        }
    }
    if (isActiveSegment && seg.words.isNotEmpty()) {
        return buildAnnotatedString {
            seg.words.forEachIndexed { wIdx, word ->
                if (wIdx > 0) append(' ')
                val wordStartChar = length
                append(word.text)
                val wordEndChar = length
                val isSpokenOrActive = positionMs >= word.startMs
                addStyle(
                    style = SpanStyle(
                        color = if (isSpokenOrActive) spokenWordColor else upcomingWordColor,
                        fontWeight = if (isSpokenOrActive) FontWeight.ExtraBold else FontWeight.Bold,
                    ),
                    start = wordStartChar,
                    end = wordEndChar,
                )
            }
        }
    }
    return AnnotatedString(seg.text)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TranscriptView(
    transcriptState: UiState<List<TranscriptSegment>>,
    positionMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    episodeKey: String = "",
    episodeTitle: String = "",
    podcastTitle: String = "",
    transcriptMimeType: String? = null,
    dynamicAccent: Color = IcastsCyan,
    backdrop: Backdrop? = null,
    onRetry: (() -> Unit)? = null,
    onSaveQuoteBookmark: (TranscriptSegment) -> Unit = {},
    onBookmarkWithNote: ((TranscriptSegment) -> Unit)? = null,
    onShareQuote: ((TranscriptSegment) -> Unit)? = null,
    onTranscriptGenerated: ((List<TranscriptSegment>) -> Unit)? = null,
    onShowMessage: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val settings = LocalAppearanceSettings.current
    var showSearch by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var currentMatchCursor by remember { mutableIntStateOf(0) }
    var autoScroll by remember { mutableStateOf(true) }
    var largeText by remember { mutableStateOf(false) }
    var copiedFeedback by remember { mutableStateOf(false) }
    var bookmarkedFeedback by remember { mutableStateOf(false) }
    var pendingExportContent by remember { mutableStateOf<String?>(null) }
    val rememberedIndices = remember { mutableMapOf<String, Int>() }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = rememberedIndices[episodeKey] ?: 0
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && searchQuery.isBlank()) {
            autoScroll = false
        }
    }

    LaunchedEffect(episodeKey, listState.firstVisibleItemIndex) {
        if (episodeKey.isNotBlank()) {
            rememberedIndices[episodeKey] = listState.firstVisibleItemIndex
        }
    }

    val exportDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val content = pendingExportContent
        pendingExportContent = null
        if (uri != null && !content.isNullOrEmpty()) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(content.toByteArray(Charsets.UTF_8))
                }
                onShowMessage?.invoke("Transcript exported")
            } catch (e: Exception) {
                onShowMessage?.invoke("Export failed: ${e.localizedMessage ?: "error"}")
            }
        }
    }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            delay(1500L)
            copiedFeedback = false
        }
    }
    LaunchedEffect(bookmarkedFeedback) {
        if (bookmarkedFeedback) {
            delay(1500L)
            bookmarkedFeedback = false
        }
    }

    when (transcriptState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
            }
        }
        is UiState.Error -> {
            Column(
                modifier = modifier.fillMaxSize().padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                EmptyGlassState(
                    icon = Icons.Outlined.Description,
                    title = "Transcript unavailable",
                    subtitle = transcriptState.message,
                )
                if (onRetry != null) {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = dynamicAccent,
                            contentColor = readableOnAccent(dynamicAccent),
                        ),
                    ) {
                        Text("Retry", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        is UiState.Success -> {
            val allSegments = transcriptState.data
            if (allSegments.isEmpty()) {
                if (settings.onDeviceTranscriptionEnabled && onTranscriptGenerated != null) {
                    OnDeviceTranscriptEmptyPane(
                        basePositionMs = positionMs,
                        dynamicAccent = dynamicAccent,
                        onSaveTranscript = onTranscriptGenerated,
                        onShowMessage = onShowMessage,
                        modifier = modifier,
                    )
                } else {
                    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyGlassState(
                            icon = Icons.Outlined.Description,
                            title = "No transcript for this episode",
                            subtitle = "This podcast feed did not include a Podcasting 2.0 transcript. You can enable optional on-device transcription in Settings.",
                        )
                    }
                }
                return
            }

            val matchIndices = remember(allSegments, searchQuery) {
                findTranscriptMatchIndices(allSegments, searchQuery)
            }
            val matchIndexSet = remember(matchIndices) { matchIndices.toSet() }
            val activeIndex = remember(allSegments, positionMs) {
                allSegments.indexOfLast { it.startMs <= positionMs }.coerceAtLeast(0)
            }
            val safeMatchCursor = if (matchIndices.isEmpty()) 0 else currentMatchCursor.coerceIn(0, matchIndices.lastIndex)
            val focusedMatchSegmentIdx = matchIndices.getOrNull(safeMatchCursor)
            val isRtlTranscript = remember(allSegments) {
                allSegments.take(5).any { containsArabic(it.text) }
            }
            val sourceLabel = remember(transcriptMimeType) {
                when {
                    transcriptMimeType.isNullOrBlank() -> "Transcript • Podcasting 2.0"
                    transcriptMimeType.contains("vtt", ignoreCase = true) -> "Transcript • WebVTT"
                    transcriptMimeType.contains("srt", ignoreCase = true) -> "Transcript • SRT"
                    transcriptMimeType.contains("json", ignoreCase = true) -> "Transcript • JSON"
                    else -> "Transcript • Podcasting 2.0"
                }
            }

            LaunchedEffect(searchQuery) {
                currentMatchCursor = 0
                if (searchQuery.isNotBlank() && matchIndices.isNotEmpty()) {
                    listState.animateScrollToItem((matchIndices.first() - 1).coerceAtLeast(0))
                }
            }

            LaunchedEffect(activeIndex, autoScroll, searchQuery) {
                if (autoScroll && searchQuery.isBlank() && activeIndex in allSegments.indices) {
                    listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
                }
            }

            Column(modifier = modifier.fillMaxSize()) {
                // Collapsible search input with match counter & prev/next navigation
                AnimatedVisibility(
                    visible = showSearch,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 6.dp)
                            .icastsGlass(
                                backdrop = backdrop,
                                shape = RoundedCornerShape(14.dp),
                                preset = GlassPreset.CLEAR,
                                customTint = Color.White,
                                overrideTintAlpha = 0.14f,
                                useAmbientHighlight = true,
                                enableLens = false,
                            )
                            .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_sf_magnifyingglass),
                            contentDescription = null,
                            tint = dynamicAccent.copy(alpha = 0.9f),
                            modifier = Modifier.size(17.dp),
                        )
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            cursorBrush = SolidColor(dynamicAccent),
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 4.dp),
                            decorationBox = { inner ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        "Search transcript",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.62f),
                                    )
                                }
                                inner()
                            },
                        )
                        if (searchQuery.isNotBlank()) {
                            Text(
                                text = if (matchIndices.isEmpty()) "0 / 0" else "${safeMatchCursor + 1} / ${matchIndices.size}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = if (matchIndices.isEmpty()) Color.White.copy(alpha = 0.5f) else dynamicAccent,
                            )
                            if (matchIndices.size > 1) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            val prev = if (safeMatchCursor <= 0) matchIndices.lastIndex else safeMatchCursor - 1
                                            currentMatchCursor = prev
                                            scope.launch {
                                                listState.animateScrollToItem((matchIndices[prev] - 1).coerceAtLeast(0))
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Previous match",
                                        tint = Color.White.copy(alpha = 0.88f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            val next = if (safeMatchCursor >= matchIndices.lastIndex) 0 else safeMatchCursor + 1
                                            currentMatchCursor = next
                                            scope.launch {
                                                listState.animateScrollToItem((matchIndices[next] - 1).coerceAtLeast(0))
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Next match",
                                        tint = Color.White.copy(alpha = 0.88f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    searchQuery = ""
                                    showSearch = false
                                    currentMatchCursor = 0
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Close search",
                                tint = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // Scrolling time-synced transcript canvas with progressive distance blur & clean alpha-masked edges
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isRtlTranscript) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(
                                start = 26.dp,
                                end = 26.dp,
                                top = 34.dp,
                                bottom = 52.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(22.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            0.0f to Color.Transparent,
                                            0.07f to Color.Black,
                                            0.90f to Color.Black,
                                            1.0f to Color.Transparent,
                                        ),
                                        blendMode = BlendMode.DstIn,
                                    )
                                },
                        ) {
                            itemsIndexed(allSegments) { idx, seg ->
                                val isSearching = searchQuery.isNotBlank()
                                val isMatch = isSearching && idx in matchIndexSet
                                val isFocusedMatch = isSearching && idx == focusedMatchSegmentIdx
                                val isActive = (idx == activeIndex && !isSearching) || isFocusedMatch
                                val distance = abs(idx - activeIndex)
                                val targetAlpha = when {
                                    isFocusedMatch -> 1f
                                    isMatch -> 0.90f
                                    isSearching -> 0.22f
                                    isActive -> 1f
                                    distance == 1 -> 0.56f
                                    distance == 2 -> 0.34f
                                    else -> 0.22f
                                }
                                val animatedAlpha by animateFloatAsState(
                                    targetValue = targetAlpha,
                                    animationSpec = spring(stiffness = 380f),
                                    label = "lyric_alpha",
                                )
                                val activeScale by animateFloatAsState(
                                    targetValue = if (isActive && !settings.reduceMotion) 1.015f else 1f,
                                    animationSpec = spring(stiffness = 380f),
                                    label = "lyric_scale",
                                )
                                val blurDp = when {
                                    isSearching || isActive || settings.batterySaverOptimization -> 0.dp
                                    distance == 1 -> 1.1.dp
                                    distance == 2 -> 2.3.dp
                                    else -> 3.4.dp
                                }
                                val activeSize = if (largeText) 34.sp else 29.sp
                                val inactiveSize = if (largeText) 28.sp else 24.sp
                                val displayText = remember(seg, if (isActive && seg.words.isNotEmpty()) positionMs else -1L, searchQuery, dynamicAccent, isMatch, isActive) {
                                    buildHighlightedTranscriptText(
                                        seg = seg,
                                        positionMs = positionMs,
                                        isActiveSegment = isActive,
                                        query = if (isMatch) searchQuery else "",
                                        highlightColor = dynamicAccent,
                                        spokenWordColor = IcastsTextPrimary,
                                        upcomingWordColor = IcastsTextPrimary.copy(alpha = 0.44f),
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .combinedClickable(
                                            onClick = {
                                                onSeek(seg.startMs)
                                                autoScroll = true
                                            },
                                            onLongClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onSaveQuoteBookmark(seg)
                                                bookmarkedFeedback = true
                                            },
                                        )
                                        .graphicsLayer {
                                            alpha = animatedAlpha
                                            scaleX = activeScale
                                            scaleY = activeScale
                                            transformOrigin = TransformOrigin(if (isRtlTranscript) 1f else 0f, 0.5f)
                                        }
                                        .then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier)
                                        .padding(vertical = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (isActive || isMatch || !seg.speaker.isNullOrBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            if (isActive || isMatch) {
                                                Text(
                                                    text = formatTimeMs(seg.startMs),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFeatureSettings = "tnum",
                                                        fontWeight = FontWeight.SemiBold,
                                                    ),
                                                    color = if (isFocusedMatch) dynamicAccent else Color.White.copy(alpha = 0.72f),
                                                )
                                            }
                                            seg.speaker?.let { speaker ->
                                                Text(
                                                    text = speaker,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = Color.White.copy(alpha = 0.72f),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = displayText,
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontSize = if (isActive) activeSize else inactiveSize,
                                            lineHeight = if (isActive) activeSize * 1.2f else inactiveSize * 1.22f,
                                            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Bold,
                                            letterSpacing = (-0.5).sp,
                                        ),
                                        color = IcastsTextPrimary,
                                        textAlign = if (isRtlTranscript) TextAlign.Right else TextAlign.Left,
                                    )
                                }
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = !autoScroll && searchQuery.isBlank() && activeIndex in allSegments.indices,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 22.dp, bottom = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .icastsGlass(
                                    backdrop = backdrop,
                                    shape = RoundedCornerShape(50),
                                    preset = GlassPreset.FLOATING,
                                    customTint = Color(0xFF14171E),
                                    overrideTintAlpha = 0.56f,
                                    enableLens = true,
                                )
                                .clickable {
                                    IcastsHaptics.tick(haptics)
                                    autoScroll = true
                                    scope.launch {
                                        listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = "Sync transcript",
                                tint = dynamicAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Sync",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = copiedFeedback || bookmarkedFeedback,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 24.dp, bottom = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .icastsGlass(
                                    backdrop = backdrop,
                                    shape = RoundedCornerShape(50),
                                    preset = GlassPreset.DARK,
                                    customTint = Color(0xFF101319),
                                    overrideTintAlpha = 0.64f,
                                    enableLens = false,
                                )
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = dynamicAccent,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = if (bookmarkedFeedback) "Quote bookmarked" else "Copied to clipboard",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }
                }

                // Floating circular utility pills row (matching Apple Music reference bottom row)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TranscriptCirclePill(
                            icon = Icons.Outlined.Search,
                            contentDescription = "Search transcript",
                            active = showSearch,
                            accent = dynamicAccent,
                            backdrop = backdrop,
                            onClick = {
                                showSearch = !showSearch
                                if (!showSearch) searchQuery = ""
                            },
                        )
                        TranscriptCirclePill(
                            icon = Icons.Rounded.TextFields,
                            contentDescription = "Toggle text size",
                            active = largeText,
                            accent = dynamicAccent,
                            backdrop = backdrop,
                            onClick = { largeText = !largeText },
                        )
                        TranscriptCirclePill(
                            icon = if (bookmarkedFeedback) Icons.Rounded.Check else Icons.Outlined.BookmarkAdd,
                            contentDescription = "Save quote bookmark",
                            active = bookmarkedFeedback,
                            accent = dynamicAccent,
                            backdrop = backdrop,
                            onClick = {
                                val targetIdx = focusedMatchSegmentIdx ?: activeIndex
                                val seg = allSegments.getOrNull(targetIdx) ?: return@TranscriptCirclePill
                                IcastsHaptics.confirm(haptics)
                                if (onBookmarkWithNote != null) {
                                    onBookmarkWithNote(seg)
                                } else {
                                    onSaveQuoteBookmark(seg)
                                    bookmarkedFeedback = true
                                }
                            },
                        )
                        TranscriptCirclePill(
                            icon = if (copiedFeedback) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
                            contentDescription = "Copy active transcript line",
                            active = copiedFeedback,
                            accent = dynamicAccent,
                            backdrop = backdrop,
                            onClick = {
                                val targetIdx = focusedMatchSegmentIdx ?: activeIndex
                                val textToCopy = allSegments.getOrNull(targetIdx)?.text ?: return@TranscriptCirclePill
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Transcript", textToCopy))
                                IcastsHaptics.confirm(haptics)
                                copiedFeedback = true
                            },
                        )
                        Box {
                            TranscriptCirclePill(
                                icon = Icons.Outlined.FileDownload,
                                contentDescription = "Export transcript",
                                active = showExportMenu,
                                accent = dynamicAccent,
                                backdrop = backdrop,
                                onClick = { showExportMenu = true },
                            )
                            val safeName = episodeTitle.ifBlank { "transcript" }
                                .replace(Regex("[^A-Za-z0-9\\u0600-\\u06FF_-]"), "_")
                                .take(40)
                            DropdownMenu(
                                expanded = showExportMenu,
                                onDismissRequest = { showExportMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Export TXT") },
                                    onClick = {
                                        showExportMenu = false
                                        pendingExportContent = PodcastExpansionHelpers.exportTranscriptTxt(
                                            episodeTitle = episodeTitle,
                                            podcastTitle = podcastTitle,
                                            segments = allSegments,
                                        )
                                        exportDocLauncher.launch("$safeName.txt")
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Export SRT") },
                                    onClick = {
                                        showExportMenu = false
                                        pendingExportContent = PodcastExpansionHelpers.exportTranscriptSrt(allSegments)
                                        exportDocLauncher.launch("$safeName.srt")
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Export VTT") },
                                    onClick = {
                                        showExportMenu = false
                                        pendingExportContent = PodcastExpansionHelpers.exportTranscriptVtt(
                                            episodeTitle = episodeTitle,
                                            segments = allSegments,
                                        )
                                        exportDocLauncher.launch("$safeName.vtt")
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Share Full Text") },
                                    onClick = {
                                        showExportMenu = false
                                        val txt = PodcastExpansionHelpers.exportTranscriptTxt(
                                            episodeTitle = episodeTitle,
                                            podcastTitle = podcastTitle,
                                            segments = allSegments,
                                        )
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, episodeTitle.ifBlank { "Transcript" })
                                            putExtra(Intent.EXTRA_TEXT, txt)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share Transcript"))
                                    },
                                )
                            }
                        }
                        if (onShareQuote != null) {
                            TranscriptCirclePill(
                                icon = Icons.Outlined.Share,
                                contentDescription = "Share quote card",
                                active = false,
                                accent = dynamicAccent,
                                backdrop = backdrop,
                                onClick = {
                                    val targetIdx = focusedMatchSegmentIdx ?: activeIndex
                                    val seg = allSegments.getOrNull(targetIdx) ?: return@TranscriptCirclePill
                                    IcastsHaptics.confirm(haptics)
                                    onShareQuote(seg)
                                },
                            )
                        }
                    }
                    TranscriptCirclePill(
                        icon = Icons.Rounded.MyLocation,
                        contentDescription = "Auto-scroll to active line",
                        active = autoScroll,
                        accent = dynamicAccent,
                        backdrop = backdrop,
                        onClick = {
                            autoScroll = !autoScroll
                            if (autoScroll && activeIndex in allSegments.indices) {
                                scope.launch { listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0)) }
                            }
                        },
                    )
                }

                // Real transcript source attribution caption
                Text(
                    text = sourceLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium,
                        textDecoration = TextDecoration.Underline,
                    ),
                    color = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier
                        .padding(horizontal = 28.dp, vertical = 4.dp)
                        .alpha(0.88f),
                )
            }
        }
    }
}

@Composable
private fun OnDeviceTranscriptEmptyPane(
    basePositionMs: Long,
    dynamicAccent: Color,
    onSaveTranscript: (List<TranscriptSegment>) -> Unit,
    onShowMessage: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val transcriber = remember(context) { OnDeviceTranscriber(context.applicationContext) }
    DisposableEffect(transcriber) {
        onDispose { transcriber.destroy() }
    }

    var isListening by remember { mutableStateOf(false) }
    var selectedLangTag by remember { mutableStateOf("en-US") }
    var partialText by remember { mutableStateOf("") }
    var statusError by remember { mutableStateOf<String?>(null) }
    val generatedSegments = remember { mutableStateListOf<TranscriptSegment>() }

    fun beginCapture() {
        statusError = null
        transcriber.start(
            languageTag = selectedLangTag,
            basePositionMs = basePositionMs,
            onPartial = { partialText = it },
            onSegmentFinal = { seg ->
                partialText = ""
                generatedSegments.add(seg)
            },
            onError = { err ->
                statusError = err
                partialText = ""
            },
            onListeningChanged = { isListening = it },
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            beginCapture()
        } else {
            statusError = "Microphone permission denied. Cannot run on-device transcription."
            onShowMessage?.invoke("Microphone permission denied")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        Icon(
            imageVector = Icons.Outlined.Mic,
            contentDescription = null,
            tint = dynamicAccent,
            modifier = Modifier.size(36.dp),
        )
        Text(
            text = "On-Device Transcription",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
        )
        Text(
            text = "This episode has no embedded RSS transcript. Capture live speech on-device to build a searchable, timestamped transcript.",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.74f),
            textAlign = TextAlign.Center,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("en-US" to "English", "ar-EG" to "Arabic").forEach { (tag, label) ->
                val selected = selectedLangTag == tag
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) dynamicAccent else Color.White.copy(alpha = 0.14f))
                        .border(0.7.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(50))
                        .clickable(enabled = !isListening) { selectedLangTag = tag }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) readableOnAccent(dynamicAccent) else Color.White,
                    )
                }
            }
        }

        if (partialText.isNotBlank() || generatedSegments.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(0.6.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                generatedSegments.takeLast(4).forEach { seg ->
                    Text(
                        text = "[${formatTimeMs(seg.startMs)}] ${seg.text}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                    )
                }
                if (partialText.isNotBlank()) {
                    Text(
                        text = partialText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = dynamicAccent,
                    )
                }
            }
        }

        statusError?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFF8A80),
                textAlign = TextAlign.Center,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    if (isListening) {
                        transcriber.stop()
                    } else {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) beginCapture()
                        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = dynamicAccent,
                    contentColor = readableOnAccent(dynamicAccent),
                ),
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Outlined.Stop else Icons.Outlined.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (isListening) " Stop Listening" else " Generate On-Device Transcript",
                    fontWeight = FontWeight.Bold,
                )
            }

            if (generatedSegments.isNotEmpty()) {
                OutlinedButton(
                    onClick = {
                        transcriber.stop()
                        onSaveTranscript(generatedSegments.toList())
                    },
                ) {
                    Text("Save (${generatedSegments.size})", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TranscriptCirclePill(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    accent: Color = Color.White,
    backdrop: Backdrop? = null,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val reduceMotion = LocalAppearanceSettings.current.reduceMotion
    val interaction = remember(contentDescription) { MutableInteractionSource() }
    val activeInk = remember(accent) { readableOnAccent(accent) }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .iosPressScale(interaction, pressedScale = 0.90f, reduceMotion = reduceMotion)
            .clickable(interactionSource = interaction, indication = null) {
                IcastsHaptics.tick(haptics)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .icastsGlass(
                    backdrop = backdrop,
                    shape = CircleShape,
                    preset = if (active) GlassPreset.INTERACTIVE else GlassPreset.CLEAR,
                    customTint = if (active) accent else Color.White,
                    overrideTintAlpha = if (active) 0.88f else 0.16f,
                    enableLens = true,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) activeInk else Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(19.dp),
            )
        }
    }
}
