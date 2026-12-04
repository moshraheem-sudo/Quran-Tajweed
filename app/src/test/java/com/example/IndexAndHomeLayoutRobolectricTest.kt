package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.example.data.preferences.ReadingSettings
import com.example.data.preferences.ReadingThemeMode
import com.example.qurancore.model.HizbInfo
import com.example.qurancore.model.JuzInfo
import com.example.qurancore.model.Surah
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IndexScreen
import com.example.ui.theme.TajweedQuranTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IndexAndHomeLayoutRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleSurahs = (1..30).map { num ->
        Surah(
            number = num,
            name = "سورة رقم $num",
            englishName = "Surah $num",
            englishNameTranslation = "Surah $num",
            revelationType = "Meccan",
            ayahCount = 20,
            startPage = num * 2,
            endPage = num * 2 + 1,
            hasBasmalah = num != 9,
        )
    }

    private val sampleJuz = listOf(
        JuzInfo(juz = 1, surah = 1, ayah = 1, page = 1, surahName = "سورة الفاتحة"),
        JuzInfo(juz = 2, surah = 2, ayah = 142, page = 22, surahName = "سورة البقرة"),
    )

    private val sampleHizb = listOf(
        HizbInfo(hizb = 1, hizbQuarter = 1, surah = 1, ayah = 1, page = 1, juz = 1, surahName = "سورة الفاتحة"),
        HizbInfo(hizb = 2, hizbQuarter = 5, surah = 2, ayah = 75, page = 11, juz = 1, surahName = "سورة البقرة"),
    )

    private fun boundsOf(tag: String): Rect {
        val node: SemanticsNode = composeRule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        return node.boundsInRoot
    }

    @Test
    fun indexScreen_headerCardSpansWidth_tabsStayHorizontal_andScrollHidesHeader() {
        composeRule.setContent {
            TajweedQuranTheme(themeMode = ReadingThemeMode.TRADITIONAL_MUSHAF) {
                Box(modifier = Modifier.width(360.dp).height(760.dp)) {
                    IndexScreen(
                        initialTab = 0,
                        surahs = sampleSurahs,
                        juzList = sampleJuz,
                        hizbList = sampleHizb,
                        onNavigateToPage = {},
                        onBack = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // 1. Wide title card ("كشيدة") spans cleanly across the width (~328dp out of 360dp)
        val headerCardBounds = boundsOf("section_header_card")
        assertTrue(
            "Expected wide section_header_card (>= 280px wide), got ${headerCardBounds.width}",
            headerCardBounds.width >= 280f,
        )

        // 2. All 4 tabs sit horizontally in a single row (same top coordinate)
        val tabTops = (0..3).map { boundsOf("index_tab_$it").top }
        val maxTopDiff = tabTops.max() - tabTops.min()
        assertTrue(
            "All 4 segmented tabs must share a single horizontal row (tops=$tabTops)",
            maxTopDiff <= 4f,
        )

        // 3. Scrolling down hides the header card instead of leaving it pinned above the list
        val initialHeaderTop = headerCardBounds.top
        composeRule.onNodeWithTag("index_scroll_list").performScrollToIndex(18)
        composeRule.waitForIdle()

        val headerNodesAfterScroll = composeRule
            .onAllNodes(hasTestTag("section_header_card"), useUnmergedTree = true)
            .fetchSemanticsNodes()
        if (headerNodesAfterScroll.isNotEmpty()) {
            val newTop = headerNodesAfterScroll.first().boundsInRoot.top
            assertTrue(
                "Header should scroll off screen upward (was $initialHeaderTop, now $newTop)",
                newTop < initialHeaderTop - 100f,
            )
        }
    }

    @Test
    fun indexScreen_selectingSurahJuzHizbAndPages_highlightsTargetAyah() {
        var lastHighlight: Triple<Int, Int, Int>? = null
        composeRule.setContent {
            TajweedQuranTheme(themeMode = ReadingThemeMode.TRADITIONAL_MUSHAF) {
                Box(modifier = Modifier.width(360.dp).height(760.dp)) {
                    IndexScreen(
                        initialTab = 0,
                        surahs = sampleSurahs,
                        juzList = sampleJuz,
                        hizbList = sampleHizb,
                        resolveFirstAyahOfPage = { page ->
                            when (page) {
                                45 -> 2 to 265
                                120 -> 5 to 71
                                else -> 1 to 1
                            }
                        },
                        onNavigateToAyah = { page, surah, ayah ->
                            lastHighlight = Triple(page, surah, ayah)
                        },
                        onBack = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Surah tap
        composeRule.onNodeWithTag("index_scroll_list")
            .performScrollToNode(hasTestTag("index_surah_item_3"))
        composeRule.onNodeWithTag("index_surah_item_3").performClick()
        assertEquals(Triple(6, 3, 1), lastHighlight)

        // Juz tap
        composeRule.onNodeWithTag("index_scroll_list").performScrollToIndex(0)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("index_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("index_scroll_list")
            .performScrollToNode(hasTestTag("index_juz_item_2"))
        composeRule.onNodeWithTag("index_juz_item_2").performClick()
        assertEquals(Triple(22, 2, 142), lastHighlight)

        // Hizb tap
        composeRule.onNodeWithTag("index_scroll_list").performScrollToIndex(0)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("index_tab_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("index_scroll_list")
            .performScrollToNode(hasTestTag("index_hizb_item_2"))
        composeRule.onNodeWithTag("index_hizb_item_2").performClick()
        assertEquals(Triple(11, 2, 75), lastHighlight)

        // Pages tab: direct jump AND grid tile both resolve & highlight exact target Ayah
        composeRule.onNodeWithTag("index_scroll_list").performScrollToIndex(0)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("index_tab_3").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("index_page_jump_field").performTextInput("120")
        composeRule.onNodeWithTag("index_page_jump_btn").performClick()
        assertEquals(Triple(120, 5, 71), lastHighlight)

        composeRule.onNodeWithTag("index_scroll_list")
            .performScrollToNode(hasTestTag("index_page_item_45"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("index_page_item_45").performClick()
        assertEquals(Triple(45, 2, 265), lastHighlight)
    }

    @Test
    fun homeScreen_quickAccessIndexChips_stayOnOneHorizontalRow() {
        composeRule.setContent {
            TajweedQuranTheme(themeMode = ReadingThemeMode.DAY_LIGHT) {
                Box(modifier = Modifier.width(360.dp).height(760.dp)) {
                    HomeScreen(
                        settings = ReadingSettings(themeMode = ReadingThemeMode.DAY_LIGHT),
                        lastReadSurah = sampleSurahs.first(),
                        bookmarkCount = 2,
                        favoriteCount = 3,
                        onContinueReading = {},
                        onOpenTajweedMushaf = {},
                        onOpenFullMushaf = {},
                        onOpenIndexTab = {},
                        onOpenSearch = {},
                        onOpenLearnTajweed = {},
                        onOpenDownloads = {},
                        onOpenSettings = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNode(hasScrollToKeyAction())
            .performScrollToNode(hasTestTag("home_mushaf_index_chip_0"))
        composeRule.waitForIdle()

        (0..3).forEach { idx ->
            composeRule.onNodeWithTag("home_mushaf_index_chip_$idx", useUnmergedTree = true)
                .assertIsDisplayed()
        }

        val chipTops = (0..3).map { boundsOf("home_mushaf_index_chip_$it").top }
        val maxDiff = chipTops.max() - chipTops.min()
        assertTrue(
            "All 4 Home quick-access index chips must sit on a single horizontal row (tops=$chipTops)",
            abs(maxDiff) <= 4f,
        )
    }
}
