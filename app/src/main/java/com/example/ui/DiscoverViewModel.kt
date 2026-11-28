package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.DiscoverDatabase
import com.example.data.local.EpisodeTranscriptSeed
import com.example.data.model.Episode
import com.example.data.model.ListeningHistory
import com.example.data.model.TranscriptSegment
import com.example.data.model.VisualResource
import com.example.data.repository.DiscoverRepository
import com.example.data.repository.UserPreferencesRepository
import com.example.ui.player.AudioPlaybackManager
import com.example.utils.AiChatMessage
import com.example.utils.EpisodeAiService
import com.example.utils.InputValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.UUID

sealed class Screen {
    object MainNav : Screen()
    data class EpisodeDetail(val episodeId: Long) : Screen()
    data class Player(val episodeId: Long) : Screen()
    data class Gallery(val episodeId: Long, val initialVisualId: Long? = null) : Screen()
}

enum class DiscoverTab {
    HOME,
    CATALOG,
    COLLECTION,
    PROFILE
}

data class RecommendedEpisodeItem(
    val episode: Episode,
    val reason: String,
    val isAiGenerated: Boolean
)

sealed interface RecommendationUiState {
    data object Loading : RecommendationUiState
    data class Success(
        val headline: String,
        val items: List<RecommendedEpisodeItem>
    ) : RecommendationUiState
    data class Error(
        val message: String,
        val fallbackItems: List<RecommendedEpisodeItem>
    ) : RecommendationUiState
}

/**
 * ViewModel principal de DISCOVER orchestrant les flux Room/préférences, la navigation,
 * la lecture audio-visuelle et les fonctionnalités d'intelligence artificielle (recommandations et chat).
 */
class DiscoverViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "DiscoverViewModel"
    }

    private val database = DiscoverDatabase.getDatabase(application, viewModelScope)
    val repository = DiscoverRepository(database.discoverDao())
    private val preferencesRepository = UserPreferencesRepository(application)
    private val aiService = EpisodeAiService()

    val playbackManager = AudioPlaybackManager(application) { episodeId, positionSeconds ->
        viewModelScope.launch {
            repository.saveProgress(episodeId, positionSeconds)
        }
    }

    private val screenStack = mutableListOf<Screen>(Screen.MainNav)
    private val _currentScreen = MutableStateFlow<Screen>(Screen.MainNav)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _currentTab = MutableStateFlow(DiscoverTab.HOME)
    val currentTab: StateFlow<DiscoverTab> = _currentTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Toutes")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _catalogSearchQuery = MutableStateFlow("")
    val catalogSearchQuery: StateFlow<String> = _catalogSearchQuery.asStateFlow()

    private val _catalogSelectedCategory = MutableStateFlow("Toutes")
    val catalogSelectedCategory: StateFlow<String> = _catalogSelectedCategory.asStateFlow()

    private val _inspectedVisual = MutableStateFlow<VisualResource?>(null)
    val inspectedVisual: StateFlow<VisualResource?> = _inspectedVisual.asStateFlow()

    // --- AI Chat State ---
    private val _chatEpisode = MutableStateFlow<Episode?>(null)
    val chatEpisode: StateFlow<Episode?> = _chatEpisode.asStateFlow()

    private val _chatMessagesByEpisode = MutableStateFlow<Map<Long, List<AiChatMessage>>>(emptyMap())
    val chatMessages: StateFlow<List<AiChatMessage>> = combine(
        _chatEpisode,
        _chatMessagesByEpisode
    ) { episode, map ->
        if (episode == null) emptyList() else map[episode.id].orEmpty()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private var lastUserQuestion: String? = null
    private var chatJob: Job? = null

    // --- Smart Recommendations State ---
    private val _recommendationState = MutableStateFlow<RecommendationUiState>(RecommendationUiState.Loading)
    val recommendationState: StateFlow<RecommendationUiState> = _recommendationState.asStateFlow()
    private var lastRecommendationSignature: String? = null
    private var recommendationJob: Job? = null

    // --- Data Streams ---
    val userName: StateFlow<String> = preferencesRepository.userName.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "Nourane Baccouche"
    )

    val preferredTopics: StateFlow<Set<String>> = preferencesRepository.preferredTopics.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferencesRepository.DEFAULT_TOPICS
    )

    val allEpisodes = repository.allEpisodes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val favoriteEpisodes = repository.favoriteEpisodes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val favoriteEpisodeIds: StateFlow<Set<Long>> = repository.favoriteEpisodeIds.map { ids ->
        ids.toSet()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet()
    )

    val allProgress = repository.allProgress.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allListeningHistory: StateFlow<List<ListeningHistory>> = repository.allListeningHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val recentListeningEpisodes: StateFlow<List<Episode>> = repository.recentListeningEpisodes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val progressMap: StateFlow<Map<Long, Int>> = allProgress.map { progressList ->
        progressList.associate { it.episode_id to it.position_seconds }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    // Filtered episodes for Home screen
    val filteredEpisodes: StateFlow<List<Episode>> = combine(
        allEpisodes,
        _selectedCategory,
        _searchQuery
    ) { episodes, category, query ->
        filterEpisodeList(episodes, category, query)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Independent filtered episodes for Catalog (Explorer) screen
    val catalogFilteredEpisodes: StateFlow<List<Episode>> = combine(
        allEpisodes,
        _catalogSelectedCategory,
        _catalogSearchQuery
    ) { episodes, category, query ->
        filterEpisodeList(episodes, category, query)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private fun filterEpisodeList(
        episodes: List<Episode>,
        category: String,
        query: String
    ): List<Episode> {
        val normalizedQuery = InputValidator.normalizeSearchQuery(query)
        return episodes.filter { episode ->
            val matchesCategory = (category == "Toutes" || episode.category.equals(category, ignoreCase = true))
            val matchesQuery = normalizedQuery.isBlank() ||
                episode.title.contains(normalizedQuery, ignoreCase = true) ||
                episode.description.contains(normalizedQuery, ignoreCase = true) ||
                episode.category.contains(normalizedQuery, ignoreCase = true) ||
                episode.source.contains(normalizedQuery, ignoreCase = true) ||
                episode.tags.contains(normalizedQuery, ignoreCase = true) ||
                episode.level.contains(normalizedQuery, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }

    init {
        viewModelScope.launch {
            repository.ensureDataSeeded()
        }

        // Automatically trigger smart AI recommendations when episodes or profile preferences change
        viewModelScope.launch {
            combine(
                allEpisodes,
                preferredTopics,
                allListeningHistory,
                favoriteEpisodeIds
            ) { episodes, topics, history, favs ->
                Quad(episodes, topics, history, favs)
            }
                .distinctUntilChanged { old, new ->
                    old.episodes.map { it.id } == new.episodes.map { it.id } &&
                        old.topics == new.topics &&
                        old.history.firstOrNull()?.episodeId == new.history.firstOrNull()?.episodeId &&
                        old.history.size == new.history.size
                }
                .collect { (episodes, topics, history, favs) ->
                    if (episodes.isNotEmpty()) {
                        val sig = buildRecommendationSignature(episodes, topics, history)
                        if (sig != lastRecommendationSignature) {
                            lastRecommendationSignature = sig
                            loadRecommendationsWithCache(
                                signature = sig,
                                episodes = episodes,
                                topics = topics,
                                history = history,
                                favoriteIds = favs,
                                progress = progressMap.value
                            )
                        }
                    }
                }
        }
    }

    private fun buildRecommendationSignature(
        episodes: List<Episode>,
        topics: Set<String>,
        history: List<ListeningHistory>
    ): String {
        val epIds = episodes.map { it.id }.sorted().joinToString(",")
        val sortedTopics = topics.sorted().joinToString(",")
        val recentHistory = history.take(3).joinToString(",") { it.episodeId.toString() }
        return "$epIds|$sortedTopics|$recentHistory"
    }

    private fun loadRecommendationsWithCache(
        signature: String,
        episodes: List<Episode>,
        topics: Set<String>,
        history: List<ListeningHistory>,
        favoriteIds: Set<Long>,
        progress: Map<Long, Int>
    ) {
        recommendationJob?.cancel()
        recommendationJob = viewModelScope.launch {
            val cached = preferencesRepository.getCachedRecommendations()
            if (cached != null && preferencesRepository.isRecommendationCacheValid(cached, signature)) {
                val episodeById = episodes.associateBy { it.id }
                val seenIds = mutableSetOf<Long>()
                val cachedItems = cached.ranked.mapNotNull { score ->
                    episodeById[score.episodeId]?.let { ep ->
                        seenIds.add(ep.id)
                        RecommendedEpisodeItem(
                            episode = ep,
                            reason = score.reason,
                            isAiGenerated = true
                        )
                    }
                }.toMutableList()
                episodes.forEach { ep ->
                    if (seenIds.add(ep.id)) {
                        cachedItems.add(
                            RecommendedEpisodeItem(
                                episode = ep,
                                reason = "À découvrir dans la catégorie ${ep.category}.",
                                isAiGenerated = true
                            )
                        )
                    }
                }
                _recommendationState.value = RecommendationUiState.Success(
                    headline = cached.headline,
                    items = cachedItems
                )
                return@launch
            }

            fetchSmartRecommendationsInternal(
                signature = signature,
                episodes = episodes,
                topics = topics,
                history = history,
                favoriteIds = favoriteIds,
                progress = progress
            )
        }
    }

    private data class Quad<A, B, C, D>(
        val episodes: A,
        val topics: B,
        val history: C,
        val favs: D
    )

    fun setTab(tab: DiscoverTab) {
        _currentTab.value = tab
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setCatalogSearchQuery(query: String) {
        _catalogSearchQuery.value = query
    }

    fun setCatalogCategory(category: String) {
        _catalogSelectedCategory.value = category
    }

    /**
     * Sauvegarde immédiatement la position du lecteur audio courant (ex. lors d'onStop).
     */
    fun savePlaybackProgressNow() {
        playbackManager.saveCurrentProgress()
    }

    /**
     * Valide et met à jour le nom affiché du profil utilisateur dans Room.
     */
    fun updateUserName(newName: String) {
        if (InputValidator.validateProfileName(newName) != null) return
        viewModelScope.launch {
            preferencesRepository.updateUserName(newName)
        }
    }

    /**
     * Efface l'historique d'écoute dans Room et actualise les recommandations.
     */
    fun clearListeningHistory() {
        viewModelScope.launch {
            repository.clearListeningHistory()
            refreshRecommendations()
        }
    }

    /**
     * Ajoute ou retire un thème dans les préférences utilisateur persistées dans Room.
     */
    fun togglePreferredTopic(topic: String) {
        viewModelScope.launch {
            preferencesRepository.toggleTopic(topic)
        }
    }

    /**
     * Force le recalcul des recommandations IA en ignorant le cache local.
     */
    fun refreshRecommendations() {
        val episodes = allEpisodes.value
        if (episodes.isEmpty()) return
        val topics = preferredTopics.value
        val history = allListeningHistory.value
        val sig = buildRecommendationSignature(episodes, topics, history)
        lastRecommendationSignature = sig
        fetchSmartRecommendations(
            signature = sig,
            episodes = episodes,
            topics = topics,
            history = history,
            favoriteIds = favoriteEpisodeIds.value,
            progress = progressMap.value
        )
    }

    private fun fetchSmartRecommendations(
        signature: String,
        episodes: List<Episode>,
        topics: Set<String>,
        history: List<ListeningHistory>,
        favoriteIds: Set<Long>,
        progress: Map<Long, Int>
    ) {
        recommendationJob?.cancel()
        recommendationJob = viewModelScope.launch {
            fetchSmartRecommendationsInternal(
                signature = signature,
                episodes = episodes,
                topics = topics,
                history = history,
                favoriteIds = favoriteIds,
                progress = progress
            )
        }
    }

    private suspend fun fetchSmartRecommendationsInternal(
        signature: String,
        episodes: List<Episode>,
        topics: Set<String>,
        history: List<ListeningHistory>,
        favoriteIds: Set<Long>,
        progress: Map<Long, Int>
    ) {
        if (!InputValidator.isNetworkAvailable(getApplication())) {
            val fallback = buildDeterministicFallback(episodes, topics, history)
            _recommendationState.value = RecommendationUiState.Error(
                message = "Aucune connexion réseau détectée. Vérifiez votre accès Internet puis réessayez.",
                fallbackItems = fallback
            )
            return
        }

        _recommendationState.value = RecommendationUiState.Loading
        try {
            val batch = aiService.generateRecommendations(
                episodes = episodes,
                preferredTopics = topics,
                listeningHistory = history,
                favoriteIds = favoriteIds,
                progressMap = progress
            )
            preferencesRepository.saveCachedRecommendations(
                signature = signature,
                headline = batch.headline,
                ranked = batch.ranked
            )
            val episodeById = episodes.associateBy { it.id }
            val items = batch.ranked.mapNotNull { score ->
                episodeById[score.episodeId]?.let { ep ->
                    RecommendedEpisodeItem(
                        episode = ep,
                        reason = score.reason,
                        isAiGenerated = true
                    )
                }
            }
            _recommendationState.value = RecommendationUiState.Success(
                headline = batch.headline,
                items = items
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Smart recommendation AI failed", e)
            val fallback = buildDeterministicFallback(episodes, topics, history)
            _recommendationState.value = RecommendationUiState.Error(
                message = formatAiError(e),
                fallbackItems = fallback
            )
        }
    }

    private fun buildDeterministicFallback(
        episodes: List<Episode>,
        topics: Set<String>,
        history: List<ListeningHistory>
    ): List<RecommendedEpisodeItem> {
        val historyIds = history.map { it.episodeId }
        val sorted = episodes.sortedByDescending { ep ->
            var score = 0
            if (topics.any { t ->
                    ep.category.contains(t, ignoreCase = true) ||
                        ep.tags.contains(t, ignoreCase = true) ||
                        (t == "Histoire" && ep.tags.contains("Histoire", ignoreCase = true))
                }
            ) {
                score += 10
            }
            if (historyIds.contains(ep.id)) score += 3
            score
        }
        return sorted.map { ep ->
            RecommendedEpisodeItem(
                episode = ep,
                reason = "Classé localement selon vos thèmes (${ep.category}).",
                isAiGenerated = false
            )
        }
    }

    // --- Episode Chat Methods ---
    fun openEpisodeChat(episode: Episode) {
        _chatError.value = null
        _chatEpisode.value = episode
    }

    fun closeEpisodeChat() {
        _chatEpisode.value = null
    }

    fun clearEpisodeChat() {
        val ep = _chatEpisode.value ?: return
        chatJob?.cancel()
        aiService.resetEpisodeChat(ep.id)
        _isChatLoading.value = false
        _chatError.value = null
        _chatMessagesByEpisode.value = _chatMessagesByEpisode.value - ep.id
    }

    fun retryLastChatMessage() {
        val lastQ = lastUserQuestion ?: return
        sendChatMessage(lastQ)
    }

    /**
     * Valide la question, vérifie la connectivité réseau puis diffuse la réponse de l'assistant IA.
     */
    fun sendChatMessage(question: String) {
        val episode = _chatEpisode.value ?: return
        val validationError = InputValidator.validateChatQuestion(question)
        if (validationError != null) {
            _chatError.value = validationError
            return
        }

        val trimmed = question.trim()
        lastUserQuestion = trimmed

        if (!InputValidator.isNetworkAvailable(getApplication())) {
            _chatError.value = "Aucune connexion réseau détectée. Vérifiez votre accès Internet puis réessayez."
            return
        }

        chatJob?.cancel()
        _chatError.value = null

        // Nettoyer un éventuel dernier message utilisateur resté sans réponse suite à une erreur précédente
        val rawPrior = _chatMessagesByEpisode.value[episode.id].orEmpty()
            .filterNot { it.isStreaming && it.text.isBlank() }
        val priorMessages = if (rawPrior.lastOrNull()?.isUser == true) {
            rawPrior.dropLast(1)
        } else {
            rawPrior
        }

        val userMsg = AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = trimmed
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val updatedWithUser = priorMessages + userMsg + AiChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            isStreaming = true
        )
        _chatMessagesByEpisode.value = _chatMessagesByEpisode.value + (episode.id to updatedWithUser)
        _isChatLoading.value = true

        chatJob = viewModelScope.launch {
            try {
                val visuals = repository.getVisualsForEpisodeSync(episode.id)
                val transcript = EpisodeTranscriptSeed.getForEpisode(episode.id)
                val currentPos = if (playbackManager.currentEpisode.value?.id == episode.id) {
                    playbackManager.currentPositionSeconds.value
                } else {
                    null
                }

                aiService.streamEpisodeChat(
                    episode = episode,
                    visuals = visuals,
                    transcript = transcript,
                    currentPositionSeconds = currentPos,
                    priorMessages = priorMessages,
                    userQuestion = trimmed
                ).collect { accumulatedText ->
                    updateAssistantMessage(episode.id, assistantMsgId, accumulatedText, isStreaming = true)
                }

                val currentList = _chatMessagesByEpisode.value[episode.id].orEmpty()
                val finalText = currentList.find { it.id == assistantMsgId }?.text.orEmpty()
                updateAssistantMessage(episode.id, assistantMsgId, finalText, isStreaming = false)
                _isChatLoading.value = false
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Episode chat timed out", e)
                removePlaceholderMessage(episode.id, assistantMsgId)
                _isChatLoading.value = false
                _chatError.value = "Délai dépassé. Vérifiez votre connexion et réessayez."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Episode chat failed", e)
                removePlaceholderMessage(episode.id, assistantMsgId)
                _isChatLoading.value = false
                _chatError.value = formatAiError(e)
            }
        }
    }

    private fun formatAiError(e: Exception): String {
        val raw = e.localizedMessage.orEmpty()
        return when {
            e is UnknownHostException ||
                e is ConnectException ||
                e is SocketTimeoutException ||
                raw.contains("network", ignoreCase = true) ||
                raw.contains("Unable to resolve host", ignoreCase = true) ||
                raw.contains("Failed to connect", ignoreCase = true) ||
                raw.contains("timeout", ignoreCase = true) ->
                "Connexion réseau indisponible. Vérifiez votre accès Internet puis réessayez."
            raw.contains("403") || raw.contains("App Check", ignoreCase = true) || raw.contains("attestation", ignoreCase = true) ->
                "Vérification App Check refusée (HTTP 403). Relancez l'application ou vérifiez la connexion Firebase."
            raw.contains("FirebaseApp", ignoreCase = true) ||
                raw.contains("API key", ignoreCase = true) ||
                raw.contains("google-services", ignoreCase = true) ||
                raw.contains("not initialized", ignoreCase = true) ->
                "Service IA non configuré (ajoutez app/google-services.json depuis google-services.json.example)."
            raw.isNotBlank() -> raw
            else -> "Impossible d'obtenir une réponse de l'IA pour le moment."
        }
    }

    private fun updateAssistantMessage(episodeId: Long, messageId: String, text: String, isStreaming: Boolean) {
        val list = _chatMessagesByEpisode.value[episodeId].orEmpty()
        val updated = list.map { msg ->
            if (msg.id == messageId) msg.copy(text = text, isStreaming = isStreaming) else msg
        }
        _chatMessagesByEpisode.value = _chatMessagesByEpisode.value + (episodeId to updated)
    }

    private fun removePlaceholderMessage(episodeId: Long, messageId: String) {
        val list = _chatMessagesByEpisode.value[episodeId].orEmpty()
        val updated = list.filterNot { it.id == messageId && it.text.isBlank() }
            .map { if (it.id == messageId) it.copy(isStreaming = false) else it }
        _chatMessagesByEpisode.value = _chatMessagesByEpisode.value + (episodeId to updated)
    }

    fun getTranscriptForEpisode(episodeId: Long): List<TranscriptSegment> =
        EpisodeTranscriptSeed.getForEpisode(episodeId)

    // --- Navigation & Playback ---
    fun navigateToDetail(episodeId: Long) {
        pushScreen(Screen.EpisodeDetail(episodeId))
    }

    fun navigateToPlayer(episodeId: Long) {
        pushScreen(Screen.Player(episodeId))
    }

    fun navigateToGallery(episodeId: Long, initialVisualId: Long? = null) {
        pushScreen(Screen.Gallery(episodeId, initialVisualId))
    }

    fun pushScreen(screen: Screen) {
        screenStack.add(screen)
        _currentScreen.value = screen
    }

    fun navigateBack(): Boolean {
        if (screenStack.size > 1) {
            screenStack.removeAt(screenStack.size - 1)
            _currentScreen.value = screenStack.last()
            return true
        }
        return false
    }

    fun ensureEpisodeLoadedForPlayer(episodeId: Long) {
        if (playbackManager.currentEpisode.value?.id == episodeId) return
        viewModelScope.launch {
            val episode = allEpisodes.value.find { it.id == episodeId }
                ?: repository.getEpisodeById(episodeId).firstOrNull()
                ?: return@launch
            val visuals = repository.getVisualsForEpisodeSync(episode.id)
            val savedProgress = repository.getProgressSync(episode.id)?.position_seconds ?: 0
            playbackManager.playEpisode(episode, visuals, savedProgress, autoPlay = false)
        }
    }

    fun playEpisode(episode: Episode, startFromSaved: Boolean = true) {
        viewModelScope.launch {
            repository.recordListening(episode.id)
            val visuals = repository.getVisualsForEpisodeSync(episode.id)
            val savedProgress = if (startFromSaved) {
                repository.getProgressSync(episode.id)?.position_seconds ?: 0
            } else {
                0
            }
            playbackManager.playEpisode(episode, visuals, savedProgress)
            navigateToPlayer(episode.id)
        }
    }

    fun jumpToVisualTimestamp(visual: VisualResource) {
        viewModelScope.launch {
            if (playbackManager.currentEpisode.value?.id != visual.episode_id) {
                val ep = allEpisodes.value.find { it.id == visual.episode_id }
                    ?: repository.getEpisodeById(visual.episode_id).firstOrNull()
                if (ep != null) {
                    repository.recordListening(ep.id)
                    val visuals = repository.getVisualsForEpisodeSync(ep.id)
                    playbackManager.playEpisode(ep, visuals, visual.timestamp, autoPlay = true)
                    navigateToPlayer(ep.id)
                    return@launch
                }
            }
            playbackManager.seekToSeconds(visual.timestamp)
            if (_currentScreen.value is Screen.Gallery || _currentScreen.value is Screen.EpisodeDetail) {
                navigateToPlayer(visual.episode_id)
            }
        }
    }

    /**
     * Bascule l'état favori d'un épisode dans Room (SQLite).
     */
    fun toggleFavorite(episodeId: Long) {
        viewModelScope.launch {
            repository.toggleFavorite(episodeId)
        }
    }

    /**
     * Ouvre ou ferme la boîte de dialogue d'inspection d'un visuel.
     */
    fun inspectVisual(visual: VisualResource?) {
        _inspectedVisual.value = visual
    }

    override fun onCleared() {
        super.onCleared()
        playbackManager.release()
    }
}
