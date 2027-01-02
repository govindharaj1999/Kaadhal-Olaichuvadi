package com.aistudio.kaadhalolai.tvmkqz.features.kids_stories

data class KidsStory(
    val id: String,
    val standard: String,      // 1-ஆம் வகுப்பு முதல் 5-ஆம் வகுப்பு வரை
    val titleTamil: String,
    val shortSummary: String,
    val fullStory: String,
    val moral: String,
    val imageName: String      // res/drawable-இல் சேர்க்கப்படும் படத்தின் பெயர்
)

object KidsStoryRepository {
    val sampleStories = listOf(
        KidsStory(
            id = "story_1",
            standard = "1-ஆம் வகுப்பு",
            titleTamil = "காகமும் தண்ணீர் குடமும்",
            shortSummary = "அறிவுக்கூர்மையால் தாகம் தணித்த காகம்.",
            fullStory = "ஒரு கோடைக்காலத்தில் தாகம் எடுத்த காகம் ஒன்று தண்ணீரைத் தேடிப் பறந்தது. ஒரு தோட்டத்தில் குடம் ஒன்றில் சிறிதளவு தண்ணீர் இருந்தது. அதைக் குடிக்க முடியாமல் தவித்த காகம், தன் அலகுகளால் சிறு கற்களை எடுத்துக் குடத்தில் போட்டது. தண்ணீர் மேலே வந்ததும் மகிழ்ச்சியுடன் குடித்துப் பறந்து சென்றது.",
            moral = "முயற்சியும் புத்திசாலித்தனமும் இருந்தால் எந்தச் செயலையும் வெல்லலாம்.",
            imageName = "story_crow_pot"
        ),
        KidsStory(
            id = "story_2",
            standard = "2-ஆம் வகுப்பு",
            titleTamil = "முயலும் ஆமையும்",
            shortSummary = "விடாமுயற்சியால் வென்ற ஆமை.",
            fullStory = "வேகமாக ஓடும் முயல், மெதுவாக நடக்கும் ஆமையைக் கேலி செய்தது. இருவரும் ஓட்டப்பந்தயம் வைத்தனர். முயல் வேகமாக ஓடிவிட்டு வழியில் தூங்கிவிட்டது. ஆனால் ஆமை சோர்வடையாமல் தொடர்ந்து நடந்து எல்லைக் கோட்டை முதலில் தொட்டு வெற்றி பெற்றது.",
            moral = "ஆணவம் கூடாது; விடாமுயற்சியே எப்போதும் வெற்றி தரும்.",
            imageName = "story_rabbit_tortoise"
        ),
        KidsStory(
            id = "story_3",
            standard = "3-ஆம் வகுப்பு",
            titleTamil = "ஒற்றுமையே பலம்",
            shortSummary = "நான்கு நண்பர்களின் ஒற்றுமை.",
            fullStory = "ஒரு விவசாயி தன் மகன்களுக்கு ஒற்றுமையைக் கற்பிக்க நினைத்தார். ஒரு குச்சியைத் தனித்தனியே கொடுத்து உடைக்கச் சொன்னார்; எளிதாக உடைத்தனர். பிறகு எல்லாக் குச்சிகளையும் ஒன்றாகக் கட்டிக் கொடுத்தார்; யாராலும் உடைக்க முடியவில்லை.",
            moral = "தனியாக இருப்பதைவிட ஒற்றுமையாக இருப்பதே பெரிய பலம்.",
            imageName = "story_unity_strength"
        )
    )
}
