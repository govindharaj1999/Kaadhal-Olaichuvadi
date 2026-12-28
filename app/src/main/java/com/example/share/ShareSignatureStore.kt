package com.example.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Persistent app-private store for the owner-editable copy & share signature
 * (signature text and optional signature image stamped on shared Kural cards).
 *
 * Kept strictly local inside app-private storage so protected Firebase rules
 * (`firestore.rules` and `storage.rules`) remain untouched. Writes are gated
 * in the UI and ViewModel/Activity strictly behind verified owner authentication.
 */
object ShareSignatureStore {

    private const val PREFS_NAME = "kaadhal_share_signature"
    private const val KEY_SIGNATURE_TEXT = "signature_text"
    private const val DIR_NAME = "share_signature"
    private const val IMAGE_FILE_NAME = "signature_image.png"
    private const val MAX_TEXT_LENGTH = 160
    private const val MAX_SAVED_WIDTH = 720
    private const val MAX_SAVED_HEIGHT = 280

    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    fun getSignatureText(context: Context): String {
        return runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_SIGNATURE_TEXT, "")
                .orEmpty()
                .trim()
        }.getOrDefault("")
    }

    fun saveSignatureText(context: Context, text: String) {
        val cleaned = text.trim().take(MAX_TEXT_LENGTH)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SIGNATURE_TEXT, cleaned)
            .apply()
        _revision.value = _revision.value + 1
    }

    fun getSignatureImageFile(context: Context): File {
        val dir = File(context.applicationContext.filesDir, DIR_NAME)
        return File(dir, IMAGE_FILE_NAME)
    }

    fun hasSignatureImage(context: Context): Boolean {
        val file = getSignatureImageFile(context)
        return file.exists() && file.length() > 0L
    }

    fun getSignatureBitmap(
        context: Context,
        maxWidth: Int = 340,
        maxHeight: Int = 110
    ): Bitmap? {
        val file = getSignatureImageFile(context)
        if (!file.exists() || file.length() <= 0L) return null
        return runCatching {
            decodeScaledBitmap(file.absolutePath, maxWidth, maxHeight)
        }.getOrNull()
    }

    suspend fun saveSignatureImageFromUri(context: Context, uri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val appContext = context.applicationContext
                val rawBytes = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("தேர்ந்தெடுத்த படத்தைத் திறக்க இயலவில்லை.")
                if (rawBytes.isEmpty()) {
                    throw IllegalStateException("காலியான படக் கோப்பு.")
                }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    throw IllegalStateException("செல்லுபடியாகாத பட வடிவம்.")
                }
                val sampleSize = calculateInSampleSize(
                    bounds.outWidth,
                    bounds.outHeight,
                    MAX_SAVED_WIDTH,
                    MAX_SAVED_HEIGHT
                )
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                    ?: throw IllegalStateException("படத்தைப் படிக்க முடியவில்லை.")
                val scaled = scaleDownIfNeeded(decoded, MAX_SAVED_WIDTH, MAX_SAVED_HEIGHT)
                saveSignatureBitmapInternal(appContext, scaled)
                if (scaled !== decoded) decoded.recycle()
                scaled.recycle()
            }
        }

    fun saveSignatureBitmap(context: Context, bitmap: Bitmap): Result<Unit> {
        return runCatching {
            val scaled = scaleDownIfNeeded(bitmap, MAX_SAVED_WIDTH, MAX_SAVED_HEIGHT)
            saveSignatureBitmapInternal(context.applicationContext, scaled)
            if (scaled !== bitmap) scaled.recycle()
        }
    }

    private fun saveSignatureBitmapInternal(appContext: Context, bitmap: Bitmap) {
        val dir = File(appContext.filesDir, DIR_NAME).apply { mkdirs() }
        val target = File(dir, IMAGE_FILE_NAME)
        val temp = File(dir, "$IMAGE_FILE_NAME.tmp")
        FileOutputStream(temp).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        if (target.exists()) target.delete()
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
        _revision.value = _revision.value + 1
    }

    fun clearSignatureImage(context: Context) {
        val file = getSignatureImageFile(context)
        if (file.exists()) {
            file.delete()
        }
        _revision.value = _revision.value + 1
    }

    fun clearAll(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SIGNATURE_TEXT)
            .apply()
        val file = getSignatureImageFile(context)
        if (file.exists()) {
            file.delete()
        }
        _revision.value = _revision.value + 1
    }

    /**
     * Appends the owner signature text on a clean new line only when non-blank.
     * Leaves [baseText] completely untouched when no signature is configured.
     */
    fun appendSignatureIfPresent(baseText: String, signatureText: String): String {
        val trimmedSig = signatureText.trim()
        if (trimmedSig.isEmpty()) return baseText
        if (baseText.isBlank()) return trimmedSig
        return "$baseText\n\n$trimmedSig"
    }

    private fun decodeScaledBitmap(path: String, maxWidth: Int, maxHeight: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxWidth, maxHeight)
        }
        val decoded = BitmapFactory.decodeFile(path, opts) ?: return null
        val scaled = scaleDownIfNeeded(decoded, maxWidth, maxHeight)
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxWidth: Int, maxHeight: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxWidth && h <= maxHeight) return bitmap
        val ratio = minOf(maxWidth.toFloat() / w.toFloat(), maxHeight.toFloat() / h.toFloat())
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
