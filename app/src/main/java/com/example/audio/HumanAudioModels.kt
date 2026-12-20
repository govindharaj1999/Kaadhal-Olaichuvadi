package com.example.audio

import java.util.Locale

enum class HumanAudioTrackType(
    val baseName: String,
    val stepRangeLabel: String
) {
    KURAL(
        baseName = "kural",
        stepRangeLabel = "படி 1–3"
    ),
    MEANING(
        baseName = "meaning",
        stepRangeLabel = "படி 5–6"
    ),
    LESSON(
        baseName = "lesson",
        stepRangeLabel = "படி 7"
    ),
    FULL(
        baseName = "full",
        stepRangeLabel = "படி 1–7"
    )
}

enum class HumanPlayMode {
    COMPLETE,
    KURAL_ONLY,
    MEANING_ONLY,
    LESSON_ONLY
}

enum class HumanPlaybackStatus {
    IDLE,
    PREPARING,
    PLAYING,
    PAUSED,
    UNAVAILABLE
}

enum class HumanAudioSource {
    BUNDLED_ASSET,
    OFFLINE_CACHE,
    REMOTE_URL,
    MISSING
}

data class PlannedAudioSegment(
    val trackType: HumanAudioTrackType,
    val naturalPauseAfterMs: Long
)

object HumanAudioPathLayout {
    const val ASSET_ROOT_DIR = "human_audio"
    const val CACHE_ROOT_DIR = "human_audio_cache"
    const val TOTAL_VERSES = 1330
    const val TOTAL_CHAPTERS = 133
    val SUPPORTED_EXTENSIONS = listOf("mp3", "aac", "m4a")

    fun resolveChapterNumber(chapterNumber: Int, kuralNumber: Int): Int {
        if (chapterNumber in 1..TOTAL_CHAPTERS) return chapterNumber
        return ((kuralNumber - 1).coerceIn(0, TOTAL_VERSES - 1) / 10) + 1
    }

    fun chapterFolder(chapterNumber: Int): String {
        val safeChapter = chapterNumber.coerceIn(1, TOTAL_CHAPTERS)
        return "chapter_%03d".format(Locale.US, safeChapter)
    }

    fun kuralFolder(kuralNumber: Int): String {
        val safeKural = kuralNumber.coerceIn(1, TOTAL_VERSES)
        return "kural_%04d".format(Locale.US, safeKural)
    }

    fun relativeVerseDir(
        chapterNumber: Int,
        kuralNumber: Int,
        collectionId: String = "original_kaadhal"
    ): String {
        val resolvedChapter = resolveChapterNumber(chapterNumber, kuralNumber)
        val safeCollection = if (collectionId == "thiruvalluvar") "thiruvalluvar" else "original_kaadhal"
        return "$safeCollection/${chapterFolder(resolvedChapter)}/${kuralFolder(kuralNumber)}"
    }

    fun candidateFileNames(trackType: HumanAudioTrackType): List<String> {
        return SUPPORTED_EXTENSIONS.map { ext -> "${trackType.baseName}.$ext" }
    }

    fun buildTrackPlan(
        mode: HumanPlayMode,
        hasFullMaster: Boolean
    ): List<PlannedAudioSegment> {
        return when (mode) {
            HumanPlayMode.COMPLETE -> {
                if (hasFullMaster) {
                    listOf(PlannedAudioSegment(HumanAudioTrackType.FULL, 0L))
                } else {
                    listOf(
                        PlannedAudioSegment(HumanAudioTrackType.KURAL, 900L),
                        PlannedAudioSegment(HumanAudioTrackType.MEANING, 700L),
                        PlannedAudioSegment(HumanAudioTrackType.LESSON, 0L)
                    )
                }
            }
            HumanPlayMode.KURAL_ONLY -> listOf(PlannedAudioSegment(HumanAudioTrackType.KURAL, 0L))
            HumanPlayMode.MEANING_ONLY -> listOf(PlannedAudioSegment(HumanAudioTrackType.MEANING, 0L))
            HumanPlayMode.LESSON_ONLY -> listOf(PlannedAudioSegment(HumanAudioTrackType.LESSON, 0L))
        }
    }
}

data class HumanTrackAvailability(
    val trackType: HumanAudioTrackType,
    val source: HumanAudioSource = HumanAudioSource.MISSING,
    val assetPath: String? = null,
    val cachedFilePath: String? = null,
    val remoteUrl: String? = null,
    val format: String? = null,
    val sizeBytes: Long = 0L
) {
    val isPlayable: Boolean
        get() = source != HumanAudioSource.MISSING

    val isAvailableOffline: Boolean
        get() = source == HumanAudioSource.BUNDLED_ASSET || source == HumanAudioSource.OFFLINE_CACHE
}

data class KuralHumanAudioStatus(
    val collectionId: String = "original_kaadhal",
    val chapterNumber: Int,
    val kuralNumber: Int,
    val relativePath: String,
    val tracks: Map<HumanAudioTrackType, HumanTrackAvailability>
) {
    fun track(type: HumanAudioTrackType): HumanTrackAvailability {
        return tracks[type] ?: HumanTrackAvailability(trackType = type)
    }

    val hasFullMaster: Boolean
        get() = track(HumanAudioTrackType.FULL).isPlayable

    val hasAnyPlayable: Boolean
        get() = tracks.values.any { it.isPlayable }

    val hasAllSegmentedTracks: Boolean
        get() = track(HumanAudioTrackType.KURAL).isPlayable &&
            track(HumanAudioTrackType.MEANING).isPlayable &&
            track(HumanAudioTrackType.LESSON).isPlayable

    val hasAnyOfflineAudio: Boolean
        get() = tracks.values.any { it.isAvailableOffline }

    val hasOfflineCacheFiles: Boolean
        get() = tracks.values.any { it.source == HumanAudioSource.OFFLINE_CACHE }

    val hasAnyRemoteDownloadable: Boolean
        get() = tracks.values.any { !it.remoteUrl.isNullOrBlank() && !it.isAvailableOffline }

    val offlineTrackCount: Int
        get() = listOf(
            HumanAudioTrackType.KURAL,
            HumanAudioTrackType.MEANING,
            HumanAudioTrackType.LESSON
        ).count { track(it).isAvailableOffline }.let { count ->
            if (count == 0 && track(HumanAudioTrackType.FULL).isAvailableOffline) 3 else count
        }

    fun missingTracksFor(mode: HumanPlayMode): List<HumanAudioTrackType> {
        val fullAvailable = hasFullMaster
        if (mode == HumanPlayMode.COMPLETE && fullAvailable) {
            return emptyList()
        }
        return HumanAudioPathLayout.buildTrackPlan(mode, hasFullMaster = false)
            .map { it.trackType }
            .filter { !track(it).isPlayable }
    }

    fun hasPlayableFor(mode: HumanPlayMode): Boolean {
        return when (mode) {
            HumanPlayMode.COMPLETE -> hasFullMaster ||
                track(HumanAudioTrackType.KURAL).isPlayable ||
                track(HumanAudioTrackType.MEANING).isPlayable ||
                track(HumanAudioTrackType.LESSON).isPlayable
            HumanPlayMode.KURAL_ONLY -> track(HumanAudioTrackType.KURAL).isPlayable
            HumanPlayMode.MEANING_ONLY -> track(HumanAudioTrackType.MEANING).isPlayable
            HumanPlayMode.LESSON_ONLY -> track(HumanAudioTrackType.LESSON).isPlayable
        }
    }
}

data class HumanAudioState(
    val activeCollectionId: String? = null,
    val activeKuralNumber: Int? = null,
    val activeChapterNumber: Int? = null,
    val activeMode: HumanPlayMode? = null,
    val activeTrackType: HumanAudioTrackType? = null,
    val playbackStatus: HumanPlaybackStatus = HumanPlaybackStatus.IDLE,
    val isNaturalPause: Boolean = false,
    val progress: Float = 0f,
    val currentPositionMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val catalogAvailableVerses: Int = 0,
    val catalogTotalVerses: Int = HumanAudioPathLayout.TOTAL_VERSES,
    val kuralAudioStatus: KuralHumanAudioStatus? = null,
    val statusMessage: String? = null
)
