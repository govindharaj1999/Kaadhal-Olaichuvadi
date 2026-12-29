package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.aistudio.kaadhalolai.tvmkqz.features.birthdays.BirthdayDateMatcher
import com.aistudio.kaadhalolai.tvmkqz.features.birthdays.BirthdayEntry
import com.aistudio.kaadhalolai.tvmkqz.features.birthdays.BirthdayStore
import com.aistudio.kaadhalolai.tvmkqz.features.calendar.TamilCalendarAndBirthdayScreen
import com.aistudio.kaadhalolai.tvmkqz.features.calendar.TamilCalendarRepository
import com.aistudio.kaadhalolai.tvmkqz.features.welcome.KaadhalAppWithStartGate
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import kotlinx.coroutines.test.runTest
import org.robolectric.RuntimeEnvironment
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-port-xxhdpi")
class StartGateCalendarBirthdayRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun startGate_doesNotAutoAdvance_andOpensOnlyOnStartClick() {
        var startCount = 0
        var audioCalls = 0
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                KaadhalAppWithStartGate(
                    onStartClicked = { startCount++ },
                    onPlayWelcomeAudio = { audioCalls++ }
                )
            }
        }

        // Advance past 15 seconds — Start Gate must NEVER auto-advance
        composeRule.mainClock.advanceTimeBy(15_000L)
        composeRule.waitForIdle()
        assertEquals(0, startCount)
        assertTrue("Expected welcome audio callback to fire on mount", audioCalls >= 1)
        composeRule.onNodeWithTag("start_gate_screen").assertIsDisplayed()

        // Clicking START audio button invokes callback again
        composeRule.onNodeWithTag("start_gate_audio_button").performClick()
        assertTrue(audioCalls >= 2)

        // Clicking START enters main app exactly once
        composeRule.onNodeWithTag("start_gate_button").performClick()
        assertEquals(1, startCount)
    }

    @Test
    fun birthdayDateMatcher_normalizesAndValidatesDdMm() {
        assertEquals("01-01", BirthdayDateMatcher.normalizeDdMm("1-1"))
        assertEquals("01-01", BirthdayDateMatcher.normalizeDdMm("01-01"))
        assertEquals("29-12", BirthdayDateMatcher.normalizeDdMm(" 29/12 "))
        assertEquals("29-02", BirthdayDateMatcher.normalizeDdMm("29-02"))
        assertNull(BirthdayDateMatcher.normalizeDdMm("32-01"))
        assertNull(BirthdayDateMatcher.normalizeDdMm("00-05"))
        assertNull(BirthdayDateMatcher.normalizeDdMm("15-13"))
        assertNull(BirthdayDateMatcher.normalizeDdMm("invalid"))

        // DD-MM-YYYY with strict leap-year validation
        val leap = BirthdayDateMatcher.parseDobInput("29-02-2000")
        assertNotNull(leap)
        assertEquals("29-02", leap!!.dateDdMm)
        assertEquals("29-02-2000", leap.dobFull)
        assertNull(BirthdayDateMatcher.parseDobInput("29-02-2001"))
        assertNull(BirthdayDateMatcher.parseDobInput("31-04-1999"))
        assertNull(BirthdayDateMatcher.parseDobInput("01-01-99"))
        assertEquals("05-08", BirthdayDateMatcher.normalizeDdMm("5/8/1995"))
    }

    @Test
    fun birthdayStore_preventsDuplicateNameAndDate() = runTest {
        val context = RuntimeEnvironment.getApplication()
        BirthdayStore.clearAll(context)

        val first = BirthdayStore.addEntry(
            context = context,
            name = "அருண்",
            dateDdMm = "15-08-1998",
            wishMessage = "இனிய பிறந்தநாள்!",
            photoUri = null,
            createdByEmail = "govindharaj716@gmail.com"
        )
        assertTrue(first.isSuccess)
        assertEquals("15-08", first.getOrNull()?.dateDdMm)
        assertEquals("15-08-1998", first.getOrNull()?.dobFull)

        val duplicate = BirthdayStore.addEntry(
            context = context,
            name = "  அருண்  ",
            dateDdMm = "15-08-2005",
            wishMessage = "மறுமுறை",
            photoUri = null,
            createdByEmail = "govindharaj716@gmail.com"
        )
        assertTrue(duplicate.isFailure)
        assertEquals(1, BirthdayStore.entries.value.size)

        BirthdayStore.clearAll(context)
    }

    @Test
    fun birthdayDateMatcher_filtersStrictlyByToday_andRollsOverAtMidnight() {
        val entries = listOf(
            BirthdayEntry("1", "அருண்", "01-01", "இனிய பிறந்தநாள்!"),
            BirthdayEntry("2", "மீனா", "02-01", "வாழ்த்துகள்!"),
            BirthdayEntry("3", "கார்த்திக்", "15-08", "வாழ்த்துகள்!")
        )

        val day1 = BirthdayDateMatcher.filterMatchingToday(entries, "01-01")
        assertEquals(1, day1.size)
        assertEquals("அருண்", day1.first().name)

        // After midnight rollover to 02-01, அருண் disappears and மீனா appears
        val day2 = BirthdayDateMatcher.filterMatchingToday(entries, "02-01")
        assertEquals(1, day2.size)
        assertEquals("மீனா", day2.first().name)

        // On non-matching date, all wishes vanish automatically
        val day3 = BirthdayDateMatcher.filterMatchingToday(entries, "03-01")
        assertTrue(day3.isEmpty())
    }

    @Test
    fun birthdayDateMatcher_computesExactMillisUntilMidnight() {
        val tz = TimeZone.getTimeZone("Asia/Kolkata")
        val cal = Calendar.getInstance(tz).apply {
            set(2027, Calendar.JANUARY, 1, 23, 59, 30)
            set(Calendar.MILLISECOND, 0)
        }
        val remaining = BirthdayDateMatcher.millisUntilNextMidnight(cal.timeInMillis, tz)
        assertEquals(30_000L, remaining)
    }

    @Test
    fun tamilCalendarRepository_provides12RasiAndParsesRealJson() {
        val sample = TamilCalendarRepository.sampleDay20270101()
        assertEquals("01-01-2027", sample.dateKey)
        assertTrue(sample.isSampleData)
        assertTrue(sample.tithi.isNotBlank())
        assertTrue(sample.nakshatram.isNotBlank())
        assertTrue(sample.nallaNeram.isNotBlank())
        assertTrue(sample.gowriNeram.isNotBlank())
        assertTrue(sample.rahuKalam.isNotBlank())
        assertTrue(sample.yamagandam.isNotBlank())
        assertTrue(sample.kuligai.isNotBlank())
        assertTrue(sample.chandrashtamam.isNotBlank())
        assertEquals(12, sample.rasiPalanList.size)

        val liveJson = """
            {
              "dateKey": "02-01-2027",
              "tamilDateLabel": "பராபவ - மார்கழி 18",
              "weekdayTamil": "சனிக்கிழமை",
              "tithi": "தசமி",
              "nakshatram": "சுவாதி",
              "nallaNeram": "07:30 - 08:30",
              "gowriNeram": "10:30 - 11:30",
              "rahuKalam": "09:00 - 10:30",
              "yamagandam": "01:30 - 03:00",
              "kuligai": "06:00 - 07:30",
              "chandrashtamam": "உத்திரட்டாதி",
              "hijriDate": "ரஜப் 23",
              "yoga": "சித்தயோகம்",
              "isSampleData": false,
              "rasiPalanList": [
                {"rasiTamil": "மேஷம்", "rasiEnglish": "Aries", "prediction": "நல்ல நாள்"}
              ]
            }
        """.trimIndent()
        val parsed = TamilCalendarRepository.parseFromJson(liveJson)
        assertNotNull(parsed)
        assertFalse(parsed!!.isSampleData)
        assertEquals("02-01-2027", parsed.dateKey)
        assertEquals("தசமி", parsed.tithi)
        assertEquals("ரஜப் 23", parsed.hijriDate)
        assertEquals("சித்தயோகம்", parsed.yoga)
        assertEquals(1, parsed.rasiPalanList.size)
    }

    @Test
    fun calendarScreen_showsOnlyMatchingDayBirthdays_andHidesAdminForNonOwners() {
        val entries = listOf(
            BirthdayEntry("1", "இன்று பிறந்தவர்", "01-01", "இனிய பிறந்தநாள் வாழ்த்துகள்!"),
            BirthdayEntry("2", "மற்ற நாள் நபர்", "02-01", "மறைக்கப்பட வேண்டிய வாழ்த்து")
        )
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                TamilCalendarAndBirthdayScreen(
                    calendarDay = TamilCalendarRepository.sampleDay20270101(),
                    allBirthdays = entries,
                    isAuthorizedAdmin = false,
                    overrideTodayDdMm = "01-01",
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("இன்று பிறந்தவர்").assertIsDisplayed()
        assertEquals(
            0,
            composeRule.onAllNodes(hasTestTag("birthday_wish_item_02-01"))
                .fetchSemanticsNodes().size
        )
        assertEquals(
            0,
            composeRule.onAllNodes(hasTestTag("birthday_admin_card"))
                .fetchSemanticsNodes().size
        )
    }

    @Test
    fun calendarScreen_showsAdminBirthdayManager_onlyForAuthorizedOwner() {
        composeRule.setContent {
            KaadhalOlaichuvadiTheme {
                TamilCalendarAndBirthdayScreen(
                    calendarDay = TamilCalendarRepository.sampleDay20270101(),
                    allBirthdays = emptyList(),
                    isAuthorizedAdmin = true,
                    overrideTodayDdMm = "01-01",
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("birthday_admin_card"))
        composeRule.onNodeWithTag("birthday_admin_card").assertIsDisplayed()
        composeRule.onNodeWithTag("birthday_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("birthday_date_input").assertIsDisplayed()
        composeRule.onNodeWithTag("birthday_save_button").assertIsDisplayed()
    }
}
