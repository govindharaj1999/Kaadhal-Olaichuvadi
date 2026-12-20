package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class HumanAudioPlayerController(
    context: Context,
    private val repository: HumanAudioRepository
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(HumanAudioState())
    val state: StateFlow<HumanAudioState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var progressTickerJob: Job? = null
    private var pauseTransitionJob: Job? = null
    private var playbackJob: Job? = null

    private var playbackGeneration: Long = 0L
    private var currentQueue: List<PlannedAudioSegment> = emptyList()
    private var currentSegmentIndex: Int = 0
    private var pausedDuringNaturalBreak: Boolean = false
    private var activeCollection: String = "original_kaadhal"
    private var activeChapter: Int = 1
    private var activeKural: Int = 1
    private var activeMode: HumanPlayMode = HumanPlayMode.COMPLETE
    private var desiredSpeed: Float = 1.0f

    fun inspectKural(collectionId: String, chapterNumber: Int, kuralNumber: Int) {
        scope.launch {
            val status = repository.getKuralAudioStatus(collectionId, chapterNumber, kuralNumber)
            val totalAvailable = repository.countTotalAvailableVerses(collectionId)
            _state.update { current ->
                val isDifferentKural = current.activeCollectionId != collectionId ||
                    current.activeKuralNumber != kuralNumber
                val resetUnavailable = isDifferentKural &&
                    current.playbackStatus == HumanPlaybackStatus.UNAVAILABLE
                current.copy(
                    kuralAudioStatus = status,
                    catalogAvailableVerses = totalAvailable,
                    playbackStatus = if (resetUnavailable) HumanPlaybackStatus.IDLE else current.playbackStatus,
                    statusMessage = if (resetUnavailable) null else current.statusMessage
                )
            }
        }
    }

    fun applyPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 1.25f)
        desiredSpeed = clamped
        _state.update { it.copy(playbackSpeed = clamped) }
        val player = mediaPlayer ?: return
        if (_state.value.playbackStatus == HumanPlaybackStatus.PLAYING) {
            applySpeedToPlayer(player, clamped)
        }
    }

    fun togglePrimaryPlayPause(collectionId: String, chapterNumber: Int, kuralNumber: Int) {
        val current = _state.value
        if (current.activeCollectionId == collectionId &&
            current.activeKuralNumber == kuralNumber &&
            current.activeMode == HumanPlayMode.COMPLETE
        ) {
            when (current.playbackStatus) {
                HumanPlaybackStatus.PLAYING, HumanPlaybackStatus.PREPARING -> {
                    pause()
                    return
                }
                HumanPlaybackStatus.PAUSED -> {
                    resume()
                    return
                }
                HumanPlaybackStatus.IDLE, HumanPlaybackStatus.UNAVAILABLE -> Unit
            }
        }
        playMode(collectionId, chapterNumber, kuralNumber, HumanPlayMode.COMPLETE)
    }

    fun playComplete(collectionId: String, chapterNumber: Int, kuralNumber: Int) {
        playMode(collectionId, chapterNumber, kuralNumber, HumanPlayMode.COMPLETE)
    }

    fun playKuralOnly(collectionId: String, chapterNumber: Int, kuralNumber: Int) {
        playMode(collectionId, chapterNumber, kuralNumber, HumanPlayMode.KURAL_ONLY)
    }

    fun playMeaningOnly(collectionId: String, chapterNumber: Int, kuralNumber: Int) {
        playMode(collectionId, chapterNumber, kuralNumber, HumanPlayMode.MEANING_ONLY)
    }

    fun playLessonOnly(collectionId: String, chapterNumber: Int, kuralNumber: Int) {
        playMode(collectionId, chapterNumber, kuralNumber, HumanPlayMode.LESSON_ONLY)
    }

    fun replay(collectionId: String, chapterNumber: Int, kuralNumber: Int) {
        val targetMode = if (_state.value.activeCollectionId == collectionId &&
            _state.value.activeKuralNumber == kuralNumber
        ) {
            _state.value.activeMode ?: HumanPlayMode.COMPLETE
        } else {
            HumanPlayMode.COMPLETE
        }
        playMode(collectionId, chapterNumber, kuralNumber, targetMode)
    }

    fun pause() {
        val current = _state.value
        if (current.playbackStatus != HumanPlaybackStatus.PLAYING &&
            current.playbackStatus != HumanPlaybackStatus.PREPARING
        ) {
            return
        }

        progressTickerJob?.cancel()
        progressTickerJob = null

        if (current.isNaturalPause) {
            pauseTransitionJob?.cancel()
            pauseTransitionJob = null
            pausedDuringNaturalBreak = true
            _state.update {
                it.copy(
                    playbackStatus = HumanPlaybackStatus.PAUSED,
                    isNaturalPause = false
                )
            }
            return
        }

        val player = mediaPlayer
        if (player != null) {
            try {
                if (player.isPlaying) {
                    player.pause()
                }
            } catch (_: IllegalStateException) {
            }
        }
        _state.update {
            it.copy(playbackStatus = HumanPlaybackStatus.PAUSED)
        }
    }

    fun resume() {
        if (_state.value.playbackStatus != HumanPlaybackStatus.PAUSED) return

        if (pausedDuringNaturalBreak) {
            pausedDuringNaturalBreak = false
            val nextIndex = currentSegmentIndex + 1
            if (nextIndex < currentQueue.size) {
                startSegment(nextIndex, playbackGeneration)
            } else {
                completePlayback()
            }
            return
        }

        val player = mediaPlayer
        if (player != null) {
            try {
                applySpeedToPlayer(player, desiredSpeed)
                player.start()
                _state.update {
                    it.copy(playbackStatus = HumanPlaybackStatus.PLAYING)
                }
                startProgressTicker(playbackGeneration)
                return
            } catch (_: IllegalStateException) {
            }
        }
        playMode(activeCollection, activeChapter, activeKural, activeMode)
    }

    fun stop() {
        playbackGeneration++
        playbackJob?.cancel()
        playbackJob = null
        pauseTransitionJob?.cancel()
        pauseTransitionJob = null
        progressTickerJob?.cancel()
        progressTickerJob = null
        pausedDuringNaturalBreak = false
        currentQueue = emptyList()
        currentSegmentIndex = 0
        releaseMediaPlayer()

        _state.update {
            it.copy(
                activeMode = null,
                activeTrackType = null,
                playbackStatus = HumanPlaybackStatus.IDLE,
                isNaturalPause = false,
                progress = 0f,
                currentPositionMs = 0L,
                totalDurationMs = 0L,
                statusMessage = null
            )
        }
    }

    fun downloadForOffline(collectionId: String, chapterNumber: Int, kuralNumber: Int) {
        if (_state.value.isDownloading) return
        scope.launch {
            _state.update {
                it.copy(
                    isDownloading = true,
                    downloadProgress = 0f,
                    statusMessage = null
                )
            }
            val result = repository.downloadKuralForOffline(collectionId, chapterNumber, kuralNumber) { fraction ->
                _state.update { it.copy(downloadProgress = fraction) }
            }
            val updatedStatus = repository.getKuralAudioStatus(collectionId, chapterNumber, kuralNumber)
            val totalAvailable = repository.countTotalAvailableVerses(collectionId)
            _state.update {
                it.copy(
                    isDownloading = false,
                    downloadProgress = if (result.isSuccess) 1f else 0f,
                    kuralAudioStatus = updatedStatus,
                    catalogAvailableVerses = totalAvailable,
                    playbackStatus = if (result.isSuccess && it.playbackStatus == HumanPlaybackStatus.UNAVAILABLE) {
                        HumanPlaybackStatus.IDLE
                    } else {
                        it.playbackStatus
                    },
                    statusMessage = if (result.isSuccess) {
                        "இணையமின்றி கேட்க மனிதக் குரல் பதிவுகள் சேமிக்கப்பட்டன."
                    } else {
                        result.exceptionOrNull()?.message
                            ?: "மனிதக் குரல் பதிவுகள் பதிவிறக்க முடியவில்லை."
                    }
                )
            }
        }
    }

    fun importTrackFromUri(
        collectionId: String,
        chapterNumber: Int,
        kuralNumber: Int,
        trackType: HumanAudioTrackType,
        uri: Uri,
        displayName: String?
    ) {
        scope.launch {
            val result = repository.importLocalAudioTrack(
                collectionId = collectionId,
                chapterNumber = chapterNumber,
                kuralNumber = kuralNumber,
                trackType = trackType,
                contentUri = uri,
                displayName = displayName
            )
            val updatedStatus = repository.getKuralAudioStatus(collectionId, chapterNumber, kuralNumber)
            val totalAvailable = repository.countTotalAvailableVerses(collectionId)
            _state.update {
                it.copy(
                    kuralAudioStatus = updatedStatus,
                    catalogAvailableVerses = totalAvailable,
                    playbackStatus = if (result.isSuccess && it.playbackStatus == HumanPlaybackStatus.UNAVAILABLE) {
                        HumanPlaybackStatus.IDLE
                    } else {
                        it.playbackStatus
                    },
                    statusMessage = if (result.isSuccess) {
                        "மனிதக் குரல் ஒலிப்பதிவு (${trackType.baseName}) சேர்க்கப்பட்டது."
                    } else {
                        result.exceptionOrNull()?.message
                            ?: "ஒலிப்பதிவு கோப்பைச் சேர்க்க முடியவில்லை."
                    }
                )
            }
        }
    }

    fun deleteOfflineCache(collectionId: String, chapterNumber: Int, kuralNumber: Int) {
        scope.launch {
            if (_state.value.activeCollectionId == collectionId &&
                _state.value.activeKuralNumber == kuralNumber &&
                _state.value.playbackStatus != HumanPlaybackStatus.IDLE
            ) {
                stop()
            }
            val deleted = repository.deleteOfflineCacheForKural(collectionId, chapterNumber, kuralNumber)
            val updatedStatus = repository.getKuralAudioStatus(collectionId, chapterNumber, kuralNumber)
            val totalAvailable = repository.countTotalAvailableVerses(collectionId)
            _state.update {
                it.copy(
                    kuralAudioStatus = updatedStatus,
                    catalogAvailableVerses = totalAvailable,
                    statusMessage = if (deleted) {
                        "சேமிக்கப்பட்ட ஆஃப்லைன் ஒலிப்பதிவுகள் நீக்கப்பட்டன."
                    } else {
                        null
                    }
                )
            }
        }
    }

    fun release() {
        stop()
        scope.cancel()
    }

    private fun playMode(
        collectionId: String,
        chapterNumber: Int,
        kuralNumber: Int,
        mode: HumanPlayMode
    ) {
        stop()
        val generation = ++playbackGeneration
        val resolvedChapter = HumanAudioPathLayout.resolveChapterNumber(chapterNumber, kuralNumber)
        activeCollection = collectionId
        activeChapter = resolvedChapter
        activeKural = kuralNumber
        activeMode = mode

        playbackJob = scope.launch {
            val status = repository.getKuralAudioStatus(collectionId, resolvedChapter, kuralNumber)
            val totalAvailable = repository.countTotalAvailableVerses(collectionId)
            if (generation != playbackGeneration) return@launch

            val rawPlan = HumanAudioPathLayout.buildTrackPlan(
                mode = mode,
                hasFullMaster = status.hasFullMaster
            )
            val availablePlan = rawPlan.filter { segment ->
                status.track(segment.trackType).isPlayable
            }

            if (availablePlan.isEmpty()) {
                val trackLabel = when (mode) {
                    HumanPlayMode.COMPLETE -> "முழு மனிதக் குரல் ஒலிப்பதிவு"
                    HumanPlayMode.KURAL_ONLY -> "திருக்குறள் பெண் குரல் ஒலிப்பதிவு"
                    HumanPlayMode.MEANING_ONLY -> "பொருள் விளக்க ஆண் குரல் ஒலிப்பதிவு"
                    HumanPlayMode.LESSON_ONLY -> "வாழ்வியல் நெறி ஆண் குரல் ஒலிப்பதிவு"
                }
                _state.update {
                    it.copy(
                        activeCollectionId = collectionId,
                        activeKuralNumber = kuralNumber,
                        activeChapterNumber = resolvedChapter,
                        activeMode = mode,
                        activeTrackType = null,
                        playbackStatus = HumanPlaybackStatus.UNAVAILABLE,
                        isNaturalPause = false,
                        progress = 0f,
                        currentPositionMs = 0L,
                        totalDurationMs = 0L,
                        kuralAudioStatus = status,
                        catalogAvailableVerses = totalAvailable,
                        statusMessage = "குறள் $kuralNumber ($trackLabel) க்கான மனிதக் குரல் ஒலிப்பதிவு இன்னும் சேர்க்கப்படவில்லை. செயற்கை கணினி குரல் பயன்படுத்தப்படாது."
                    )
                }
                return@launch
            }

            currentQueue = availablePlan
            currentSegmentIndex = 0
            _state.update {
                it.copy(
                    activeCollectionId = collectionId,
                    activeKuralNumber = kuralNumber,
                    activeChapterNumber = resolvedChapter,
                    activeMode = mode,
                    kuralAudioStatus = status,
                    catalogAvailableVerses = totalAvailable,
                    statusMessage = null
                )
            }
            startSegment(0, generation)
        }
    }

    private fun startSegment(index: Int, generation: Long) {
        if (generation != playbackGeneration) return
        val segment = currentQueue.getOrNull(index) ?: run {
            completePlayback()
            return
        }
        currentSegmentIndex = index
        pausedDuringNaturalBreak = false

        _state.update {
            it.copy(
                activeTrackType = segment.trackType,
                playbackStatus = HumanPlaybackStatus.PREPARING,
                isNaturalPause = false,
                currentPositionMs = 0L,
                totalDurationMs = 0L
            )
        }

        scope.launch {
            val target = repository.resolvePlayableTarget(
                collectionId = activeCollection,
                chapterNumber = activeChapter,
                kuralNumber = activeKural,
                trackType = segment.trackType
            )
            if (generation != playbackGeneration) return@launch
            if (target == null) {
                advanceAfterSegment(segment, generation)
                return@launch
            }

            prepareAndPlayTarget(target, segment, generation)
        }
    }

    private fun prepareAndPlayTarget(
        target: PlayableMediaTarget,
        segment: PlannedAudioSegment,
        generation: Long
    ) {
        releaseMediaPlayer()
        val player = MediaPlayer()
        mediaPlayer = player

        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )

            when (target) {
                is PlayableMediaTarget.LocalFile -> player.setDataSource(target.file.absolutePath)
                is PlayableMediaTarget.BundledAsset -> {
                    appContext.assets.openFd(target.assetPath).use { afd ->
                        player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    }
                }
                is PlayableMediaTarget.RemoteStream -> player.setDataSource(target.url)
            }

            player.setOnPreparedListener { mp ->
                if (generation != playbackGeneration || mp !== mediaPlayer) return@setOnPreparedListener
                val duration = runCatching { mp.duration.toLong().coerceAtLeast(0L) }.getOrDefault(0L)
                applySpeedToPlayer(mp, desiredSpeed)
                mp.start()
                _state.update {
                    it.copy(
                        playbackStatus = HumanPlaybackStatus.PLAYING,
                        isNaturalPause = false,
                        totalDurationMs = duration,
                        currentPositionMs = 0L
                    )
                }
                startProgressTicker(generation)
            }

            player.setOnCompletionListener { mp ->
                if (generation != playbackGeneration || mp !== mediaPlayer) return@setOnCompletionListener
                progressTickerJob?.cancel()
                progressTickerJob = null
                advanceAfterSegment(segment, generation)
            }

            player.setOnErrorListener { mp, _, _ ->
                if (generation != playbackGeneration || mp !== mediaPlayer) return@setOnErrorListener true
                progressTickerJob?.cancel()
                progressTickerJob = null
                releaseMediaPlayer()
                _state.update {
                    it.copy(
                        playbackStatus = HumanPlaybackStatus.UNAVAILABLE,
                        isNaturalPause = false,
                        statusMessage = "இந்த மனிதக் குரல் ஒலிக்கோப்பை இயக்க முடியவில்லை."
                    )
                }
                true
            }

            player.prepareAsync()
        } catch (_: Exception) {
            releaseMediaPlayer()
            _state.update {
                it.copy(
                    playbackStatus = HumanPlaybackStatus.UNAVAILABLE,
                    isNaturalPause = false,
                    statusMessage = "இந்த மனிதக் குரல் ஒலிக்கோப்பைத் திறக்க முடியவில்லை."
                )
            }
        }
    }

    private fun advanceAfterSegment(segment: PlannedAudioSegment, generation: Long) {
        if (generation != playbackGeneration) return
        val nextIndex = currentSegmentIndex + 1
        if (nextIndex >= currentQueue.size) {
            completePlayback()
            return
        }

        if (segment.naturalPauseAfterMs > 0L) {
            pauseTransitionJob?.cancel()
            pauseTransitionJob = scope.launch {
                _state.update {
                    it.copy(
                        isNaturalPause = true,
                        progress = nextIndex.toFloat() / currentQueue.size.toFloat()
                    )
                }
                delay(segment.naturalPauseAfterMs)
                if (generation == playbackGeneration &&
                    _state.value.playbackStatus == HumanPlaybackStatus.PLAYING
                ) {
                    startSegment(nextIndex, generation)
                }
            }
        } else {
            startSegment(nextIndex, generation)
        }
    }

    private fun completePlayback() {
        progressTickerJob?.cancel()
        progressTickerJob = null
        pauseTransitionJob?.cancel()
        pauseTransitionJob = null
        pausedDuringNaturalBreak = false
        releaseMediaPlayer()
        _state.update {
            it.copy(
                activeTrackType = null,
                playbackStatus = HumanPlaybackStatus.IDLE,
                isNaturalPause = false,
                progress = 1f,
                currentPositionMs = it.totalDurationMs
            )
        }
    }

    private fun startProgressTicker(generation: Long) {
        progressTickerJob?.cancel()
        progressTickerJob = scope.launch {
            while (isActive && generation == playbackGeneration) {
                val player = mediaPlayer
                if (player != null && _state.value.playbackStatus == HumanPlaybackStatus.PLAYING) {
                    val pos = runCatching { player.currentPosition.toLong().coerceAtLeast(0L) }.getOrDefault(0L)
                    val dur = runCatching { player.duration.toLong().coerceAtLeast(0L) }.getOrDefault(0L)
                    val segFraction = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
                    val queueSize = currentQueue.size.coerceAtLeast(1)
                    val overall = ((currentSegmentIndex + segFraction) / queueSize.toFloat()).coerceIn(0f, 1f)
                    _state.update {
                        it.copy(
                            currentPositionMs = pos,
                            totalDurationMs = dur,
                            progress = overall
                        )
                    }
                }
                delay(60L)
            }
        }
    }

    private fun applySpeedToPlayer(player: MediaPlayer, speed: Float) {
        try {
            val currentParams = player.playbackParams ?: PlaybackParams()
            player.playbackParams = currentParams.setSpeed(speed)
        } catch (_: Exception) {
        }
    }

    private fun releaseMediaPlayer() {
        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            try {
                player.setOnPreparedListener(null)
                player.setOnCompletionListener(null)
                player.setOnErrorListener(null)
                player.reset()
                player.release()
            } catch (_: Exception) {
            }
        }
    }
}
