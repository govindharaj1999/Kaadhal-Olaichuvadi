package com.example.audio

data class ManifestTrackSpec(
    val format: String = "mp3",
    val url: String? = null
)

data class ManifestVerseRecord(
    val chapterNumber: Int,
    val kuralNumber: Int,
    val tracks: Map<HumanAudioTrackType, ManifestTrackSpec>
)

data class HumanAudioCatalog(
    val schemaVersion: Int = 1,
    val totalVerses: Int = HumanAudioPathLayout.TOTAL_VERSES,
    val bundledVerseCount: Int = 0,
    val remoteBaseUrl: String = "",
    val recordingsByKural: Map<Int, ManifestVerseRecord> = emptyMap()
) {
    fun resolveRemoteUrl(
        chapterNumber: Int,
        kuralNumber: Int,
        trackType: HumanAudioTrackType,
        collectionId: String = "thiruvalluvar"
    ): Pair<String, String>? {
        val record = recordingsByKural[kuralNumber]
        val spec = record?.tracks?.get(trackType)
        val explicitUrl = spec?.url?.trim()?.takeIf { it.isNotEmpty() }
        if (explicitUrl != null) {
            return explicitUrl to spec.format
        }
        val cleanBase = remoteBaseUrl.trim().trimEnd('/')
        if (cleanBase.isEmpty() || record == null) return null
        val dir = HumanAudioPathLayout.relativeVerseDir(chapterNumber, kuralNumber, collectionId)
        val ext = spec?.format?.ifBlank { "mp3" } ?: "mp3"
        return "$cleanBase/$dir/${trackType.baseName}.$ext" to ext
    }
}

object HumanAudioManifestParser {
    fun parse(jsonText: String): HumanAudioCatalog {
        if (jsonText.isBlank()) return HumanAudioCatalog()
        return try {
            val root = MiniJsonReader(jsonText).readValue() as? Map<*, *> ?: return HumanAudioCatalog()
            val schemaVersion = (root["schemaVersion"] as? Number)?.toInt() ?: 1
            val totalVerses = (root["totalVerses"] as? Number)?.toInt()
                ?: HumanAudioPathLayout.TOTAL_VERSES
            val bundledVerseCount = (root["bundledVerseCount"] as? Number)?.toInt() ?: 0
            val remoteBaseUrl = (root["remoteBaseUrl"] as? String)?.trim().orEmpty()
            val recordingsList = root["recordings"] as? List<*> ?: emptyList<Any?>()
            val map = linkedMapOf<Int, ManifestVerseRecord>()

            for (entry in recordingsList) {
                val item = entry as? Map<*, *> ?: continue
                val kuralNumber = (item["kuralNumber"] as? Number)?.toInt() ?: 0
                if (kuralNumber !in 1..HumanAudioPathLayout.TOTAL_VERSES) continue
                val rawChapter = (item["chapterNumber"] as? Number)?.toInt() ?: 0
                val chapterNumber = HumanAudioPathLayout.resolveChapterNumber(rawChapter, kuralNumber)
                val tracksObj = item["tracks"] as? Map<*, *>
                val tracksMap = mutableMapOf<HumanAudioTrackType, ManifestTrackSpec>()

                if (tracksObj != null) {
                    for (trackType in HumanAudioTrackType.entries) {
                        val trackObj = tracksObj[trackType.baseName] as? Map<*, *> ?: continue
                        val format = (trackObj["format"] as? String)
                            ?.trim()
                            ?.lowercase()
                            ?.takeIf { it in HumanAudioPathLayout.SUPPORTED_EXTENSIONS }
                            ?: "mp3"
                        val url = (trackObj["url"] as? String)?.trim()?.ifEmpty { null }
                        tracksMap[trackType] = ManifestTrackSpec(format = format, url = url)
                    }
                }

                map[kuralNumber] = ManifestVerseRecord(
                    chapterNumber = chapterNumber,
                    kuralNumber = kuralNumber,
                    tracks = tracksMap
                )
            }

            HumanAudioCatalog(
                schemaVersion = schemaVersion,
                totalVerses = totalVerses,
                bundledVerseCount = bundledVerseCount,
                remoteBaseUrl = remoteBaseUrl,
                recordingsByKural = map
            )
        } catch (_: Exception) {
            HumanAudioCatalog()
        }
    }
}

private class MiniJsonReader(private val input: String) {
    private var pos = 0

    fun readValue(): Any? {
        skipWhitespace()
        if (pos >= input.length) return null
        return when (val ch = input[pos]) {
            '{' -> readObject()
            '[' -> readArray()
            '"' -> readString()
            't', 'f' -> readBoolean()
            'n' -> readNull()
            '-', in '0'..'9' -> readNumber()
            else -> throw IllegalArgumentException("Unexpected char '$ch' at $pos")
        }
    }

    private fun readObject(): Map<String, Any?> {
        pos++ // '{'
        val map = linkedMapOf<String, Any?>()
        skipWhitespace()
        if (pos < input.length && input[pos] == '}') {
            pos++
            return map
        }
        while (pos < input.length) {
            skipWhitespace()
            val key = readString()
            skipWhitespace()
            if (pos >= input.length || input[pos] != ':') {
                throw IllegalArgumentException("Expected ':' at $pos")
            }
            pos++
            val value = readValue()
            map[key] = value
            skipWhitespace()
            if (pos < input.length && input[pos] == ',') {
                pos++
            } else if (pos < input.length && input[pos] == '}') {
                pos++
                break
            } else {
                throw IllegalArgumentException("Expected ',' or '}' at $pos")
            }
        }
        return map
    }

    private fun readArray(): List<Any?> {
        pos++ // '['
        val list = mutableListOf<Any?>()
        skipWhitespace()
        if (pos < input.length && input[pos] == ']') {
            pos++
            return list
        }
        while (pos < input.length) {
            list.add(readValue())
            skipWhitespace()
            if (pos < input.length && input[pos] == ',') {
                pos++
            } else if (pos < input.length && input[pos] == ']') {
                pos++
                break
            } else {
                throw IllegalArgumentException("Expected ',' or ']' at $pos")
            }
        }
        return list
    }

    private fun readString(): String {
        if (pos >= input.length || input[pos] != '"') {
            throw IllegalArgumentException("Expected '\"' at $pos")
        }
        pos++
        val sb = StringBuilder()
        while (pos < input.length) {
            val c = input[pos++]
            if (c == '"') return sb.toString()
            if (c == '\\' && pos < input.length) {
                when (val esc = input[pos++]) {
                    '"', '\\', '/' -> sb.append(esc)
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        val hex = input.substring(pos, pos + 4)
                        sb.append(hex.toInt(16).toChar())
                        pos += 4
                    }
                    else -> sb.append(esc)
                }
            } else {
                sb.append(c)
            }
        }
        throw IllegalArgumentException("Unterminated JSON string")
    }

    private fun readBoolean(): Boolean {
        return if (input.startsWith("true", pos)) {
            pos += 4
            true
        } else if (input.startsWith("false", pos)) {
            pos += 5
            false
        } else {
            throw IllegalArgumentException("Invalid boolean at $pos")
        }
    }

    private fun readNull(): Any? {
        if (input.startsWith("null", pos)) {
            pos += 4
            return null
        }
        throw IllegalArgumentException("Invalid null at $pos")
    }

    private fun readNumber(): Number {
        val start = pos
        while (pos < input.length) {
            val c = input[pos]
            if (c.isDigit() || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
                pos++
            } else {
                break
            }
        }
        val raw = input.substring(start, pos)
        return raw.toLongOrNull() ?: raw.toDouble()
    }

    private fun skipWhitespace() {
        while (pos < input.length && input[pos].isWhitespace()) {
            pos++
        }
    }
}
