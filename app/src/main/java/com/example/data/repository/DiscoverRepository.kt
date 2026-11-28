package com.example.data.repository

import com.example.data.local.DiscoverDao
import com.example.data.local.InitialDataSeed
import com.example.data.model.Episode
import com.example.data.model.EpisodeWithVisuals
import com.example.data.model.Favorite
import com.example.data.model.ListeningHistory
import com.example.data.model.PlaybackProgress
import com.example.data.model.UserProfile
import com.example.data.model.VisualResource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/**
 * Dépôt central d'accès aux données Room : épisodes, visuels synchronisés,
 * favoris, progression de lecture et historique d'écoute.
 */
class DiscoverRepository(private val dao: DiscoverDao) {

    val allEpisodes: Flow<List<Episode>> = dao.getAllEpisodes()
    val favoriteEpisodes: Flow<List<Episode>> = dao.getFavoriteEpisodes()
    val favoriteEpisodeIds: Flow<List<Long>> = dao.getFavoriteEpisodeIds()
    val allProgress: Flow<List<PlaybackProgress>> = dao.getAllProgress()
    val allListeningHistory: Flow<List<ListeningHistory>> = dao.getAllListeningHistory()
    val recentListeningEpisodes: Flow<List<Episode>> = dao.getRecentListeningEpisodes()

    fun getEpisodeById(id: Long): Flow<Episode?> = dao.getEpisodeById(id)

    fun getEpisodeWithVisuals(id: Long): Flow<EpisodeWithVisuals?> = dao.getEpisodeWithVisuals(id)

    /**
     * Retourne les visuels d'un épisode triés par horodatage croissant.
     */
    suspend fun getVisualsForEpisodeSync(episodeId: Long): List<VisualResource> =
        dao.getVisualsForEpisodeSync(episodeId)

    /**
     * Ajoute ou retire un épisode des favoris enregistrés dans SQLite.
     */
    suspend fun toggleFavorite(episodeId: Long) {
        val currentlyFav = dao.isFavorite(episodeId).first()
        if (currentlyFav) {
            dao.removeFavorite(episodeId)
        } else {
            dao.addFavorite(Favorite(episode_id = episodeId))
        }
    }

    suspend fun getProgressSync(episodeId: Long): PlaybackProgress? = dao.getProgressSync(episodeId)

    /**
     * Enregistre la position de lecture (en secondes) pour un épisode donné.
     */
    suspend fun saveProgress(episodeId: Long, positionSeconds: Int) {
        dao.saveProgress(PlaybackProgress(episode_id = episodeId, position_seconds = positionSeconds))
    }

    /**
     * Enregistre ou met à jour l'entrée d'historique d'écoute dans SQLite.
     */
    suspend fun recordListening(episodeId: Long, timestamp: Long = System.currentTimeMillis()) {
        dao.upsertListeningHistory(episodeId = episodeId, lastPlayedAt = timestamp)
    }

    suspend fun clearListeningHistory() {
        dao.clearListeningHistory()
    }

    /**
     * Garantit que le catalogue initial, les visuels et le profil par défaut sont présents en base.
     */
    suspend fun ensureDataSeeded() {
        val existingEpisodeIds = dao.getAllEpisodeIdsSync().toSet()
        val missingEpisodes = InitialDataSeed.episodes.filter { it.id !in existingEpisodeIds }
        if (missingEpisodes.isNotEmpty()) {
            dao.insertEpisodes(missingEpisodes)
        }

        val existingVisualIds = dao.getAllVisualIdsSync().toSet()
        val missingVisuals = InitialDataSeed.visualResources.filter { it.id !in existingVisualIds }
        if (missingVisuals.isNotEmpty()) {
            dao.insertVisualResources(missingVisuals)
        }

        if (dao.getUserProfileSync() == null) {
            dao.upsertUserProfile(
                UserProfile(
                    id = 1L,
                    displayName = com.example.data.local.DiscoverDatabase.DEFAULT_PROFILE_NAME,
                    preferredTopics = com.example.data.local.DiscoverDatabase.DEFAULT_PROFILE_TOPICS_CSV
                )
            )
        }
    }
}
