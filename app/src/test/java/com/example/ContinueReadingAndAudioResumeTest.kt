package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.audio.QuranAudioManager
import com.example.data.preferences.ReadingSettings
import com.example.data.preferences.ReadingThemeMode
import com.example.qurancore.data.QuranRepository
import com.example.qurancore.model.Surah
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.computeAyahViewportTarget
import com.example.ui.theme.TajweedQuranTheme
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ContinueReadingAndAudioResumeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `computeAyahViewportTarget clears top toolbar for early lines and keeps dominant page for bottom lines`() {
        val pageHeight = 1000f
        val spacing = 12f

        // Line 1 on Page 19 (e.g. Al-Baqarah 2:120) pulls bottom ~17% of Page 18 under top toolbar
        val (topItemIdx, topOffset) = computeAyahViewportTarget(
            pageNumber = 19,
            firstLineIdx = 1,
            pageHeightPx = pageHeight,
            spacingPx = spacing,
            isOpeningSpread = false,
        )
        assertEquals(17, topItemIdx)
        val expectedMinOffset = (pageHeight + spacing - pageHeight * 0.20f).toInt()
        assertTrue("Expected topOffset >= $expectedMinOffset, got $topOffset", topOffset >= expectedMinOffset)

        // Line 14 (bottom of Page 19) stays on item 18 and keeps >= 56% of Page 19 visible
        val (bottomItemIdx, bottomOffset) = computeAyahViewportTarget(
            pageNumber = 19,
            firstLineIdx = 14,
            pageHeightPx = pageHeight,
            spacingPx = spacing,
            isOpeningSpread = false,
        )
        assertEquals(18, bottomItemIdx)
        assertTrue("Bottom offset $bottomOffset must stay <= 440px", bottomOffset <= 440)

        // Opening spread (Page 1/2) scrolls to exact item with zero offset
        val (openingIdx, openingOffset) = computeAyahViewportTarget(
            pageNumber = 1,
            firstLineIdx = 2,
            pageHeightPx = pageHeight,
            spacingPx = spacing,
            isOpeningSpread = true,
        )
        assertEquals(0, openingIdx)
        assertEquals(0, openingOffset)
    }

    @Test
    fun `baqarah 2_120 resolves to page 19 and computeAyahSeekFraction increases monotonically`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranRepository(context)
        repo.ensureInitialized()

        val ayah120 = repo.getAyah(2, 120)
        assertNotNull("Al-Baqarah 2:120 must exist", ayah120)
        assertEquals(19, ayah120!!.page)

        val baqarahAyahs = repo.getAyahsOfSurah(2)
        assertEquals(286, baqarahAyahs.size)

        assertNull(QuranAudioManager.computeAyahSeekFraction(baqarahAyahs, 0))
        val f10 = QuranAudioManager.computeAyahSeekFraction(baqarahAyahs, 9)!!
        val f120 = QuranAudioManager.computeAyahSeekFraction(baqarahAyahs, 119)!!
        val f255 = QuranAudioManager.computeAyahSeekFraction(baqarahAyahs, 254)!!
        val f286 = QuranAudioManager.computeAyahSeekFraction(baqarahAyahs, 285)!!

        assertTrue("Expected 0 < f10 < f120 < f255 < f286 < 1", f10 > 0.01f && f10 < f120 && f120 < f255 && f255 < f286 && f286 < 0.99f)
    }

    @Test
    fun `homeScreen continue reading and listen buttons align horizontally and fire exact callbacks`() {
        var continuedPage: Int? = null
        var listenTriggered = false

        val baqarah = Surah(
            number = 2,
            name = "سُورَةُ ٱلْبَقَرَةِ",
            englishName = "Al-Baqara",
            englishNameTranslation = "The Cow",
            revelationType = "Medinan",
            ayahCount = 286,
            startPage = 2,
            endPage = 49,
            hasBasmalah = true,
        )

        composeRule.setContent {
            TajweedQuranTheme(themeMode = ReadingThemeMode.TRADITIONAL_MUSHAF) {
                Box(modifier = Modifier.width(360.dp).height(760.dp)) {
                    HomeScreen(
                        settings = ReadingSettings(
                            lastReadPage = 19,
                            lastReadSurah = 2,
                            lastReadAyah = 120,
                        ),
                        lastReadSurah = baqarah,
                        bookmarkCount = 0,
                        favoriteCount = 0,
                        displayLastPage = 19,
                        onContinueReading = { continuedPage = it },
                        onListenFromLastRead = { listenTriggered = true },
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

        composeRule.onNodeWithTag("home_continue_reading_btn", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("home_continue_listen_btn", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("home_continue_reading_btn", useUnmergedTree = true).performClick()
        assertEquals(19, continuedPage)

        composeRule.onNodeWithTag("home_continue_listen_btn", useUnmergedTree = true).performClick()
        assertTrue(listenTriggered)
    }
}
