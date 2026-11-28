package com.example.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "playback_progress",
    foreignKeys = [
        ForeignKey(
            entity = Episode::class,
            parentColumns = ["id"],
            childColumns = ["episode_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class PlaybackProgress(
    @PrimaryKey @ColumnInfo(name = "episode_id") val episode_id: Long,
    @ColumnInfo(name = "position_seconds") val position_seconds: Int
)
