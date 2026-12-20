package com.example.audio

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

sealed interface PlayableMediaTarget {
    data class LocalFile(val file: File) : PlayableMediaTarget
    data class BundledAsset(val assetPath: String) : PlayableMediaTarget
    data class RemoteStream(val url: String) : PlayableMediaTarget
}

class HumanAudioRepository(private val context: Context) {

    private val cacheRootDir: File = File(context.filesDir, HumanAudioPathLayout.CACHE_ROOT_DIR)

    @Volatile
    private var cachedCatalog: HumanAudioCatalog? = null

    fun getCatalog(): HumanAudioCatalog {
        cachedCatalog?.let { return it }
        val loaded = try {
            context.assets.open("${HumanAudioPathLayout.ASSET_ROOT_DIR}/manifest.json")
                .bufferedReader()
                .use { HumanAudioManifestParser.parse(it.readText()) }
        } catch (_: Exception) {
            HumanAudioCatalog()
        }
        cachedCatalog = loaded
        return loaded
    }

    suspend fun getKuralAudioStatus(
        collectionId: String,
        chapterNumber: Int,
        kuralNumber: Int
    ): KuralHumanAudioStatus = withContext(Dispatchers.IO) {
        val resolvedChapter = HumanAudioPathLayout.resolveChapterNumber(chapterNumber, kuralNumber)
        val relativeDir = HumanAudioPathLayout.relativeVerseDir(resolvedChapter, kuralNumber, collectionId)
        val catalog = getCatalog()

        val assetDir = "${HumanAudioPathLayout.ASSET_ROOT_DIR}/$relativeDir"
        val assetFiles = try {
            context.assets.list(assetDir)?.toSet().orEmpty()
        } catch (_: Exception) {
            emptySet()
        }

        val cacheVerseDir = File(cacheRootDir, relativeDir)
        val trackMap = linkedMapOf<HumanAudioTrackType, HumanTrackAvailability>()

        for (trackType in HumanAudioTrackType.entries) {
            val cachedFile = findMatchingFile(cacheVerseDir, trackType)
            if (cachedFile != null && cachedFile.length() > 0L) {
                trackMap[trackType] = HumanTrackAvailability(
                    trackType = trackType,
                    source = HumanAudioSource.OFFLINE_CACHE,
                    cachedFilePath = cachedFile.absolutePath,
                    format = cachedFile.extension.lowercase(),
                    sizeBytes = cachedFile.length()
                )
                continue
            }

            val assetMatch = HumanAudioPathLayout.candidateFileNames(trackType)
                .firstOrNull { it in assetFiles }
            if (assetMatch != null) {
                val assetFullPath = "$assetDir/$assetMatch"
                val size = readAssetSize(assetFullPath)
                trackMap[trackType] = HumanTrackAvailability(
                    trackType = trackType,
                    source = HumanAudioSource.BUNDLED_ASSET,
                    assetPath = assetFullPath,
                    format = assetMatch.substringAfterLast('.', "mp3"),
                    sizeBytes = size
                )
                continue
            }

            val remoteSpec = if (collectionId == "thiruvalluvar") {
                catalog.resolveRemoteUrl(resolvedChapter, kuralNumber, trackType, collectionId)
            } else {
                null
            }
            if (remoteSpec != null) {
                trackMap[trackType] = HumanTrackAvailability(
                    trackType = trackType,
                    source = HumanAudioSource.REMOTE_URL,
                    remoteUrl = remoteSpec.first,
                    format = remoteSpec.second
                )
                continue
            }

            trackMap[trackType] = HumanTrackAvailability(
                trackType = trackType,
                source = HumanAudioSource.MISSING
            )
        }

        KuralHumanAudioStatus(
            collectionId = collectionId,
            chapterNumber = resolvedChapter,
            kuralNumber = kuralNumber,
            relativePath = relativeDir,
            tracks = trackMap
        )
    }

    suspend fun resolvePlayableTarget(
        collectionId: String,
        chapterNumber: Int,
        kuralNumber: Int,
        trackType: HumanAudioTrackType
    ): PlayableMediaTarget? {
        val status = getKuralAudioStatus(collectionId, chapterNumber, kuralNumber)
        val track = status.track(trackType)
        return when (track.source) {
            HumanAudioSource.OFFLINE_CACHE -> track.cachedFilePath?.let { filePath ->
                val f = File(filePath)
                if (f.exists() && f.length() > 0L) PlayableMediaTarget.LocalFile(f) else null
            }
            HumanAudioSource.BUNDLED_ASSET -> track.assetPath?.let {
                PlayableMediaTarget.BundledAsset(it)
            }
            HumanAudioSource.REMOTE_URL -> track.remoteUrl?.let {
                PlayableMediaTarget.RemoteStream(it)
            }
            HumanAudioSource.MISSING -> null
        }
    }

    suspend fun downloadKuralForOffline(
        collectionId: String,
        chapterNumber: Int,
        kuralNumber: Int,
        onProgress: (Float) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        val status = getKuralAudioStatus(collectionId, chapterNumber, kuralNumber)
        val remoteTracks = status.tracks.values.filter {
            it.source == HumanAudioSource.REMOTE_URL && !it.remoteUrl.isNullOrBlank()
        }
        if (remoteTracks.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("பதிவிறக்க மனிதக் குரல் பதிவு இணைப்புகள் இன்னும் வழங்கப்படவில்லை.")
            )
        }

        val targetDir = File(cacheRootDir, status.relativePath)
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            return@withContext Result.failure(IOException("Unable to create offline cache directory"))
        }

        var downloadedCount = 0
        remoteTracks.forEachIndexed { index, track ->
            val remoteUrl = track.remoteUrl ?: return@forEachIndexed
            val ext = (track.format ?: "mp3").lowercase()
            val destFile = File(targetDir, "${track.trackType.baseName}.$ext")
            val tmpFile = File(targetDir, "${track.trackType.baseName}.$ext.tmp")

            var connection: HttpURLConnection? = null
            try {
                connection = (URL(remoteUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    requestMethod = "GET"
                    instanceFollowRedirects = true
                }
                val code = connection.responseCode
                if (code !in 200..299) {
                    throw IOException("HTTP $code")
                }

                val totalBytes = connection.contentLengthLong
                var copiedBytes = 0L
                connection.inputStream.use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buffer = ByteArray(8 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            copiedBytes += read
                            if (totalBytes > 0L) {
                                val trackFraction = (copiedBytes.toFloat() / totalBytes.toFloat())
                                    .coerceIn(0f, 1f)
                                val overall = (index + trackFraction) / remoteTracks.size.toFloat()
                                onProgress(overall)
                            }
                        }
                        output.fd.sync()
                    }
                }

                if (tmpFile.length() <= 0L) {
                    tmpFile.delete()
                    throw IOException("Downloaded audio file is empty")
                }

                HumanAudioPathLayout.candidateFileNames(track.trackType).forEach { candidate ->
                    val old = File(targetDir, candidate)
                    if (old.absolutePath != destFile.absolutePath && old.exists()) {
                        old.delete()
                    }
                }

                if (destFile.exists()) {
                    destFile.delete()
                }
                if (!tmpFile.renameTo(destFile)) {
                    tmpFile.copyTo(destFile, overwrite = true)
                    tmpFile.delete()
                }
                downloadedCount++
                onProgress((index + 1).toFloat() / remoteTracks.size.toFloat())
            } catch (e: Exception) {
                tmpFile.delete()
                return@withContext Result.failure(e)
            } finally {
                connection?.disconnect()
            }
        }

        Result.success(downloadedCount)
    }

    suspend fun importLocalAudioTrack(
        collectionId: String,
        chapterNumber: Int,
        kuralNumber: Int,
        trackType: HumanAudioTrackType,
        contentUri: Uri,
        displayName: String?
    ): Result<File> = withContext(Dispatchers.IO) {
        val resolvedChapter = HumanAudioPathLayout.resolveChapterNumber(chapterNumber, kuralNumber)
        val relativeDir = HumanAudioPathLayout.relativeVerseDir(resolvedChapter, kuralNumber, collectionId)
        val targetDir = File(cacheRootDir, relativeDir)
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            return@withContext Result.failure(IOException("Unable to create cache folder"))
        }

        val detectedExt = detectSupportedExtension(contentUri, displayName)
            ?: return@withContext Result.failure(
                IllegalArgumentException("MP3, AAC அல்லது M4A ஒலிக்கோப்புகளை மட்டும் தேர்ந்தெடுக்கவும்.")
            )

        val destFile = File(targetDir, "${trackType.baseName}.$detectedExt")
        val tmpFile = File(targetDir, "${trackType.baseName}.$detectedExt.tmp")

        try {
            val stream = context.contentResolver.openInputStream(contentUri)
                ?: return@withContext Result.failure(IOException("Unable to open selected audio file"))
            stream.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    input.copyTo(output, bufferSize = 8 * 1024)
                    output.fd.sync()
                }
            }
            if (tmpFile.length() < 128L) {
                tmpFile.delete()
                return@withContext Result.failure(
                    IllegalArgumentException("தேர்ந்தெடுக்கப்பட்ட ஒலிக்கோப்பு செல்லுபடியாகாதது அல்லது காலியானது.")
                )
            }

            HumanAudioPathLayout.candidateFileNames(trackType).forEach { candidate ->
                val old = File(targetDir, candidate)
                if (old.absolutePath != destFile.absolutePath && old.exists()) {
                    old.delete()
                }
            }
            if (destFile.exists()) {
                destFile.delete()
            }
            if (!tmpFile.renameTo(destFile)) {
                tmpFile.copyTo(destFile, overwrite = true)
                tmpFile.delete()
            }
            Result.success(destFile)
        } catch (e: Exception) {
            tmpFile.delete()
            Result.failure(e)
        }
    }

    suspend fun deleteOfflineCacheForKural(
        collectionId: String,
        chapterNumber: Int,
        kuralNumber: Int
    ): Boolean = withContext(Dispatchers.IO) {
        val resolvedChapter = HumanAudioPathLayout.resolveChapterNumber(chapterNumber, kuralNumber)
        val dir = File(
            cacheRootDir,
            HumanAudioPathLayout.relativeVerseDir(resolvedChapter, kuralNumber, collectionId)
        )
        if (!dir.exists()) return@withContext false
        dir.deleteRecursively()
    }

    suspend fun countTotalAvailableVerses(collectionId: String): Int = withContext(Dispatchers.IO) {
        val availableKurals = mutableSetOf<Int>()
        if (collectionId == "thiruvalluvar") {
            availableKurals.addAll(getCatalog().recordingsByKural.keys)
        }

        val collectionCacheDir = File(cacheRootDir, collectionId)
        if (collectionCacheDir.exists()) {
            collectionCacheDir.walkTopDown()
                .filter { file ->
                    file.isFile &&
                        file.length() > 0L &&
                        file.extension.lowercase() in HumanAudioPathLayout.SUPPORTED_EXTENSIONS
                }
                .forEach { audioFile ->
                    val parentName = audioFile.parentFile?.name.orEmpty()
                    if (parentName.startsWith("kural_")) {
                        parentName.removePrefix("kural_").toIntOrNull()?.let { kuralNum ->
                            if (kuralNum in 1..HumanAudioPathLayout.TOTAL_VERSES) {
                                availableKurals.add(kuralNum)
                            }
                        }
                    }
                }
        }
        availableKurals.size
    }

    private fun findMatchingFile(dir: File, trackType: HumanAudioTrackType): File? {
        if (!dir.exists() || !dir.isDirectory) return null
        return HumanAudioPathLayout.candidateFileNames(trackType)
            .map { File(dir, it) }
            .firstOrNull { it.exists() && it.isFile && it.length() > 0L }
    }

    private fun readAssetSize(assetPath: String): Long {
        return try {
            context.assets.openFd(assetPath).use { it.length }
        } catch (_: Exception) {
            0L
        }
    }

    private fun detectSupportedExtension(uri: Uri, displayName: String?): String? {
        val nameExt = displayName?.substringAfterLast('.', "")?.lowercase()
        if (nameExt in HumanAudioPathLayout.SUPPORTED_EXTENSIONS) {
            return nameExt
        }
        val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
        return when {
            mime == "audio/mpeg" || mime == "audio/mp3" -> "mp3"
            mime == "audio/aac" || mime == "audio/aac-adts" || mime == "audio/x-aac" -> "aac"
            mime == "audio/mp4" || mime == "audio/m4a" || mime == "audio/x-m4a" -> "m4a"
            else -> {
                val mapped = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)?.lowercase()
                mapped?.takeIf { it in HumanAudioPathLayout.SUPPORTED_EXTENSIONS }
            }
        }
    }
}
