package com.aistudio.kaadhalolai.tvmkqz.features.calendar

import org.json.JSONArray
import org.json.JSONObject

/**
 * Structured daily Tamil calendar model designed so a real JSON asset or live
 * REST API can plug directly into [TamilCalendarRepository] without modifying UI code.
 */
data class RasiPalanItem(
    val rasiTamil: String,
    val rasiEnglish: String,
    val prediction: String,
    val luckyHint: String = ""
)

data class TamilCalendarDay(
    val dateKey: String,          // e.g. "01-01-2027"
    val tamilDateLabel: String,   // e.g. "பராபவ - மார்கழி 17"
    val weekdayTamil: String,     // e.g. "வெள்ளிக்கிழமை"
    val tithi: String,
    val nakshatram: String,
    val nallaNeram: String,
    val gowriNeram: String,
    val rahuKalam: String,
    val yamagandam: String,
    val kuligai: String,
    val chandrashtamam: String,
    val soolam: String = "",
    val parigaram: String = "",
    val specialNote: String = "",
    val rasiPalanList: List<RasiPalanItem> = emptyList(),
    val isSampleData: Boolean = true,
    val hijriDate: String = "",
    val yoga: String = ""
)

/**
 * Provider interface enabling seamless replacement of sample template data
 * with a real daily Tamil calendar JSON bundle or live backend endpoint.
 */
interface TamilCalendarDataSource {
    fun getDay(dateKey: String): TamilCalendarDay
}

object TamilCalendarRepository : TamilCalendarDataSource {

    const val SAMPLE_LAYOUT_DATE_KEY = "01-01-2027"

    /**
     * Parses a real daily calendar JSON payload matching the [TamilCalendarDay] schema.
     * Returns null safely if the JSON is malformed or missing required fields.
     */
    fun parseFromJson(jsonText: String): TamilCalendarDay? {
        return runCatching {
            val obj = JSONObject(jsonText)
            val rasiArray = obj.optJSONArray("rasiPalanList") ?: JSONArray()
            val rasiItems = buildList {
                for (i in 0 until rasiArray.length()) {
                    val item = rasiArray.optJSONObject(i) ?: continue
                    add(
                        RasiPalanItem(
                            rasiTamil = item.optString("rasiTamil", ""),
                            rasiEnglish = item.optString("rasiEnglish", ""),
                            prediction = item.optString("prediction", ""),
                            luckyHint = item.optString("luckyHint", "")
                        )
                    )
                }
            }
            TamilCalendarDay(
                dateKey = obj.getString("dateKey"),
                tamilDateLabel = obj.optString("tamilDateLabel", ""),
                weekdayTamil = obj.optString("weekdayTamil", ""),
                tithi = obj.optString("tithi", ""),
                nakshatram = obj.optString("nakshatram", ""),
                nallaNeram = obj.optString("nallaNeram", ""),
                gowriNeram = obj.optString("gowriNeram", ""),
                rahuKalam = obj.optString("rahuKalam", ""),
                yamagandam = obj.optString("yamagandam", ""),
                kuligai = obj.optString("kuligai", ""),
                chandrashtamam = obj.optString("chandrashtamam", ""),
                soolam = obj.optString("soolam", ""),
                parigaram = obj.optString("parigaram", ""),
                specialNote = obj.optString("specialNote", ""),
                rasiPalanList = rasiItems,
                isSampleData = obj.optBoolean("isSampleData", false),
                hijriDate = obj.optString("hijriDate", ""),
                yoga = obj.optString("yoga", "")
            )
        }.getOrNull()
    }

    /**
     * Returns the 1-1-2027 Tamil daily calendar template layout (marked explicitly
     * with `isSampleData = true` so the UI always labels it honestly until a live
     * JSON/API source is connected).
     */
        override fun getDay(dateKey: String): TamilCalendarDay = sampleDay20270101(dateKey)

    fun sampleDay20270101(displayDateKey: String = SAMPLE_LAYOUT_DATE_KEY): TamilCalendarDay {
        val dayOfWeek = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK)
        val weekdayTamil = when (dayOfWeek) {
            java.util.Calendar.SUNDAY -> "ஞாயிற்றுக்கிழமை"
            java.util.Calendar.MONDAY -> "திங்கட்கிழமை"
            java.util.Calendar.TUESDAY -> "செவ்வாய்க்கிழமை"
            java.util.Calendar.WEDNESDAY -> "புதன்கிழமை"
            java.util.Calendar.THURSDAY -> "வியாழக்கிழமை"
            java.util.Calendar.FRIDAY -> "வெள்ளிக்கிழமை"
            java.util.Calendar.SATURDAY -> "சனிக்கிழமை"
            else -> "வெள்ளிக்கிழமை"
        }
        val nallaNeram = when (dayOfWeek) {
            java.util.Calendar.SUNDAY -> "காலை 07:30 - 08:30  |  மாலை 03:30 - 04:30"
            java.util.Calendar.MONDAY -> "காலை 06:30 - 07:30  |  மாலை 04:30 - 05:30"
            java.util.Calendar.TUESDAY -> "காலை 07:30 - 08:30  |  மாலை 04:30 - 05:30"
            java.util.Calendar.WEDNESDAY -> "காலை 09:30 - 10:30  |  மாலை 04:30 - 05:30"
            java.util.Calendar.THURSDAY -> "காலை 10:30 - 11:30  |  மாலை 03:30 - 04:30"
            java.util.Calendar.FRIDAY -> "காலை 09:30 - 10:30  |  மாலை 04:30 - 05:30"
            java.util.Calendar.SATURDAY -> "காலை 07:30 - 08:30  |  மாலை 04:30 - 05:30"
            else -> "காலை 09:30 - 10:30  |  மாலை 04:30 - 05:30"
        }
        val gowriNeram = when (dayOfWeek) {
            java.util.Calendar.SUNDAY -> "பகல் 10:30 - 11:30  |  இரவு 01:30 - 02:30"
            java.util.Calendar.MONDAY -> "பகல் 09:30 - 10:30  |  இரவு 07:30 - 08:30"
            java.util.Calendar.TUESDAY -> "பகல் 10:30 - 11:30  |  இரவு 07:30 - 08:30"
            java.util.Calendar.WEDNESDAY -> "பகல் 01:30 - 02:30  |  இரவு 07:30 - 08:30"
            java.util.Calendar.THURSDAY -> "பகல் 01:30 - 02:30  |  இரவு 06:30 - 07:30"
            java.util.Calendar.FRIDAY -> "பகல் 12:30 - 01:30  |  இரவு 06:30 - 07:30"
            java.util.Calendar.SATURDAY -> "பகல் 10:30 - 11:30  |  இரவு 09:30 - 10:30"
            else -> "பகல் 12:30 - 01:30  |  இரவு 06:30 - 07:30"
        }
        val rahuKalam = when (dayOfWeek) {
            java.util.Calendar.SUNDAY -> "மாலை 04:30 - 06:00"
            java.util.Calendar.MONDAY -> "காலை 07:30 - 09:00"
            java.util.Calendar.TUESDAY -> "மாலை 03:00 - 04:30"
            java.util.Calendar.WEDNESDAY -> "மதியம் 12:00 - 01:30"
            java.util.Calendar.THURSDAY -> "மதியம் 01:30 - 03:00"
            java.util.Calendar.FRIDAY -> "காலை 10:30 - 12:00"
            java.util.Calendar.SATURDAY -> "காலை 09:00 - 10:30"
            else -> "காலை 10:30 - 12:00"
        }
        val yamagandam = when (dayOfWeek) {
            java.util.Calendar.SUNDAY -> "மதியம் 12:00 - 01:30"
            java.util.Calendar.MONDAY -> "காலை 10:30 - 12:00"
            java.util.Calendar.TUESDAY -> "காலை 09:00 - 10:30"
            java.util.Calendar.WEDNESDAY -> "காலை 07:30 - 09:00"
            java.util.Calendar.THURSDAY -> "காலை 06:00 - 07:30"
            java.util.Calendar.FRIDAY -> "மாலை 03:00 - 04:30"
            java.util.Calendar.SATURDAY -> "மதியம் 01:30 - 03:00"
            else -> "மாலை 03:00 - 04:30"
        }
        val kuligai = when (dayOfWeek) {
            java.util.Calendar.SUNDAY -> "மாலை 03:00 - 04:30"
            java.util.Calendar.MONDAY -> "மதியம் 01:30 - 03:00"
            java.util.Calendar.TUESDAY -> "மதியம் 12:00 - 01:30"
            java.util.Calendar.WEDNESDAY -> "காலை 10:30 - 12:00"
            java.util.Calendar.THURSDAY -> "காலை 09:00 - 10:30"
            java.util.Calendar.FRIDAY -> "காலை 07:30 - 09:00"
            java.util.Calendar.SATURDAY -> "காலை 06:00 - 07:30"
            else -> "காலை 07:30 - 09:00"
        }
        val (soolam, parigaram) = when (dayOfWeek) {
            java.util.Calendar.SUNDAY -> "மேற்கு" to "வெல்லம்"
            java.util.Calendar.MONDAY -> "கிழக்கு" to "தயிர்"
            java.util.Calendar.TUESDAY -> "வடக்கு" to "பால்"
            java.util.Calendar.WEDNESDAY -> "வடக்கு" to "பால்"
            java.util.Calendar.THURSDAY -> "தெற்கு" to "தைலம்"
            java.util.Calendar.FRIDAY -> "மேற்கு" to "வெல்லம்"
            java.util.Calendar.SATURDAY -> "கிழக்கு" to "தயிர்"
            else -> "மேற்கு" to "வெல்லம்"
        }
        return TamilCalendarDay(
            dateKey = displayDateKey,
            tamilDateLabel = "பராபவ - மார்கழி 17",
            weekdayTamil = weekdayTamil,
            tithi = "கிருஷ்ண பக்ஷ நவமி (காலை 10:42 வரை), பிறகு தசமி",
            nakshatram = "சித்திரை (பிற்பகல் 02:18 வரை), பிறகு சுவாதி",
            nallaNeram = nallaNeram,
            gowriNeram = gowriNeram,
            rahuKalam = rahuKalam,
            yamagandam = yamagandam,
            kuligai = kuligai,
            chandrashtamam = "பூரட்டாதி, உத்திரட்டாதி",
            soolam = soolam,
            parigaram = parigaram,
            specialNote = "புத்தாண்டு மாதிரி அட்டவணை (1-1-2027 layout) — நேரடி JSON/API இணைப்பிற்குத் தயார்.",
            rasiPalanList = defaultTwelveRasiPalan,
            isSampleData = true
        )
    }


    private val defaultTwelveRasiPalan = listOf(
        RasiPalanItem("மேஷம்", "Aries", "நற்செய்திகள் தேடி வரும்; புதிய முயற்சிகளில் நிதானம் அவசியம்.", "அதிர்ஷ்ட நிறம்: சிவப்பு"),
        RasiPalanItem("ரிஷபம்", "Taurus", "குடும்பத்தில் மகிழ்ச்சி நிலவும்; வரவு திருப்திகரமாக இருக்கும்.", "அதிர்ஷ்ட நிறம்: வெள்ளை"),
        RasiPalanItem("மிதுனம்", "Gemini", "பணியிடத்தில் பாராட்டு கிடைக்கும்; பயணங்களால் ஆதாயம்.", "அதிர்ஷ்ட நிறம்: பச்சை"),
        RasiPalanItem("கடகம்", "Cancer", "மனதில் அமைதி கூடும்; நண்பர்களின் ஒத்துழைப்பு நன்மை தரும்.", "அதிர்ஷ்ட நிறம்: வெண்மை"),
        RasiPalanItem("சிம்மம்", "Leo", "தன்னம்பிக்கையுடன் செயல்பட்டால் எதிர்பார்த்த வெற்றி கிடைக்கும்.", "அதிர்ஷ்ட நிறம்: பொன்னிறம்"),
        RasiPalanItem("கன்னி", "Virgo", "தொழில் வளர்ச்சிக்கு உகந்த நாள்; செலவுகளைக் கட்டுப்படுத்துங்கள்.", "அதிர்ஷ்ட நிறம்: இளம் பச்சை"),
        RasiPalanItem("துலாம்", "Libra", "சுப காரியப் பேச்சுகள் கைகூடும்; அன்பானவர்களுடன் இனிய நேரம்.", "அதிர்ஷ்ட நிறம்: இளஞ்சிவப்பு"),
        RasiPalanItem("விருச்சிகம்", "Scorpio", "விடாமுயற்சியால் தடைகள் விலகும்; உடல்நலத்தில் கவனம்.", "அதிர்ஷ்ட நிறம்: அரக்கு"),
        RasiPalanItem("தனுசு", "Sagittarius", "உற்சாகமான நாள்; கல்வி மற்றும் கலை முயற்சிகளில் முன்னேற்றம்.", "அதிர்ஷ்ட நிறம்: மஞ்சள்"),
        RasiPalanItem("மகரம்", "Capricorn", "பொறுமையோடு எடுக்கும் முடிவுகள் நீண்டகால நன்மை தரும்.", "அதிர்ஷ்ட நிறம்: நீலம்"),
        RasiPalanItem("கும்பம்", "Aquarius", "புதிய தொடர்புகள் மூலம் வாய்ப்புகள் உருவாகும்; திட்டமிடல் அவசியம்.", "அதிர்ஷ்ட நிறம்: கருநீலம்"),
        RasiPalanItem("மீனம்", "Pisces", "ஆன்மீக சிந்தனைகள் அதிகரிக்கும்; குடும்பத்தில் இணக்கம் நிலவும்.", "அதிர்ஷ்ட நிறம்: பொன்மஞ்சள்")
    )
}
