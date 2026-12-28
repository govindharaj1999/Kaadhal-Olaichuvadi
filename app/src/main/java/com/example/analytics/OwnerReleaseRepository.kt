package com.example.analytics

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.annotation.Keep
import androidx.core.content.FileProvider
import com.example.R
import com.example.audio.OperationType
import com.example.audio.handleFirestoreError
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val RELEASE_TAG = "OwnerReleaseRepo"
private const val COLLECTION_OWNER_RELEASES = "owner_releases"
private const val DOC_LATEST = "latest"
private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
private const val OWNER_APK_DIR = "owner_apk"
private const val MAX_APK_SIZE_BYTES = 200L * 1024L * 1024L
private const val CONNECT_TIMEOUT_MS = 15_000
private const val READ_TIMEOUT_MS = 60_000

private val SAFE_FILE_NAME_REGEX = Regex("^[a-zA-Z0-9._-]+\\.apk$")
private val SAFE_STORAGE_PATH_REGEX = Regex("^owner_releases/[a-zA-Z0-9._-]+\\.apk$")
private val SHA256_HEX_REGEX = Regex("^[a-fA-F0-9]{64}$")

@Keep
@IgnoreExtraProperties
data class OwnerReleaseMetadata(
    val versionName: String = "",
    val versionCode: Int = 0,
    val fileName: String = "",
    val storagePath: String = "",
    val sha256: String = "",
    val sizeBytes: Long = 0L,
    val notes: String = "",
    val updatedAt: Timestamp? = null
)

object OwnerReleaseValidator {
    fun isValidFileName(fileName: String): Boolean {
        if (fileName.isBlank() || fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            return false
        }
        return SAFE_FILE_NAME_REGEX.matches(fileName)
    }

    fun isValidStoragePath(storagePath: String): Boolean {
        if (storagePath.isBlank() || storagePath.contains("..") || storagePath.contains("\\") ||
            storagePath.contains("://") || storagePath.contains("?") || storagePath.contains("#")
        ) {
            return false
        }
        return SAFE_STORAGE_PATH_REGEX.matches(storagePath)
    }

    fun isValidSha256(sha256: String): Boolean {
        return sha256.isBlank() || SHA256_HEX_REGEX.matches(sha256)
    }

    fun isValidRelease(release: OwnerReleaseMetadata): Boolean {
        return release.versionName.isNotBlank() &&
            release.versionCode > 0 &&
            release.sizeBytes >= 0L &&
            release.sizeBytes <= MAX_APK_SIZE_BYTES &&
            isValidFileName(release.fileName) &&
            isValidStoragePath(release.storagePath) &&
            isValidSha256(release.sha256)
    }
}

sealed interface OwnerReleaseDownloadResult {
    data class Success(
        val file: File,
        val versionName: String,
        val sha256Hex: String
    ) : OwnerReleaseDownloadResult

    data class Failure(
        val error: Throwable
    ) : OwnerReleaseDownloadResult
}

/**
 * Owner-only private APK release repository.
 *
 * Security invariants:
 * - No hardcoded or public APK download URL exists anywhere in source code.
 * - Release metadata is stored in Firestore `/owner_releases/latest`, restricted strictly
 *   to verified Owner Gmail by server-side Firestore Security Rules.
 * - Binary downloads authenticate directly against Firebase Storage Security Rules using
 *   the verified Owner's live Firebase Auth ID token (`Authorization: Bearer <token>`).
 * - Owner Gmail and Firebase ID tokens are never written to Logcat.
 */
class OwnerReleaseRepository(context: Context) {

    private val appContext = context.applicationContext

    private val firestore: FirebaseFirestore? by lazy {
        if (!com.example.isFirebaseInitialized(appContext)) return@lazy null
        runCatching {
            val dbId = appContext.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
        }.onFailure {
            Log.w(RELEASE_TAG, "Named Firestore initialization unavailable")
        }.getOrNull()
    }

    internal var accessStateProvider: () -> AdminAccessState = {
        val user = com.example.safeFirebaseAuth(appContext)?.currentUser
        AdminAccessEvaluator.evaluate(
            email = user?.email,
            emailVerified = user?.isEmailVerified == true
        )
    }

    internal var idTokenProvider: suspend () -> String? = {
        val user = com.example.safeFirebaseAuth(appContext)?.currentUser
            ?: throw SecurityException("Owner sign-in required.")
        val access = AdminAccessEvaluator.evaluate(
            email = user.email,
            emailVerified = user.isEmailVerified
        )
        if (access !is AdminAccessState.Authorized) {
            throw SecurityException("Owner verification required.")
        }
        user.getIdToken(false).await().token
    }

    internal var storageBucketProvider: () -> String? = {
        if (!com.example.isFirebaseInitialized(appContext)) null
        else runCatching { FirebaseApp.getInstance().options.storageBucket }.getOrNull()
    }

    internal var releaseDocumentFetcher: suspend () -> Result<OwnerReleaseMetadata?> = {
        val db = firestore
        if (db == null) {
            Result.failure(IllegalStateException("Firestore unavailable"))
        } else {
            try {
                val snap = db.collection(COLLECTION_OWNER_RELEASES)
                    .document(DOC_LATEST)
                    .get()
                    .await()
                if (!snap.exists()) {
                    Result.success(null)
                } else {
                    val parsed = snap.toOwnerReleaseOrNull()
                    if (parsed == null || !OwnerReleaseValidator.isValidRelease(parsed)) {
                        Result.failure(IllegalStateException("Invalid release metadata."))
                    } else {
                        Result.success(parsed)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.GET, "$COLLECTION_OWNER_RELEASES/$DOC_LATEST")
                Result.failure(e)
            }
        }
    }

    private fun requireAuthorizedOwner() {
        val access = accessStateProvider()
        if (access !is AdminAccessState.Authorized) {
            throw SecurityException("Access denied: verified owner authorization required.")
        }
    }

    suspend fun fetchLatestRelease(): Result<OwnerReleaseMetadata?> {
        return try {
            requireAuthorizedOwner()
            releaseDocumentFetcher()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadVerifiedApk(
        release: OwnerReleaseMetadata,
        onProgress: (Int) -> Unit = {}
    ): OwnerReleaseDownloadResult = withContext(Dispatchers.IO) {
        try {
            requireAuthorizedOwner()
            if (!OwnerReleaseValidator.isValidRelease(release)) {
                return@withContext OwnerReleaseDownloadResult.Failure(
                    IllegalArgumentException("Release metadata validation failed.")
                )
            }
            val idToken = idTokenProvider()
            if (idToken.isNullOrBlank()) {
                return@withContext OwnerReleaseDownloadResult.Failure(
                    SecurityException("Authentication token unavailable.")
                )
            }
            // Re-verify owner authorization immediately before initiating the network transfer
            requireAuthorizedOwner()

            val bucket = storageBucketProvider()?.trim().orEmpty()
            if (bucket.isBlank()) {
                return@withContext OwnerReleaseDownloadResult.Failure(
                    IllegalStateException("Storage bucket unavailable.")
                )
            }

            val encodedPath = URLEncoder.encode(release.storagePath, "UTF-8")
            val endpoint = URL(
                "https://firebasestorage.googleapis.com/v0/b/$bucket/o/$encodedPath?alt=media"
            )

            val cacheDir = File(appContext.cacheDir, OWNER_APK_DIR).apply {
                if (!exists()) mkdirs()
            }
            val baseCanonical = cacheDir.canonicalPath + File.separator
            val targetFile = File(cacheDir, release.fileName)
            val tempFile = File(cacheDir, "${release.fileName}.part")
            if (!targetFile.canonicalPath.startsWith(baseCanonical) ||
                !tempFile.canonicalPath.startsWith(baseCanonical)
            ) {
                return@withContext OwnerReleaseDownloadResult.Failure(
                    SecurityException("Resolved APK path rejected.")
                )
            }
            if (tempFile.exists()) tempFile.delete()

            val conn = (endpoint.openConnection() as HttpsURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
                setRequestProperty("Authorization", "Bearer $idToken")
            }

            try {
                val status = conn.responseCode
                if (status != HttpsURLConnection.HTTP_OK) {
                    Log.w(RELEASE_TAG, "Owner APK download rejected with http=$status")
                    return@withContext OwnerReleaseDownloadResult.Failure(
                        SecurityException("Download denied (HTTP $status).")
                    )
                }

                val expectedTotal = if (release.sizeBytes > 0L) {
                    release.sizeBytes
                } else {
                    conn.contentLengthLong.coerceAtLeast(0L)
                }
                if (expectedTotal > MAX_APK_SIZE_BYTES) {
                    return@withContext OwnerReleaseDownloadResult.Failure(
                        IllegalStateException("APK exceeds maximum allowed size.")
                    )
                }

                val digest = MessageDigest.getInstance("SHA-256")
                var totalRead = 0L
                val buffer = ByteArray(16 * 1024)

                conn.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            totalRead += read
                            if (totalRead > MAX_APK_SIZE_BYTES) {
                                throw IllegalStateException("APK stream exceeded maximum allowed size.")
                            }
                            digest.update(buffer, 0, read)
                            output.write(buffer, 0, read)
                            if (expectedTotal > 0L) {
                                val pct = ((totalRead * 100L) / expectedTotal).toInt().coerceIn(0, 99)
                                onProgress(pct)
                            }
                        }
                        output.flush()
                    }
                }

                if (totalRead <= 0L) {
                    tempFile.delete()
                    return@withContext OwnerReleaseDownloadResult.Failure(
                        IllegalStateException("Downloaded APK is empty.")
                    )
                }
                if (release.sizeBytes > 0L && totalRead != release.sizeBytes) {
                    tempFile.delete()
                    return@withContext OwnerReleaseDownloadResult.Failure(
                        IllegalStateException("Downloaded APK size mismatch.")
                    )
                }

                val computedHex = digest.digest().joinToString("") { "%02x".format(it) }
                if (release.sha256.isNotBlank() && !computedHex.equals(release.sha256, ignoreCase = true)) {
                    tempFile.delete()
                    return@withContext OwnerReleaseDownloadResult.Failure(
                        SecurityException("Downloaded APK integrity check failed.")
                    )
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                onProgress(100)
                OwnerReleaseDownloadResult.Success(
                    file = targetFile,
                    versionName = release.versionName,
                    sha256Hex = computedHex
                )
            } finally {
                conn.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(RELEASE_TAG, "Owner APK download failed type=${e::class.java.simpleName}")
            OwnerReleaseDownloadResult.Failure(e)
        }
    }

    fun buildInstallIntent(context: Context, apkFile: File): Intent {
        requireAuthorizedOwner()
        val cacheDir = File(appContext.cacheDir, OWNER_APK_DIR)
        val baseCanonical = cacheDir.canonicalPath + File.separator
        if (!apkFile.exists() || !apkFile.canonicalPath.startsWith(baseCanonical)) {
            throw SecurityException("Verified APK file unavailable.")
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    suspend fun copyVerifiedApkToUri(apkFile: File, targetUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                requireAuthorizedOwner()
                val cacheDir = File(appContext.cacheDir, OWNER_APK_DIR)
                val baseCanonical = cacheDir.canonicalPath + File.separator
                if (!apkFile.exists() || !apkFile.canonicalPath.startsWith(baseCanonical)) {
                    return@withContext Result.failure(SecurityException("Verified APK file unavailable."))
                }
                val output = appContext.contentResolver.openOutputStream(targetUri)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to open destination URI."))
                output.use { dest ->
                    apkFile.inputStream().use { src ->
                        src.copyTo(dest)
                    }
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun clearCachedApks() {
        runCatching {
            val cacheDir = File(appContext.cacheDir, OWNER_APK_DIR)
            if (cacheDir.exists()) {
                cacheDir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    private fun DocumentSnapshot.toOwnerReleaseOrNull(): OwnerReleaseMetadata? {
        return runCatching {
            OwnerReleaseMetadata(
                versionName = getString("versionName").orEmpty().trim(),
                versionCode = (get("versionCode") as? Number)?.toInt() ?: 0,
                fileName = getString("fileName").orEmpty().trim(),
                storagePath = getString("storagePath").orEmpty().trim(),
                sha256 = getString("sha256").orEmpty().trim(),
                sizeBytes = (get("sizeBytes") as? Number)?.toLong() ?: 0L,
                notes = getString("notes").orEmpty().trim(),
                updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }.getOrNull()
    }
}
