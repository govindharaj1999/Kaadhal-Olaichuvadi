package com.example.share

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.AppLanguage
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.ui.i18n.uiStringsFor
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Generates, caches, saves (MediaStore zero-permission on Android 10+), and shares
 * dark slate & sky-blue visual Kural image cards directly inside Ask Kaadhal AI replies.
 */
object AiKuralCardGenerator {

    const val OFFICIAL_ATTRIBUTION_DATE = "19/12/2026"
    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1350
    private const val CACHE_DIR_NAME = "shared_kurals"

    private val CARD_REQUEST_TRIGGERS = listOf(
        "படமாக", "படம் உருவாக்கு", "படம் கொடு", "போஸ்டர்", "வால்பேப்பர்", "கார்டு",
        "generate photo", "generate image", "make image", "create image",
        "create card", "kural card", "share card", "poster", "wallpaper",
        "photo card", "padam", "padamaaga"
    )

    fun wantsGeneratedCard(userMessage: String): Boolean {
        val lower = userMessage.trim().lowercase()
        return CARD_REQUEST_TRIGGERS.any { it in lower }
    }

    fun extractCardQuote(aiReply: String, maxChars: Int = 220): String {
        val cleaned = aiReply
            .replace(Regex("[*#`_>]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isEmpty()) return ""
        if (cleaned.length <= maxChars) return cleaned
        val cut = cleaned.take(maxChars)
        val lastBreak = maxOf(
            cut.lastIndexOf('.'),
            cut.lastIndexOf('!'),
            cut.lastIndexOf('?'),
            cut.lastIndexOf(' ')
        )
        return (if (lastBreak > maxChars / 2) cut.take(lastBreak) else cut).trimEnd() + "…"
    }

    suspend fun generateAndCacheCard(
        context: Context,
        messageId: String,
        kural: KuralEntity?,
        aiReply: String,
        language: AppLanguage
    ): Result<File> = runCatching {
        withContext(Dispatchers.IO) {
            val safeId = messageId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(24).ifBlank { "card" }
            val quote = extractCardQuote(aiReply)
            val bitmap = renderAiCardBitmap(
                context = context,
                kural = kural,
                aiQuote = quote,
                language = language
            )
            val outDir = File(context.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
            val outFile = File(outDir, "kaadhal_ai_card_${safeId}.png")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            bitmap.recycle()
            outFile
        }
    }

    suspend fun saveCardToGallery(
        context: Context,
        sourceFile: File,
        displayName: String = "Kaadhal_AI_${System.currentTimeMillis()}.png"
    ): Result<Uri> = runCatching {
        withContext(Dispatchers.IO) {
            check(sourceFile.exists() && sourceFile.canRead()) { "Generated card file not found." }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/KaadhalOlaichuvadi"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Unable to create MediaStore entry.")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        sourceFile.inputStream().use { input -> input.copyTo(out) }
                    } ?: error("Unable to open MediaStore output stream.")
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    uri
                } catch (e: Exception) {
                    resolver.delete(uri, null, null)
                    throw e
                }
            } else {
                // Zero-permission fallback on API 24-28: expose via FileProvider URI
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    sourceFile
                )
            }
        }
    }

    fun shareCardFile(
        context: Context,
        file: File,
        kural: KuralEntity?,
        aiQuote: String,
        language: AppLanguage
    ): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val caption = buildShareCaption(kural, aiQuote)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(
            shareIntent,
            uiStringsFor(language).msgShareChooserTitle
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    internal fun buildShareCaption(kural: KuralEntity?, aiQuote: String): String = buildString {
        appendLine("காதல் ஓலைச்சுவடி • காதல் AI துணை")
        if (kural != null) {
            val col = when (kural.collection) {
                KuralCollection.ORIGINAL_KAADHAL -> "காதல் திருக்குறள்"
                KuralCollection.THIRUVALLUVAR -> "திருவள்ளுவர் திருக்குறள்"
            }
            appendLine("$col • குறள் ${kural.kuralNumber}")
            appendLine(kural.line1)
            appendLine(kural.line2)
            appendLine()
        }
        if (aiQuote.isNotBlank()) {
            appendLine(aiQuote)
            appendLine()
        }
        append("சு. கோவிந்தராஜன் (Govindharaj) • தர்மபுரி, தமிழ்நாடு • $OFFICIAL_ATTRIBUTION_DATE")
    }

    internal fun renderAiCardBitmap(
        context: Context,
        kural: KuralEntity?,
        aiQuote: String,
        language: AppLanguage = AppLanguage.TAMIL
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val tamilSerif = ResourcesCompat.getFont(context, R.font.noto_serif_tamil) ?: Typeface.SERIF
        val tamilSans = ResourcesCompat.getFont(context, R.font.noto_sans_tamil) ?: Typeface.SANS_SERIF
        val textDir = if (language.isRtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.FIRSTSTRONG_LTR

        // Dark slate gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(),
                intArrayOf(0xFF0B1220.toInt(), 0xFF0F172A.toInt(), 0xFF172538.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), bgPaint)

        // Subtle sky-blue radial ambient glow at top
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.RadialGradient(
                CARD_WIDTH / 2f, 220f, 520f,
                intArrayOf(0x3838BDF8, 0x140EA5E9, 0x000F172A),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(CARD_WIDTH / 2f, 220f, 520f, glowPaint)

        // Outer editorial frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0x6638BDF8
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(
            RectF(42f, 42f, CARD_WIDTH - 42f, CARD_HEIGHT - 42f),
            36f, 36f, framePaint
        )

        val innerFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0x267DD3FC
            strokeWidth = 1.5f
        }
        canvas.drawRoundRect(
            RectF(58f, 58f, CARD_WIDTH - 58f, CARD_HEIGHT - 58f),
            28f, 28f, innerFramePaint
        )

        // Top pill badge
        val badgeRect = RectF(270f, 96f, CARD_WIDTH - 270f, 152f)
        val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x2238BDF8
        }
        val badgeBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0xAA38BDF8.toInt()
            strokeWidth = 2f
        }
        canvas.drawRoundRect(badgeRect, 28f, 28f, badgeBg)
        canvas.drawRoundRect(badgeRect, 28f, 28f, badgeBorder)

        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tamilSans, Typeface.BOLD)
            color = 0xFF7DD3FC.toInt()
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("காதல் ஓலைச்சுவடி • காதல் AI", CARD_WIDTH / 2f, 133f, badgePaint)

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x5538BDF8
            strokeWidth = 2f
        }

        var cursorY = 220f

        if (kural != null) {
            val collectionLabel = when (kural.collection) {
                KuralCollection.ORIGINAL_KAADHAL -> "காதல் திருக்குறள்"
                KuralCollection.THIRUVALLUVAR -> "திருவள்ளுவர் திருக்குறள்"
            }
            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(tamilSans, Typeface.BOLD)
                color = 0xFF38BDF8.toInt()
                textSize = 27f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "$collectionLabel  •  குறள் ${kural.kuralNumber}",
                CARD_WIDTH / 2f,
                cursorY,
                metaPaint
            )
            cursorY += 42f

            val chapterPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = tamilSans
                color = 0xFF94A3B8.toInt()
                textSize = 23f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(kural.chapterName, CARD_WIDTH / 2f, cursorY, chapterPaint)
            cursorY += 40f

            // Kural glass card
            val coupletText = "${kural.line1}\n${kural.line2}"
            val coupletPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(tamilSerif, Typeface.BOLD)
                color = 0xFFF8FAFC.toInt()
                textSize = 37f
            }
            val coupletLayout = StaticLayout.Builder
                .obtain(coupletText, 0, coupletText.length, coupletPaint, CARD_WIDTH - 210)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(TextDirectionHeuristics.LTR)
                .setLineSpacing(14f, 1.18f)
                .build()

            val kuralCardTop = cursorY
            val kuralCardBottom = kuralCardTop + coupletLayout.height + 84f
            val kuralRect = RectF(88f, kuralCardTop, CARD_WIDTH - 88f, kuralCardBottom)
            val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xCC1E293B.toInt()
            }
            val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = 0x7738BDF8
                strokeWidth = 2f
            }
            canvas.drawRoundRect(kuralRect, 26f, 26f, cardBg)
            canvas.drawRoundRect(kuralRect, 26f, 26f, cardStroke)

            canvas.save()
            canvas.translate(105f, kuralCardTop + 42f)
            coupletLayout.draw(canvas)
            canvas.restore()

            cursorY = kuralCardBottom + 48f
        } else {
            cursorY += 40f
        }

        // Sky-blue divider
        canvas.drawLine(220f, cursorY, CARD_WIDTH - 220f, cursorY, dividerPaint)
        cursorY += 54f

        // Quote section heading
        val quoteHeadingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tamilSans, Typeface.BOLD)
            color = 0xFF7DD3FC.toInt()
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("சிந்தனை & வழிகாட்டல்", CARD_WIDTH / 2f, cursorY, quoteHeadingPaint)
        cursorY += 40f

        val quoteText = aiQuote.ifBlank { kural?.meaning.orEmpty() }
        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (language == AppLanguage.TAMIL) tamilSerif else Typeface.SERIF
            color = 0xFFE2E8F0.toInt()
            textSize = 31f
        }
        val quoteLayout = StaticLayout.Builder
            .obtain(quoteText, 0, quoteText.length, quotePaint, CARD_WIDTH - 200)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(textDir)
            .setLineSpacing(12f, 1.24f)
            .setMaxLines(9)
            .build()

        val maxQuoteSpace = (CARD_HEIGHT - 220f - cursorY).coerceAtLeast(100f)
        val quoteY = cursorY + ((maxQuoteSpace - quoteLayout.height) / 2f).coerceAtLeast(0f)
        canvas.save()
        canvas.translate(100f, quoteY)
        quoteLayout.draw(canvas)
        canvas.restore()

        // Footer divider & Govindharaj attribution (19/12/2026)
        canvas.drawLine(120f, CARD_HEIGHT - 176f, CARD_WIDTH - 120f, CARD_HEIGHT - 176f, dividerPaint)

        val authorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tamilSans, Typeface.BOLD)
            color = 0xFF38BDF8.toInt()
            textSize = 27f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "சு. கோவிந்தராஜன் (Govindharaj) • $OFFICIAL_ATTRIBUTION_DATE",
            CARD_WIDTH / 2f,
            CARD_HEIGHT - 122f,
            authorPaint
        )

        val subFooterPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tamilSans
            color = 0xFF94A3B8.toInt()
            textSize = 21f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "தர்மபுரி, தமிழ்நாடு, இந்தியா  •  காதல் ஓலைச்சுவடி",
            CARD_WIDTH / 2f,
            CARD_HEIGHT - 84f,
            subFooterPaint
        )

        return bitmap
    }
}
