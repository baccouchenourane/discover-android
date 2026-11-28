package com.example.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.adapter.EpisodeCard
import com.example.adapter.SectionHeader
import com.example.ui.DiscoverViewModel
import com.example.ui.theme.DiscoverBackground
import com.example.ui.theme.DiscoverBorder
import com.example.ui.theme.DiscoverLavender
import com.example.ui.theme.DiscoverSurfaceContainer
import com.example.ui.theme.DiscoverTextMuted
import com.example.ui.theme.DiscoverTextPrimary
import com.example.ui.theme.DiscoverTextSecondary

/**
 * Écran Ma bibliothèque regroupant les épisodes favoris et l'historique de lecture
 * persistés dans Room (SQLite).
 */
@Composable
fun CollectionScreen(
    viewModel: DiscoverViewModel,
    modifier: Modifier = Modifier
) {
    val favoriteEpisodes by viewModel.favoriteEpisodes.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteEpisodeIds.collectAsStateWithLifecycle()
    val allEpisodes by viewModel.allEpisodes.collectAsStateWithLifecycle()
    val progressMap by viewModel.progressMap.collectAsStateWithLifecycle()
    val recentListeningEpisodes by viewModel.recentListeningEpisodes.collectAsStateWithLifecycle()

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabTitles = listOf("Favoris", "Historique")

    // Filter in-progress episodes (RG7)
    val inProgressEpisodes = remember(allEpisodes, progressMap) {
        allEpisodes.filter { ep -> (progressMap[ep.id] ?: 0) > 0 }
    }

    val historyOnlyEpisodes = remember(recentListeningEpisodes, inProgressEpisodes) {
        val inProgressIds = inProgressEpisodes.map { it.id }.toSet()
        recentListeningEpisodes.filterNot { inProgressIds.contains(it.id) }
    }

    val historyTabCount = remember(inProgressEpisodes, recentListeningEpisodes) {
        (inProgressEpisodes.map { it.id } + recentListeningEpisodes.map { it.id }).distinct().size
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DiscoverBackground)
            .testTag("collection_screen")
    ) {
        // En-tête "Ma bibliothèque"
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 14.dp)
        ) {
            Text(
                text = "Ma bibliothèque",
                style = MaterialTheme.typography.displayMedium,
                color = DiscoverTextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Vos récits favoris, reprises et écoutes récentes",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = DiscoverTextSecondary
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Commutateur d'onglets pilule
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, DiscoverBorder, RoundedCornerShape(22.dp))
                    .padding(3.dp),
                color = DiscoverSurfaceContainer
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    tabTitles.forEachIndexed { index, title ->
                        val isSelected = selectedTabIndex == index
                        val count = if (index == 0) favoriteEpisodes.size else historyTabCount
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (isSelected) DiscoverLavender else Color.Transparent)
                                .clickable { selectedTabIndex = index }
                                .padding(vertical = 10.dp)
                                .testTag("collection_tab_$index"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$title ($count)",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                ),
                                color = if (isSelected) DiscoverBackground else DiscoverTextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Contenu de l'onglet
        if (selectedTabIndex == 0) {
            if (favoriteEpisodes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.BookmarkBorder,
                            contentDescription = null,
                            tint = DiscoverTextMuted,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Aucun favori enregistré",
                            style = MaterialTheme.typography.titleMedium,
                            color = DiscoverTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Touchez l'icône de signet sur un épisode pour le retrouver ici à tout moment.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                            color = DiscoverTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(favoriteEpisodes, key = { it.id }) { episode ->
                        EpisodeCard(
                            episode = episode,
                            isFavorite = favoriteIds.contains(episode.id),
                            onClick = { viewModel.navigateToDetail(episode.id) },
                            onToggleFavorite = { viewModel.toggleFavorite(episode.id) }
                        )
                    }
                }
            }
        } else {
            if (inProgressEpisodes.isEmpty() && recentListeningEpisodes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = DiscoverTextMuted,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Aucune écoute enregistrée",
                            style = MaterialTheme.typography.titleMedium,
                            color = DiscoverTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Votre historique et vos reprises apparaîtront ici dès que vous écouterez un épisode.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                            color = DiscoverTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (inProgressEpisodes.isNotEmpty()) {
                        item(key = "header_in_progress") {
                            SectionHeader(title = "En cours d'écoute")
                        }
                        items(inProgressEpisodes, key = { "progress_${it.id}" }) { episode ->
                            EpisodeCard(
                                episode = episode,
                                isFavorite = favoriteIds.contains(episode.id),
                                onClick = { viewModel.playEpisode(episode, startFromSaved = true) },
                                onToggleFavorite = { viewModel.toggleFavorite(episode.id) }
                            )
                        }
                    }

                    if (historyOnlyEpisodes.isNotEmpty()) {
                        item(key = "header_recent_history") {
                            Spacer(modifier = Modifier.height(4.dp))
                            SectionHeader(title = "Écoutés récemment")
                        }
                        items(historyOnlyEpisodes, key = { "history_${it.id}" }) { episode ->
                            EpisodeCard(
                                episode = episode,
                                isFavorite = favoriteIds.contains(episode.id),
                                onClick = { viewModel.navigateToDetail(episode.id) },
                                onToggleFavorite = { viewModel.toggleFavorite(episode.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
