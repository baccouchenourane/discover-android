package com.example.ui.explore

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.utils.formatSeconds

/**
 * Galerie visuelle en mosaïque permettant d'explorer et d'inspecter indépendamment
 * les visuels documentés d'un épisode.
 */
@Composable
fun GalleryScreen(
    episodeId: Long,
    viewModel: DiscoverViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.navigateBack()
    }

    val episodeWithVisuals by viewModel.repository.getEpisodeWithVisuals(episodeId).collectAsStateWithLifecycle(initialValue = null)
    val episode = episodeWithVisuals?.episode
    val visuals = episodeWithVisuals?.sortedVisuals ?: emptyList()

    var selectedTypeFilter by remember { mutableStateOf("Tous") }

    val filterOptions = listOf("Tous", "Illustration", "Document", "Image")

    val filteredVisuals = remember(visuals, selectedTypeFilter) {
        if (selectedTypeFilter == "Tous") {
            visuals
        } else {
            visuals.filter { it.type.equals(selectedTypeFilter, ignoreCase = true) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DiscoverBackground)
            .statusBarsPadding()
            .testTag("gallery_screen")
    ) {
        // En-tête
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.navigateBack() },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(DiscoverSurfaceContainer)
                    .border(1.dp, DiscoverBorder, CircleShape)
                    .testTag("gallery_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Retour",
                    tint = DiscoverTextPrimary
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Galerie exploratoire",
                    style = MaterialTheme.typography.titleMedium,
                    color = DiscoverTextPrimary
                )
                Text(
                    text = episode?.title ?: "Épisode",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = DiscoverLavenderLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(DiscoverSurfaceContainer)
                    .border(1.dp, DiscoverBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "${filteredVisuals.size} res.",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    ),
                    color = DiscoverLavenderLight
                )
            }
        }

        // Filtres par type
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filterOptions) { filter ->
                val isSelected = selectedTypeFilter == filter
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) DiscoverLavender else DiscoverSurfaceContainer)
                        .border(
                            1.dp,
                            if (isSelected) DiscoverLavender else DiscoverBorder,
                            RoundedCornerShape(16.dp)
                        )
                        .clickable { selectedTypeFilter = filter }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = filter,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp
                        ),
                        color = if (isSelected) DiscoverBackground else DiscoverTextSecondary
                    )
                }
            }
        }

        // Grille mosaïque Pinterest (F06)
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 120.dp, top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalItemSpacing = 12.dp
        ) {
            items(filteredVisuals, key = { it.id }) { visual ->
                GalleryMosaicCard(
                    visual = visual,
                    onInspect = { viewModel.inspectVisual(visual) },
                    onJump = { viewModel.jumpToVisualTimestamp(visual) }
                )
            }
        }
    }
}

@Composable
fun GalleryMosaicCard(
    visual: VisualResource,
    onInspect: () -> Unit,
    onJump: () -> Unit,
    modifier: Modifier = Modifier
) {
    val aspectRatio = remember(visual.id) {
        when (visual.id % 3L) {
            0L -> 1f
            1L -> 4f / 3f
            else -> 16f / 10f
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, DiscoverBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onInspect)
            .testTag("gallery_card_${visual.id}"),
        color = DiscoverSurface,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspectRatio)
            ) {
                VisualImage(
                    resName = visual.file_path,
                    contentDescription = visual.title,
                    modifier = Modifier.fillMaxSize()
                )

                // Badge de timestamp
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(DiscoverBackground.copy(alpha = 0.85f))
                        .border(1.dp, DiscoverLavender.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = DiscoverLavenderLight,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = formatSeconds(visual.timestamp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            ),
                            color = DiscoverLavenderLight
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Text(
                    text = visual.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    ),
                    color = DiscoverTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = visual.description,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = DiscoverTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = visual.source,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = DiscoverTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = onJump,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(DiscoverLavender)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Écouter",
                            tint = DiscoverBackground,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
