package com.example.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entité Room persistante représentant le profil utilisateur local et ses thèmes préférés.
 */
@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Long = 1L,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "preferred_topics") val preferredTopics: String
)
