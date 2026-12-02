package com.example.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.adapter.CategoryChip
import com.example.adapter.EpisodeCard
import com.example.adapter.SectionHeader
import com.example.adapter.VisualImage
import com.example.data.model.Episode
import com.example.ui.DiscoverTab
import com.example.ui.DiscoverViewModel
import com.example.ui.RecommendationUiState
import com.example.ui.RecommendedEpisodeItem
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
import com.example.ui.welcome.AboutDiscoverDialog
import com.example.ui.welcome.DiscoverWelcomeHeader
import com.example.utils.formatSeconds

/**
 * Écran d'accueil Découvrir affichant la reprise rapide, les recommandations IA personnalisées
 * et le catalogue filtrable par recherche et catégorie.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: DiscoverViewModel,
    loggedInUsername: String? = null,
    modifier: Modifier = Modifier
) {
    val episodes by viewModel.filteredEpisodes.collectAsStateWithLifecycle()
    val allEpisodes by viewModel.allEpisodes.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteEpisodeIds.collectAsStateWithLifecycle()
    val progressMap by viewModel.progressMap.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val recommendationState by viewModel.recommendationState.collectAsStateWithLifecycle()
    val preferredTopics by viewModel.preferredTopics.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val firstName = userName.trim().substringBefore(" ")
        .ifBlank { loggedInUsername?.trim()?.substringBefore(" ")?.ifBlank { null } ?: "explorateur" }

    var showAboutDialog by remember { mutableStateOf(false) }
    var showRecommendationsSheet by remember { mutableStateOf(false) }

    val categories = listOf("Toutes", "NASA", "Sciences", "Psychologie", "Philosophie", "Culture générale")

    // In-progress episode for quick resume (F09)
    val inProgressEpisode = remember(allEpisodes, progressMap) {
        val entry = progressMap.entries.firstOrNull { it.value > 0 }
        if (entry != null) {
            allEpisodes.find { it.id == entry.key }?.let { ep ->
                Pair(ep, entry.value)
            }
        } else null
    }

    val rankedRecommendations: List<RecommendedEpisodeItem> = when (val state = recommendationState) {
        is RecommendationUiState.Success -> state.items
        is RecommendationUiState.Error -> state.fallbackItems
        RecommendationUiState.Loading -> allEpisodes.map {
            RecommendedEpisodeItem(
                episode = it,
                reason = "Analyse de votre profil et historique en cours...",
                isAiGenerated = false
            )
        }
    }

    val featuredRec = rankedRecommendations.firstOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(DiscoverBackground)
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        // En-tête avec logo, avatar et message d'accueil (style maquette)
        item {
            DiscoverWelcomeHeader(
                firstName = firstName,
                searchQuery = searchQuery,
                onSearchQueryChange = { viewModel.setSearchQuery(it) },
                onOpenAbout = { showAboutDialog = true },
                onOpenProfile = { viewModel.setTab(DiscoverTab.PROFILE) }
            )
        }

        // Filtres par catégorie avec CategoryChip (style maquette)
        item {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { category ->
                    CategoryChip(
                        category = category,
                        isSelected = selectedCategory == category,
                        onClick = { viewModel.setCategory(category) }
                    )
                }
            }
        }

        // Bandeau "Reprendre la lecture" (F09 & RG7)
        if (inProgressEpisode != null && searchQuery.isEmpty() && selectedCategory == "Toutes") {
            item {
                val (ep, posSec) = inProgressEpisode
                val progressFraction = (posSec.toFloat() / ep.duration.toFloat()).coerceIn(0f, 1f)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    SectionHeader(
                        title = "Reprendre la lecture",
                        actionLabel = "Continuer",
                        onActionClick = { viewModel.playEpisode(ep, startFromSaved = true) }
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, DiscoverLavender.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                            .clickable { viewModel.playEpisode(ep, startFromSaved = true) }
                            .testTag("resume_playback_card"),
                        color = DiscoverSurface,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, DiscoverBorder, RoundedCornerShape(12.dp))
                            ) {
                                VisualImage(
                                    resName = ep.cover_path,
                                    contentDescription = ep.title,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ep.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DiscoverTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(3.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = ep.category,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp
                                        ),
                                        color = DiscoverLavenderLight
                                    )
                                    Text(
                                        text = " • Restent ${formatSeconds(ep.duration - posSec)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                        color = DiscoverTextMuted
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                LinearProgressIndicator(
                                    progress = { progressFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = DiscoverLavender,
                                    trackColor = DiscoverBackground
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            IconButton(
                                onClick = { viewModel.playEpisode(ep, startFromSaved = true) },
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(DiscoverLavender)
                                    .testTag("resume_play_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Reprendre",
                                    tint = DiscoverBackground,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        // Section "Recommandé pour vous" (Recommandations intelligentes IA + préférences + historique)
        if (searchQuery.isEmpty() && selectedCategory == "Toutes" && featuredRec != null) {
            item {
                val featuredEpisode = featuredRec.episode
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Recommandé pour vous",
                                style = MaterialTheme.typography.headlineSmall,
                                color = DiscoverTextPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            if (recommendationState is RecommendationUiState.Loading) {
                                CircularProgressIndicator(
                                    color = DiscoverLavender,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                IconButton(
                                    onClick = { viewModel.refreshRecommendations() },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Actualiser les recommandations IA",
                                        tint = DiscoverLavenderLight,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Voir tout >",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            ),
                            color = DiscoverLavenderLight,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showRecommendationsSheet = true }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("recommendations_see_all_button")
                        )
                    }

                    // Sous-titre IA ou alerte d'erreur transparente
                    when (val recState = recommendationState) {
                        is RecommendationUiState.Success -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(bottom = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = DiscoverLavender,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = recState.headline,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = DiscoverLavenderLight,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        is RecommendationUiState.Error -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(DiscoverSurfaceContainer)
                                    .border(1.dp, DiscoverBorder, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = recState.message,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = DiscoverTextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { viewModel.refreshRecommendations() }) {
                                    Text("Réessayer", color = DiscoverLavender, fontSize = 12.sp)
                                }
                            }
                        }
                        RecommendationUiState.Loading -> {
                            Text(
                                text = "Classement selon vos thèmes (${preferredTopics.take(3).joinToString(", ")})...",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = DiscoverTextSecondary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .border(1.dp, DiscoverBorder, RoundedCornerShape(22.dp))
                            .clickable { viewModel.navigateToDetail(featuredEpisode.id) }
                            .testTag("featured_episode_card_${featuredEpisode.id}"),
                        color = DiscoverSurface,
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                            ) {
                                VisualImage(
                                    resName = featuredEpisode.cover_path,
                                    contentDescription = featuredEpisode.title,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Dégradé nocturne subtil
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color.Transparent, DiscoverBackground.copy(alpha = 0.85f)),
                                                startY = 140f
                                            )
                                        )
                                )

                                // Badge classement #1 IA en haut à gauche
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(14.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(DiscoverBackground.copy(alpha = 0.85f))
                                        .border(1.dp, DiscoverLavender.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = DiscoverLavenderLight,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "#1 Pour vous",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = DiscoverLavenderLight
                                        )
                                    }
                                }

                                // Bouton Play circulaire sur la vignette (style maquette)
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(14.dp)
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(DiscoverBackground.copy(alpha = 0.85f))
                                        .border(1.dp, DiscoverBorder, CircleShape)
                                        .clickable { viewModel.playEpisode(featuredEpisode, startFromSaved = true) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Écouter",
                                        tint = DiscoverLavender,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                // Badge de durée en bas à droite
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(14.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(DiscoverBackground.copy(alpha = 0.85f))
                                        .border(1.dp, DiscoverBorder, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = formatSeconds(featuredEpisode.duration),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = DiscoverTextPrimary
                                    )
                                }
                            }

                            // Contenu textuel, justification IA et tags
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = featuredEpisode.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = DiscoverTextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = featuredRec.reason,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                    color = DiscoverLavenderLight,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(DiscoverSurfaceContainer)
                                                .border(1.dp, DiscoverLavender.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = featuredEpisode.category,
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
                                                text = featuredEpisode.level,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Medium,
                                                    fontSize = 12.sp
                                                ),
                                                color = DiscoverTextMuted
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = { viewModel.toggleFavorite(featuredEpisode.id) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (favoriteIds.contains(featuredEpisode.id)) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                            contentDescription = "Favori",
                                            tint = if (favoriteIds.contains(featuredEpisode.id)) DiscoverLavender else DiscoverTextMuted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Section "Tous les épisodes" avec SectionHeader
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                SectionHeader(
                    title = if (searchQuery.isNotEmpty()) {
                        "Résultats (${episodes.size})"
                    } else if (selectedCategory != "Toutes") {
                        "$selectedCategory (${episodes.size})"
                    } else {
                        "Catégories populaires"
                    }
                )
            }
        }

        // Liste des cartes réutilisables EpisodeCard
        if (episodes.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = DiscoverTextMuted,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Aucun épisode trouvé",
                            style = MaterialTheme.typography.titleMedium,
                            color = DiscoverTextPrimary
                        )
                        Text(
                            text = "Modifiez vos filtres ou termes de recherche.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                            color = DiscoverTextSecondary
                        )
                    }
                }
            }
        } else {
            items(episodes, key = { it.id }) { episode ->
                val isFav = favoriteIds.contains(episode.id)

                EpisodeCard(
                    episode = episode,
                    isFavorite = isFav,
                    onClick = { viewModel.navigateToDetail(episode.id) },
                    onToggleFavorite = { viewModel.toggleFavorite(episode.id) },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
            }
        }
    }

    // Dialogue d'information sur le projet DISCOVER
    if (showAboutDialog) {
        AboutDiscoverDialog(onDismiss = { showAboutDialog = false })
    }

    // Feuille complète des recommandations intelligentes (profil + historique)
    if (showRecommendationsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showRecommendationsSheet = false },
            sheetState = sheetState,
            containerColor = DiscoverSurface,
            contentColor = DiscoverTextPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = DiscoverLavender,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Recommandé pour vous",
                            style = MaterialTheme.typography.titleLarge,
                            color = DiscoverTextPrimary
                        )
                    }
                    IconButton(onClick = { viewModel.refreshRecommendations() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualiser",
                            tint = DiscoverLavenderLight
                        )
                    }
                }

                Text(
                    text = "Basé sur vos préférences : ${preferredTopics.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = DiscoverTextSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                rankedRecommendations.forEachIndexed { index, rec ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                if (index == 0) DiscoverLavender.copy(alpha = 0.5f) else DiscoverBorder,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                showRecommendationsSheet = false
                                viewModel.navigateToDetail(rec.episode.id)
                            },
                        color = DiscoverSurfaceContainer,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (index == 0) DiscoverLavender else DiscoverSurface)
                                    .border(1.dp, DiscoverBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    ),
                                    color = if (index == 0) DiscoverBackground else DiscoverLavenderLight
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rec.episode.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    ),
                                    color = DiscoverTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = rec.reason,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = DiscoverLavenderLight,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
