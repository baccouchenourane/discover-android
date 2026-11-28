package com.example.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "visual_resources",
    foreignKeys = [
        ForeignKey(
            entity = Episode::class,
            parentColumns = ["id"],
            childColumns = ["episode_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["episode_id"])]
)
data class VisualResource(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "episode_id") val episode_id: Long,
    val title: String,
    val description: String,
    val type: String, // "image", "illustration", "document"
    val file_path: String, // drawable resource name
    val source: String, // academic reference, museum archive, credit
    val timestamp: Int, // second at which the visual triggers
    val credit: String = "Image provisoire",
    val license: String = "N/A",
    val sourceUrl: String = ""
)
