package com.example.data

import android.content.Context
import java.io.InputStream
import org.json.JSONArray

data class KuralIntegrityReport(
    val collectionId: String,
    val expectedCount: Int,
    val totalCount: Int,
    val uniqueNumberCount: Int,
    val uniqueIdCount: Int,
    val uniqueCoupletCount: Int,
    val uniqueMeaningCount: Int,
    val duplicateCount: Int,
    val missingNumbers: List<Int>
) {
    val isValid: Boolean
        get() = totalCount == expectedCount &&
            uniqueNumberCount == expectedCount &&
            uniqueIdCount == expectedCount &&
            uniqueCoupletCount == expectedCount &&
            duplicateCount == 0 &&
            missingNumbers.isEmpty()
}

object KuralSeedData {

    const val THIRUVALLUVAR_ASSET = "thirukkural_1330.json"
    const val ORIGINAL_KAADHAL_ASSET = "original_kaadhal_1330.json"
    const val EXPECTED_TOTAL_KURALS = 1330

    fun loadThiruvalluvarFromAssets(context: Context): List<KuralEntity> {
        context.assets.open(THIRUVALLUVAR_ASSET).use { stream ->
            return parseAndVerify(
                inputStream = stream,
                collection = KuralCollection.THIRUVALLUVAR
            )
        }
    }

    fun loadOriginalKaadhalFromAssets(context: Context): List<KuralEntity> {
        context.assets.open(ORIGINAL_KAADHAL_ASSET).use { stream ->
            return parseAndVerify(
                inputStream = stream,
                collection = KuralCollection.ORIGINAL_KAADHAL
            )
        }
    }

    fun parseAndVerify(
        inputStream: InputStream,
        collection: KuralCollection
    ): List<KuralEntity> {
        val jsonText = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val array = JSONArray(jsonText)
        val result = ArrayList<KuralEntity>(array.length())
        val seenNumbers = HashSet<Int>(array.length())
        val seenCouplets = HashSet<Pair<String, String>>(array.length())

        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val number = obj.getInt("kuralNumber")
            val id = obj.optInt("id", number)
            val sectionId = obj.getString("sectionId")
            val paalName = obj.optString("paalName", "")
            val chapterNumber = obj.optInt("chapterNumber", 0)
            val chapterName = obj.getString("chapterName")
            val line1 = obj.getString("line1").trim()
            val line2 = obj.getString("line2").trim()
            val meaning = obj.getString("meaning").trim()
            val explanation = obj.getString("explanation").trim()
            val realLifeExample = obj.optString("realLifeExample", "").trim()
            val lifeLesson = obj.optString("lifeLesson", "").trim()

            if (seenNumbers.add(number) && seenCouplets.add(line1 to line2)) {
                result.add(
                    KuralEntity(
                        uid = KuralEntity.makeUid(collection.id, number),
                        collectionId = collection.id,
                        kuralNumber = number,
                        id = id,
                        sectionId = sectionId,
                        paalName = paalName,
                        chapterNumber = chapterNumber,
                        chapterName = chapterName,
                        line1 = line1,
                        line2 = line2,
                        meaning = meaning,
                        explanation = explanation,
                        realLifeExample = realLifeExample,
                        lifeLesson = lifeLesson,
                        isFavourite = false,
                        sortOrder = number
                    )
                )
            }
        }

        if (result.isNotEmpty() || collection == KuralCollection.THIRUVALLUVAR) {
            val report = verifyIntegrity(
                kurals = result,
                collectionId = collection.id,
                expectedCount = if (result.isEmpty()) 0 else collection.expectedCount
            )
            check(report.isValid) {
                "Dataset integrity check failed for ${collection.id}: " +
                    "total=${report.totalCount}, unique=${report.uniqueNumberCount}, " +
                    "duplicates=${report.duplicateCount}, missing=${report.missingNumbers.size}"
            }
        }
        return result
    }

    fun verifyIntegrity(
        kurals: List<KuralEntity>,
        collectionId: String = KuralCollection.THIRUVALLUVAR.id,
        expectedCount: Int = EXPECTED_TOTAL_KURALS
    ): KuralIntegrityReport {
        val numbers = kurals.map { it.kuralNumber }
        val ids = kurals.map { it.id }
        val couplets = kurals.map { it.line1.trim() to it.line2.trim() }
        val meanings = kurals.map { it.meaning.trim() }

        val uniqueNumbers = numbers.toSet()
        val uniqueIds = ids.toSet()
        val uniqueCouplets = couplets.toSet()
        val uniqueMeanings = meanings.toSet()

        val duplicateNumbersCount = kurals.size - uniqueNumbers.size
        val duplicateCoupletsCount = kurals.size - uniqueCouplets.size
        val duplicateCount = maxOf(duplicateNumbersCount, duplicateCoupletsCount)

        val missing = if (expectedCount > 0) {
            (1..expectedCount).filter { it !in uniqueNumbers }
        } else {
            emptyList()
        }

        return KuralIntegrityReport(
            collectionId = collectionId,
            expectedCount = expectedCount,
            totalCount = kurals.size,
            uniqueNumberCount = uniqueNumbers.size,
            uniqueIdCount = uniqueIds.size,
            uniqueCoupletCount = uniqueCouplets.size,
            uniqueMeaningCount = uniqueMeanings.size,
            duplicateCount = duplicateCount,
            missingNumbers = missing
        )
    }
}
