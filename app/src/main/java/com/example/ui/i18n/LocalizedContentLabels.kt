package com.example.ui.i18n

import com.example.data.AppLanguage
import com.example.data.KuralCollection
import com.example.data.KuralSection
import com.example.data.KuralTranslationEntry

/**
 * Scalable per-language display labels for collections and sections.
 * Original Tamil strings remain the single source of truth and automatic fallback
 * whenever a language does not yet provide localized metadata.
 */
data class LocalizedSectionLabels(
    val title: String,
    val subtitle: String,
    val chapterSummary: String
)

private val EnglishSectionLabels: Map<String, LocalizedSectionLabels> = mapOf(
    KuralSection.ORIG_KAADHAL.id to LocalizedSectionLabels(
        title = "Love",
        subtitle = "Gentle affection sown in the heart through a glance and a smile",
        chapterSummary = "First glances, trust, and shared affection (133 verses)"
    ),
    KuralSection.ORIG_KAADHAL_THOLVI.id to LocalizedSectionLabels(
        title = "Heartbreak",
        subtitle = "Strength the heart learns even amidst shattered dreams",
        chapterSummary = "Unfulfilled love, heartache, and courage to rise again (133 verses)"
    ),
    KuralSection.ORIG_PIRIVU.id to LocalizedSectionLabels(
        title = "Separation",
        subtitle = "Unchanging closeness in the heart even across distance",
        chapterSummary = "Sorrow of parting, silent waiting, and distant love (133 verses)"
    ),
    KuralSection.ORIG_YEKKAM.id to LocalizedSectionLabels(
        title = "Longing",
        subtitle = "Deep yearning of eyes eager to meet again",
        chapterSummary = "Watchful waiting, sleepless nights, and longing to see (133 verses)"
    ),
    KuralSection.ORIG_NINAIVUGAL.id to LocalizedSectionLabels(
        title = "Memories",
        subtitle = "Sweet imprints that time cannot erase",
        chapterSummary = "Cherished memories, tender moments, and lasting thoughts (133 verses)"
    ),
    KuralSection.ORIG_UNARVUGAL.id to LocalizedSectionLabels(
        title = "Feelings",
        subtitle = "Soft heartbeats that words hesitate to express",
        chapterSummary = "Silent language, subtle emotions, and inner tenderness (133 verses)"
    ),
    KuralSection.ORIG_MANAVUNARVU.id to LocalizedSectionLabels(
        title = "Emotions",
        subtitle = "Depths of joy, anger, tears, and inner peace",
        chapterSummary = "Inner struggle, emotional balance, and clarity of mind (133 verses)"
    ),
    KuralSection.ORIG_PAASAM.id to LocalizedSectionLabels(
        title = "Affection",
        subtitle = "Pure, unconditional warmth that embraces without expectation",
        chapterSummary = "Care, warmth, and selfless affection (133 verses)"
    ),
    KuralSection.ORIG_URAVUGAL.id to LocalizedSectionLabels(
        title = "Relationships",
        subtitle = "Lasting bonds nurtured by forgiveness and understanding",
        chapterSummary = "Understanding, trust, family, and friendship (133 verses)"
    ),
    KuralSection.ORIG_VAAZHKKAI.id to LocalizedSectionLabels(
        title = "Life",
        subtitle = "A journey turning pain and experience into light",
        chapterSummary = "Hope, perseverance, gratitude, and life wisdom (133 verses)"
    ),
    KuralSection.TV_ARATHUPPAL.id to LocalizedSectionLabels(
        title = "Virtue (Aram)",
        subtitle = "Principles of righteousness, domestic life, love, and grace",
        chapterSummary = "From Invocation to Destiny (Verses 1 – 380)"
    ),
    KuralSection.TV_PORUTPAL.id to LocalizedSectionLabels(
        title = "Wealth (Porul)",
        subtitle = "Wisdom, friendship, effort, and nobility in public life",
        chapterSummary = "From Greatness of Leadership to Baseness (Verses 381 – 1080)"
    ),
    KuralSection.TV_KAMATHUPPAL.id to LocalizedSectionLabels(
        title = "Love (Inbam)",
        subtitle = "Secret and wedded love — Thiruvalluvar's poetic path of love",
        chapterSummary = "From Recognizing Beauty to Joy of Sulking (Verses 1081 – 1330)"
    )
)

private val HindiSectionLabels: Map<String, LocalizedSectionLabels> = mapOf(
    KuralSection.ORIG_KAADHAL.id to LocalizedSectionLabels(
        title = "प्रेम",
        subtitle = "दृष्टि और मुस्कान से हृदय में उपजा मधुर स्नेह",
        chapterSummary = "पहली नज़र, विश्वास और प्रेम का आदान-प्रदान (133 कुड़ल)"
    ),
    KuralSection.ORIG_KAADHAL_THOLVI.id to LocalizedSectionLabels(
        title = "प्रेम वियोग",
        subtitle = "टूटे सपनों में भी मन द्वारा सीखा गया आत्मबल",
        chapterSummary = "अधूरा प्रेम, मन की पीड़ा और पुनः उठने का साहस (133 कुड़ल)"
    ),
    KuralSection.ORIG_PIRIVU.id to LocalizedSectionLabels(
        title = "विरह",
        subtitle = "दूरी बढ़ने पर भी हृदय में अडिग रहने वाली निकटता",
        chapterSummary = "बिछड़ने का दुख, मौन प्रतीक्षा और दूर से प्रेम (133 कुड़ल)"
    ),
    KuralSection.ORIG_YEKKAM.id to LocalizedSectionLabels(
        title = "तड़प / उत्कंठा",
        subtitle = "मिलने को आतुर नयनों की गहरी प्रतीक्षा",
        chapterSummary = "राह ताकते नयन, रात्रि की व्याकुलता और दर्शन की चाह (133 कुड़ल)"
    ),
    KuralSection.ORIG_NINAIVUGAL.id to LocalizedSectionLabels(
        title = "स्मृतियाँ",
        subtitle = "मधुर छापें जिन्हें समय भी मिटा नहीं सकता",
        chapterSummary = "पुरानी यादें, मीठे पल और मन के अमिट चिह्न (133 कुड़ल)"
    ),
    KuralSection.ORIG_UNARVUGAL.id to LocalizedSectionLabels(
        title = "भावनाएँ",
        subtitle = "हृदय का कोमल स्पंदन जिसे शब्द कहने से झिझकते हैं",
        chapterSummary = "मौन भाषा, सूक्ष्म भावनाएँ और अंतर्मन की कोमलता (133 कुड़ल)"
    ),
    KuralSection.ORIG_MANAVUNARVU.id to LocalizedSectionLabels(
        title = "मनोभाव",
        subtitle = "हर्ष, क्रोध, अश्रु और मानसिक शांति की गहराई",
        chapterSummary = "अंतर्द्वंद्व, भावनात्मक संतुलन और मन की स्पष्टता (133 कुड़ल)"
    ),
    KuralSection.ORIG_PAASAM.id to LocalizedSectionLabels(
        title = "स्नेह / अपनापन",
        subtitle = "निःस्वार्थ और अपेक्षा-रहित प्रेम का संबल",
        chapterSummary = "परवाह, अपनापन और निश्छल स्नेह (133 कुड़ल)"
    ),
    KuralSection.ORIG_URAVUGAL.id to LocalizedSectionLabels(
        title = "संबंध",
        subtitle = "क्षमा और समझ से फलता-फूलता स्थायी बंधन",
        chapterSummary = "समझ, विश्वास, परिवार और मित्रता का बंधन (133 कुड़ल)"
    ),
    KuralSection.ORIG_VAAZHKKAI.id to LocalizedSectionLabels(
        title = "जीवन",
        subtitle = "पीड़ा और अनुभवों को प्रकाश में बदलने वाली यात्रा",
        chapterSummary = "आशा, धैर्य, कृतज्ञता और जीवन-ज्ञान (133 कुड़ल)"
    ),
    KuralSection.TV_ARATHUPPAL.id to LocalizedSectionLabels(
        title = "धर्म (अऱत्तुप्पाल)",
        subtitle = "धर्म, गृहस्थ जीवन, प्रेम और सदाचार के नियम",
        chapterSummary = "ईश्वर वंदना से भाग्य तक (कुड़ल 1 – 380)"
    ),
    KuralSection.TV_PORUTPAL.id to LocalizedSectionLabels(
        title = "अर्थ (पोरुत्पाल)",
        subtitle = "ज्ञान, मित्रता, पुरुषार्थ और सामाजिक उत्कृष्टता",
        chapterSummary = "राजधर्म से नीचता तक (कुड़ल 381 – 1080)"
    ),
    KuralSection.TV_KAMATHUPPAL.id to LocalizedSectionLabels(
        title = "काम (कामत्तुप्पाल)",
        subtitle = "कलवियल और कर्पियल — तिरुवल्लुवर का प्रेम दर्शन",
        chapterSummary = "सौंदर्य दर्शन से मान-मनुहार तक (कुड़ल 1081 – 1330)"
    )
)

private val TanglishSectionLabels: Map<String, LocalizedSectionLabels> = mapOf(
    KuralSection.ORIG_KAADHAL.id to LocalizedSectionLabels(
        title = "Kaadhal",
        subtitle = "Oru paarvaiyilum punnagaiyilum manadhil vidhaikkappatta menmaiyana anbu",
        chapterSummary = "Mudhal paarvai, nambikkai matrum anbu parimaatram (133 kuralgal)"
    ),
    KuralSection.ORIG_KAADHAL_THOLVI.id to LocalizedSectionLabels(
        title = "Kaadhal Tholvi",
        subtitle = "Udaindha kanavugalukku naduvilum manam katrukollum thairiyam",
        chapterSummary = "Niraiveradha kaadhal, manavali matrum meendum ezhum thunivu (133 kuralgal)"
    ),
    KuralSection.ORIG_PIRIVU.id to LocalizedSectionLabels(
        title = "Pirivu",
        subtitle = "Thooram koodinaalum idhayathil maaraadha nerukkam",
        chapterSummary = "Pirivin thuyaram, mauna kaathiruppu matrum tholaivu kaadhal (133 kuralgal)"
    ),
    KuralSection.ORIG_YEKKAM.id to LocalizedSectionLabels(
        title = "Yekkam",
        subtitle = "Meendum sandhikka thudikkum kangalin aazhamaana kaathiruppu",
        chapterSummary = "Kaathirukkum kangal, thookkamilla iravugal matrum kaana yekkam (133 kuralgal)"
    ),
    KuralSection.ORIG_NINAIVUGAL.id to LocalizedSectionLabels(
        title = "Ninaivugal",
        subtitle = "Kaalam azhikka mudiyadha inimaiyana adaiyaalangal",
        chapterSummary = "Pazhaiya ninaivugal, inimaiyana tharunangal matrum maraiyaadha ennam (133 kuralgal)"
    ),
    KuralSection.ORIG_UNARVUGAL.id to LocalizedSectionLabels(
        title = "Unarvugal",
        subtitle = "Vaarthaigal solla thayangum idhayathin melliyathudippu",
        chapterSummary = "Mauna mozhi, nunukkamana unarvugal matrum manathin menmai (133 kuralgal)"
    ),
    KuralSection.ORIG_MANAVUNARVU.id to LocalizedSectionLabels(
        title = "Manavunarvu",
        subtitle = "Magizhchi, kobam, kanneer matrum manamaidhin aazham",
        chapterSummary = "Ullakuzhappam, unarvu samanilai matrum manathelivu (133 kuralgal)"
    ),
    KuralSection.ORIG_PAASAM.id to LocalizedSectionLabels(
        title = "Paasam",
        subtitle = "Edhirpaarpillamal anaikkum thooymaiyana anbu",
        chapterSummary = "Akkarai, sontham matrum thannalamaatra paasam (133 kuralgal)"
    ),
    KuralSection.ORIG_URAVUGAL.id to LocalizedSectionLabels(
        title = "Uravugal",
        subtitle = "Mannippum puridhalum valarkkum nilaiyana bandham",
        chapterSummary = "Puridhal, nambikkai, kudumbam matrum natpu (133 kuralgal)"
    ),
    KuralSection.ORIG_VAAZHKKAI.id to LocalizedSectionLabels(
        title = "Vaazhkkai",
        subtitle = "Valigalaiyum anubavangalaiyum oliyaaga maatrum payanam",
        chapterSummary = "Nambikkai, vidhaamuyarchi, nandri matrum vaazhkkai gnanam (133 kuralgal)"
    ),
    KuralSection.TV_ARATHUPPAL.id to LocalizedSectionLabels(
        title = "Arathuppal",
        subtitle = "Aram, illaram, anbu matrum nallolukkathin vidhigal",
        chapterSummary = "Kadavul vaazhthu mudhal oozh varai (Kural 1 – 380)"
    ),
    KuralSection.TV_PORUTPAL.id to LocalizedSectionLabels(
        title = "Porutpal",
        subtitle = "Arivu, natpu, muyarchi matrum samooga perumai",
        chapterSummary = "Iraimaatchi mudhal kayamai varai (Kural 381 – 1080)"
    ),
    KuralSection.TV_KAMATHUPPAL.id to LocalizedSectionLabels(
        title = "Kamathuppal",
        subtitle = "Kalaviyalum karpiyalum — Thiruvalluvarin kaadhal paadhai",
        chapterSummary = "Thagaiyanangurutthal mudhal oodaluvagai varai (Kural 1081 – 1330)"
    )
)

/**
 * Registry of section metadata translations by language code.
 * New languages can be added here without changing any database or UI code.
 */
private val SectionLabelsRegistry: Map<String, Map<String, LocalizedSectionLabels>> = mapOf(
    AppLanguage.ENGLISH.code to EnglishSectionLabels,
    AppLanguage.HINDI.code to HindiSectionLabels,
    AppLanguage.TANGLISH.code to TanglishSectionLabels,
    AppLanguage.TELUGU.code to TeluguSectionLabels,
    AppLanguage.KANNADA.code to KannadaSectionLabels,
    AppLanguage.MALAYALAM.code to MalayalamSectionLabels,
    AppLanguage.MARATHI.code to MarathiSectionLabels,
    AppLanguage.GUJARATI.code to GujaratiSectionLabels,
    AppLanguage.BENGALI.code to BengaliSectionLabels
)

fun sectionLocalizedTitle(
    section: KuralSection,
    language: AppLanguage,
    translationEntry: KuralTranslationEntry? = null
): String {
    if (language != AppLanguage.TAMIL) {
        translationEntry?.sectionTitle?.takeIf { it.isNotBlank() }?.let { return it }
    }
    return SectionLabelsRegistry[language.code]?.get(section.id)?.title ?: section.tamilTitle
}

fun sectionLocalizedSubtitle(
    section: KuralSection,
    language: AppLanguage,
    translationEntry: KuralTranslationEntry? = null
): String {
    if (language != AppLanguage.TAMIL) {
        translationEntry?.sectionDescription?.takeIf { it.isNotBlank() }?.let { return it }
    }
    return SectionLabelsRegistry[language.code]?.get(section.id)?.subtitle ?: section.poeticSubtitle
}

fun sectionLocalizedChapterSummary(
    section: KuralSection,
    language: AppLanguage
): String = SectionLabelsRegistry[language.code]?.get(section.id)?.chapterSummary ?: section.chapterSummary

fun collectionLocalizedTitle(
    collection: KuralCollection,
    strings: AppUiStrings
): String = when (collection) {
    KuralCollection.ORIGINAL_KAADHAL -> strings.originalCollectionTitle
    KuralCollection.THIRUVALLUVAR -> strings.thiruvalluvarCollectionTitle
}

fun collectionLocalizedBadge(
    collection: KuralCollection,
    strings: AppUiStrings
): String = when (collection) {
    KuralCollection.ORIGINAL_KAADHAL -> strings.originalCollectionBadge
    KuralCollection.THIRUVALLUVAR -> strings.thiruvalluvarCollectionBadge
}
