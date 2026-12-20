package com.example

import com.example.audio.HumanAudioManifestParser
import com.example.audio.HumanAudioPathLayout
import com.example.audio.HumanAudioSource
import com.example.audio.HumanAudioTrackType
import com.example.audio.HumanPlayMode
import com.example.audio.HumanTrackAvailability
import com.example.audio.KuralHumanAudioStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HumanAudioUnitTest {

    @Test
    fun all1330KuralsMapUniquelyByCollectionChapterAndVerseFolder() {
        val origUniqueDirs = HashSet<String>(1330)
        val tvUniqueDirs = HashSet<String>(1330)
        for (kuralNum in 1..1330) {
            val expectedChapter = ((kuralNum - 1) / 10) + 1
            origUniqueDirs.add(HumanAudioPathLayout.relativeVerseDir(expectedChapter, kuralNum, "original_kaadhal"))
            tvUniqueDirs.add(HumanAudioPathLayout.relativeVerseDir(expectedChapter, kuralNum, "thiruvalluvar"))
        }
        assertEquals(1330, origUniqueDirs.size)
        assertEquals(1330, tvUniqueDirs.size)
        assertTrue((origUniqueDirs intersect tvUniqueDirs).isEmpty())

        assertEquals("original_kaadhal/chapter_001/kural_0001", HumanAudioPathLayout.relativeVerseDir(1, 1, "original_kaadhal"))
        assertEquals("thiruvalluvar/chapter_110/kural_1091", HumanAudioPathLayout.relativeVerseDir(110, 1091, "thiruvalluvar"))
        assertEquals("original_kaadhal/chapter_133/kural_1330", HumanAudioPathLayout.relativeVerseDir(133, 1330, "original_kaadhal"))
        // Fallback chapter resolution when chapterNumber == 0
        assertEquals("thiruvalluvar/chapter_110/kural_1091", HumanAudioPathLayout.relativeVerseDir(0, 1091, "thiruvalluvar"))
    }

    @Test
    fun supportedFormatsIncludeMp3AacM4a() {
        val kuralCandidates = HumanAudioPathLayout.candidateFileNames(HumanAudioTrackType.KURAL)
        assertEquals(listOf("kural.mp3", "kural.aac", "kural.m4a"), kuralCandidates)
        val meaningCandidates = HumanAudioPathLayout.candidateFileNames(HumanAudioTrackType.MEANING)
        assertEquals(listOf("meaning.mp3", "meaning.aac", "meaning.m4a"), meaningCandidates)
        val lessonCandidates = HumanAudioPathLayout.candidateFileNames(HumanAudioTrackType.LESSON)
        assertEquals(listOf("lesson.mp3", "lesson.aac", "lesson.m4a"), lessonCandidates)
        val fullCandidates = HumanAudioPathLayout.candidateFileNames(HumanAudioTrackType.FULL)
        assertEquals(listOf("full.mp3", "full.aac", "full.m4a"), fullCandidates)
    }

    @Test
    fun completeTrackPlanHasNaturalPausesBetweenFemaleRecitationAndMaleExplanation() {
        val segmented = HumanAudioPathLayout.buildTrackPlan(
            mode = HumanPlayMode.COMPLETE,
            hasFullMaster = false
        )
        assertEquals(3, segmented.size)
        assertEquals(HumanAudioTrackType.KURAL, segmented[0].trackType)
        assertTrue(segmented[0].naturalPauseAfterMs >= 800L)
        assertEquals(HumanAudioTrackType.MEANING, segmented[1].trackType)
        assertTrue(segmented[1].naturalPauseAfterMs >= 600L)
        assertEquals(HumanAudioTrackType.LESSON, segmented[2].trackType)
        assertEquals(0L, segmented[2].naturalPauseAfterMs)

        val mastered = HumanAudioPathLayout.buildTrackPlan(
            mode = HumanPlayMode.COMPLETE,
            hasFullMaster = true
        )
        assertEquals(1, mastered.size)
        assertEquals(HumanAudioTrackType.FULL, mastered[0].trackType)
    }

    @Test
    fun individualPlayModesSelectOnlyRequestedTrack() {
        val kural = HumanAudioPathLayout.buildTrackPlan(HumanPlayMode.KURAL_ONLY, hasFullMaster = true)
        assertEquals(listOf(HumanAudioTrackType.KURAL), kural.map { it.trackType })

        val meaning = HumanAudioPathLayout.buildTrackPlan(HumanPlayMode.MEANING_ONLY, hasFullMaster = true)
        assertEquals(listOf(HumanAudioTrackType.MEANING), meaning.map { it.trackType })

        val lesson = HumanAudioPathLayout.buildTrackPlan(HumanPlayMode.LESSON_ONLY, hasFullMaster = true)
        assertEquals(listOf(HumanAudioTrackType.LESSON), lesson.map { it.trackType })
    }

    @Test
    fun missingRecordingsReportHonestUnavailableStatus() {
        val missingMap = HumanAudioTrackType.entries.associateWith { type ->
            HumanTrackAvailability(trackType = type, source = HumanAudioSource.MISSING)
        }
        val status = KuralHumanAudioStatus(
            collectionId = "thiruvalluvar",
            chapterNumber = 110,
            kuralNumber = 1091,
            relativePath = "thiruvalluvar/chapter_110/kural_1091",
            tracks = missingMap
        )
        assertFalse(status.hasAnyPlayable)
        assertFalse(status.hasAnyOfflineAudio)
        assertFalse(status.hasPlayableFor(HumanPlayMode.COMPLETE))
        assertEquals(
            listOf(HumanAudioTrackType.KURAL, HumanAudioTrackType.MEANING, HumanAudioTrackType.LESSON),
            status.missingTracksFor(HumanPlayMode.COMPLETE)
        )
    }

    @Test
    fun bundledManifestAssetHonestlyReportsZeroPreBundledRecordings() {
        val manifestFile = listOf(
            File("src/main/assets/human_audio/manifest.json"),
            File("app/src/main/assets/human_audio/manifest.json")
        ).first { it.exists() }
        val catalog = HumanAudioManifestParser.parse(manifestFile.readText(Charsets.UTF_8))
        assertEquals(1330, catalog.totalVerses)
        assertEquals(0, catalog.bundledVerseCount)
        assertEquals(0, catalog.recordingsByKural.size)
        assertNull(catalog.resolveRemoteUrl(1, 1, HumanAudioTrackType.KURAL))
    }

    @Test
    fun manifestParserResolvesExplicitAndBaseUrlsForRecordedEntries() {
        val populatedManifest = """
            {
              "schemaVersion": 1,
              "totalVerses": 1330,
              "remoteBaseUrl": "https://cdn.example.org/thirukkural-audio/",
              "recordings": [
                {
                  "chapterNumber": 110,
                  "kuralNumber": 1091,
                  "tracks": {
                    "kural": { "format": "mp3" },
                    "meaning": { "format": "aac", "url": "https://cdn.example.org/custom/1091_meaning.aac" },
                    "lesson": { "format": "m4a" }
                  }
                }
              ]
            }
        """.trimIndent()
        val populated = HumanAudioManifestParser.parse(populatedManifest)
        assertEquals(1, populated.recordingsByKural.size)
        assertEquals(
            "https://cdn.example.org/thirukkural-audio/thiruvalluvar/chapter_110/kural_1091/kural.mp3" to "mp3",
            populated.resolveRemoteUrl(110, 1091, HumanAudioTrackType.KURAL, "thiruvalluvar")
        )
        assertEquals(
            "https://cdn.example.org/custom/1091_meaning.aac" to "aac",
            populated.resolveRemoteUrl(110, 1091, HumanAudioTrackType.MEANING, "thiruvalluvar")
        )
        assertEquals(
            "https://cdn.example.org/thirukkural-audio/thiruvalluvar/chapter_110/kural_1091/lesson.m4a" to "m4a",
            populated.resolveRemoteUrl(110, 1091, HumanAudioTrackType.LESSON, "thiruvalluvar")
        )
    }

    @Test
    fun noSyntheticTextToSpeechUsageRemainsInAppMainSource() {
        val mainDir = listOf(
            File("src/main"),
            File("app/src/main")
        ).first { it.exists() && it.isDirectory }
        val offenders = mainDir.walkTopDown()
            .filter { it.isFile && (it.extension == "kt" || it.extension == "xml") }
            .filter { file ->
                val text = file.readText(Charsets.UTF_8)
                text.contains("android.speech.tts") || text.contains("TextToSpeech")
            }
            .map { it.path }
            .toList()
        assertTrue("Unexpected TTS references: $offenders", offenders.isEmpty())
    }
}
