package com.example.data

enum class KuralSection(
    val id: String,
    val collection: KuralCollection,
    val tamilTitle: String,
    val poeticSubtitle: String,
    val chapterSummary: String
) {
    // Collection B: நம்முடைய காதல் திருக்குறள்கள் (10 categories × 133 = 1,330)
    ORIG_KAADHAL(
        id = "orig_kaadhal",
        collection = KuralCollection.ORIGINAL_KAADHAL,
        tamilTitle = "காதல்",
        poeticSubtitle = "பார்வையும் சிரிப்பும் இதயத்தில் விதைக்கும் இனிய நேசம்",
        chapterSummary = "காதலின் முதல் பார்வை, நம்பிக்கை, அன்புப் பரிமாற்றம் (133 குறள்கள்)"
    ),
    ORIG_KAADHAL_THOLVI(
        id = "orig_kaadhal_tholvi",
        collection = KuralCollection.ORIGINAL_KAADHAL,
        tamilTitle = "காதல் தோல்வி",
        poeticSubtitle = "சிதைந்த கனவுகளிலும் மனம் கற்றுக்கொள்ளும் வலிமை",
        chapterSummary = "நிறைவேறா காதல், மனவலி, மீண்டு எழும் துணிவு (133 குறள்கள்)"
    ),
    ORIG_PIRIVU(
        id = "orig_pirivu",
        collection = KuralCollection.ORIGINAL_KAADHAL,
        tamilTitle = "பிரிவு",
        poeticSubtitle = "தூரம் பிரித்தாலும் நெஞ்சில் மாறாத நெருக்கம்",
        chapterSummary = "பிரிவின் துயரம், மௌனக் காத்திருப்பு, தொலைதூர அன்பு (133 குறள்கள்)"
    ),
    ORIG_YEKKAM(
        id = "orig_yekkam",
        collection = KuralCollection.ORIGINAL_KAADHAL,
        tamilTitle = "ஏக்கம்",
        poeticSubtitle = "காணத் துடிக்கும் விழிகளின் ஆழமான தவிப்பு",
        chapterSummary = "விழி வழிக் காத்திருப்பு, இரவுத் தவிப்பு, காணும் ஏக்கம் (133 குறள்கள்)"
    ),
    ORIG_NINAIVUGAL(
        id = "orig_ninaivugal",
        collection = KuralCollection.ORIGINAL_KAADHAL,
        tamilTitle = "நினைவுகள்",
        poeticSubtitle = "காலம் அழிக்க முடியாத இனிமைத் தடயங்கள்",
        chapterSummary = "பழைய நினைவுகள், இனிய தருணங்கள், மனப் பதிவுகள் (133 குறள்கள்)"
    ),
    ORIG_UNARVUGAL(
        id = "orig_unarvugal",
        collection = KuralCollection.ORIGINAL_KAADHAL,
        tamilTitle = "உணர்வுகள்",
        poeticSubtitle = "வார்த்தைகள் சொல்லத் தயங்கும் மென்மையான இதய அதிர்வு",
        chapterSummary = "மௌன மொழி, நுண்ணிய உணர்வுகள், உள்ளத்தின் மென்மை (133 குறள்கள்)"
    ),
    ORIG_MANAVUNARVU(
        id = "orig_manavunarvu",
        collection = KuralCollection.ORIGINAL_KAADHAL,
        tamilTitle = "மன உணர்ச்சி",
        poeticSubtitle = "மகிழ்ச்சி, சினம், கண்ணீர் மற்றும் மன அமைதியின் ஆழம்",
        chapterSummary = "உள்ளப் போராட்டம், உணர்ச்சி சமநிலை, மனத் தெளிவு (133 குறள்கள்)"
    ),
    ORIG_PAASAM(
        id = "orig_paasam",
        collection = KuralCollection.ORIGINAL_KAADHAL,
        tamilTitle = "பாசம்",
        poeticSubtitle = "எதிர்பார்ப்பின்றி அரவணைக்கும் தூய அன்பின் கரம்",
        chapterSummary = "அக்கறை, அரவணைப்பு, நிபந்தனையற்ற பாசம் (133 குறள்கள்)"
    ),
    ORIG_URAVUGAL(
        id = "orig_uravugal",
        collection = KuralCollection.ORIGINAL_KAADHAL,
        tamilTitle = "உறவுகள்",
        poeticSubtitle = "மன்னிப்பும் புரிதலும் வளர்க்கும் நீடித்த பிணைப்பு",
        chapterSummary = "புரிதல், நம்பிக்கை, குடும்பம் மற்றும் நட்புப் பிணைப்பு (133 குறள்கள்)"
    ),
    ORIG_VAAZHKKAI(
        id = "orig_vaazhkkai",
        collection = KuralCollection.ORIGINAL_KAADHAL,
        tamilTitle = "வாழ்க்கை",
        poeticSubtitle = "வலிகளையும் அனுபவங்களையும் ஒளியாக மாற்றும் பயணம்",
        chapterSummary = "நம்பிக்கை, விடாமுயற்சி, நன்றி, வாழ்வியல் ஞானம் (133 குறள்கள்)"
    ),

    // Collection A: திருவள்ளுவர் திருக்குறள் (380 + 700 + 250 = 1,330)
    TV_ARATHUPPAL(
        id = "tv_arathuppal",
        collection = KuralCollection.THIRUVALLUVAR,
        tamilTitle = "அறத்துப்பால்",
        poeticSubtitle = "அறம், இல்லறம், அன்பு மற்றும் பண்பின் நெறிகள்",
        chapterSummary = "கடவுள் வாழ்த்து முதல் ஊழ் வரை (குறள் 1 – 380)"
    ),
    TV_PORUTPAL(
        id = "tv_porutpal",
        collection = KuralCollection.THIRUVALLUVAR,
        tamilTitle = "பொருட்பால்",
        poeticSubtitle = "அறிவு, நட்பு, முயற்சி மற்றும் வாழ்வியல் மேன்மை",
        chapterSummary = "இறைமாட்சி முதல் கயமை வரை (குறள் 381 – 1080)"
    ),
    TV_KAMATHUPPAL(
        id = "tv_kamathuppal",
        collection = KuralCollection.THIRUVALLUVAR,
        tamilTitle = "காமத்துப்பால்",
        poeticSubtitle = "களவியல் மற்றும் கற்பியல் — வள்ளுவரின் காதல் நெறி",
        chapterSummary = "தகை அணங்குறுத்தல் முதல் ஊடலுவகை வரை (குறள் 1081 – 1330)"
    );

    companion object {
        val originalKaadhalSections: List<KuralSection> =
            entries.filter { it.collection == KuralCollection.ORIGINAL_KAADHAL }

        val thiruvalluvarSections: List<KuralSection> =
            entries.filter { it.collection == KuralCollection.THIRUVALLUVAR }

        fun sectionsFor(collection: KuralCollection): List<KuralSection> =
            entries.filter { it.collection == collection }

        fun fromId(id: String): KuralSection =
            entries.firstOrNull { it.id == id } ?: ORIG_KAADHAL
    }
}
