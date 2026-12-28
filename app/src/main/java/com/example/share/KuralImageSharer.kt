package com.example.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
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
import com.example.data.KuralSection
import com.example.data.KuralTranslationEntry
import com.example.ui.i18n.sectionLocalizedTitle
import com.example.ui.i18n.uiStringsFor
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object KuralImageSharer {

    suspend fun shareDashboardAsImage(
        context: Context,
        kural: KuralEntity,
        language: AppLanguage = AppLanguage.TAMIL,
        translation: KuralTranslationEntry? = null
    ): Result<Unit> =
        shareInternal(
            context = context,
            kural = kural,
            language = language,
            translation = translation,
            isDashboardShare = true,
            outputFileName = "dashboard_${kural.collectionId}_kural_${kural.kuralNumber}_${language.code}.png"
        )

    suspend fun shareKuralAsImage(
        context: Context,
        kural: KuralEntity,
        language: AppLanguage = AppLanguage.TAMIL,
        translation: KuralTranslationEntry? = null
    ): Result<Unit> =
        shareInternal(
            context = context,
            kural = kural,
            language = language,
            translation = translation,
            isDashboardShare = false,
            outputFileName = "${kural.collectionId}_kural_${kural.kuralNumber}_${language.code}.png"
        )

    internal fun buildShareCaption(
        context: Context,
        kural: KuralEntity,
        isDashboardShare: Boolean = false,
        language: AppLanguage = AppLanguage.TAMIL,
        translation: KuralTranslationEntry? = null
    ): String = KuralShareTemplate.buildShareText(
        context = context,
        kural = kural,
        language = language,
        translation = translation
    )

    private suspend fun shareInternal(
        context: Context,
        kural: KuralEntity,
        language: AppLanguage,
        translation: KuralTranslationEntry?,
        isDashboardShare: Boolean,
        outputFileName: String
    ): Result<Unit> {
        return runCatching {
            val file = withContext(Dispatchers.IO) {
                val bitmap = renderKuralScrollBitmap(
                    context = context,
                    kural = kural,
                    isDashboardShare = isDashboardShare,
                    language = language,
                    translation = translation
                )
                val outDir = File(context.cacheDir, "shared_kurals").apply { mkdirs() }
                val outFile = File(outDir, outputFileName)
                FileOutputStream(outFile).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                bitmap.recycle()
                outFile
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    buildShareCaption(
                        context = context,
                        kural = kural,
                        isDashboardShare = isDashboardShare,
                        language = language,
                        translation = translation
                    )
                )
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
    }

    internal fun renderKuralScrollBitmap(
        context: Context,
        kural: KuralEntity,
        isDashboardShare: Boolean = false,
        language: AppLanguage = AppLanguage.TAMIL,
        translation: KuralTranslationEntry? = null
    ): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val tamilSerif = ResourcesCompat.getFont(context, R.font.noto_serif_tamil)
            ?: Typeface.SERIF
        val tamilSans = ResourcesCompat.getFont(context, R.font.noto_sans_tamil)
            ?: Typeface.SANS_SERIF

        val hasTranslation = language != AppLanguage.TAMIL && translation != null &&
            (translation.line1.isNotBlank() || translation.meaning.isNotBlank())
        val verseSerif = if (hasTranslation) Typeface.SERIF else tamilSerif
        val verseSans = if (hasTranslation) Typeface.SANS_SERIF else tamilSans
        val textDirHeuristic = if (hasTranslation && language.isRtl) {
            TextDirectionHeuristics.RTL
        } else {
            TextDirectionHeuristics.FIRSTSTRONG_LTR
        }
        val uiStrings = uiStringsFor(language)

        // Warm palm-leaf parchment canvas
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFFFBF5E8.toInt(), 0xFFF3E6CA.toInt(), 0xFFF8F0DC.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle horizontal palm-fiber lines
        val fiberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x138B6B36
            strokeWidth = 2f
        }
        var y = 36f
        while (y < height) {
            canvas.drawLine(0f, y, width.toFloat(), y, fiberPaint)
            y += 28f
        }

        // Collection-specific portrait blended seamlessly onto upper parchment
        val portraitRes = when (kural.collection) {
            KuralCollection.ORIGINAL_KAADHAL -> R.drawable.permanent_love_portrait
            KuralCollection.THIRUVALLUVAR -> R.drawable.img_thiruvalluvar_portrait
        }
        val portraitBitmap = BitmapFactory.decodeResource(context.resources, portraitRes)
        if (portraitBitmap != null) {
            val targetHeight = height * 0.62f
            val scale = maxOf(
                width.toFloat() / portraitBitmap.width.toFloat(),
                targetHeight / portraitBitmap.height.toFloat()
            )
            val drawW = portraitBitmap.width * scale
            val drawH = portraitBitmap.height * scale
            val left = (width - drawW) / 2f
            val top = height * 0.04f
            val dstRect = RectF(left, top, left + drawW, top + drawH)

            val sketchPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = 105
                xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
            }
            canvas.drawBitmap(portraitBitmap, null, dstRect, sketchPaint)
            portraitBitmap.recycle()

            val fadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, height * 0.54f, 0f, height.toFloat(),
                    intArrayOf(0x00F8F0DC, 0xCCF8F0DC.toInt(), 0xFFF8F0DC.toInt()),
                    floatArrayOf(0f, 0.60f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, height * 0.54f, width.toFloat(), height.toFloat(), fadePaint)
        }

        // Open editorial golden hairline dividers
        val hairlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD2BA88.toInt()
            strokeWidth = 2.5f
        }
        canvas.drawLine(120f, 84f, width - 120f, 84f, hairlinePaint)

        val projectTitle = if (language == AppLanguage.TAMIL) {
            context.getString(R.string.shared_dashboard_title)
        } else {
            uiStrings.shareProjectTitle
        }
        val creatorName = context.getString(R.string.official_creator_display)
        val creatorLocation = context.getString(R.string.about_location_value)

        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(if (language == AppLanguage.TAMIL) tamilSerif else Typeface.SERIF, Typeface.BOLD)
            color = 0xFF8C1D18.toInt()
            textSize = 46f
            textAlign = Paint.Align.CENTER
            setShadowLayer(8f, 0f, 0f, 0xDDFBF5E8.toInt())
        }
        canvas.drawText(projectTitle, width / 2f, 142f, headerPaint)

        val creatorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tamilSans, Typeface.NORMAL)
            color = 0xFF966014.toInt()
            textSize = 27f
            letterSpacing = 0.04f
            textAlign = Paint.Align.CENTER
            setShadowLayer(6f, 0f, 0f, 0xE6FBF5E8.toInt())
        }
        val creatorY = 188f
        val creatorHalfWidth = creatorPaint.measureText(creatorName) / 2f
        val ornamentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFC59643.toInt()
            strokeWidth = 2f
        }
        val lineGap = 18f
        val lineLength = 54f
        val lineMidY = creatorY - 9f
        val leftEnd = (width / 2f - creatorHalfWidth - lineGap).coerceAtLeast(100f)
        val leftStart = (leftEnd - lineLength).coerceAtLeast(60f)
        val rightStart = (width / 2f + creatorHalfWidth + lineGap).coerceAtMost(width - 100f)
        val rightEnd = (rightStart + lineLength).coerceAtMost(width - 60f)
        if (leftEnd - leftStart >= 16f) {
            canvas.drawLine(leftStart, lineMidY, leftEnd, lineMidY, ornamentPaint)
            canvas.drawLine(rightStart, lineMidY, rightEnd, lineMidY, ornamentPaint)
        }
        canvas.drawText(creatorName, width / 2f, creatorY, creatorPaint)

        val locationPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tamilSans
            color = 0xFF6B4E2E.toInt()
            textSize = 21f
            textAlign = Paint.Align.CENTER
            setShadowLayer(5f, 0f, 0f, 0xE6FBF5E8.toInt())
        }
        canvas.drawText(creatorLocation, width / 2f, 222f, locationPaint)

        val metaY = 270f
        val chapterY = 310f
        val dividerBelowHeaderY = 346f
        val sealY = 394f

        val sectionTitle = sectionLocalizedTitle(
            section = KuralSection.fromId(kural.sectionId),
            language = language,
            translationEntry = if (hasTranslation) translation else null
        )
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(if (language == AppLanguage.TAMIL) tamilSans else Typeface.SANS_SERIF, Typeface.BOLD)
            color = 0xFF5D442F.toInt()
            textSize = 29f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "${uiStrings.kuralNumberPrefix}: ${kural.kuralNumber}  •  $sectionTitle",
            width / 2f,
            metaY,
            metaPaint
        )

        val chapterPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (language == AppLanguage.TAMIL) tamilSans else Typeface.SANS_SERIF
            color = 0xFFB87918.toInt()
            textSize = 25f
            textAlign = Paint.Align.CENTER
        }
        val shareChapterName = if (language != AppLanguage.TAMIL) {
            translation?.chapterName?.takeIf { it.isNotBlank() } ?: kural.chapterName
        } else {
            kural.chapterName
        }
        canvas.drawText("${uiStrings.chapterLabel}: $shareChapterName", width / 2f, chapterY, chapterPaint)

        canvas.drawLine(160f, dividerBelowHeaderY, width - 160f, dividerBelowHeaderY, hairlinePaint)

        val sealPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(if (language != AppLanguage.TAMIL) Typeface.SANS_SERIF else tamilSans, Typeface.BOLD)
            color = 0xFF3E5A2B.toInt()
            textSize = 23f
            textAlign = Paint.Align.CENTER
        }
        val sealText = when {
            hasTranslation -> "• ${language.displayLabel} • ${if (kural.collection == KuralCollection.ORIGINAL_KAADHAL) uiStrings.originalCollectionTitle else uiStrings.thiruvalluvarCollectionTitle} •"
            language != AppLanguage.TAMIL -> "• ${language.englishName}: ${uiStrings.translationUnavailableShort} •"
            kural.collection == KuralCollection.ORIGINAL_KAADHAL -> uiStrings.shareOriginalSealLabel
            else -> uiStrings.shareClassicSealLabel
        }
        canvas.drawText(sealText, width / 2f, sealY, sealPaint)

        // Primary couplet (translated when available, else original Tamil)
        val coupletLine1 = if (hasTranslation && translation.line1.isNotBlank()) translation.line1 else kural.line1
        val coupletLine2 = if (hasTranslation && translation.line2.isNotBlank()) translation.line2 else kural.line2
        val coupletText = "$coupletLine1\n$coupletLine2"
        val coupletPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(verseSerif, Typeface.BOLD)
            color = 0xFF21140B.toInt()
            textSize = if (hasTranslation) 38f else 40f
            setShadowLayer(10f, 0f, 0f, 0xE8F8F0DC.toInt())
        }
        val coupletLayout = StaticLayout.Builder
            .obtain(coupletText, 0, coupletText.length, coupletPaint, width - 160)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(textDirHeuristic)
            .setLineSpacing(16f, 1.15f)
            .build()

        canvas.save()
        val coupletTop = 445f + ((200f - coupletLayout.height) / 2f).coerceAtLeast(0f)
        canvas.translate(80f, coupletTop)
        coupletLayout.draw(canvas)
        canvas.restore()

        canvas.drawLine(160f, 700f, width - 160f, 700f, hairlinePaint)

        val meaningHeading = if (hasTranslation) uiStrings.meaningLabel else "பொருள்"
        val meaningBody = if (hasTranslation && translation.meaning.isNotBlank()) translation.meaning else kural.meaning

        val meaningHeadingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(verseSerif, Typeface.BOLD)
            color = 0xFF8C1D18.toInt()
            textSize = 34f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(meaningHeading, width / 2f, 766f, meaningHeadingPaint)

        val meaningPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = verseSans
            color = 0xFF2A1B10.toInt()
            textSize = 30f
        }
        val meaningLayout = StaticLayout.Builder
            .obtain(meaningBody, 0, meaningBody.length, meaningPaint, width - 180)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(textDirHeuristic)
            .setLineSpacing(12f, 1.18f)
            .build()

        canvas.save()
        canvas.translate(90f, 816f)
        meaningLayout.draw(canvas)
        canvas.restore()

        // When showing a translation, also keep a compact original Tamil line preserved near bottom
        val signatureBitmap = ShareSignatureStore.getSignatureBitmap(context, maxWidth = 300, maxHeight = 76)
        val signatureText = ShareSignatureStore.getSignatureText(context)
        val hasSignatureVisual = signatureBitmap != null || signatureText.isNotBlank()

        if (hasTranslation) {
            val refPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = tamilSans
                color = 0xFF5D442F.toInt()
                textSize = 22f
            }
            val tamilRef = "${kural.line1}\n${kural.line2}"
            val refLayout = StaticLayout.Builder
                .obtain(tamilRef, 0, tamilRef.length, refPaint, width - 180)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(TextDirectionHeuristics.LTR)
                .setLineSpacing(6f, 1.1f)
                .build()
            val refAnchor = if (hasSignatureVisual) height - 305f else height - 250f
            canvas.save()
            canvas.translate(90f, refAnchor.coerceAtLeast(816f + meaningLayout.height + 24f))
            refLayout.draw(canvas)
            canvas.restore()
        }

        // Optional owner-editable signature stamp (image + text) positioned cleanly above footer rule
        if (hasSignatureVisual) {
            var sigBottomY = height - 170f
            if (signatureText.isNotBlank()) {
                val sigTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.create(
                        if (language == AppLanguage.TAMIL) tamilSerif else Typeface.SERIF,
                        Typeface.ITALIC
                    )
                    color = 0xFF6B4E2E.toInt()
                    textSize = 24f
                    textAlign = Paint.Align.CENTER
                }
                val displaySig = if (signatureText.length > 64) {
                    signatureText.take(63) + "…"
                } else {
                    signatureText
                }
                canvas.drawText(displaySig, width / 2f, sigBottomY, sigTextPaint)
                sigBottomY -= 30f
            }
            if (signatureBitmap != null) {
                val drawW = signatureBitmap.width.toFloat()
                val drawH = signatureBitmap.height.toFloat()
                val maxW = 260f
                val maxH = 72f
                val ratio = minOf(maxW / drawW, maxH / drawH, 1f)
                val targetW = drawW * ratio
                val targetH = drawH * ratio
                val left = (width - targetW) / 2f
                val top = (sigBottomY - targetH).coerceAtLeast(height - 275f)
                val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(
                    signatureBitmap,
                    null,
                    RectF(left, top, left + targetW, top + targetH),
                    sigPaint
                )
                signatureBitmap.recycle()
            }
        }

        canvas.drawLine(120f, height - 155f, width - 120f, height - 155f, hairlinePaint)

        // Bottom app signature
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(if (language == AppLanguage.TAMIL) tamilSerif else Typeface.SERIF, Typeface.BOLD)
            color = 0xFF8C1D18.toInt()
            textSize = 33f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(uiStrings.shareAppFooter, width / 2f, height - 96f, footerPaint)

        return bitmap
    }
}
