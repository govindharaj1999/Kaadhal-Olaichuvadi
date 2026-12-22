package com.aistudio.kaadhalolai.tvmkqz.features.qrcode

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.net.URI

sealed interface QrUrlValidationResult {
    data class Valid(val normalizedUrl: String) : QrUrlValidationResult
    data object Empty : QrUrlValidationResult
    data object InvalidScheme : QrUrlValidationResult
    data object InvalidUrl : QrUrlValidationResult
}

object QrCodeGenerator {

    const val DEFAULT_QR_SIZE_PX = 1024
    const val DEFAULT_QUIET_ZONE_MODULES = 4
    private const val SHARE_CARD_WIDTH = 1080
    private const val SHARE_CARD_HEIGHT = 1350

    /**
     * Validates that [rawUrl] is a well-formed public HTTPS URL.
     * Rejects blank values, non-HTTPS schemes (e.g. http://, upi://, javascript:),
     * missing hosts, localhost/invalid hosts, embedded whitespace, or userinfo.
     */
    fun validateHttpsUrl(rawUrl: String): QrUrlValidationResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return QrUrlValidationResult.Empty

        if (!trimmed.startsWith("https://", ignoreCase = true)) {
            return QrUrlValidationResult.InvalidScheme
        }

        if (trimmed.any { it.isWhitespace() || it.isISOControl() }) {
            return QrUrlValidationResult.InvalidUrl
        }

        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return QrUrlValidationResult.InvalidUrl
        }

        val scheme = uri.scheme?.lowercase()
        val host = uri.host
        if (scheme != "https" || host.isNullOrBlank() || !host.contains(".") || !uri.rawUserInfo.isNullOrEmpty()) {
            return QrUrlValidationResult.InvalidUrl
        }

        if (host.startsWith(".") || host.endsWith(".") || host.contains("..")) {
            return QrUrlValidationResult.InvalidUrl
        }

        return QrUrlValidationResult.Valid(trimmed)
    }

    /**
     * Generates a pure high-resolution, high-contrast QR bitmap with a standard white quiet zone
     * suitable for Android Camera, Google Lens, and general QR scanner apps.
     */
    fun generateQrBitmap(
        url: String,
        sizePx: Int = DEFAULT_QR_SIZE_PX,
        quietZoneModules: Int = DEFAULT_QUIET_ZONE_MODULES
    ): Result<Bitmap> = runCatching {
        val validated = when (val result = validateHttpsUrl(url)) {
            is QrUrlValidationResult.Valid -> result.normalizedUrl
            QrUrlValidationResult.Empty -> error("URL cannot be empty.")
            QrUrlValidationResult.InvalidScheme -> error("URL must start with https://.")
            QrUrlValidationResult.InvalidUrl -> error("URL is not a valid HTTPS address.")
        }

        require(sizePx >= 256) { "QR size must be at least 256 px." }
        require(quietZoneModules >= 4) { "Quiet zone must be at least 4 modules." }

        val hints = mapOf<EncodeHintType, Any>(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to quietZoneModules
        )

        val matrix = QRCodeWriter().encode(
            validated,
            BarcodeFormat.QR_CODE,
            sizePx,
            sizePx,
            hints
        )

        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        val darkColor = Color.rgb(0x11, 0x11, 0x11)
        val whiteColor = Color.WHITE

        for (y in 0 until height) {
            val rowOffset = y * width
            for (x in 0 until width) {
                pixels[rowOffset + x] = if (matrix.get(x, y)) darkColor else whiteColor
            }
        }

        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    /**
     * Renders a branded palm-leaf share/save card embedding the pure white-bordered QR bitmap
     * so saved and shared PNG images retain full scannability and project identity.
     */
    fun renderBrandedQrCard(
        context: Context,
        url: String,
        qrBitmap: Bitmap
    ): Bitmap {
        val card = Bitmap.createBitmap(
            SHARE_CARD_WIDTH,
            SHARE_CARD_HEIGHT,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(card)

        val serifTypeface = ResourcesCompat.getFont(context, R.font.noto_serif_tamil)
            ?: Typeface.SERIF
        val sansTypeface = ResourcesCompat.getFont(context, R.font.noto_sans_tamil)
            ?: Typeface.SANS_SERIF

        // Warm parchment background matching the app's editorial aesthetic
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, SHARE_CARD_WIDTH.toFloat(), SHARE_CARD_HEIGHT.toFloat(),
                intArrayOf(0xFFFBF5E8.toInt(), 0xFFF3E6CA.toInt(), 0xFFF8F0DC.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, SHARE_CARD_WIDTH.toFloat(), SHARE_CARD_HEIGHT.toFloat(), bgPaint)

        // Subtle palm-fiber texture lines
        val fiberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x138B6B36
            strokeWidth = 2f
        }
        var y = 36f
        while (y < SHARE_CARD_HEIGHT) {
            canvas.drawLine(0f, y, SHARE_CARD_WIDTH.toFloat(), y, fiberPaint)
            y += 28f
        }

        val hairlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD2BA88.toInt()
            strokeWidth = 2.5f
        }
        canvas.drawLine(110f, 84f, SHARE_CARD_WIDTH - 110f, 84f, hairlinePaint)

        // Project title: காதல் திருக்குறள்
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(serifTypeface, Typeface.BOLD)
            color = 0xFF8C1D18.toInt()
            textSize = 54f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            context.getString(R.string.qr_project_title),
            SHARE_CARD_WIDTH / 2f,
            158f,
            titlePaint
        )

        // Creator line: கோவிந்தராஜ் – தர்மபுரி, தமிழ்நாடு
        val creatorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            color = 0xFF966014.toInt()
            textSize = 29f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            context.getString(R.string.qr_creator_line),
            SHARE_CARD_WIDTH / 2f,
            210f,
            creatorPaint
        )

        canvas.drawLine(160f, 248f, SHARE_CARD_WIDTH - 160f, 248f, hairlinePaint)

        // High-contrast pure white frame around QR bitmap for guaranteed quiet zone
        val qrFrameSize = 760f
        val frameLeft = (SHARE_CARD_WIDTH - qrFrameSize) / 2f
        val frameTop = 298f
        val frameRect = RectF(frameLeft, frameTop, frameLeft + qrFrameSize, frameTop + qrFrameSize)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD2BA88.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(frameRect, 32f, 32f, whiteFill)
        canvas.drawRoundRect(frameRect, 32f, 32f, borderPaint)

        val innerPad = 36f
        val qrDst = RectF(
            frameLeft + innerPad,
            frameTop + innerPad,
            frameLeft + qrFrameSize - innerPad,
            frameTop + qrFrameSize - innerPad
        )
        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isFilterBitmap = false
            isDither = false
        }
        canvas.drawBitmap(qrBitmap, null, qrDst, bitmapPaint)

        // URL text wrapped neatly underneath QR card
        val urlPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
            color = 0xFF2A1B10.toInt()
            textSize = 26f
        }
        val urlLayout = StaticLayout.Builder
            .obtain(url, 0, url.length, urlPaint, SHARE_CARD_WIDTH - 140)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(6f, 1.1f)
            .build()
        canvas.save()
        canvas.translate(70f, frameTop + qrFrameSize + 44f)
        urlLayout.draw(canvas)
        canvas.restore()

        val footerY = SHARE_CARD_HEIGHT - 96f
        canvas.drawLine(120f, footerY - 46f, SHARE_CARD_WIDTH - 120f, footerY - 46f, hairlinePaint)

        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            color = 0xFF3E5A2B.toInt()
            textSize = 25f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            context.getString(R.string.qr_official_badge),
            SHARE_CARD_WIDTH / 2f,
            footerY,
            badgePaint
        )

        return card
    }
}
