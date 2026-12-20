package com.example.share

import android.content.Context
import com.example.R
import com.example.data.KuralCollection
import com.example.data.KuralEntity

/**
 * Single centralized source of truth for official creator attribution and
 * reusable Kural sharing/copy formatting across all 1,330 entries in both collections.
 */
object KuralShareTemplate {

    const val PROJECT_TITLE = "காதல் திருக்குறள்"
    const val CREATOR_TA = "சு. கோவிந்தராஜன்"
    const val CREATOR_EN = "Govindharaj"
    const val CREATOR_DISPLAY = "சு. கோவிந்தராஜன் (Govindharaj)"
    const val CREATOR_LOCATION = "தர்மபுரி, தமிழ்நாடு, இந்தியா"
    const val OFFICIAL_ATTRIBUTION = "சு. கோவிந்தராஜன் (Govindharaj) – தர்மபுரி, தமிழ்நாடு, இந்தியா"
    const val CLASSICAL_AUTHOR_THIRUVALLUVAR = "திருவள்ளுவர்"

    /**
     * Builds the unified share/copy text used by individual Kural shares,
     * dashboard daily Kural shares, and clipboard copy actions.
     */
    fun buildShareText(context: Context, kural: KuralEntity): String {
        val projectTitle = context.getString(R.string.shared_dashboard_title)
        val attribution = context.getString(R.string.official_creator_attribution)
        val numberLabel = context.getString(R.string.label_kural_number_prefix)
        val meaningLabel = context.getString(R.string.label_meaning_heading)

        val collectionLine = buildString {
            append("${kural.collection.tamilTitle} - $numberLabel: ${kural.kuralNumber}")
            if (kural.collection == KuralCollection.THIRUVALLUVAR) {
                val authorPrefix = context.getString(R.string.label_original_author_prefix)
                val classicalAuthor = context.getString(R.string.label_classical_author_thiruvalluvar)
                append("\n$authorPrefix: $classicalAuthor")
            }
        }

        return buildString {
            appendLine(projectTitle)
            appendLine(attribution)
            appendLine()
            appendLine(collectionLine)
            appendLine(kural.line1)
            appendLine(kural.line2)
            appendLine()
            append("$meaningLabel: ${kural.meaning}")
        }
    }
}
