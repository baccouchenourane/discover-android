package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.DiscoverDatabase
import com.example.data.model.UserProfile
import com.example.utils.InputValidator
import com.example.utils.RecommendedEpisodeScore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "discover_user_prefs"
)

/**
 * Représente le lot de recommandations IA mis en cache localement pour 24 h.
 */
data class CachedAiRecommendations(
    val signature: String,
    val cachedAtMs: Long,
    val headline: String,
    val ranked: List<RecommendedEpisodeScore>
)

/**
 * Gère la persistance du profil et des préférences thématiques dans Room (SQLite)
 * ainsi que le cache local de recommandations IA sur 24 heures.
 */
class UserPreferencesRepository(private val context: Context) {

    companion object {
        val AVAILABLE_TOPICS = listOf("NASA", "Sciences", "Histoire", "IA", "Psychologie", "Philosophie", "Culture générale")
        val DEFAULT_TOPICS = setOf("NASA", "Sciences", "Histoire", "IA", "Psychologie", "Philosophie")
        private const val DEFAULT_USER_NAME = DiscoverDatabase.DEFAULT_PROFILE_NAME
        const val RECOMMENDATIONS_CACHE_TTL_MS = 24L * 60L * 60L * 1000L
        private val KEY_AI_RECOMMENDATIONS_CACHE = stringPreferencesKey("ai_recommendations_cache_v1")
    }

    private val dao by lazy { DiscoverDatabase.getDatabase(context).discoverDao() }

    val preferredTopics: Flow<Set<String>> = dao.getUserProfile().map { profile ->
        profile?.preferredTopics
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: DEFAULT_TOPICS
    }

    val userName: Flow<String> = dao.getUserProfile().map { profile ->
        profile?.displayName?.takeIf { it.isNotBlank() } ?: DEFAULT_USER_NAME
    }

    /**
     * Active ou désactive un thème favori tout en conservant au moins un thème sélectionné.
     */
    suspend fun toggleTopic(topic: String) {
        if (topic !in AVAILABLE_TOPICS) return
        val existing = dao.getUserProfileSync()
        val currentTopics = existing?.preferredTopics
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: DEFAULT_TOPICS

        val updated = if (currentTopics.contains(topic)) {
            if (currentTopics.size > 1) currentTopics - topic else currentTopics
        } else {
            currentTopics + topic
        }

        dao.upsertUserProfile(
            UserProfile(
                id = 1L,
                displayName = existing?.displayName?.takeIf { it.isNotBlank() } ?: DEFAULT_USER_NAME,
                preferredTopics = updated.joinToString(",")
            )
        )
    }

    /**
     * Valide et enregistre le nom affiché du profil utilisateur dans Room (SQLite).
     *
     * @return `true` si la mise à jour a été acceptée et enregistrée, `false` sinon.
     */
    suspend fun updateUserName(newName: String): Boolean {
        if (InputValidator.validateProfileName(newName) != null) return false
        val trimmed = newName.trim()
        val existing = dao.getUserProfileSync()
        dao.upsertUserProfile(
            UserProfile(
                id = 1L,
                displayName = trimmed,
                preferredTopics = existing?.preferredTopics?.takeIf { it.isNotBlank() }
                    ?: DEFAULT_TOPICS.joinToString(",")
            )
        )
        return true
    }

    /**
     * Lit le cache local des recommandations IA s'il existe et reste valide au format JSON.
     */
    suspend fun getCachedRecommendations(): CachedAiRecommendations? {
        val raw = context.userPreferencesDataStore.data.firstOrNull()?.get(KEY_AI_RECOMMENDATIONS_CACHE)
            ?: return null
        return try {
            val json = JSONObject(raw)
            val signature = json.getString("signature")
            val cachedAtMs = json.getLong("cachedAtMs")
            val headline = json.getString("headline")
            val arr = json.getJSONArray("ranked")
            val ranked = buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    add(
                        RecommendedEpisodeScore(
                            episodeId = item.getLong("episodeId"),
                            reason = item.optString("reason", "")
                        )
                    )
                }
            }
            CachedAiRecommendations(
                signature = signature,
                cachedAtMs = cachedAtMs,
                headline = headline,
                ranked = ranked
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Vérifie si le cache de recommandations correspond à la signature actuelle et a moins de 24 h.
     */
    fun isRecommendationCacheValid(
        cache: CachedAiRecommendations,
        currentSignature: String,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        return cache.signature == currentSignature &&
            nowMs >= cache.cachedAtMs &&
            (nowMs - cache.cachedAtMs) < RECOMMENDATIONS_CACHE_TTL_MS
    }

    /**
     * Enregistre localement les recommandations IA générées avec leur horodatage.
     */
    suspend fun saveCachedRecommendations(
        signature: String,
        headline: String,
        ranked: List<RecommendedEpisodeScore>,
        cachedAtMs: Long = System.currentTimeMillis()
    ) {
        val arr = JSONArray()
        ranked.forEach { score ->
            arr.put(
                JSONObject().apply {
                    put("episodeId", score.episodeId)
                    put("reason", score.reason)
                }
            )
        }
        val payload = JSONObject().apply {
            put("signature", signature)
            put("cachedAtMs", cachedAtMs)
            put("headline", headline)
            put("ranked", arr)
        }.toString()

        context.userPreferencesDataStore.edit { prefs ->
            prefs[KEY_AI_RECOMMENDATIONS_CACHE] = payload
        }
    }
}
