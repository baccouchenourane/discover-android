package com.example.utils

import android.util.Log
import com.example.data.model.Episode
import com.example.data.model.ListeningHistory
import com.example.data.model.TranscriptSegment
import com.example.data.model.VisualResource
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

data class RecommendedEpisodeScore(
    val episodeId: Long,
    val reason: String
)

data class RecommendationBatch(
    val headline: String,
    val ranked: List<RecommendedEpisodeScore>
)

/**
 * Service d'intelligence artificielle basé sur Firebase AI Logic (Gemini) gérant
 * le mini-chat contextuel par épisode et les recommandations personnalisées.
 */
class EpisodeAiService {

    companion object {
        private const val TAG = "EpisodeAiService"
        private const val MODEL_NAME = "gemini-3.8-flash"
        private const val AI_TIMEOUT_MS = 60_000L
    }

    private data class CachedEpisodeChat(
        val model: GenerativeModel,
        val chat: Chat
    )

    private val chatSessions = ConcurrentHashMap<Long, CachedEpisodeChat>()

    /**
     * Réinitialise la session de discussion mémorisée pour un épisode donné.
     */
    fun resetEpisodeChat(episodeId: Long) {
        chatSessions.remove(episodeId)
    }

    private val recommendationSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(
                description = "Une courte phrase d'accroche personnalisée en français (max 80 caractères) résumant la sélection pour l'utilisateur."
            ),
            "rankedEpisodes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "episodeId" to Schema.integer(description = "L'identifiant numérique exact de l'épisode."),
                        "reason" to Schema.string(description = "Courte justification personnalisée en français (max 110 caractères) reliant l'épisode aux préférences et à l'historique.")
                    )
                ),
                description = "Tous les épisodes du catalogue classés du plus pertinent au moins pertinent."
            )
        )
    )

    private val recommendationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = recommendationSchema
            }
        )
    }

    /**
     * Diffuse la réponse de l'assistant IA en tenant compte des visuels, de la transcription
     * et de la position d'écoute actuelle de l'épisode.
     */
    fun streamEpisodeChat(
        episode: Episode,
        visuals: List<VisualResource>,
        transcript: List<TranscriptSegment>,
        currentPositionSeconds: Int?,
        priorMessages: List<AiChatMessage>,
        userQuestion: String
    ): Flow<String> = flow {
        // Garantir une alternance stricte user / model se terminant par model
        val sanitizedHistory = mutableListOf<Content>()
        var expectedRole = "user"
        for (msg in priorMessages) {
            if (msg.isStreaming || msg.text.isBlank()) continue
            val role = if (msg.isUser) "user" else "model"
            if (role == expectedRole) {
                sanitizedHistory.add(content(role) { text(msg.text) })
                expectedRole = if (role == "user") "model" else "user"
            }
        }
        if (sanitizedHistory.isNotEmpty() && expectedRole == "model") {
            // Dernier message sans réponse -> le retirer pour éviter deux tours "user" consécutifs
            sanitizedHistory.removeAt(sanitizedHistory.lastIndex)
        }

        val existingSession = chatSessions[episode.id]
        val chat = if (existingSession != null && existingSession.chat.history.size == sanitizedHistory.size) {
            existingSession.chat
        } else {
            val groundingContext = buildString {
                appendLine("Tu es l'assistant pédagogique de l'application de podcasts immersifs DISCOVER.")
                appendLine("Tu dois répondre UNIQUEMENT en français, de manière claire, accessible, rigoureuse et engageante.")
                appendLine("Appuie-toi directement sur le contenu ci-dessous de l'épisode en cours :")
                appendLine()
                appendLine("ÉPISODE : ${episode.title}")
                appendLine("CATÉGORIE : ${episode.category} | SOURCE : ${episode.source} | NIVEAU : ${episode.level} | TAGS : ${episode.tags}")
                appendLine("DESCRIPTION : ${episode.description}")
                appendLine()
                appendLine("VISUELS SYNCHRONISÉS DE L'ÉPISODE :")
                visuals.forEach { v ->
                    appendLine("- [${v.timestamp}s] ${v.title} (${v.type}) : ${v.description} | Source : ${v.source}")
                }
                appendLine()
                appendLine("TRANSCRIPTION NARRATIVE DE L'ÉPISODE :")
                transcript.forEach { seg ->
                    appendLine("- [${seg.startSeconds}s-${seg.endSeconds}s] ${seg.text}")
                }
                appendLine()
                appendLine("Consigne : donne des explications simples, concrètes et structurées (3 à 6 phrases ou quelques puces claires), en citant si utile le moment ou le visuel correspondant.")
            }

            val episodeChatModel = Firebase.ai.generativeModel(
                modelName = MODEL_NAME,
                systemInstruction = content { text(groundingContext) }
            )
            val newChat = episodeChatModel.startChat(history = sanitizedHistory)
            chatSessions[episode.id] = CachedEpisodeChat(episodeChatModel, newChat)
            newChat
        }

        val contextualQuestion = if (currentPositionSeconds != null && currentPositionSeconds > 0) {
            "[Position d'écoute actuelle : ${currentPositionSeconds}s]\n$userQuestion"
        } else {
            userQuestion
        }

        val buffer = StringBuilder()

        try {
            withTimeout(AI_TIMEOUT_MS) {
                chat.sendMessageStream(contextualQuestion).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        buffer.append(piece)
                        emit(buffer.toString())
                    }
                }

                if (buffer.isBlank()) {
                    val fallbackResponse = chat.sendMessage(contextualQuestion)
                    val fallbackText = fallbackResponse.text.orEmpty()
                    if (fallbackText.isNotBlank()) {
                        buffer.append(fallbackText)
                        emit(fallbackText)
                    }
                }
            }
        } catch (e: Exception) {
            // Éviter de conserver un historique corrompu en cas d'échec ou d'annulation en plein tour
            chatSessions.remove(episode.id)
            throw e
        }

        if (buffer.isBlank()) {
            chatSessions.remove(episode.id)
            throw IllegalStateException("Le modèle IA a renvoyé une réponse vide.")
        }
    }

    /**
     * Classe les épisodes du catalogue selon les préférences, l'historique d'écoute et les favoris.
     */
    suspend fun generateRecommendations(
        episodes: List<Episode>,
        preferredTopics: Set<String>,
        listeningHistory: List<ListeningHistory>,
        favoriteIds: Set<Long>,
        progressMap: Map<Long, Int>
    ): RecommendationBatch {
        if (episodes.isEmpty()) {
            return RecommendationBatch(headline = "Catalogue vide", ranked = emptyList())
        }

        val episodeTitlesById = episodes.associateBy { it.id }

        val prompt = buildString {
            appendLine("Tu es le moteur de recommandation intelligent de l'application de podcasts documentés DISCOVER.")
            appendLine("Classe TOUS les épisodes disponibles du plus pertinent au moins pertinent pour cet utilisateur.")
            appendLine()
            appendLine("PRÉFÉRENCES DU PROFIL UTILISATEUR :")
            appendLine(preferredTopics.joinToString(", ").ifBlank { "Découverte générale" })
            appendLine()
            appendLine("HISTORIQUE D'ÉCOUTE RÉCENT (du plus récent au plus ancien) :")
            if (listeningHistory.isEmpty()) {
                appendLine("Aucun épisode encore lancé.")
            } else {
                listeningHistory.take(8).forEach { h ->
                    val ep = episodeTitlesById[h.episodeId]
                    if (ep != null) {
                        appendLine("- Épisode #${ep.id} « ${ep.title} » (${ep.category}, progression ${progressMap[ep.id] ?: 0}s/${ep.duration}s)")
                    }
                }
            }
            appendLine()
            appendLine("FAVORIS ACTUELS : ${favoriteIds.joinToString(", ").ifBlank { "Aucun" }}")
            appendLine()
            appendLine("CATALOGUE COMPLET À CLASSER :")
            episodes.forEach { ep ->
                appendLine("- id=${ep.id} | titre=\"${ep.title}\" | catégorie=${ep.category} | niveau=${ep.level} | tags=${ep.tags} | description=\"${ep.description}\"")
            }
            appendLine()
            appendLine("Règles de classement : privilégie les épisodes qui correspondent aux préférences du profil (Sciences, Histoire, IA, Psychologie, Philosophie, Culture générale), tiens compte de l'historique d'écoute (épisodes commencés à poursuivre ou thèmes proches à découvrir) et rédige chaque 'reason' en français naturel et concis.")
        }

        try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                recommendationModel.generateContent(prompt)
            }
            val rawJson = response.text
                ?: throw IllegalStateException("Réponse vide du service de recommandation IA.")

            val json = JSONObject(rawJson)
            val headline = json.optString("headline", "Sélection adaptée à vos préférences")
            val array = json.getJSONArray("rankedEpisodes")
            val parsed = mutableListOf<RecommendedEpisodeScore>()
            val seenIds = mutableSetOf<Long>()

            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val id = item.getLong("episodeId")
                val reason = item.optString("reason", "Correspond à vos centres d'intérêt.")
                if (episodeTitlesById.containsKey(id) && seenIds.add(id)) {
                    parsed.add(RecommendedEpisodeScore(episodeId = id, reason = reason))
                }
            }

            // Ensure all episodes are present even if the model omitted one
            episodes.forEach { ep ->
                if (seenIds.add(ep.id)) {
                    parsed.add(
                        RecommendedEpisodeScore(
                            episodeId = ep.id,
                            reason = "À découvrir dans la catégorie ${ep.category}."
                        )
                    )
                }
            }

            return RecommendationBatch(headline = headline, ranked = parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Recommendation generation timed out", e)
            throw IllegalStateException("La recommandation IA a expiré après 60s. Réessayez.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Recommendation generation failed", e)
            throw e
        }
    }
}
