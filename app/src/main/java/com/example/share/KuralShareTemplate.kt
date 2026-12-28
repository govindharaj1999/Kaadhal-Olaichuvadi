package com.example.share

import android.content.Context
import com.example.R
import com.example.data.AppLanguage
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralTranslationEntry
import com.example.ui.i18n.collectionLocalizedTitle
import com.example.ui.i18n.uiStringsFor

/**
 * Single centralized source of truth for official creator attribution and
 * reusable Kural sharing/copy formatting across all 1,330 entries in both collections
 * and all supported app languages (Tamil default, English, Hindi, and Eighth Schedule languages).
 */
object KuralShareTemplate {

    const val PROJECT_TITLE = "காதல் திருக்குறள்"
    const val CREATOR_TA = "சு. கோவிந்தராஜன்"
    const val CREATOR_EN = "Govindharaj"
    const val CREATOR_DISPLAY = "சு. கோவிந்தராஜன் (Govindharaj)"
    const val CREATOR_LOCATION = "தர்மபுரி, தமிழ்நாடு, இந்தியா"
    const val OFFICIAL_ATTRIBUTION = "சு. கோவிந்தராஜன் (Govindharaj) – தர்மபுரி, தமிழ்நாடு, இந்தியா"
    const val CLASSICAL_AUTHOR_THIRUVALLUVAR = "திருவள்ளுவர்"
    const val OFFICIAL_WEBSITE_URL = "https://damp-term-668c.govindharaj716.workers.dev/"
    const val OFFICIAL_WEBSITE_HOST = "damp-term-668c.govindharaj716.workers.dev"

    fun buildCollectionUrl(collection: KuralCollection): String {
        val colParam = when (collection) {
            KuralCollection.ORIGINAL_KAADHAL -> "original"
            KuralCollection.THIRUVALLUVAR -> "thiruvalluvar"
        }
        return "${OFFICIAL_WEBSITE_URL}?col=$colParam"
    }

    fun buildKuralUrl(kural: KuralEntity): String {
        val colParam = when (kural.collection) {
            KuralCollection.ORIGINAL_KAADHAL -> "original"
            KuralCollection.THIRUVALLUVAR -> "thiruvalluvar"
        }
        return "${OFFICIAL_WEBSITE_URL}?col=$colParam#verse/$colParam/${kural.kuralNumber}"
    }

    /**
     * Builds unified share/copy text using the active language translation when available.
     * When a non-Tamil language is selected without a translation, explicitly notes that
     * translation is unavailable and preserves the original Tamil Kural.
     */
    fun buildShareText(
        context: Context,
        kural: KuralEntity,
        language: AppLanguage = AppLanguage.TAMIL,
        translation: KuralTranslationEntry? = null
    ): String {
        val uiStrings = uiStringsFor(language)
        val projectTitle = if (language == AppLanguage.TAMIL) {
            context.getString(R.string.shared_dashboard_title)
        } else {
            uiStrings.shareProjectTitle
        }
        val attribution = context.getString(R.string.official_creator_attribution)
        val numberLabel = if (language == AppLanguage.TAMIL) {
            context.getString(R.string.label_kural_number_prefix)
        } else {
            uiStrings.kuralNumberPrefix
        }
        val meaningLabel = if (language == AppLanguage.TAMIL) {
            context.getString(R.string.label_meaning_heading)
        } else {
            uiStrings.meaningLabel
        }
        val collectionTitle = collectionLocalizedTitle(kural.collection, uiStrings)

        val collectionLine = buildString {
            append("$collectionTitle - $numberLabel: ${kural.kuralNumber}")
            if (kural.collection == KuralCollection.THIRUVALLUVAR) {
                val authorPrefix = if (language == AppLanguage.TAMIL) {
                    context.getString(R.string.label_original_author_prefix)
                } else {
                    uiStrings.shareOriginalAuthorLabel
                }
                val classicalAuthor = if (language == AppLanguage.TAMIL) {
                    context.getString(R.string.label_classical_author_thiruvalluvar)
                } else {
                    uiStrings.shareClassicalAuthor
                }
                append("\n$authorPrefix: $classicalAuthor")
            }
        }

        val signatureText = ShareSignatureStore.getSignatureText(context)

        if (language != AppLanguage.TAMIL && translation != null &&
            (translation.line1.isNotBlank() || translation.meaning.isNotBlank())
        ) {
            val baseText = buildString {
                appendLine(projectTitle)
                appendLine(attribution)
                appendLine()
                appendLine(collectionLine)
                appendLine("[${language.displayLabel}]")
                if (translation.needsReview) {
                    appendLine("(${uiStrings.translationNeedsReviewBadge})")
                }
                if (translation.line1.isNotBlank()) appendLine(translation.line1)
                if (translation.line2.isNotBlank()) appendLine(translation.line2)
                if (translation.meaning.isNotBlank()) {
                    appendLine()
                    appendLine("${uiStrings.meaningLabel}: ${translation.meaning}")
                }
                appendLine()
                appendLine("${uiStrings.originalTamilHeading}:")
                appendLine(kural.line1)
                appendLine(kural.line2)
                appendLine()
                append(OFFICIAL_WEBSITE_URL)
            }
            return ShareSignatureStore.appendSignatureIfPresent(baseText, signatureText)
        }

        val baseText = buildString {
            appendLine(projectTitle)
            appendLine(attribution)
            appendLine()
            appendLine(collectionLine)
            if (language != AppLanguage.TAMIL) {
                appendLine("[${language.displayLabel}: ${uiStrings.translationUnavailableShort}]")
            }
            appendLine(kural.line1)
            appendLine(kural.line2)
            appendLine()
            appendLine("$meaningLabel: ${kural.meaning}")
            append(OFFICIAL_WEBSITE_URL)
        }
        return ShareSignatureStore.appendSignatureIfPresent(baseText, signatureText)
    }
}
