package com.example.data

enum class KuralCollection(
    val id: String,
    val tamilTitle: String,
    val tamilSubtitle: String,
    val expectedCount: Int
) {
    ORIGINAL_KAADHAL(
        id = "original_kaadhal",
        tamilTitle = "நம்முடைய காதல் திருக்குறள்கள்",
        tamilSubtitle = "காதல், தோல்வி, பிரிவு, ஏக்கம், நினைவுகள், உணர்வுகள், பாசம், உறவுகள் மற்றும் வாழ்க்கை",
        expectedCount = 1330
    ),
    THIRUVALLUVAR(
        id = "thiruvalluvar",
        tamilTitle = "திருவள்ளுவர் திருக்குறள்",
        tamilSubtitle = "அறத்துப்பால் (380), பொருட்பால் (700), காமத்துப்பால் (250) — மூல நூல்",
        expectedCount = 1330
    );

    companion object {
        fun fromId(id: String): KuralCollection =
            entries.firstOrNull { it.id == id } ?: ORIGINAL_KAADHAL
    }
}
