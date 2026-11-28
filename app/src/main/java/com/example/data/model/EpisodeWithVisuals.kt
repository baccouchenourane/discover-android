package com.example.data.model

import androidx.room.Embedded
import androidx.room.Relation

data class EpisodeWithVisuals(
    @Embedded val episode: Episode,
    @Relation(
        parentColumn = "id",
        entityColumn = "episode_id"
    )
    val visuals: List<VisualResource>
) {
    val sortedVisuals: List<VisualResource>
        get() = visuals.sortedBy { it.timestamp }
}
