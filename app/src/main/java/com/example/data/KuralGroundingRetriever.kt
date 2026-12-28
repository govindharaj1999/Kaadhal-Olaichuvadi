package com.example.data

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class GroundingResult(
    val matches: List<KuralEntity>,
    val primaryKural: KuralEntity?,
    val formattedContext: String
) {
    companion object {
        val EMPTY = GroundingResult(
            matches = emptyList(),
            primaryKural = null,
            formattedContext = ""
        )
    }
}

/**
 * Grounds Ask Kaadhal AI responses in both authentic local asset collections:
 * - app/src/main/assets/original_kaadhal_1330.json (காதல் திருக்குறள் by Govindharaj)
 * - app/src/main/assets/thirukkural_1330.json (திருவள்ளுவர் திருக்குறள்)
 *
 * Read-only: never modifies bundled assets.
 */
class KuralGroundingRetriever(
    private val context: Context? = null,
    preloadedOriginal: List<KuralEntity>? = null,
    preloadedThiruvalluvar: List<KuralEntity>? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val lock = Any()

    @Volatile
    private var originalKurals: List<KuralEntity>? = preloadedOriginal

    @Volatile
    private var thiruvalluvarKurals: List<KuralEntity>? = preloadedThiruvalluvar

    suspend fun retrieveRelevant(
        query: String,
        maxMatches: Int = 5
    ): GroundingResult = withContext(ioDispatcher) {
        ensureLoaded()
        retrieveFromLoaded(query, maxMatches)
    }

    internal fun retrieveFromLoaded(
        query: String,
        maxMatches: Int = 5
    ): GroundingResult {
        val orig = originalKurals.orEmpty()
        val tv = thiruvalluvarKurals.orEmpty()
        if (orig.isEmpty() && tv.isEmpty()) return GroundingResult.EMPTY

        val normalized = query.trim().lowercase()
        val explicitNumbers = extractExplicitNumbers(normalized)
        val prefersOriginal = ORIGINAL_COLLECTION_HINTS.any { it in normalized }
        val prefersClassic = CLASSIC_COLLECTION_HINTS.any { it in normalized }

        val ranked = mutableListOf<Pair<KuralEntity, Int>>()
        val expandedTerms = expandTopicKeywords(normalized)
        val tokens = tokenize(normalized)

        fun scoreCollection(items: List<KuralEntity>, isOriginal: Boolean) {
            val collectionBonus = when {
                prefersOriginal && isOriginal && !prefersClassic -> 25
                prefersClassic && !isOriginal && !prefersOriginal -> 25
                else -> 0
            }
            for (kural in items) {
                var score = 0
                if (kural.kuralNumber in explicitNumbers) {
                    score += 500 + collectionBonus
                }

                val searchable = buildSearchableText(kural)
                for (token in tokens) {
                    if (token.length >= 2 && searchable.contains(token)) {
                        score += when {
                            kural.chapterName.lowercase().contains(token) -> 18
                            kural.line1.lowercase().contains(token) ||
                                kural.line2.lowercase().contains(token) -> 14
                            kural.meaning.lowercase().contains(token) -> 10
                            kural.lifeLesson.lowercase().contains(token) -> 9
                            else -> 5
                        }
                    }
                }
                for (expanded in expandedTerms) {
                    if (searchable.contains(expanded)) {
                        score += when {
                            kural.sectionId.lowercase().contains(expanded) -> 16
                            kural.chapterName.lowercase().contains(expanded) -> 14
                            kural.meaning.lowercase().contains(expanded) -> 9
                            else -> 6
                        }
                    }
                }

                if (score > 0) {
                    ranked.add(kural to (score + collectionBonus))
                }
            }
        }

        scoreCollection(orig, isOriginal = true)
        scoreCollection(tv, isOriginal = false)

        val selected = if (ranked.isNotEmpty()) {
            val sorted = ranked.sortedByDescending { it.second }
            if (explicitNumbers.isNotEmpty() || (prefersOriginal xor prefersClassic)) {
                sorted.take(maxMatches).map { it.first }
            } else {
                // Keep both collections represented whenever both have relevant matches
                val topOrig = sorted.filter { it.first.collection == KuralCollection.ORIGINAL_KAADHAL }
                    .take((maxMatches + 1) / 2)
                val topTv = sorted.filter { it.first.collection == KuralCollection.THIRUVALLUVAR }
                    .take((maxMatches + 1) / 2)
                (topOrig + topTv)
                    .sortedByDescending { it.second }
                    .distinctBy { it.first.uid }
                    .take(maxMatches)
                    .map { it.first }
            }
        } else {
            // Balanced fallback pair for open-ended emotional or photo prompts
            buildList {
                orig.firstOrNull()?.let(::add)
                tv.firstOrNull { it.kuralNumber == 1081 }?.let(::add)
                    ?: tv.firstOrNull()?.let(::add)
            }
        }

        if (selected.isEmpty()) return GroundingResult.EMPTY

        val formatted = buildString {
            appendLine("VERIFIED LOCAL KURALS (use ONLY these exact Tamil couplets when quoting them; always state collection name and Kural number):")
            selected.forEachIndexed { index, k ->
                val colLabel = when (k.collection) {
                    KuralCollection.ORIGINAL_KAADHAL -> "காதல் திருக்குறள் (ஆசிரியர்: சு. கோவிந்தராஜன் / Govindharaj)"
                    KuralCollection.THIRUVALLUVAR -> "திருவள்ளுவர் திருக்குறள் (மூல ஆசிரியர்: திருவள்ளுவர்)"
                }
                appendLine()
                appendLine("${index + 1}. [$colLabel] — குறள் எண் ${k.kuralNumber} (${k.chapterName})")
                appendLine("   குறள்: ${k.line1} / ${k.line2}")
                appendLine("   பொருள்: ${k.meaning}")
                if (k.explanation.isNotBlank()) {
                    appendLine("   விளக்கம்: ${k.explanation.take(260)}")
                }
                if (k.lifeLesson.isNotBlank()) {
                    appendLine("   வாழ்வியல் நெறி: ${k.lifeLesson.take(180)}")
                }
            }
        }.trim()

        return GroundingResult(
            matches = selected,
            primaryKural = selected.firstOrNull(),
            formattedContext = formatted
        )
    }

    private fun ensureLoaded() {
        val ctx = context ?: return
        if (originalKurals != null && thiruvalluvarKurals != null) return
        synchronized(lock) {
            if (originalKurals == null) {
                originalKurals = runCatching {
                    KuralSeedData.loadOriginalKaadhalFromAssets(ctx)
                }.getOrDefault(emptyList())
            }
            if (thiruvalluvarKurals == null) {
                thiruvalluvarKurals = runCatching {
                    KuralSeedData.loadThiruvalluvarFromAssets(ctx)
                }.getOrDefault(emptyList())
            }
        }
    }

    private fun buildSearchableText(kural: KuralEntity): String = buildString {
        append(kural.sectionId).append(' ')
        append(kural.paalName).append(' ')
        append(kural.chapterName).append(' ')
        append(kural.line1).append(' ')
        append(kural.line2).append(' ')
        append(kural.meaning).append(' ')
        append(kural.explanation).append(' ')
        append(kural.lifeLesson)
    }.lowercase()

    companion object {
        private val NUMBER_REGEX = Regex("\\b([1-9][0-9]{0,3})\\b")
        private val TOKEN_SPLIT_REGEX = Regex("[^\\p{L}\\p{M}\\p{N}]+")

        private val STOP_WORDS = setOf(
            "the", "and", "for", "with", "about", "what", "does", "say", "tell", "me",
            "explain", "meaning", "kural", "thirukkural", "please", "how", "can", "from",
            "this", "that", "your", "have", "feel", "feeling", "my", "is", "are", "was",
            "in", "on", "to", "of", "a", "an", "or", "enn", "enna", "eppadi", "sollunga",
            "குறள்", "திருக்குறள்", "பொருள்", "விளக்கம்", "என்ன", "எது", "எப்படி", "கூறுங்கள்",
            "சொல்லுங்கள்", "பற்றி", "ஒரு", "அந்த", "இந்த", "எனக்கு", "நான்"
        )

        private val ORIGINAL_COLLECTION_HINTS = listOf(
            "காதல் திருக்குறள்", "நம்முடைய காதல்", "கோவிந்தராஜன்", "கோவிந்தராஜ்",
            "govindharaj", "kaadhal thirukkural", "original kaadhal", "love thirukkural"
        )

        private val CLASSIC_COLLECTION_HINTS = listOf(
            "திருவள்ளுவர்", "வள்ளுவர்", "அறத்துப்பால்", "பொருட்பால்", "காமத்துப்பால்",
            "இன்பத்துப்பால்", "thiruvalluvar", "valluvar", "classic", "arathuppal", "porutpal", "kamathuppal"
        )

        private val EMOTION_EXPANSIONS: List<Pair<List<String>, List<String>>> = listOf(
            listOf("breakup", "heartbreak", "rejected", "தோல்வி", "பிரிவு", "மறக்க", "hurt", "sad", "cry", "அழுகை", "வலி", "துயர்") to
                listOf("காதல் தோல்வி", "பிரிவு", "வலி", "துன்பம்", "கண்ணீர்", "ஆறுதல்", "orig_kaadhal_tholvi", "orig_pirivu"),
            listOf("miss", "missing", "longing", "ஏக்கம்", "தவிப்பு", "காத்திரு", "wait", "distance", "தூரம்", "alone", "lonely", "தனிமை") to
                listOf("ஏக்கம்", "பிரிவு", "தவிப்பு", "நினைவு", "orig_yekkam", "orig_pirivu"),
            listOf("memory", "memories", "remember", "நினைவு", "பழைய", "past", "forget") to
                listOf("நினைவு", "காலம்", "இதயம்", "orig_ninaivugal"),
            listOf("love", "romance", "crush", "smile", "காதல்", "நேசம்", "பார்வை", "புன்னகை", "அன்பு", "first sight") to
                listOf("காதல்", "அன்பு", "பார்வை", "புன்னகை", "இன்பம்", "orig_kaadhal", "tv_kamathuppal"),
            listOf("fight", "angry", "anger", "sulking", "oodal", "ஊடல்", "கோபம்", "சினம்", "சண்டை", "argument", "misunderstanding") to
                listOf("ஊடல்", "சினம்", "பொறுமை", "மன்னிப்பு", "உறவு", "புரிதல்"),
            listOf("forgive", "sorry", "mistake", "மன்னிப்பு", "தவறு", "trust", "நம்பிக்கை", "loyalty", "உண்மை") to
                listOf("மன்னிப்பு", "நம்பிக்கை", "உறவு", "வாய்மை", "ஒழுக்கம்", "orig_uravugal"),
            listOf("family", "mother", "father", "parents", "பாசம்", "அம்மா", "அப்பா", "குடும்பம்", "care", "affection") to
                listOf("பாசம்", "அன்பு", "உறவு", "குடும்பம்", "orig_paasam", "orig_uravugal"),
            listOf("friend", "friendship", "நட்பு", "நண்பன்", "நண்பர்", "betrayal", "துரோகம்") to
                listOf("நட்பு", "நல்லவர்", "துணை", "பொருட்பால்"),
            listOf("peace", "stress", "anxiety", "calm", "அமைதி", "மன அழுத்தம்", "பயம்", "fear", "life", "வாழ்க்கை", "purpose", "hope", "நம்பிக்கை") to
                listOf("மன அமைதி", "வாழ்க்கை", "பொறுமை", "நம்பிக்கை", "உள்ளம்", "orig_vaazhkkai", "tv_arathuppal")
        )

        internal fun extractExplicitNumbers(normalizedQuery: String): Set<Int> {
            return NUMBER_REGEX.findAll(normalizedQuery)
                .mapNotNull { it.groupValues[1].toIntOrNull() }
                .filter { it in 1..1330 }
                .toSet()
        }

        private fun tokenize(normalizedQuery: String): List<String> {
            return normalizedQuery.split(TOKEN_SPLIT_REGEX)
                .map { it.trim() }
                .filter { it.length >= 2 && it !in STOP_WORDS && it.toIntOrNull() == null }
                .distinct()
                .take(12)
        }

        private fun expandTopicKeywords(normalizedQuery: String): Set<String> {
            val result = linkedSetOf<String>()
            for ((triggers, expansions) in EMOTION_EXPANSIONS) {
                if (triggers.any { it in normalizedQuery }) {
                    result.addAll(expansions)
                }
            }
            return result
        }
    }
}
