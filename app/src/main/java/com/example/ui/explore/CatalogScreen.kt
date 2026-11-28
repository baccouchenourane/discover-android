package com.example.ui.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.adapter.CategoryChip
import com.example.adapter.EpisodeCard
import com.example.ui.DiscoverViewModel
import com.example.ui.theme.DiscoverBackground
import com.example.ui.theme.DiscoverBorder
import com.example.ui.theme.DiscoverLavender
import com.example.ui.theme.DiscoverLavenderLight
import com.example.ui.theme.DiscoverSurfaceContainer
import com.example.ui.theme.DiscoverTextMuted
import com.example.ui.theme.DiscoverTextPrimary
import com.example.ui.theme.DiscoverTextSecondary

/**
 * Écran Explorer permettant de rechercher un épisode par mot-clé et de filtrer le catalogue par catégorie.
 */
@Composable
fun CatalogScreen(
    viewModel: DiscoverViewModel,
    modifier: Modifier = Modifier
) {
    val episodes by viewModel.catalogFilteredEpisodes.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteEpisodeIds.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.catalogSelectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.catalogSearchQuery.collectAsStateWithLifecycle()

    val categories = listOf("Toutes", "NASA", "Sciences", "Psychologie", "Philosophie", "Culture générale")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DiscoverBackground)
            .testTag("catalog_screen")
    ) {
        // En-tête Explorer (style maquette)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp)
        ) {
            Text(
                text = "Explorer",
                style = MaterialTheme.typography.displayMedium,
                color = DiscoverTextPrimary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Des récits documentés à explorer par thème",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = DiscoverTextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Champ de recherche
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setCatalogSearchQuery(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catalog_search_input"),
                placeholder = {
                    Text(
                        text = "Rechercher une civilisation, un phénomène...",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = DiscoverTextMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Rechercher",
                        tint = DiscoverLavenderLight
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setCatalogSearchQuery("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Effacer",
                                tint = DiscoverTextSecondary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = DiscoverSurfaceContainer,
                    unfocusedContainerColor = DiscoverSurfaceContainer,
                    focusedBorderColor = DiscoverLavender,
                    unfocusedBorderColor = DiscoverBorder,
                    focusedTextColor = DiscoverTextPrimary,
                    unfocusedTextColor = DiscoverTextPrimary
                )
            )
        }

        // Filtres par CategoryChip
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { category ->
                CategoryChip(
                    category = category,
                    isSelected = selectedCategory == category,
                    onClick = { viewModel.setCatalogCategory(category) }
                )
            }
        }

        // Liste des cartes EpisodeCard
        if (episodes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Aucun récit ne correspond à votre recherche.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = DiscoverTextSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(episodes, key = { it.id }) { episode ->
                    val isFav = favoriteIds.contains(episode.id)

                    EpisodeCard(
                        episode = episode,
                        isFavorite = isFav,
                        onClick = { viewModel.navigateToDetail(episode.id) },
                        onToggleFavorite = { viewModel.toggleFavorite(episode.id) }
                    )
                }
            }
        }
    }
}
