package com.aistudio.kaadhalolai.tvmkqz.features.qrcode

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object QrCodeShareManager {

    private const val SHARED_QR_CACHE_DIR = "shared_qr"
    private const val SAVED_FOLDER_NAME = "KaadhalThirukkural"
    private const val SHARE_FILE_NAME = "kaadhal_thirukkural_qr.png"

    fun copyUrlToClipboard(context: Context, url: String): Result<Unit> = runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(
            ClipData.newPlainText(context.getString(R.string.qr_project_title), url)
        )
    }

    fun shareUrlAsText(context: Context, url: String): Result<Unit> = runCatching {
        val message = context.getString(R.string.qr_share_text_body, url)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.qr_project_title))
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(
            sendIntent,
            context.getString(R.string.qr_share_chooser_text)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    suspend fun shareQrImage(
        context: Context,
        url: String,
        qrBitmap: Bitmap
    ): Result<Uri> = runCatching {
        val file = withContext(Dispatchers.IO) {
            val cardBitmap = QrCodeGenerator.renderBrandedQrCard(context, url, qrBitmap)
            try {
                val outDir = File(context.cacheDir, SHARED_QR_CACHE_DIR).apply { mkdirs() }
                val outFile = File(outDir, SHARE_FILE_NAME)
                FileOutputStream(outFile).use { stream ->
                    check(cardBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        "Failed to encode QR share PNG."
                    }
                }
                outFile
            } finally {
                cardBitmap.recycle()
            }
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, context.getString(R.string.qr_share_text_body, url))
            clipData = ClipData.newUri(context.contentResolver, SHARE_FILE_NAME, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(
            shareIntent,
            context.getString(R.string.qr_share_chooser_image)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        uri
    }

    /**
     * Saves a high-resolution scannable PNG card into Pictures/KaadhalThirukkural using
     * Scoped Storage MediaStore on Android 10+ (no storage permission needed) and legacy
     * public Pictures directory on Android 7.0–9.0.
     */
    suspend fun saveQrImageToGallery(
        context: Context,
        url: String,
        qrBitmap: Bitmap
    ): Result<String> = runCatching {
        withContext(Dispatchers.IO) {
            val displayName = "Kaadhal_Thirukkural_QR_${System.currentTimeMillis()}.png"
            val cardBitmap = QrCodeGenerator.renderBrandedQrCard(context, url, qrBitmap)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            "${Environment.DIRECTORY_PICTURES}/$SAVED_FOLDER_NAME"
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: error("Could not create MediaStore image entry.")

                    try {
                        resolver.openOutputStream(uri)?.use { stream ->
                            check(cardBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                                "Failed to compress PNG output."
                            }
                        } ?: error("Could not open MediaStore output stream.")

                        values.clear()
                        values.put(MediaStore.Images.Media.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                        "${Environment.DIRECTORY_PICTURES}/$SAVED_FOLDER_NAME/$displayName"
                    } catch (e: Exception) {
                        resolver.delete(uri, null, null)
                        throw e
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val picturesDir = Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_PICTURES
                    )
                    val targetDir = File(picturesDir, SAVED_FOLDER_NAME).apply { mkdirs() }
                    val targetFile = File(targetDir, displayName)
                    FileOutputStream(targetFile).use { stream ->
                        check(cardBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                            "Failed to write QR PNG file."
                        }
                    }
                    MediaScannerConnection.scanFile(
                        context,
                        arrayOf(targetFile.absolutePath),
                        arrayOf("image/png"),
                        null
                    )
                    targetFile.absolutePath
                }
            } finally {
                cardBitmap.recycle()
            }
        }
    }
}
