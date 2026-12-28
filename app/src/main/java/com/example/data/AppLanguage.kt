package com.example.data

/**
 * Built-in app languages: Tamil (default), English, Hindi, and all other languages
 * listed in the Eighth Schedule of the Constitution of India.
 * Designed to scale to additional languages as translation datasets become available.
 */
enum class AppLanguage(
    val code: String,
    val englishName: String,
    val nativeName: String,
    val isRtl: Boolean = false
) {
    ASSAMESE("as", "Assamese", "অসমীয়া"),
    BENGALI("bn", "Bengali", "বাংলা"),
    BODO("brx", "Bodo", "बड़ो"),
    DOGRI("doi", "Dogri", "डोगरी"),
    ENGLISH("en", "English", "English"),
    GUJARATI("gu", "Gujarati", "ગુજરાતી"),
    HINDI("hi", "Hindi", "हिन्दी"),
    KANNADA("kn", "Kannada", "ಕನ್ನಡ"),
    KASHMIRI("ks", "Kashmiri", "کٲشُر", isRtl = true),
    KONKANI("kok", "Konkani", "कोंकणी"),
    MAITHILI("mai", "Maithili", "मैथिली"),
    MALAYALAM("ml", "Malayalam", "മലയാളം"),
    MANIPURI("mni", "Manipuri", "মৈতৈলোন্"),
    MARATHI("mr", "Marathi", "मराठी"),
    NEPALI("ne", "Nepali", "नेपाली"),
    ODIA("or", "Odia", "ଓଡ଼ିଆ"),
    PUNJABI("pa", "Punjabi", "ਪੰਜਾਬੀ"),
    SANSKRIT("sa", "Sanskrit", "संस्कृतम्"),
    SANTALI("sat", "Santali", "ᱥᱟᱱᱛᱟᱲᱤ"),
    SINDHI("sd", "Sindhi", "सिंधी / سنڌي"),
    TAMIL("ta", "Tamil", "தமிழ்"),
    TANGLISH("tg", "Tanglish", "Tanglish"),
    TELUGU("te", "Telugu", "తెలుగు"),
    URDU("ur", "Urdu", "اردو", isRtl = true);

    val displayLabel: String
        get() = if (nativeName == englishName) englishName else "$englishName ($nativeName)"

    companion object {
        val default: AppLanguage = TAMIL

        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: TAMIL
    }
}

enum class AppThemeMode(val id: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        val default: AppThemeMode = SYSTEM

        fun fromId(id: String?): AppThemeMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SYSTEM
    }
}

enum class AppFontScale(val id: String, val scaleFactor: Float) {
    SMALL("small", 0.88f),
    NORMAL("normal", 1.0f),
    LARGE("large", 1.15f),
    EXTRA_LARGE("extra_large", 1.30f);

    companion object {
        val default: AppFontScale = NORMAL

        fun fromId(id: String?): AppFontScale =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NORMAL
    }
}

data class AppSettingsPreferences(
    val languageCode: String = AppLanguage.TAMIL.code,
    val fontScaleId: String = AppFontScale.NORMAL.id,
    val themeModeId: String = AppThemeMode.SYSTEM.id
) {
    val language: AppLanguage get() = AppLanguage.fromCode(languageCode)
    val fontScale: AppFontScale get() = AppFontScale.fromId(fontScaleId)
    val themeMode: AppThemeMode get() = AppThemeMode.fromId(themeModeId)
}
