package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.adapter.VisualImage
import com.example.data.model.Episode
import com.example.data.model.TranscriptSegment
import com.example.data.model.VisualResource
import com.example.ui.DiscoverViewModel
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

/**
 * Lecteur audio-visuel immersif synchronisant l'image active, le mouvement Ken Burns,
 * le spectre vocal, la transcription karaoké et l'accès à l'assistant IA.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(
    episodeId: Long,
    viewModel: DiscoverViewModel,
    modifier: Modifier = Modifier
) {
    var isImmersiveMode by remember { mutableStateOf(false) }

    BackHandler {
        if (isImmersiveMode) {
            isImmersiveMode = false
        } else {
            viewModel.navigateBack()
        }
    }

    val playbackManager = viewModel.playbackManager
    val currentEpisode by playbackManager.currentEpisode.collectAsStateWithLifecycle()
    val visuals by playbackManager.visuals.collectAsStateWithLifecycle()
    val isPlaying by playbackManager.isPlaying.collectAsStateWithLifecycle()
    val duration by playbackManager.durationSeconds.collectAsStateWithLifecycle()
    val activeVisual by playbackManager.activeVisual.collectAsStateWithLifecycle()
    val isShowingCover by playbackManager.isShowingCover.collectAsStateWithLifecycle()
    val playbackSpeed by playbackManager.playbackSpeed.collectAsStateWithLifecycle()
    val ttsEnabled by playbackManager.ttsEnabled.collectAsStateWithLifecycle()
    val isRealAudioTrack by playbackManager.isRealAudioTrack.collectAsStateWithLifecycle()

    val favoriteIds by viewModel.favoriteEpisodeIds.collectAsStateWithLifecycle()
    val isFav = currentEpisode?.let { favoriteIds.contains(it.id) } ?: false

    LaunchedEffect(episodeId) {
        viewModel.ensureEpisodeLoadedForPlayer(episodeId)
    }

    var selectedPlayerTab by remember { mutableIntStateOf(0) }

    val episode = currentEpisode
    if (episode == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(DiscoverBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Chargement du lecteur...",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = DiscoverTextSecondary
            )
        }
        return
    }

    val activeImageRes = if (isShowingCover || activeVisual == null) {
        episode.cover_path
    } else {
        activeVisual!!.file_path
    }

    // Extraction dynamique de la palette de couleurs via Palette API
    val dynamicPalette = rememberDynamicEpisodePalette(activeImageRes)
    val accent = dynamicPalette.accentColor
    val transcriptSegments = remember(episode.id) {
        viewModel.getTranscriptForEpisode(episode.id)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        dynamicPalette.darkBackgroundColor,
                        DiscoverBackground,
                        DiscoverBackground
                    )
                )
            )
            .testTag("player_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 60.dp)
        ) {
            // Barre supérieure
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(DiscoverSurfaceContainer)
                        .border(1.dp, DiscoverBorder, CircleShape)
                        .testTag("player_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Retour",
                        tint = DiscoverTextPrimary
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = episode.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = DiscoverTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Visual Storytelling • ${episode.category}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = accent
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.toggleFavorite(episode.id) },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(DiscoverSurfaceContainer)
                            .border(1.dp, DiscoverBorder, CircleShape)
                            .testTag("player_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = if (isFav) "Retirer des favoris" else "Ajouter aux favoris",
                            tint = if (isFav) accent else DiscoverTextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = { viewModel.navigateToGallery(episode.id) },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(DiscoverSurfaceContainer)
                            .border(1.dp, DiscoverBorder, CircleShape)
                            .testTag("player_gallery_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Collections,
                            contentDescription = "Galerie",
                            tint = accent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Visuel synchronisé animé : Effet Ken Burns + Transitions fondues 850ms (RG3, RG4, RG5)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(DiscoverSurface)
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                    .clickable {
                        if (!isShowingCover && activeVisual != null) {
                            viewModel.inspectVisual(activeVisual)
                        }
                    }
                    .testTag("synchronized_visual_viewport")
            ) {
                KenBurnsAnimatedVisual(
                    resName = activeImageRes,
                    contentDescription = activeVisual?.title ?: episode.title,
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxSize()
                )

                // Dégradé nocturne de superposition
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    dynamicPalette.darkBackgroundColor.copy(alpha = 0.45f),
                                    Color.Transparent,
                                    dynamicPalette.darkBackgroundColor.copy(alpha = 0.78f)
                                )
                            )
                        )
                )

                // Badges supérieurs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isShowingCover || activeVisual == null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(DiscoverSurfaceContainer.copy(alpha = 0.9f))
                                .border(1.dp, DiscoverBorder, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "COUVERTURE • DÉBUT DU RÉCIT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = accent
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(DiscoverBackground.copy(alpha = 0.85f))
                                .border(1.dp, accent, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "VISUEL (${formatSeconds(activeVisual!!.timestamp)})",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = accent
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!isShowingCover && activeVisual != null) {
                            IconButton(
                                onClick = { viewModel.inspectVisual(activeVisual) },
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(DiscoverBackground.copy(alpha = 0.85f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fullscreen,
                                    contentDescription = "Agrandir le visuel",
                                    tint = DiscoverTextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = { isImmersiveMode = true },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(accent)
                                .testTag("immersive_mode_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenInFull,
                                contentDescription = "Mode immersion",
                                tint = DiscoverBackground,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Barre d'actions rapides : Mode Immersion & Demander à l'IA
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .clickable { viewModel.openEpisodeChat(episode) }
                        .testTag("player_ask_ai_button"),
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Demander à l'IA",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            ),
                            color = DiscoverTextPrimary,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, DiscoverBorder, RoundedCornerShape(14.dp))
                        .clickable { isImmersiveMode = true }
                        .testTag("player_immersion_pill"),
                    color = DiscoverSurfaceContainer,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInFull,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Mode immersion",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            ),
                            color = DiscoverTextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Visualiseur audio / Waveform animée synchronisée à la narration (isolé dans son sous-composable feuille)
            PlayerWaveformSection(
                playbackManager = playbackManager,
                isPlaying = isPlaying,
                accentColor = accent,
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Sous-titres synchronisés façon karaoké (isolés dans leur sous-composable feuille)
            PlayerKaraokeSection(
                playbackManager = playbackManager,
                segments = transcriptSegments,
                accentColor = accent,
                isImmersive = false,
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Commutateur d'onglets lecteur (Images / Notes & Sources)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(DiscoverSurfaceContainer)
                        .border(1.dp, DiscoverBorder, RoundedCornerShape(20.dp))
                        .padding(3.dp),
                    color = DiscoverSurfaceContainer
                ) {
                    Row {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (selectedPlayerTab == 0) accent else Color.Transparent)
                                .clickable { selectedPlayerTab = 0 }
                                .padding(horizontal = 24.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Images",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selectedPlayerTab == 0) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                ),
                                color = if (selectedPlayerTab == 0) DiscoverBackground else DiscoverTextSecondary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (selectedPlayerTab == 1) accent else Color.Transparent)
                                .clickable { selectedPlayerTab = 1 }
                                .padding(horizontal = 24.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Notes & Sources",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selectedPlayerTab == 1) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                ),
                                color = if (selectedPlayerTab == 1) DiscoverBackground else DiscoverTextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (selectedPlayerTab == 0) {
                // Carrousel horizontal des vignettes de l'épisode
                if (visuals.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(visuals) { vis ->
                            val isVisActive = activeVisual?.id == vis.id
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (isVisActive) 2.dp else 1.dp,
                                        color = if (isVisActive) accent else DiscoverBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { viewModel.jumpToVisualTimestamp(vis) }
                            ) {
                                VisualImage(
                                    resName = vis.file_path,
                                    contentDescription = vis.title,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                // Carte d'information sur la ressource active (RG9 & F07)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, DiscoverBorder, RoundedCornerShape(18.dp))
                        .testTag("visual_info_card"),
                    colors = CardDefaults.cardColors(containerColor = DiscoverSurface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        if (isShowingCover || activeVisual == null) {
                            Text(
                                text = episode.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = DiscoverTextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = episode.description,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = DiscoverTextSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Les schémas et documents explicatifs apparaîtront automatiquement au bon moment.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = accent
                            )
                        } else {
                            val visual = activeVisual!!
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = visual.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = DiscoverTextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = visual.type.replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                    color = accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(DiscoverSurfaceContainer)
                                        .border(1.dp, DiscoverBorder, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = visual.description,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = DiscoverTextSecondary
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(DiscoverSurfaceContainer)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Source : ${visual.source}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = DiscoverTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                // Onglet "Notes & Sources" : métadonnées de l'épisode + liste chronologique complète des sources
                val uriHandler = LocalUriHandler.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("player_notes_sources_section"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, DiscoverBorder, RoundedCornerShape(18.dp)),
                        colors = CardDefaults.cardColors(containerColor = DiscoverSurface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Fiche & Contexte",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DiscoverTextPrimary
                                )
                                Text(
                                    text = episode.level,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(DiscoverSurfaceContainer)
                                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = episode.description,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = DiscoverTextSecondary
                            )

                            if (episode.source.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Source : ${episode.source}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = accent
                                )
                            }

                            val tags = episode.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            if (tags.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    tags.forEach { tag ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(DiscoverSurfaceContainer)
                                                .border(1.dp, DiscoverBorder, RoundedCornerShape(8.dp))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = "#$tag",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                                color = DiscoverTextMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    visuals.forEach { vis ->
                        val isVisActive = !isShowingCover && activeVisual?.id == vis.id
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .border(
                                    1.dp,
                                    if (isVisActive) accent else DiscoverBorder,
                                    RoundedCornerShape(16.dp)
                                ),
                            colors = CardDefaults.cardColors(containerColor = DiscoverSurface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isVisActive) accent else DiscoverSurfaceContainer)
                                            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                            .clickable { viewModel.jumpToVisualTimestamp(vis) }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = formatSeconds(vis.timestamp),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            ),
                                            color = if (isVisActive) DiscoverBackground else accent
                                        )
                                    }

                                    Text(
                                        text = if (isVisActive) "En cours • ${vis.type}" else vis.type.replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                        color = if (isVisActive) accent else DiscoverTextMuted
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = vis.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    ),
                                    color = DiscoverTextPrimary
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = vis.description,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                    color = DiscoverTextSecondary
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "Source : ${vis.source}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = DiscoverTextMuted
                                )
                                Text(
                                    text = "Crédit : ${vis.credit} • Licence : ${vis.license}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = DiscoverTextMuted
                                )

                                if (vis.sourceUrl.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                try {
                                                    uriHandler.openUri(vis.sourceUrl)
                                                } catch (_: Exception) {
                                                }
                                            }
                                            .padding(vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = vis.sourceUrl,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 12.sp,
                                                textDecoration = TextDecoration.Underline
                                            ),
                                            color = accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Jauge de lecture et positionnement (F04, RG5) isolée dans son sous-composable feuille
            PlayerProgressSliderSection(
                playbackManager = playbackManager,
                durationSeconds = duration,
                accentColor = accent,
                isImmersive = false,
                sliderTestTag = "audio_scrubber_slider",
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Commandes de lecture adaptées avec la couleur extraite de Palette
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { playbackManager.seekRelative(-10) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DiscoverSurfaceContainer)
                        .border(1.dp, DiscoverBorder, CircleShape)
                        .testTag("rewind_10_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Replay10,
                        contentDescription = "Reculer de 10s",
                        tint = DiscoverTextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = { playbackManager.togglePlayPause() },
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .testTag("main_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Lecture",
                        tint = DiscoverBackground,
                        modifier = Modifier.size(36.dp)
                    )
                }

                IconButton(
                    onClick = { playbackManager.seekRelative(10) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DiscoverSurfaceContainer)
                        .border(1.dp, DiscoverBorder, CircleShape)
                        .testTag("forward_10_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Forward10,
                        contentDescription = "Avancer de 10s",
                        tint = DiscoverTextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Réglages secondaires : vitesse de lecture et voix assistée
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(DiscoverSurfaceContainer)
                        .border(1.dp, DiscoverBorder, RoundedCornerShape(12.dp))
                        .padding(4.dp)
                ) {
                    listOf(1.0f, 1.25f, 1.5f).forEach { speed ->
                        val isSelected = playbackSpeed == speed
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) accent else Color.Transparent)
                                .clickable { playbackManager.setSpeed(speed) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("speed_${speed}x")
                        ) {
                            Text(
                                text = "${speed}x",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = if (isSelected) DiscoverBackground else DiscoverTextMuted
                            )
                        }
                    }
                }

                if (isRealAudioTrack) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.16f))
                            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("real_audio_badge")
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = "Audio original",
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Audio original",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            ),
                            color = accent
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (ttsEnabled) accent.copy(alpha = 0.2f) else DiscoverSurfaceContainer)
                            .border(1.dp, if (ttsEnabled) accent else DiscoverBorder, RoundedCornerShape(12.dp))
                            .clickable { playbackManager.toggleTts() }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("tts_narration_toggle")
                    ) {
                        Icon(
                            imageVector = if (ttsEnabled) Icons.Default.RecordVoiceOver else Icons.Default.VolumeOff,
                            contentDescription = "Narration Vocale",
                            tint = if (ttsEnabled) accent else DiscoverTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (ttsEnabled) "Voix active" else "Voix off",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            ),
                            color = if (ttsEnabled) accent else DiscoverTextMuted
                        )
                    }
                }
            }
        }

        // Mode Immersion plein écran (image floutée en fond, Palette API, Ken Burns, Waveform & Karaoké)
        AnimatedVisibility(
            visible = isImmersiveMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(10f)
        ) {
            ImmersivePodcastOverlay(
                episode = episode,
                playbackManager = playbackManager,
                activeVisual = activeVisual,
                isShowingCover = isShowingCover,
                activeImageRes = activeImageRes,
                dynamicPalette = dynamicPalette,
                isPlaying = isPlaying,
                durationSeconds = duration,
                transcriptSegments = transcriptSegments,
                onSeekRelative = { playbackManager.seekRelative(it) },
                onTogglePlayPause = { playbackManager.togglePlayPause() },
                onAskAi = { viewModel.openEpisodeChat(episode) },
                onExitImmersive = { isImmersiveMode = false }
            )
        }
    }
}

@Composable
private fun PlayerWaveformSection(
    playbackManager: AudioPlaybackManager,
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val audioBands by playbackManager.audioBands.collectAsStateWithLifecycle()
    AudioWaveformVisualizer(
        bands = audioBands,
        isPlaying = isPlaying,
        accentColor = accentColor,
        modifier = modifier
    )
}

@Composable
private fun PlayerKaraokeSection(
    playbackManager: AudioPlaybackManager,
    segments: List<TranscriptSegment>,
    accentColor: Color,
    isImmersive: Boolean,
    modifier: Modifier = Modifier
) {
    val currentPosMs by playbackManager.currentPositionMs.collectAsStateWithLifecycle()
    val activeTranscriptIndex by playbackManager.activeTranscriptIndex.collectAsStateWithLifecycle()
    val activeSpokenCharIndex by playbackManager.activeSpokenCharIndex.collectAsStateWithLifecycle()
    KaraokeSubtitlesCard(
        segments = segments,
        currentPositionMs = currentPosMs,
        accentColor = accentColor,
        isImmersive = isImmersive,
        activeTranscriptIndex = activeTranscriptIndex,
        activeSpokenCharIndex = activeSpokenCharIndex,
        modifier = modifier
    )
}

@Composable
private fun PlayerProgressSliderSection(
    playbackManager: AudioPlaybackManager,
    durationSeconds: Int,
    accentColor: Color,
    isImmersive: Boolean,
    sliderTestTag: String? = null,
    modifier: Modifier = Modifier
) {
    val currentPos by playbackManager.currentPositionSeconds.collectAsStateWithLifecycle()
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragSliderValue by remember { mutableFloatStateOf(0f) }

    val effectiveSliderValue = if (isDraggingSlider) dragSliderValue else currentPos.toFloat()
    val maxSlider = if (durationSeconds > 0) durationSeconds.toFloat() else 1f

    Column(modifier = modifier.fillMaxWidth()) {
        Slider(
            value = effectiveSliderValue.coerceIn(0f, maxSlider),
            onValueChange = {
                isDraggingSlider = true
                dragSliderValue = it
            },
            onValueChangeFinished = {
                isDraggingSlider = false
                playbackManager.seekToSeconds(dragSliderValue.toInt())
            },
            valueRange = 0f..maxSlider,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = if (isImmersive) {
                    DiscoverTextPrimary.copy(alpha = 0.2f)
                } else {
                    DiscoverSurfaceContainer
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (sliderTestTag != null) Modifier.testTag(sliderTestTag) else Modifier)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatSeconds(effectiveSliderValue.toInt()),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isImmersive) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 12.sp
                ),
                color = accentColor
            )
            Text(
                text = formatSeconds(durationSeconds),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = if (isImmersive) DiscoverTextSecondary else DiscoverTextMuted
            )
        }
    }
}

@Composable
private fun ImmersivePodcastOverlay(
    episode: Episode,
    playbackManager: AudioPlaybackManager,
    activeVisual: VisualResource?,
    isShowingCover: Boolean,
    activeImageRes: String,
    dynamicPalette: DynamicEpisodePalette,
    isPlaying: Boolean,
    durationSeconds: Int,
    transcriptSegments: List<TranscriptSegment>,
    onSeekRelative: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onAskAi: () -> Unit,
    onExitImmersive: () -> Unit
) {
    val accent = dynamicPalette.accentColor

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(dynamicPalette.darkBackgroundColor)
            .testTag("immersive_player_overlay")
    ) {
        // Arrière-plan flouté plein écran (Palette API + Blur)
        VisualImage(
            resName = activeImageRes,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .blur(28.dp)
        )

        // Voile atmosphérique teinté par les couleurs extraites de l'image
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            dynamicPalette.darkBackgroundColor.copy(alpha = 0.72f),
                            dynamicPalette.surfaceTintColor.copy(alpha = 0.62f),
                            DiscoverBackground.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Barre supérieure du mode immersion
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onExitImmersive,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DiscoverBackground.copy(alpha = 0.55f))
                        .border(1.dp, accent.copy(alpha = 0.45f), CircleShape)
                        .testTag("exit_immersive_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CloseFullscreen,
                        contentDescription = "Quitter le mode immersion",
                        tint = DiscoverTextPrimary
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = "MODE IMMERSION",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            fontSize = 11.sp
                        ),
                        color = accent
                    )
                    Text(
                        text = episode.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = DiscoverTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onAskAi,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.22f))
                        .border(1.dp, accent, CircleShape)
                        .testTag("immersive_ask_ai_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Demander à l'IA",
                        tint = accent
                    )
                }
            }

            // Visuel Ken Burns central + titre du visuel
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.5.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                ) {
                    KenBurnsAnimatedVisual(
                        resName = activeImageRes,
                        contentDescription = activeVisual?.title ?: episode.title,
                        isPlaying = isPlaying,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DiscoverBackground.copy(alpha = 0.78f))
                            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (isShowingCover || activeVisual == null) {
                                "Ouverture • ${episode.category}"
                            } else {
                                "${formatSeconds(activeVisual.timestamp)} • ${activeVisual.title}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            ),
                            color = DiscoverTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Sous-titres karaoké synchronisés + Waveform (isolés dans leurs sous-composables feuilles)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PlayerKaraokeSection(
                    playbackManager = playbackManager,
                    segments = transcriptSegments,
                    accentColor = accent,
                    isImmersive = true
                )

                PlayerWaveformSection(
                    playbackManager = playbackManager,
                    isPlaying = isPlaying,
                    accentColor = accent
                )
            }

            // Contrôles inférieurs
            Column(modifier = Modifier.fillMaxWidth()) {
                PlayerProgressSliderSection(
                    playbackManager = playbackManager,
                    durationSeconds = durationSeconds,
                    accentColor = accent,
                    isImmersive = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onSeekRelative(-10) },
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(DiscoverBackground.copy(alpha = 0.55f))
                            .border(1.dp, accent.copy(alpha = 0.35f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay10,
                            contentDescription = "Reculer de 10s",
                            tint = DiscoverTextPrimary
                        )
                    }

                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(70.dp)
                            .clip(CircleShape)
                            .background(accent)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Lecture",
                            tint = DiscoverBackground,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    IconButton(
                        onClick = { onSeekRelative(10) },
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(DiscoverBackground.copy(alpha = 0.55f))
                            .border(1.dp, accent.copy(alpha = 0.35f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Forward10,
                            contentDescription = "Avancer de 10s",
                            tint = DiscoverTextPrimary
                        )
                    }
                }
            }
        }
    }
}
