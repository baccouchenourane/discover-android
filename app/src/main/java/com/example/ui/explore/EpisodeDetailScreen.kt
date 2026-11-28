package com.example.ui.explore

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.adapter.SectionHeader
import com.example.adapter.VisualImage
import com.example.data.model.VisualResource
import com.example.ui.DiscoverViewModel
import com.example.ui.theme.DiscoverBackground
import com.example.ui.theme.DiscoverBorder
import com.example.ui.theme.DiscoverLavender
import com.example.ui.theme.DiscoverLavenderContainer
import com.example.ui.theme.DiscoverLavenderLight
import com.example.ui.theme.DiscoverSurface
import com.example.ui.theme.DiscoverSurfaceContainer
import com.example.ui.theme.DiscoverTextMuted
import com.example.ui.theme.DiscoverTextPrimary
import com.example.ui.theme.DiscoverTextSecondary
import com.example.utils.formatDurationMinutes
import com.example.utils.formatSeconds

/**
 * Fiche détaillée d'un épisode présentant ses métadonnées, la timeline de ses visuels
 * synchronisés et les actions d'écoute, galerie et assistant IA.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EpisodeDetailScreen(
    episodeId: Long,
    viewModel: DiscoverViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateBack()
    }

    val episodeWithVisuals by viewModel.repository.getEpisodeWithVisuals(episodeId).collectAsStateWithLifecycle(initialValue = null)
    val favoriteIds by viewModel.favoriteEpisodeIds.collectAsStateWithLifecycle()
    val progressMap by viewModel.progressMap.collectAsStateWithLifecycle()

    val episode = episodeWithVisuals?.episode
    val visuals = episodeWithVisuals?.sortedVisuals ?: emptyList()
    val isFav = favoriteIds.contains(episodeId)
    val savedPos = progressMap[episodeId] ?: 0

    if (episode == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(DiscoverBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Chargement de l'épisode...",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = DiscoverTextSecondary
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(DiscoverBackground)
            .testTag("episode_detail_screen"),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        // Vignette héroïque avec boutons retour et favori
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
            ) {
                VisualImage(
                    resName = episode.cover_path,
                    contentDescription = episode.title,
                    modifier = Modifier.fillMaxSize()
                )

                // Dégradé nocturne de transition
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    DiscoverBackground.copy(alpha = 0.8f),
                                    Color.Transparent,
                                    DiscoverBackground
                                )
                            )
                        )
                )

                // Barre d'icônes supérieure
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.navigateBack() },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(DiscoverBackground.copy(alpha = 0.85f))
                            .border(1.dp, DiscoverBorder, CircleShape)
                            .testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Retour",
                            tint = DiscoverTextPrimary
                        )
                    }

                    IconButton(
                        onClick = { viewModel.toggleFavorite(episode.id) },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(DiscoverBackground.copy(alpha = 0.85f))
                            .border(1.dp, DiscoverBorder, CircleShape)
                            .testTag("detail_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = if (isFav) "Retirer des favoris" else "Ajouter aux favoris",
                            tint = if (isFav) DiscoverLavender else DiscoverTextPrimary
                        )
                    }
                }
            }
        }

        // Métadonnées et description
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(DiscoverSurfaceContainer)
                            .border(1.dp, DiscoverLavender.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        if (episode.category.equals("NASA", ignoreCase = true)) {
                            Icon(
                                imageVector = Icons.Default.RocketLaunch,
                                contentDescription = null,
                                tint = DiscoverLavenderLight,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        Text(
                            text = episode.category,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            ),
                            color = DiscoverLavenderLight
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(DiscoverSurfaceContainer)
                            .border(1.dp, DiscoverBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = episode.level,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp
                            ),
                            color = DiscoverTextSecondary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = DiscoverTextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = formatDurationMinutes(episode.duration),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = DiscoverTextMuted
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Collections,
                            contentDescription = null,
                            tint = DiscoverLavenderLight,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${visuals.size} visuels",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = DiscoverLavenderLight
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.displaySmall,
                    color = DiscoverTextPrimary
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = episode.description,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = DiscoverTextSecondary
                )

                if (episode.source.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Source : ${episode.source}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = DiscoverLavenderLight
                    )
                }

                val tagList = episode.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                if (tagList.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tagList.forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(DiscoverSurfaceContainer)
                                    .border(1.dp, DiscoverBorder, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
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

                Spacer(modifier = Modifier.height(24.dp))

                // Boutons d'action principaux
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { viewModel.playEpisode(episode, startFromSaved = true) },
                        modifier = Modifier
                            .weight(1.3f)
                            .height(52.dp)
                            .testTag("detail_play_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DiscoverLavender,
                            contentColor = DiscoverBackground
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (savedPos > 0) "Reprendre (${formatSeconds(savedPos)})" else "Écouter l'épisode",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        )
                    }

                    // RG6: ouvrir la galerie indépendamment de l'audio
                    OutlinedButton(
                        onClick = { viewModel.navigateToGallery(episode.id) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("detail_gallery_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = DiscoverLavenderLight
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DiscoverBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Collections,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Galerie",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bouton Chat avec l'épisode (« Demander à l'IA »)
                OutlinedButton(
                    onClick = { viewModel.openEpisodeChat(episode) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("detail_ask_ai_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = DiscoverLavenderContainer.copy(alpha = 0.55f),
                        contentColor = DiscoverLavenderLight
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DiscoverLavender.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = DiscoverLavenderLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Demander à l'IA sur cet épisode",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // En-tête de section Visual Storytelling
                SectionHeader(
                    title = "Visuels synchronisés",
                    actionLabel = "Voir tout (${visuals.size}) >",
                    onActionClick = { viewModel.navigateToGallery(episode.id) }
                )

                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // Liste chronologique des visuels
        items(visuals, key = { it.id }) { visual ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 5.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, DiscoverBorder, RoundedCornerShape(16.dp))
                    .clickable { viewModel.inspectVisual(visual) }
                    .testTag("timeline_item_${visual.id}"),
                color = DiscoverSurface,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, DiscoverBorder, RoundedCornerShape(10.dp))
                    ) {
                        VisualImage(
                            resName = visual.file_path,
                            contentDescription = visual.title,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(DiscoverLavenderContainer)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = formatSeconds(visual.timestamp),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    ),
                                    color = DiscoverLavenderLight
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(
                                text = visual.type.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                color = DiscoverTextMuted
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = visual.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                            color = DiscoverTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = visual.description,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                            color = DiscoverTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { viewModel.jumpToVisualTimestamp(visual) },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(DiscoverSurfaceContainer)
                            .border(1.dp, DiscoverBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Écouter à ce moment",
                            tint = DiscoverLavender,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
