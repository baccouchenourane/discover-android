package com.example.ui.player

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import com.example.adapter.VisualImage
import com.example.data.model.TranscriptSegment
import com.example.ui.theme.DiscoverBackground
import com.example.ui.theme.DiscoverBorder
import com.example.ui.theme.DiscoverLavender
import com.example.ui.theme.DiscoverLavenderLight
import com.example.ui.theme.DiscoverSurface
import com.example.ui.theme.DiscoverSurfaceContainer
import com.example.ui.theme.DiscoverTextMuted
import com.example.ui.theme.DiscoverTextPrimary
import com.example.ui.theme.DiscoverTextSecondary
import com.example.utils.formatSeconds
import com.example.utils.resolveDrawableId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DynamicEpisodePalette(
    val accentColor: Color,
    val darkBackgroundColor: Color,
    val surfaceTintColor: Color
)

private data class ExtractedPaletteColors(
    val accent: Color,
    val darkBg: Color,
    val surfaceTint: Color
)

private val episodePaletteCache = object : LruCache<String, ExtractedPaletteColors>(32) {}

@Composable
fun rememberDynamicEpisodePalette(resName: String): DynamicEpisodePalette {
    val context = LocalContext.current
    val cacheKey = "${context.packageName}:$resName"
    val initialCached = remember(cacheKey) { episodePaletteCache.get(cacheKey) }
    var targetAccent by remember { mutableStateOf(initialCached?.accent ?: DiscoverLavender) }
    var targetDarkBg by remember { mutableStateOf(initialCached?.darkBg ?: DiscoverBackground) }
    var targetSurfaceTint by remember { mutableStateOf(initialCached?.surfaceTint ?: DiscoverSurface) }

    LaunchedEffect(cacheKey) {
        val cachedHit = episodePaletteCache.get(cacheKey)
        if (cachedHit != null) {
            targetAccent = cachedHit.accent
            targetDarkBg = cachedHit.darkBg
            targetSurfaceTint = cachedHit.surfaceTint
            return@LaunchedEffect
        }

        val extracted = withContext(Dispatchers.IO) {
            try {
                val resId = resolveDrawableId(context, resName)
                if (resId == 0) return@withContext null

                val opts = BitmapFactory.Options().apply {
                    inSampleSize = 4
                }
                val bitmap = BitmapFactory.decodeResource(context.resources, resId, opts)
                    ?: return@withContext null

                val palette = Palette.from(bitmap).maximumColorCount(16).generate()
                bitmap.recycle()

                val rawVibrant = palette.getLightVibrantColor(
                    palette.getVibrantColor(0)
                )
                val accent = if (rawVibrant != 0) {
                    val c = Color(rawVibrant)
                    if (c.luminance() < 0.28f) lerp(c, DiscoverLavenderLight, 0.55f) else c
                } else {
                    DiscoverLavender
                }

                val rawDark = palette.getDarkVibrantColor(
                    palette.getDarkMutedColor(0)
                )
                val darkBg = if (rawDark != 0) {
                    lerp(Color(rawDark), DiscoverBackground, 0.62f)
                } else {
                    DiscoverBackground
                }

                val rawSurface = palette.getMutedColor(palette.getDarkMutedColor(0))
                val surfaceTint = if (rawSurface != 0) {
                    lerp(Color(rawSurface), DiscoverSurface, 0.72f)
                } else {
                    DiscoverSurface
                }

                ExtractedPaletteColors(accent, darkBg, surfaceTint)
            } catch (_: Exception) {
                null
            }
        }

        if (extracted != null) {
            episodePaletteCache.put(cacheKey, extracted)
            targetAccent = extracted.accent
            targetDarkBg = extracted.darkBg
            targetSurfaceTint = extracted.surfaceTint
        }
    }

    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 750),
        label = "palette_accent"
    )
    val darkBgColor by animateColorAsState(
        targetValue = targetDarkBg,
        animationSpec = tween(durationMillis = 750),
        label = "palette_bg"
    )
    val surfaceTintColor by animateColorAsState(
        targetValue = targetSurfaceTint,
        animationSpec = tween(durationMillis = 750),
        label = "palette_surface"
    )

    return DynamicEpisodePalette(
        accentColor = accentColor,
        darkBackgroundColor = darkBgColor,
        surfaceTintColor = surfaceTintColor
    )
}

/**
 * Effet Ken Burns (zoom et déplacement lent continu) combiné à une transition fondue (Crossfade 850ms)
 */
@Composable
fun KenBurnsAnimatedVisual(
    resName: String,
    contentDescription: String?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    Crossfade(
        targetState = resName,
        animationSpec = tween(durationMillis = 850),
        modifier = modifier,
        label = "ken_burns_crossfade"
    ) { targetRes ->
        val scaleAnim = remember(targetRes) { Animatable(1.0f) }
        val offsetXAnim = remember(targetRes) { Animatable(0f) }
        val offsetYAnim = remember(targetRes) { Animatable(0f) }

        LaunchedEffect(targetRes, isPlaying) {
            if (!isPlaying) return@LaunchedEffect
            coroutineScope {
                launch {
                    var zoomIn = true
                    while (isActive) {
                        scaleAnim.animateTo(
                            targetValue = if (zoomIn) 1.15f else 1.03f,
                            animationSpec = tween(durationMillis = 10_000, easing = LinearEasing)
                        )
                        zoomIn = !zoomIn
                    }
                }
                launch {
                    var panRight = true
                    while (isActive) {
                        offsetXAnim.animateTo(
                            targetValue = if (panRight) 20f else -20f,
                            animationSpec = tween(durationMillis = 7_500, easing = LinearEasing)
                        )
                        panRight = !panRight
                    }
                }
                launch {
                    var panUp = true
                    while (isActive) {
                        offsetYAnim.animateTo(
                            targetValue = if (panUp) -14f else 14f,
                            animationSpec = tween(durationMillis = 8_500, easing = LinearEasing)
                        )
                        panUp = !panUp
                    }
                }
            }
        }

        VisualImage(
            resName = targetRes,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                    translationX = offsetXAnim.value
                    translationY = offsetYAnim.value
                }
        )
    }
}

/**
 * Visualiseur audio / barre d'onde accompagnant la narration
 */
@Composable
fun AudioWaveformVisualizer(
    bands: List<Float>,
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DiscoverSurfaceContainer.copy(alpha = 0.72f))
            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("audio_waveform_visualizer")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isPlaying) "Narration audio en cours" else "Lecture en pause",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    ),
                    color = DiscoverTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
        ) {
            val count = bands.size.coerceAtLeast(1)
            val totalSpacing = (count - 1) * 4.dp.toPx()
            val barWidth = ((size.width - totalSpacing) / count).coerceAtLeast(2.dp.toPx())
            val centerY = size.height / 2f

            bands.forEachIndexed { index, rawLevel ->
                val level = if (isPlaying) rawLevel.coerceIn(0.10f, 1.0f) else 0.10f
                val barHeight = (size.height * level).coerceAtLeast(4.dp.toPx())
                val x = index * (barWidth + 4.dp.toPx())
                val top = centerY - barHeight / 2f

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.95f),
                            accentColor.copy(alpha = 0.45f)
                        )
                    ),
                    topLeft = Offset(x, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }
    }
}

/**
 * Sous-titres synchronisés façon karaoké suivant la voix qui lit chaque phrase
 */
@Composable
fun KaraokeSubtitlesCard(
    segments: List<TranscriptSegment>,
    currentPositionMs: Long,
    accentColor: Color,
    isImmersive: Boolean = false,
    activeTranscriptIndex: Int = -1,
    activeSpokenCharIndex: Int? = null,
    modifier: Modifier = Modifier
) {
    if (segments.isEmpty()) return

    val posSec = (currentPositionMs / 1000L).toInt()
    val activeIndex = remember(segments, posSec) {
        val idx = segments.indexOfFirst { posSec >= it.startSeconds && posSec < it.endSeconds }
        if (idx >= 0) idx else segments.indexOfLast { posSec >= it.startSeconds }.coerceAtLeast(0)
    }

    val activeSegment = segments[activeIndex]
    val nextSegment = segments.getOrNull(activeIndex + 1)

    val words = remember(activeSegment.text) {
        activeSegment.text.split(" ").filter { it.isNotBlank() }
    }

    // Priorité au suivi exact mot à mot de la voix TTS (onRangeStart), sinon repli sur l'horodatage
    val activeWordIndex = remember(
        activeSegment.text,
        activeIndex,
        activeTranscriptIndex,
        activeSpokenCharIndex,
        currentPositionMs
    ) {
        if (words.isEmpty()) {
            0
        } else if (activeTranscriptIndex == activeIndex && activeSpokenCharIndex != null) {
            if (activeSpokenCharIndex >= activeSegment.text.length) {
                words.size
            } else {
                var cursor = 0
                var matched = 0
                for (i in words.indices) {
                    val wordStart = activeSegment.text.indexOf(words[i], startIndex = cursor).coerceAtLeast(cursor)
                    val wordEnd = wordStart + words[i].length
                    if (activeSpokenCharIndex <= wordEnd) {
                        matched = i
                        break
                    }
                    matched = i
                    cursor = wordEnd
                }
                matched
            }
        } else {
            val startMs = activeSegment.startSeconds * 1000L
            val endMs = (activeSegment.endSeconds * 1000L).coerceAtLeast(startMs + 1000L)
            val fraction = ((currentPositionMs - startMs).toFloat() / (endMs - startMs).toFloat()).coerceIn(0f, 1f)
            (fraction * words.size).toInt().coerceIn(0, (words.size - 1).coerceAtLeast(0))
        }
    }

    val highlightedText = remember(words, activeWordIndex, accentColor) {
        buildAnnotatedString {
            words.forEachIndexed { idx, word ->
                val style = when {
                    idx < activeWordIndex -> SpanStyle(
                        color = DiscoverTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    idx == activeWordIndex -> SpanStyle(
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        background = accentColor.copy(alpha = 0.16f)
                    )
                    else -> SpanStyle(
                        color = DiscoverTextSecondary.copy(alpha = 0.55f),
                        fontWeight = FontWeight.Normal
                    )
                }
                withStyle(style) {
                    append(word)
                }
                if (idx < words.lastIndex) {
                    append(" ")
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isImmersive) {
                    DiscoverBackground.copy(alpha = 0.55f)
                } else {
                    DiscoverSurface
                }
            )
            .border(
                width = 1.dp,
                color = if (isImmersive) accentColor.copy(alpha = 0.45f) else DiscoverBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("karaoke_subtitles_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Subtitles,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Suivi de la narration",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    ),
                    color = accentColor
                )
            }

            Text(
                text = "${formatSeconds(activeSegment.startSeconds)} – ${formatSeconds(activeSegment.endSeconds)}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = DiscoverTextMuted
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = highlightedText,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = if (isImmersive) 16.sp else 15.sp,
                lineHeight = 23.sp
            )
        )

        if (nextSegment != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = nextSegment.text,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = DiscoverTextMuted.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
