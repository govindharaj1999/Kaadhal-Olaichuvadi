package com.example

import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralSection
import com.example.data.KuralSeedData
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun verifyBothSeparatedCollections1330EachAndZeroOverlap() {
        val classicalKurals = loadAssetKurals(
            relativePath = KuralSeedData.THIRUVALLUVAR_ASSET,
            collection = KuralCollection.THIRUVALLUVAR
        )
        val originalKurals = loadAssetKurals(
            relativePath = KuralSeedData.ORIGINAL_KAADHAL_ASSET,
            collection = KuralCollection.ORIGINAL_KAADHAL
        )

        val classicalReport = KuralSeedData.verifyIntegrity(
            kurals = classicalKurals,
            collectionId = KuralCollection.THIRUVALLUVAR.id,
            expectedCount = 1330
        )
        assertEquals(1330, classicalReport.totalCount)
        assertEquals(1330, classicalReport.uniqueNumberCount)
        assertEquals(1330, classicalReport.uniqueIdCount)
        assertEquals(1330, classicalReport.uniqueCoupletCount)
        assertEquals(1330, classicalReport.uniqueMeaningCount)
        assertEquals(0, classicalReport.duplicateCount)
        assertTrue(classicalReport.missingNumbers.isEmpty())
        assertTrue(classicalReport.isValid)

        val originalReport = KuralSeedData.verifyIntegrity(
            kurals = originalKurals,
            collectionId = KuralCollection.ORIGINAL_KAADHAL.id,
            expectedCount = 1330
        )
        assertEquals(1330, originalReport.totalCount)
        assertEquals(1330, originalReport.uniqueNumberCount)
        assertEquals(1330, originalReport.uniqueIdCount)
        assertEquals(1330, originalReport.uniqueCoupletCount)
        assertEquals(1330, originalReport.uniqueMeaningCount)
        assertEquals(0, originalReport.duplicateCount)
        assertTrue(originalReport.missingNumbers.isEmpty())
        assertTrue(originalReport.isValid)

        val asciiRegex = Regex("[A-Za-z]")

        val tvSectionIds = KuralSection.thiruvalluvarSections.map { it.id }.toSet()
        assertEquals(380, classicalKurals.count { it.sectionId == KuralSection.TV_ARATHUPPAL.id })
        assertEquals(700, classicalKurals.count { it.sectionId == KuralSection.TV_PORUTPAL.id })
        assertEquals(250, classicalKurals.count { it.sectionId == KuralSection.TV_KAMATHUPPAL.id })
        classicalKurals.forEach { kural ->
            assertEquals(KuralCollection.THIRUVALLUVAR.id, kural.collectionId)
            assertEquals(kural.kuralNumber, kural.id)
            assertTrue(kural.kuralNumber in 1..1330)
            assertTrue(kural.sectionId in tvSectionIds)
            assertTrue(kural.line1.isNotBlank())
            assertTrue(kural.line2.isNotBlank())
            assertTrue(kural.meaning.isNotBlank())
            assertTrue(kural.explanation.isNotBlank())
            assertTrue(kural.chapterName.isNotBlank())
            assertFalse(
                "ASCII character found in classical kural ${kural.kuralNumber}",
                asciiRegex.containsMatchIn(
                    kural.line1 + kural.line2 + kural.meaning + kural.explanation + kural.chapterName
                )
            )
        }

        val origSections = KuralSection.originalKaadhalSections
        val origSectionIds = origSections.map { it.id }.toSet()
        assertEquals(10, origSections.size)
        origSections.forEach { section ->
            assertEquals(
                "Original section ${section.id} must have 133 couplets",
                133,
                originalKurals.count { it.sectionId == section.id }
            )
        }

        originalKurals.forEach { kural ->
            assertEquals(KuralCollection.ORIGINAL_KAADHAL.id, kural.collectionId)
            assertEquals(kural.kuralNumber, kural.id)
            assertTrue(kural.kuralNumber in 1..1330)
            assertTrue(kural.sectionId in origSectionIds)
            assertTrue(kural.line1.isNotBlank())
            assertTrue(kural.line2.isNotBlank())
            assertTrue(kural.meaning.isNotBlank())
            assertTrue(kural.explanation.isNotBlank())
            assertTrue("Missing realLifeExample on kural ${kural.kuralNumber}", kural.realLifeExample.isNotBlank())
            assertTrue("Missing lifeLesson on kural ${kural.kuralNumber}", kural.lifeLesson.isNotBlank())
            assertTrue(kural.chapterName.isNotBlank())
            assertFalse(
                "ASCII character found in original kural ${kural.kuralNumber}",
                asciiRegex.containsMatchIn(
                    kural.line1 +
                        kural.line2 +
                        kural.meaning +
                        kural.explanation +
                        kural.realLifeExample +
                        kural.lifeLesson +
                        kural.chapterName
                )
            )
        }

        val classicalCouplets = classicalKurals.map { it.line1.trim() to it.line2.trim() }.toSet()
        val originalCouplets = originalKurals.map { it.line1.trim() to it.line2.trim() }.toSet()
        val classicalFirstLines = classicalKurals.map { it.line1.trim() }.toSet()
        val originalFirstLines = originalKurals.map { it.line1.trim() }.toSet()

        assertEquals(0, (classicalCouplets intersect originalCouplets).size)
        assertEquals(0, (classicalFirstLines intersect originalFirstLines).size)
        assertEquals(1330, originalFirstLines.size)
    }

    private fun loadAssetKurals(relativePath: String, collection: KuralCollection): List<KuralEntity> {
        val assetFile = listOf(
            File("src/main/assets/$relativePath"),
            File("app/src/main/assets/$relativePath")
        ).first { it.exists() }
        return parseJsonArrayInPureKotlin(assetFile.readText(Charsets.UTF_8), collection)
    }

    private fun parseJsonArrayInPureKotlin(json: String, collection: KuralCollection): List<KuralEntity> {
        var index = 0
        fun skipWs() {
            while (index < json.length && json[index].isWhitespace()) index++
        }
        fun parseString(): String {
            assertEquals('"', json[index++])
            val sb = StringBuilder()
            while (index < json.length) {
                val c = json[index++]
                if (c == '"') return sb.toString()
                if (c == '\\') {
                    val esc = json[index++]
                    when (esc) {
                        '"', '\\', '/' -> sb.append(esc)
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            val hex = json.substring(index, index + 4)
                            sb.append(hex.toInt(16).toChar())
                            index += 4
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(c)
                }
            }
            error("Unterminated string")
        }
        fun parseInt(): Int {
            val start = index
            while (index < json.length && (json[index].isDigit() || json[index] == '-')) index++
            return json.substring(start, index).toInt()
        }

        skipWs()
        assertEquals('[', json[index++])
        val list = ArrayList<KuralEntity>(1330)
        while (true) {
            skipWs()
            if (json[index] == ']') break
            assertEquals('{', json[index++])
            val map = HashMap<String, Any>()
            while (true) {
                skipWs()
                if (json[index] == '}') {
                    index++
                    break
                }
                val key = parseString()
                skipWs()
                assertEquals(':', json[index++])
                skipWs()
                val value: Any = if (json[index] == '"') parseString() else parseInt()
                map[key] = value
                skipWs()
                if (json[index] == ',') index++
            }
            val num = map["kuralNumber"] as Int
            list.add(
                KuralEntity(
                    uid = KuralEntity.makeUid(collection.id, num),
                    collectionId = collection.id,
                    kuralNumber = num,
                    id = map["id"] as Int,
                    sectionId = map["sectionId"] as String,
                    paalName = (map["paalName"] as? String).orEmpty(),
                    chapterNumber = (map["chapterNumber"] as? Int) ?: 0,
                    chapterName = map["chapterName"] as String,
                    line1 = map["line1"] as String,
                    line2 = map["line2"] as String,
                    meaning = map["meaning"] as String,
                    explanation = map["explanation"] as String,
                    realLifeExample = (map["realLifeExample"] as? String).orEmpty(),
                    lifeLesson = (map["lifeLesson"] as? String).orEmpty(),
                    sortOrder = num
                )
            )
            skipWs()
            if (json[index] == ',') index++
        }
        return list
    }
}
