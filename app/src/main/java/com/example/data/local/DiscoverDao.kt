package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.Episode
import com.example.data.model.EpisodeWithVisuals
import com.example.data.model.Favorite
import com.example.data.model.ListeningHistory
import com.example.data.model.PlaybackProgress
import com.example.data.model.User
import com.example.data.model.UserProfile
import com.example.data.model.VisualResource
import kotlinx.coroutines.flow.Flow

/**
 * DAO principal Room regroupant les opérations SQLite sur le catalogue,
 * les favoris, la progression, l'historique d'écoute et le profil utilisateur.
 */
@Dao
interface DiscoverDao {

    // --- Episodes ---
    @Query("SELECT * FROM episodes ORDER BY id ASC")
    fun getAllEpisodes(): Flow<List<Episode>>

    @Query("SELECT * FROM episodes WHERE id = :id LIMIT 1")
    fun getEpisodeById(id: Long): Flow<Episode?>

    @Query("SELECT * FROM episodes WHERE category = :category ORDER BY id ASC")
    fun getEpisodesByCategory(category: String): Flow<List<Episode>>

    @Query("SELECT * FROM episodes WHERE level = :level ORDER BY id ASC")
    fun getEpisodesByLevel(level: String): Flow<List<Episode>>

    @Query("SELECT * FROM episodes WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%' ORDER BY id ASC")
    fun searchEpisodes(query: String): Flow<List<Episode>>

    @Transaction
    @Query("SELECT * FROM episodes WHERE id = :id LIMIT 1")
    fun getEpisodeWithVisuals(id: Long): Flow<EpisodeWithVisuals?>

    @Query("SELECT COUNT(*) FROM episodes")
    suspend fun getEpisodeCount(): Int

    @Query("SELECT id FROM episodes")
    suspend fun getAllEpisodeIdsSync(): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEpisodes(episodes: List<Episode>)

    // --- Visual Resources ---
    @Query("SELECT * FROM visual_resources WHERE episode_id = :episodeId ORDER BY timestamp ASC")
    fun getVisualsForEpisode(episodeId: Long): Flow<List<VisualResource>>

    @Query("SELECT * FROM visual_resources WHERE episode_id = :episodeId ORDER BY timestamp ASC")
    suspend fun getVisualsForEpisodeSync(episodeId: Long): List<VisualResource>

    @Query("SELECT id FROM visual_resources")
    suspend fun getAllVisualIdsSync(): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertVisualResources(resources: List<VisualResource>)

    // --- Favorites ---
    @Query("SELECT episode_id FROM favorites")
    fun getFavoriteEpisodeIds(): Flow<List<Long>>

    @Query("SELECT e.* FROM episodes e INNER JOIN favorites f ON e.id = f.episode_id ORDER BY f.id DESC")
    fun getFavoriteEpisodes(): Flow<List<Episode>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE episode_id = :episodeId)")
    fun isFavorite(episodeId: Long): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addFavorite(favorite: Favorite)

    @Query("DELETE FROM favorites WHERE episode_id = :episodeId")
    suspend fun removeFavorite(episodeId: Long)

    // --- Playback Progress ---
    @Query("SELECT * FROM playback_progress WHERE episode_id = :episodeId LIMIT 1")
    fun getProgress(episodeId: Long): Flow<PlaybackProgress?>

    @Query("SELECT * FROM playback_progress WHERE episode_id = :episodeId LIMIT 1")
    suspend fun getProgressSync(episodeId: Long): PlaybackProgress?

    @Query("SELECT * FROM playback_progress ORDER BY position_seconds DESC")
    fun getAllProgress(): Flow<List<PlaybackProgress>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProgress(progress: PlaybackProgress)

    @Query("DELETE FROM playback_progress WHERE episode_id = :episodeId")
    suspend fun clearProgress(episodeId: Long)

    // --- Listening History ---
    @Query("SELECT * FROM listening_history ORDER BY last_played_at DESC")
    fun getAllListeningHistory(): Flow<List<ListeningHistory>>

    @Query("SELECT e.* FROM episodes e INNER JOIN listening_history h ON e.id = h.episode_id ORDER BY h.last_played_at DESC")
    fun getRecentListeningEpisodes(): Flow<List<Episode>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertListeningHistory(history: ListeningHistory)

    @Query("DELETE FROM listening_history WHERE episode_id = :episodeId")
    suspend fun deleteListeningHistory(episodeId: Long)

    @Transaction
    suspend fun upsertListeningHistory(episodeId: Long, lastPlayedAt: Long) {
        deleteListeningHistory(episodeId)
        insertListeningHistory(ListeningHistory(episodeId = episodeId, lastPlayedAt = lastPlayedAt))
    }

    @Query("DELETE FROM listening_history")
    suspend fun clearListeningHistory()

    // --- User Profile & Preferences ---
    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun getUserProfile(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    suspend fun getUserProfileSync(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProfile(profile: UserProfile)

    // --- Local Users (Auth) ---
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: User): Long

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getUserByUsername(username: String): User?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun getUserById(userId: Long): Flow<User?>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserByIdSync(userId: Long): User?
}
