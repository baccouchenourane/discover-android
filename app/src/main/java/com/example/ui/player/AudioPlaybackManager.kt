package com.example.ui.player

import android.content.Context
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.local.EpisodeTranscriptSeed
import com.example.data.model.Episode
import com.example.data.model.TranscriptSegment
import com.example.data.model.VisualResource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.sin

/**
 * Gère la lecture audio (MediaPlayer), la narration vocale synchronisée (TextToSpeech)
 * et le calcul en temps réel des visuels et du spectre audio.
 */
class AudioPlaybackManager(
    private val context: Context,
    private val onProgressUpdate: (episodeId: Long, positionSeconds: Int) -> Unit
) : TextToSpeech.OnInitListener {

    companion object {
        private const val TAG = "AudioPlaybackManager"
        const val BAND_COUNT = 28
        private const val BGM_VOLUME_WITH_VOICE = 0.16f
        private const val BGM_VOLUME_MUTED_VOICE = 0.75f
    }

    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private var usesVirtualTimeline = false
    private var lastTickTimestampMs = 0L

    private var transcriptSegments: List<TranscriptSegment> = emptyList()
    private var lastNarratedSegmentIndex: Int = -1

    private val _currentEpisode = MutableStateFlow<Episode?>(null)
    val currentEpisode: StateFlow<Episode?> = _currentEpisode.asStateFlow()

    private val _visuals = MutableStateFlow<List<VisualResource>>(emptyList())
    val visuals: StateFlow<List<VisualResource>> = _visuals.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPositionSeconds = MutableStateFlow(0)
    val currentPositionSeconds: StateFlow<Int> = _currentPositionSeconds.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationSeconds = MutableStateFlow(0)
    val durationSeconds: StateFlow<Int> = _durationSeconds.asStateFlow()

    private val _activeVisual = MutableStateFlow<VisualResource?>(null)
    val activeVisual: StateFlow<VisualResource?> = _activeVisual.asStateFlow()

    private val _isShowingCover = MutableStateFlow(true)
    val isShowingCover: StateFlow<Boolean> = _isShowingCover.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    // Voix de narration activée par défaut pour lire les paragraphes karaoké (uniquement sur fonds musicaux)
    private val _ttsEnabled = MutableStateFlow(true)
    val ttsEnabled: StateFlow<Boolean> = _ttsEnabled.asStateFlow()

    private val _isRealAudioTrack = MutableStateFlow(false)
    val isRealAudioTrack: StateFlow<Boolean> = _isRealAudioTrack.asStateFlow()

    private val _activeTranscriptIndex = MutableStateFlow(-1)
    val activeTranscriptIndex: StateFlow<Int> = _activeTranscriptIndex.asStateFlow()

    private val _activeSpokenCharIndex = MutableStateFlow<Int?>(null)
    val activeSpokenCharIndex: StateFlow<Int?> = _activeSpokenCharIndex.asStateFlow()

    private val _audioBands = MutableStateFlow(List(BAND_COUNT) { 0.08f })
    val audioBands: StateFlow<List<Float>> = _audioBands.asStateFlow()

    init {
        try {
            textToSpeech = TextToSpeech(context.applicationContext, this)
        } catch (e: Exception) {
            Log.e(TAG, "TTS initialization error", e)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = textToSpeech?.setLanguage(Locale.FRENCH)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                textToSpeech?.setLanguage(Locale.getDefault())
            }
            textToSpeech?.setSpeechRate(_playbackSpeed.value)
            textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    val segIdx = utteranceId?.removePrefix("seg_")?.toIntOrNull()
                    if (segIdx != null) {
                        scope.launch {
                            _activeTranscriptIndex.value = segIdx
                            _activeSpokenCharIndex.value = 0
                        }
                    }
                }

                override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                    val segIdx = utteranceId?.removePrefix("seg_")?.toIntOrNull()
                    if (segIdx != null && segIdx == _activeTranscriptIndex.value) {
                        scope.launch {
                            _activeSpokenCharIndex.value = start
                        }
                    }
                }

                override fun onDone(utteranceId: String?) {
                    val segIdx = utteranceId?.removePrefix("seg_")?.toIntOrNull()
                    if (segIdx != null && segIdx == _activeTranscriptIndex.value) {
                        scope.launch {
                            val textLen = transcriptSegments.getOrNull(segIdx)?.text?.length
                            _activeSpokenCharIndex.value = textLen
                        }
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) = Unit
            })
            ttsReady = true

            // Si la lecture a déjà commencé avant la fin d'initialisation du moteur vocal, lancer la phrase courante
            if (_isPlaying.value && _ttsEnabled.value) {
                syncTranscriptNarration(_currentPositionSeconds.value, forceSpeak = true)
            }
        }
    }

    /**
     * Charge un épisode et ses visuels synchronisés puis démarre éventuellement la lecture.
     */
    fun playEpisode(
        episode: Episode,
        visuals: List<VisualResource>,
        initialPositionSeconds: Int = 0,
        autoPlay: Boolean = true
    ) {
        val sameEpisode = _currentEpisode.value?.id == episode.id
        if (sameEpisode && mediaPlayer != null) {
            if (autoPlay && !_isPlaying.value) {
                resume()
            }
            return
        }

        stop()

        _currentEpisode.value = episode
        _visuals.value = visuals.sortedBy { it.timestamp }
        transcriptSegments = EpisodeTranscriptSeed.getForEpisode(episode.id)
        _durationSeconds.value = episode.duration
        _currentPositionSeconds.value = initialPositionSeconds.coerceIn(0, episode.duration)
        _currentPositionMs.value = _currentPositionSeconds.value * 1000L
        lastNarratedSegmentIndex = -1
        _activeTranscriptIndex.value = -1
        _activeSpokenCharIndex.value = null

        val rawResId = context.resources.getIdentifier(episode.audio_path, "raw", context.packageName)
        val player = if (rawResId != 0) {
            MediaPlayer.create(context, rawResId)
        } else {
            val fallbackId = context.resources.getIdentifier("audio_psychology", "raw", context.packageName)
            if (fallbackId != 0) MediaPlayer.create(context, fallbackId) else MediaPlayer()
        }

        if (player == null) {
            Log.e(TAG, "Could not initialize MediaPlayer for ${episode.audio_path}")
            return
        }

        mediaPlayer = player

        val rawPlayerDurationMs = player.duration.coerceAtLeast(0)
        val episodeDurationMs = episode.duration * 1000L
        usesVirtualTimeline = rawPlayerDurationMs in 1 until (episodeDurationMs - 2000L)
        _isRealAudioTrack.value = !usesVirtualTimeline && rawPlayerDurationMs > 0
        updateBackgroundVolume()
        if (usesVirtualTimeline) {
            player.isLooping = true
        } else if (rawPlayerDurationMs > episodeDurationMs) {
            _durationSeconds.value = (rawPlayerDurationMs / 1000).coerceAtLeast(episode.duration)
        }

        applySpeed(_playbackSpeed.value)

        if (initialPositionSeconds > 0 && rawPlayerDurationMs > 0) {
            val seekMs = if (usesVirtualTimeline) {
                (initialPositionSeconds * 1000) % rawPlayerDurationMs
            } else {
                (initialPositionSeconds * 1000).coerceAtMost(rawPlayerDurationMs)
            }
            player.seekTo(seekMs)
        }

        calculateActiveVisual(_currentPositionSeconds.value)

        player.setOnCompletionListener {
            if (!usesVirtualTimeline) {
                completeEpisodePlayback()
            }
        }

        if (autoPlay) {
            player.start()
            _isPlaying.value = true
            lastTickTimestampMs = System.currentTimeMillis()
            syncTranscriptNarration(_currentPositionSeconds.value, forceSpeak = true)
            startProgressTracking()
        } else {
            _isPlaying.value = false
        }
    }

    private fun updateBackgroundVolume() {
        val vol = when {
            _isRealAudioTrack.value -> 1.0f
            _ttsEnabled.value -> BGM_VOLUME_WITH_VOICE
            else -> BGM_VOLUME_MUTED_VOICE
        }
        try {
            mediaPlayer?.setVolume(vol, vol)
        } catch (_: Exception) {
        }
    }

    private fun completeEpisodePlayback() {
        _isPlaying.value = false
        _currentPositionSeconds.value = _durationSeconds.value
        _currentPositionMs.value = _durationSeconds.value * 1000L
        _audioBands.value = List(BAND_COUNT) { 0.08f }
        _activeSpokenCharIndex.value = null
        stopProgressTracking()
        textToSpeech?.stop()
        mediaPlayer?.let {
            try {
                if (it.isPlaying) it.pause()
            } catch (_: Exception) {
            }
        }
        _currentEpisode.value?.let { ep ->
            onProgressUpdate(ep.id, 0)
        }
    }

    /**
     * Met la lecture en pause et sauvegarde immédiatement la progression en base locale.
     */
    fun pause() {
        mediaPlayer?.let { player ->
            if (player.isPlaying) {
                player.pause()
            }
        }
        _isPlaying.value = false
        _audioBands.value = List(BAND_COUNT) { 0.08f }
        stopProgressTracking()
        textToSpeech?.stop()
        lastNarratedSegmentIndex = -1
        saveCurrentProgress()
    }

    /**
     * Reprend la lecture de l'épisode courant à la position enregistrée.
     */
    fun resume() {
        mediaPlayer?.let { player ->
            if (_currentPositionSeconds.value >= _durationSeconds.value && _durationSeconds.value > 0) {
                _currentPositionSeconds.value = 0
                _currentPositionMs.value = 0L
                player.seekTo(0)
                calculateActiveVisual(0)
            }
            updateBackgroundVolume()
            applySpeed(_playbackSpeed.value)
            player.start()
            _isPlaying.value = true
            lastTickTimestampMs = System.currentTimeMillis()
            syncTranscriptNarration(_currentPositionSeconds.value, forceSpeak = true)
            startProgressTracking()
        } ?: run {
            _currentEpisode.value?.let { ep ->
                playEpisode(ep, _visuals.value, _currentPositionSeconds.value)
            }
        }
    }

    fun togglePlayPause() {
        if (_isPlaying.value) {
            pause()
        } else {
            resume()
        }
    }

    /**
     * Déplace la tête de lecture vers un horodatage précis en secondes et met à jour le visuel actif.
     */
    fun seekToSeconds(seconds: Int) {
        val clampedSec = seconds.coerceIn(0, _durationSeconds.value)
        _currentPositionSeconds.value = clampedSec
        _currentPositionMs.value = clampedSec * 1000L
        lastTickTimestampMs = System.currentTimeMillis()

        mediaPlayer?.let { player ->
            val rawDur = player.duration.coerceAtLeast(1)
            val targetMs = if (usesVirtualTimeline) {
                (clampedSec * 1000) % rawDur
            } else {
                (clampedSec * 1000).coerceIn(0, rawDur)
            }
            player.seekTo(targetMs)
        }

        calculateActiveVisual(clampedSec)
        if (_isPlaying.value) {
            syncTranscriptNarration(clampedSec, forceSpeak = true)
        } else {
            lastNarratedSegmentIndex = -1
            _activeSpokenCharIndex.value = null
        }
        saveCurrentProgress()
    }

    fun seekRelative(deltaSeconds: Int) {
        val newPos = (_currentPositionSeconds.value + deltaSeconds).coerceIn(0, _durationSeconds.value)
        seekToSeconds(newPos)
    }

    fun setSpeed(speed: Float) {
        _playbackSpeed.value = speed
        applySpeed(speed)
        if (_isPlaying.value && _ttsEnabled.value) {
            syncTranscriptNarration(_currentPositionSeconds.value, forceSpeak = true)
        }
    }

    private fun applySpeed(speed: Float) {
        textToSpeech?.setSpeechRate(speed)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            mediaPlayer?.let { player ->
                try {
                    val params = player.playbackParams ?: PlaybackParams()
                    params.speed = speed
                    player.playbackParams = params
                } catch (e: Exception) {
                    Log.w(TAG, "PlaybackParams speed adjust error", e)
                }
            }
        }
    }

    fun toggleTts() {
        val newState = !_ttsEnabled.value
        _ttsEnabled.value = newState
        updateBackgroundVolume()
        if (!newState) {
            textToSpeech?.stop()
            lastNarratedSegmentIndex = -1
            _activeSpokenCharIndex.value = null
        } else if (_isPlaying.value) {
            syncTranscriptNarration(_currentPositionSeconds.value, forceSpeak = true)
        }
    }

    private fun calculateActiveVisual(positionSeconds: Int) {
        val allVisuals = _visuals.value
        if (allVisuals.isEmpty()) {
            _isShowingCover.value = true
            _activeVisual.value = null
            return
        }

        val firstTimestamp = allVisuals.first().timestamp
        if (positionSeconds < firstTimestamp) {
            _isShowingCover.value = true
            _activeVisual.value = null
        } else {
            val active = allVisuals.filter { it.timestamp <= positionSeconds }.maxByOrNull { it.timestamp }
            if (active != null) {
                _isShowingCover.value = false
                _activeVisual.value = active
            }
        }
    }

    private fun syncTranscriptNarration(positionSeconds: Int, forceSpeak: Boolean = false) {
        if (transcriptSegments.isEmpty()) return

        val segIdx = transcriptSegments.indexOfFirst {
            positionSeconds >= it.startSeconds && positionSeconds < it.endSeconds
        }.let { idx ->
            if (idx >= 0) idx else transcriptSegments.indexOfLast { positionSeconds >= it.startSeconds }.coerceAtLeast(0)
        }

        if (_isRealAudioTrack.value) {
            _activeTranscriptIndex.value = segIdx
            _activeSpokenCharIndex.value = null
            return
        }

        if (!_ttsEnabled.value || !ttsReady || !_isPlaying.value) {
            return
        }

        if (forceSpeak || segIdx != lastNarratedSegmentIndex) {
            lastNarratedSegmentIndex = segIdx
            _activeTranscriptIndex.value = segIdx
            _activeSpokenCharIndex.value = 0
            val segment = transcriptSegments[segIdx]
            val params = Bundle()
            textToSpeech?.setSpeechRate(_playbackSpeed.value)
            textToSpeech?.speak(segment.text, TextToSpeech.QUEUE_FLUSH, params, "seg_$segIdx")
        }
    }

    private fun startProgressTracking() {
        progressJob?.cancel()
        lastTickTimestampMs = System.currentTimeMillis()
        progressJob = scope.launch {
            while (isActive && _isPlaying.value) {
                val now = System.currentTimeMillis()
                val deltaMs = (now - lastTickTimestampMs).coerceIn(0L, 500L)
                lastTickTimestampMs = now

                val maxMs = (_durationSeconds.value * 1000L).coerceAtLeast(1L)
                val updatedMs = if (usesVirtualTimeline) {
                    (_currentPositionMs.value + (deltaMs * _playbackSpeed.value).toLong()).coerceAtMost(maxMs)
                } else {
                    mediaPlayer?.let { player ->
                        if (player.isPlaying) player.currentPosition.toLong().coerceIn(0L, maxMs)
                        else _currentPositionMs.value
                    } ?: _currentPositionMs.value
                }

                val posSec = (updatedMs / 1000L).toInt().coerceAtMost(_durationSeconds.value)
                _currentPositionMs.value = updatedMs
                _currentPositionSeconds.value = posSec
                calculateActiveVisual(posSec)
                syncTranscriptNarration(posSec, forceSpeak = false)

                if (usesVirtualTimeline && updatedMs >= maxMs) {
                    completeEpisodePlayback()
                    break
                }

                _audioBands.value = buildCadenceBands(updatedMs)
                delay(85)
            }
        }
    }

    private fun buildCadenceBands(posMs: Long): List<Float> {
        val t = posMs / 1000.0
        val speechEnvelope = (0.55 + 0.45 * sin(t * 3.8) * sin(t * 1.4)).toFloat().coerceIn(0.2f, 1.0f)
        return List(BAND_COUNT) { idx ->
            val centerFactor = 1.0f - (kotlin.math.abs(idx - BAND_COUNT / 2f) / (BAND_COUNT / 2f)) * 0.45f
            val wave = (0.5 + 0.5 * sin(t * 7.5 + idx * 0.65)).toFloat()
            val harmonic = (0.5 + 0.5 * sin(t * 12.0 - idx * 0.4)).toFloat()
            (0.14f + speechEnvelope * centerFactor * (0.45f * wave + 0.35f * harmonic)).coerceIn(0.10f, 0.98f)
        }
    }

    private fun stopProgressTracking() {
        progressJob?.cancel()
        progressJob = null
    }

    /**
     * Persiste la position de lecture actuelle de l'épisode en cours vers la base Room.
     */
    fun saveCurrentProgress() {
        _currentEpisode.value?.let { ep ->
            val pos = _currentPositionSeconds.value
            onProgressUpdate(ep.id, pos)
        }
    }

    fun stop() {
        stopProgressTracking()
        textToSpeech?.stop()
        mediaPlayer?.let { player ->
            try {
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            } catch (e: Exception) {
                Log.w(TAG, "Error stopping player", e)
            }
        }
        mediaPlayer = null
        usesVirtualTimeline = false
        _isRealAudioTrack.value = false
        lastNarratedSegmentIndex = -1
        _activeTranscriptIndex.value = -1
        _activeSpokenCharIndex.value = null
        _isPlaying.value = false
        _audioBands.value = List(BAND_COUNT) { 0.08f }
    }

    fun release() {
        stop()
        try {
            textToSpeech?.shutdown()
            textToSpeech = null
        } catch (e: Exception) {
            Log.w(TAG, "Error shutting down TTS", e)
        }
    }
}
