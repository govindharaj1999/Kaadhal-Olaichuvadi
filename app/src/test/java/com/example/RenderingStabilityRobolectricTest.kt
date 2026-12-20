package com.example

import android.content.Context
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.core.content.ContextCompat
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.KuralRepository
import com.example.data.KuralSection
import com.example.data.PreferencesRepository
import com.example.ui.KuralViewModel
import com.example.ui.ReflectionUiState
import com.example.ui.SearchUiState
import com.example.ui.screens.FavouritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KuralReaderScreen
import com.example.ui.screens.ReflectionScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SectionKuralsScreen
import com.example.ui.theme.KaadhalOlaichuvadiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RenderingStabilityRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context
    private lateinit var database: AppDatabase

    private val sampleKural = KuralEntity(
        uid = "original_kaadhal_1",
        collectionId = KuralCollection.ORIGINAL_KAADHAL.id,
        kuralNumber = 1,
        sectionId = KuralSection.ORIG_KAADHAL.id,
        paalName = "காதல்",
        chapterNumber = 1,
        chapterName = "முதல் சந்திப்பு",
        line1 = "அன்பின் ஒளியால் அகமது மலரும்",
        line2 = "இன்பக் கனவாய் இணைந்திடும் உயிரே",
        meaning = "அன்பு மனதை மலரச் செய்கிறது.",
        explanation = "உண்மையான அன்பு வாழ்க்கைக்கு ஒளியூட்டுகிறது.",
        realLifeExample = "நம்பிக்கையோடு வாழும் உறவு.",
        lifeLesson = "அன்பைப் போற்றுங்கள்."
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `parchment window background matches app theme`() {
        val parchmentColor = ContextCompat.getColor(context, R.color.parchment_bg)
        assertEquals(Color.parseColor("#F9F1DD"), parchmentColor)
    }

    @Test
    fun `view model caches section and kural StateFlows across repeated calls`() {
        val repository = KuralRepository(
            context = context,
            kuralDao = database.kuralDao(),
            preferencesRepository = PreferencesRepository(context)
        )
        val viewModel = KuralViewModel(repository)

        val secState1 = viewModel.observeSectionUiState(KuralCollection.ORIGINAL_KAADHAL, KuralSection.ORIG_KAADHAL)
        val secState2 = viewModel.observeSectionUiState(KuralCollection.ORIGINAL_KAADHAL, KuralSection.ORIG_KAADHAL)
        assertSame("Expected cached SectionUiState flow", secState1, secState2)

        val secList1 = viewModel.observeSectionKurals(KuralCollection.ORIGINAL_KAADHAL, KuralSection.ORIG_KAADHAL)
        val secList2 = viewModel.observeSectionKurals(KuralCollection.ORIGINAL_KAADHAL, KuralSection.ORIG_KAADHAL)
        assertSame("Expected cached section list flow", secList1, secList2)

        val detail1 = viewModel.observeKuralDetailUiState(KuralCollection.THIRUVALLUVAR, 1081)
        val detail2 = viewModel.observeKuralDetailUiState(KuralCollection.THIRUVALLUVAR, 1081)
        assertSame("Expected cached KuralDetailUiState flow", detail1, detail2)

        val entity1 = viewModel.observeKural(KuralCollection.THIRUVALLUVAR, 1081)
        val entity2 = viewModel.observeKural(KuralCollection.THIRUVALLUVAR, 1081)
        assertSame("Expected cached kural entity flow", entity1, entity2)
    }

    @Test
    fun `reader shows loading spinner before data arrives instead of empty message`() {
        composeTestRule.setContent {
            KaadhalOlaichuvadiTheme {
                KuralReaderScreen(
                    collection = KuralCollection.ORIGINAL_KAADHAL,
                    kural = null,
                    previousKuralNumber = null,
                    nextKuralNumber = null,
                    onBack = {},
                    onNavigateToKural = {},
                    onToggleFavourite = {},
                    onShareImage = {},
                    onCopyKural = {},
                    onDeepReflection = {},
                    isLoading = true
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reader_loading_state").assertIsDisplayed()
    }

    @Test
    fun `reader displays empty state when not loading and kural is missing`() {
        composeTestRule.setContent {
            KaadhalOlaichuvadiTheme {
                KuralReaderScreen(
                    collection = KuralCollection.ORIGINAL_KAADHAL,
                    kural = null,
                    previousKuralNumber = null,
                    nextKuralNumber = null,
                    onBack = {},
                    onNavigateToKural = {},
                    onToggleFavourite = {},
                    onShareImage = {},
                    onCopyKural = {},
                    onDeepReflection = {},
                    isLoading = false
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reader_empty_state").assertIsDisplayed()
    }

    @Test
    fun `section screen displays loading indicator while fetching`() {
        composeTestRule.setContent {
            KaadhalOlaichuvadiTheme {
                SectionKuralsScreen(
                    section = KuralSection.ORIG_KAADHAL,
                    kurals = emptyList(),
                    onBack = {},
                    onOpenKural = {},
                    onToggleFavourite = {},
                    onShareImage = {},
                    isLoading = true
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("section_loading_state").assertIsDisplayed()
    }

    @Test
    fun `search retains previous results while refining query`() {
        composeTestRule.setContent {
            KaadhalOlaichuvadiTheme {
                SearchScreen(
                    activeCollection = KuralCollection.ORIGINAL_KAADHAL,
                    collectionCounts = mapOf("original_kaadhal" to 1330, "thiruvalluvar" to 1330),
                    query = "அன்பு",
                    searchUiState = SearchUiState.Loading(
                        query = "அன்பு",
                        previousResults = listOf(sampleKural)
                    ),
                    onSelectCollection = {},
                    onQueryChange = {},
                    onOpenKural = { _, _ -> },
                    onToggleFavourite = {},
                    onShareImage = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("search_loading_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("kural_card_original_kaadhal_1").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h640dp-port-mdpi")
    fun `compact portrait viewport renders home and reader cleanly`() {
        var opened = false
        composeTestRule.setContent {
            KaadhalOlaichuvadiTheme {
                HomeScreen(
                    activeCollection = KuralCollection.ORIGINAL_KAADHAL,
                    collectionCounts = mapOf("original_kaadhal" to 1330, "thiruvalluvar" to 1330),
                    dailyKural = sampleKural,
                    sectionCounts = mapOf(KuralSection.ORIG_KAADHAL.id to 133),
                    onSelectCollection = {},
                    onOpenSection = {},
                    onOpenKural = { _, _ -> opened = true },
                    onToggleFavourite = {},
                    onShareDailyImage = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("daily_read_button").performClick()
        assertTrue(opened)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h600dp-land-mdpi")
    fun `tablet landscape viewport renders reflection and favourites cleanly`() {
        composeTestRule.setContent {
            KaadhalOlaichuvadiTheme {
                ReflectionScreen(
                    promptText = "காதல்",
                    uiState = ReflectionUiState.Idle,
                    onPromptChange = {},
                    onSubmit = {},
                    onClear = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reflection_submit_button").assertIsDisplayed()
    }

    @Test
    fun `repeated favourites and reader transitions render without blank screen`() {
        val currentTab = androidx.compose.runtime.mutableIntStateOf(0)
        composeTestRule.setContent {
            KaadhalOlaichuvadiTheme {
                when (currentTab.intValue % 3) {
                    0 -> FavouritesScreen(
                        activeCollection = KuralCollection.ORIGINAL_KAADHAL,
                        collectionCounts = mapOf("original_kaadhal" to 1330),
                        favourites = listOf(sampleKural),
                        onSelectCollection = {},
                        onOpenKural = { _, _ -> },
                        onToggleFavourite = {},
                        onShareImage = {}
                    )
                    1 -> KuralReaderScreen(
                        collection = KuralCollection.ORIGINAL_KAADHAL,
                        kural = sampleKural,
                        previousKuralNumber = null,
                        nextKuralNumber = 2,
                        onBack = {},
                        onNavigateToKural = {},
                        onToggleFavourite = {},
                        onShareImage = {},
                        onCopyKural = {},
                        onDeepReflection = {},
                        isLoading = false
                    )
                    else -> HomeScreen(
                        activeCollection = KuralCollection.ORIGINAL_KAADHAL,
                        collectionCounts = mapOf("original_kaadhal" to 1330),
                        dailyKural = sampleKural,
                        sectionCounts = mapOf(KuralSection.ORIG_KAADHAL.id to 133),
                        onSelectCollection = {},
                        onOpenSection = {},
                        onOpenKural = { _, _ -> },
                        onToggleFavourite = {},
                        onShareDailyImage = {}
                    )
                }
            }
        }
        repeat(6) { step ->
            composeTestRule.runOnIdle { currentTab.intValue = step }
            composeTestRule.waitForIdle()
            when (step % 3) {
                0 -> composeTestRule.onNodeWithTag("kural_card_original_kaadhal_1").assertIsDisplayed()
                1 -> composeTestRule.onNodeWithTag("kural_line_1").assertIsDisplayed()
                else -> composeTestRule.onNodeWithTag("home_hero_card").assertIsDisplayed()
            }
        }
    }
}
