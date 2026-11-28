package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "episodes")
data class Episode(
    @PrimaryKey val id: Long,
    val title: String,
    val description: String,
    val category: String, // "Psychologie", "Sciences", "Philosophie", "Culture générale"
    val duration: Int, // duration in seconds
    val audio_path: String, // resource raw identifier or file
    val cover_path: String, // drawable resource identifier
    val source: String = "DISCOVER Originals",
    val level: String = "Découverte", // "Découverte", "Intermédiaire", "Avancé"
    val durationMinutes: Int = (duration + 59) / 60,
    val tags: String = ""
)
