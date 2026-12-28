package com.example.share

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.AppLanguage
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralTranslationEntry
import com.example.ui.i18n.collectionLocalizedTitle
import com.example.ui.i18n.uiStringsFor
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Result of a share/save action. Never claims message delivery or automatic social posting—
 * only reports what the Android framework actually launched, saved, or copied.
 */
sealed class ShareOutcome {
    data class OpenedApp(val targetPackage: String? = null, val captionCopied: Boolean = false) : ShareOutcome()
    data class OpenedChooser(val mimeType: String) : ShareOutcome()
    data class OpenedBrowserFallback(val url: String) : ShareOutcome()
    data class SavedImage(val fileName: String, val captionCopied: Boolean = false, val usedFallback: Boolean = false) : ShareOutcome()
    data class Copied(val label: String) : ShareOutcome()
    data class Unavailable(val reason: String) : ShareOutcome()
    data class Failed(val errorMessage: String) : ShareOutcome()
}

/**
 * Centralized native sharing engine shared by both Kural collections and the Official Website.
 * Uses FileProvider content:// URIs, explicit URI grants, Play-compliant MediaStore saving on
 * API 29+, and safe browser fallbacks whenever a target social app is not installed.
 */
object SocialShareEngine {

    const val PKG_WHATSAPP = "com.whatsapp"
    const val PKG_WHATSAPP_BUSINESS = "com.whatsapp.w4b"
    const val PKG_FACEBOOK = "com.facebook.katana"
    const val PKG_INSTAGRAM = "com.instagram.android"
    const val PKG_X_TWITTER = "com.twitter.android"

    const val ACTION_INSTAGRAM_STORY = "com.instagram.share.ADD_TO_STORY"
    private const val SHARED_CACHE_DIR = "shared_kurals"
    private const val GALLERY_SUBFOLDER = "KaadhalThirukkural"
    private const val TEMP_FILE_MAX_AGE_MS = 24L * 60L * 60L * 1000L

    // -------------------------------------------------------------------------
    // Pure URL & text builders (unit-testable, UTF-8 Tamil Unicode preserved)
    // -------------------------------------------------------------------------

    private fun encodeUrlParam(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    fun buildWhatsAppUrl(text: String): String =
        "https://wa.me/?text=${encodeUrlParam(text)}"

    fun buildFacebookSharerUrl(url: String, quote: String? = null): String = buildString {
        append("https://www.facebook.com/sharer/sharer.php?u=")
        append(encodeUrlParam(url))
        if (!quote.isNullOrBlank()) {
            append("&quote=")
            append(encodeUrlParam(quote))
        }
    }

    fun buildXIntentUrl(text: String, url: String): String =
        "https://twitter.com/intent/tweet?text=${encodeUrlParam(text)}&url=${encodeUrlParam(url)}"

    fun buildShortXText(
        kural: KuralEntity,
        collectionTitle: String,
        maxLength: Int = 220
    ): String {
        val header = "$collectionTitle #${kural.kuralNumber}"
        val couplet = "${kural.line1}\n${kural.line2}"
        val attribution = KuralShareTemplate.CREATOR_DISPLAY
        val full = "$header\n$couplet\n— $attribution"
        if (full.length <= maxLength) return full
        val compact = "$header\n$couplet"
        return if (compact.length <= maxLength) compact else compact.take((maxLength - 1).coerceAtLeast(1)) + "…"
    }

    fun buildMeaningOnlyText(
        context: Context,
        kural: KuralEntity,
        language: AppLanguage = AppLanguage.TAMIL,
        translation: KuralTranslationEntry? = null
    ): String {
        val uiStrings = uiStringsFor(language)
        val hasTrans = language != AppLanguage.TAMIL && translation != null && translation.meaning.isNotBlank()
        val body = if (hasTrans) translation.meaning else kural.meaning
        val heading = if (hasTrans) uiStrings.meaningLabel else context.getString(R.string.label_meaning_heading)
        val base = buildString {
            appendLine("${uiStrings.kuralNumberPrefix}: ${kural.kuralNumber}")
            appendLine("$heading: $body")
            append("— ${KuralShareTemplate.OFFICIAL_ATTRIBUTION}")
        }
        return ShareSignatureStore.appendSignatureIfPresent(
            base,
            ShareSignatureStore.getSignatureText(context)
        )
    }

    fun buildCollectionShareText(
        context: Context,
        collection: KuralCollection,
        language: AppLanguage = AppLanguage.TAMIL
    ): String {
        val uiStrings = uiStringsFor(language)
        val title = collectionLocalizedTitle(collection, uiStrings)
        val url = KuralShareTemplate.buildCollectionUrl(collection)
        return buildString {
            appendLine(KuralShareTemplate.PROJECT_TITLE)
            appendLine(title)
            if (collection == KuralCollection.THIRUVALLUVAR) {
                appendLine("${uiStrings.shareOriginalAuthorLabel}: ${KuralShareTemplate.CLASSICAL_AUTHOR_THIRUVALLUVAR}")
            }
            appendLine(KuralShareTemplate.OFFICIAL_ATTRIBUTION)
            append(url)
        }
    }

    fun buildWebsiteShareText(
        context: Context,
        url: String = KuralShareTemplate.OFFICIAL_WEBSITE_URL
    ): String = context.getString(R.string.website_share_text, url)

    // -------------------------------------------------------------------------
    // Safe package visibility & intent helpers
    // -------------------------------------------------------------------------

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun findFirstInstalledPackage(context: Context, candidates: List<String>): String? =
        candidates.firstOrNull { isPackageInstalled(context, it) }

    fun isHttpOrHttpsUrl(rawUrl: String): Boolean {
        val parsed = try {
            Uri.parse(rawUrl)
        } catch (_: Exception) {
            return false
        }
        val scheme = parsed.scheme?.lowercase()
        return (scheme == "https" || scheme == "http") && !parsed.host.isNullOrBlank()
    }

    fun buildTextShareIntent(
        text: String,
        subject: String,
        targetPackage: String? = null
    ): Intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
        if (!targetPackage.isNullOrBlank()) {
            `package` = targetPackage
        }
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun buildImageShareIntent(
        uri: Uri,
        caption: String,
        targetPackage: String? = null
    ): Intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, caption)
        clipData = ClipData.newRawUri("Kaadhal Thirukkural", uri)
        if (!targetPackage.isNullOrBlank()) {
            `package` = targetPackage
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun buildInstagramStoryIntent(uri: Uri, sourcePackage: String): Intent =
        Intent(ACTION_INSTAGRAM_STORY).apply {
            setDataAndType(uri, "image/png")
            `package` = PKG_INSTAGRAM
            putExtra("source_application", sourcePackage)
            clipData = ClipData.newRawUri("Kaadhal Thirukkural Story", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun copyText(context: Context, text: String, label: String): ShareOutcome {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return ShareOutcome.Unavailable("Clipboard service unavailable")
            clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.app_name), text))
            ShareOutcome.Copied(label)
        } catch (e: Exception) {
            ShareOutcome.Failed(e.localizedMessage ?: "Copy failed")
        }
    }

    fun openBrowserUrl(context: Context, url: String): ShareOutcome {
        if (!isHttpOrHttpsUrl(url)) {
            return ShareOutcome.Unavailable("Blocked non-HTTP(S) URL")
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            ShareOutcome.OpenedBrowserFallback(url)
        } catch (_: ActivityNotFoundException) {
            ShareOutcome.Unavailable("No browser installed")
        } catch (_: SecurityException) {
            ShareOutcome.Unavailable("Cannot launch browser")
        }
    }

    // -------------------------------------------------------------------------
    // Temp PNG caching, cleanup, FileProvider URI & gallery saving
    // -------------------------------------------------------------------------

    fun cleanupOldSharedImages(context: Context, maxAgeMs: Long = TEMP_FILE_MAX_AGE_MS): Int {
        val dir = File(context.cacheDir, SHARED_CACHE_DIR)
        if (!dir.exists() || !dir.isDirectory) return 0
        val cutoff = System.currentTimeMillis() - maxAgeMs
        var deleted = 0
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff && file.delete()) {
                deleted++
            }
        }
        return deleted
    }

    fun getFileProviderUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    suspend fun renderAndCacheKuralPng(
        context: Context,
        kural: KuralEntity,
        language: AppLanguage = AppLanguage.TAMIL,
        translation: KuralTranslationEntry? = null
    ): File = withContext(Dispatchers.IO) {
        cleanupOldSharedImages(context)
        val bitmap = KuralImageSharer.renderKuralScrollBitmap(
            context = context,
            kural = kural,
            isDashboardShare = false,
            language = language,
            translation = translation
        )
        val outDir = File(context.cacheDir, SHARED_CACHE_DIR).apply { mkdirs() }
        val fileName = "${kural.collectionId}_kural_${kural.kuralNumber}_${language.code}.png"
        val outFile = File(outDir, fileName)
        try {
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
        } finally {
            bitmap.recycle()
        }
        outFile
    }

    suspend fun saveKuralImageToGallery(
        context: Context,
        kural: KuralEntity,
        language: AppLanguage = AppLanguage.TAMIL,
        translation: KuralTranslationEntry? = null
    ): ShareOutcome = withContext(Dispatchers.IO) {
        val fileName = "kaadhal_${kural.collectionId}_kural_${kural.kuralNumber}_${language.code}.png"
        var bitmap: Bitmap? = null
        try {
            bitmap = KuralImageSharer.renderKuralScrollBitmap(
                context = context,
                kural = kural,
                isDashboardShare = false,
                language = language,
                translation = translation
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/$GALLERY_SUBFOLDER"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext ShareOutcome.Failed("MediaStore insert returned null")
                try {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                            return@withContext ShareOutcome.Failed("PNG compression failed")
                        }
                    } ?: return@withContext ShareOutcome.Failed("Could not open output stream")
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(itemUri, values, null, null)
                } catch (e: Exception) {
                    resolver.delete(itemUri, null, null)
                    return@withContext ShareOutcome.Failed(e.localizedMessage ?: "Save failed")
                }
                ShareOutcome.SavedImage(fileName = fileName)
            } else {
                @Suppress("DEPRECATION")
                val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val targetDir = File(picturesDir, GALLERY_SUBFOLDER).apply { mkdirs() }
                val outFile = File(targetDir, fileName)
                FileOutputStream(outFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                ShareOutcome.SavedImage(fileName = fileName)
            }
        } catch (e: Exception) {
            ShareOutcome.Failed(e.localizedMessage ?: "Save failed")
        } finally {
            bitmap?.recycle()
        }
    }

    // -------------------------------------------------------------------------
    // Native & Platform-Specific Share Actions
    // -------------------------------------------------------------------------

    fun shareTextNative(
        context: Context,
        text: String,
        subject: String = KuralShareTemplate.PROJECT_TITLE,
        chooserTitle: String = context.getString(R.string.website_share_chooser)
    ): ShareOutcome {
        return try {
            val base = buildTextShareIntent(text = text, subject = subject)
            val chooser = Intent.createChooser(base, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            ShareOutcome.OpenedChooser("text/plain")
        } catch (_: ActivityNotFoundException) {
            ShareOutcome.Unavailable("No share app available")
        } catch (e: Exception) {
            ShareOutcome.Failed(e.localizedMessage ?: "Share failed")
        }
    }

    suspend fun shareImageNative(
        context: Context,
        kural: KuralEntity,
        language: AppLanguage = AppLanguage.TAMIL,
        translation: KuralTranslationEntry? = null
    ): ShareOutcome {
        return try {
            val file = renderAndCacheKuralPng(context, kural, language, translation)
            val uri = getFileProviderUri(context, file)
            val caption = KuralShareTemplate.buildShareText(context, kural, language, translation)
            val base = buildImageShareIntent(uri = uri, caption = caption)
            val chooser = Intent.createChooser(base, uiStringsFor(language).msgShareChooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
            ShareOutcome.OpenedChooser("image/png")
        } catch (_: ActivityNotFoundException) {
            ShareOutcome.Unavailable("No image share app available")
        } catch (e: Exception) {
            ShareOutcome.Failed(e.localizedMessage ?: "Image share failed")
        }
    }

    fun shareToWhatsAppText(context: Context, text: String): ShareOutcome {
        val pkg = findFirstInstalledPackage(context, listOf(PKG_WHATSAPP, PKG_WHATSAPP_BUSINESS))
        if (pkg != null) {
            val intent = buildTextShareIntent(
                text = text,
                subject = KuralShareTemplate.PROJECT_TITLE,
                targetPackage = pkg
            )
            try {
                context.startActivity(intent)
                return ShareOutcome.OpenedApp(targetPackage = pkg)
            } catch (_: ActivityNotFoundException) {
                // Fall through to wa.me browser fallback
            } catch (_: SecurityException) {
                // Fall through to wa.me browser fallback
            }
        }
        return openBrowserUrl(context, buildWhatsAppUrl(text))
    }

    suspend fun shareToWhatsAppImage(
        context: Context,
        kural: KuralEntity,
        language: AppLanguage = AppLanguage.TAMIL,
        translation: KuralTranslationEntry? = null
    ): ShareOutcome {
        val caption = KuralShareTemplate.buildShareText(context, kural, language, translation)
        val pkg = findFirstInstalledPackage(context, listOf(PKG_WHATSAPP, PKG_WHATSAPP_BUSINESS))
        if (pkg != null) {
            try {
                val file = renderAndCacheKuralPng(context, kural, language, translation)
                val uri = getFileProviderUri(context, file)
                val intent = buildImageShareIntent(uri = uri, caption = caption, targetPackage = pkg)
                context.startActivity(intent)
                return ShareOutcome.OpenedApp(targetPackage = pkg)
            } catch (_: ActivityNotFoundException) {
                // Fall through to browser text fallback
            } catch (_: Exception) {
                return openBrowserUrl(context, buildWhatsAppUrl(caption))
            }
        }
        return openBrowserUrl(context, buildWhatsAppUrl(caption))
    }

    fun shareToFacebookUrl(
        context: Context,
        url: String,
        quote: String? = null
    ): ShareOutcome {
        // Official Facebook sharer.php respects platform rules and never claims direct feed publishing
        return openBrowserUrl(context, buildFacebookSharerUrl(url, quote))
    }

    suspend fun shareToFacebook(
        context: Context,
        shareUrl: String,
        quote: String,
        kural: KuralEntity? = null,
        language: AppLanguage = AppLanguage.TAMIL,
        translation: KuralTranslationEntry? = null,
        preferImage: Boolean = false
    ): ShareOutcome {
        if (preferImage && kural != null && isPackageInstalled(context, PKG_FACEBOOK)) {
            try {
                val file = renderAndCacheKuralPng(context, kural, language, translation)
                val uri = getFileProviderUri(context, file)
                copyText(context, quote, "Facebook")
                val intent = buildImageShareIntent(uri = uri, caption = quote, targetPackage = PKG_FACEBOOK)
                context.startActivity(intent)
                return ShareOutcome.OpenedApp(targetPackage = PKG_FACEBOOK, captionCopied = true)
            } catch (_: ActivityNotFoundException) {
                // Fall through to sharer.php browser fallback
            } catch (_: Exception) {
                // Fall through to sharer.php browser fallback
            }
        }
        return shareToFacebookUrl(context, shareUrl, quote)
    }

    suspend fun shareToInstagram(
        context: Context,
        kural: KuralEntity,
        language: AppLanguage = AppLanguage.TAMIL,
        translation: KuralTranslationEntry? = null
    ): ShareOutcome {
        val caption = KuralShareTemplate.buildShareText(context, kural, language, translation)
        copyText(context, caption, "Instagram")

        if (isPackageInstalled(context, PKG_INSTAGRAM)) {
            try {
                val file = renderAndCacheKuralPng(context, kural, language, translation)
                val uri = getFileProviderUri(context, file)
                val intent = buildImageShareIntent(
                    uri = uri,
                    caption = caption,
                    targetPackage = PKG_INSTAGRAM
                )
                context.startActivity(intent)
                return ShareOutcome.OpenedApp(targetPackage = PKG_INSTAGRAM, captionCopied = true)
            } catch (_: ActivityNotFoundException) {
                // Fall through to gallery save fallback
            } catch (_: SecurityException) {
                // Fall through to gallery save fallback
            } catch (e: Exception) {
                return ShareOutcome.Failed(e.localizedMessage ?: "Instagram share failed")
            }
        }

        return when (val saved = saveKuralImageToGallery(context, kural, language, translation)) {
            is ShareOutcome.SavedImage -> saved.copy(captionCopied = true, usedFallback = true)
            else -> saved
        }
    }

    suspend fun shareToInstagramStory(
        context: Context,
        kural: KuralEntity,
        language: AppLanguage = AppLanguage.TAMIL,
        translation: KuralTranslationEntry? = null
    ): ShareOutcome {
        val caption = KuralShareTemplate.buildShareText(context, kural, language, translation)
        copyText(context, caption, "Instagram Story")

        if (isPackageInstalled(context, PKG_INSTAGRAM)) {
            try {
                val file = renderAndCacheKuralPng(context, kural, language, translation)
                val uri = getFileProviderUri(context, file)
                val storyIntent = buildInstagramStoryIntent(uri, context.packageName)
                if (storyIntent.resolveActivity(context.packageManager) != null) {
                    context.grantUriPermission(
                        PKG_INSTAGRAM,
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                    context.startActivity(storyIntent)
                    return ShareOutcome.OpenedApp(targetPackage = PKG_INSTAGRAM, captionCopied = true)
                }
            } catch (_: Exception) {
                // Fall through to standard Instagram share / save fallback
            }
        }
        return shareToInstagram(context, kural, language, translation)
    }

    fun shareToXText(
        context: Context,
        text: String,
        url: String
    ): ShareOutcome {
        val combined = "$text\n$url"
        if (isPackageInstalled(context, PKG_X_TWITTER)) {
            try {
                val intent = buildTextShareIntent(
                    text = combined,
                    subject = KuralShareTemplate.PROJECT_TITLE,
                    targetPackage = PKG_X_TWITTER
                )
                context.startActivity(intent)
                return ShareOutcome.OpenedApp(targetPackage = PKG_X_TWITTER)
            } catch (_: ActivityNotFoundException) {
                // Fall through to browser intent
            } catch (_: SecurityException) {
                // Fall through to browser intent
            }
        }
        return openBrowserUrl(context, buildXIntentUrl(text, url))
    }

    suspend fun shareToXImage(
        context: Context,
        kural: KuralEntity,
        language: AppLanguage = AppLanguage.TAMIL,
        translation: KuralTranslationEntry? = null
    ): ShareOutcome {
        val uiStrings = uiStringsFor(language)
        val colTitle = collectionLocalizedTitle(kural.collection, uiStrings)
        val shortText = buildShortXText(kural, colTitle)
        val url = KuralShareTemplate.buildKuralUrl(kural)
        if (isPackageInstalled(context, PKG_X_TWITTER)) {
            try {
                val file = renderAndCacheKuralPng(context, kural, language, translation)
                val uri = getFileProviderUri(context, file)
                val intent = buildImageShareIntent(
                    uri = uri,
                    caption = "$shortText\n$url",
                    targetPackage = PKG_X_TWITTER
                )
                context.startActivity(intent)
                return ShareOutcome.OpenedApp(targetPackage = PKG_X_TWITTER)
            } catch (_: ActivityNotFoundException) {
                // Fall through to browser intent
            } catch (_: Exception) {
                return openBrowserUrl(context, buildXIntentUrl(shortText, url))
            }
        }
        return openBrowserUrl(context, buildXIntentUrl(shortText, url))
    }
}
