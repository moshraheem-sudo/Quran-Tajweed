package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.ReadingPreferencesRepository
import com.example.data.preferences.ReadingSettings
import com.example.data.preferences.ReadingThemeMode
import com.example.data.remote.AppUpdateManager
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.engine.TajweedRenderConfig
import com.example.qurancore.model.Ayah
import com.example.qurancore.model.ReciterInfo
import com.example.qurancore.model.Surah
import com.example.qurancore.model.VerseCardShareConfig
import com.example.ui.components.AyahActionBottomSheet
import com.example.ui.components.GlobalThemeManager
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.TajweedQuranTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemeAndResponsiveUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleReciters = listOf(
        ReciterInfo(
            id = "husary_128",
            arabicName = "محمود خليل الحصري",
            englishName = "Mahmoud Khalil Al-Husary",
            style = "مجود",
            bitrate = "128kbps",
            baseUrl = "https://everyayah.com/data/Husary_128kbps/",
        ),
    )

    @Test
    fun globalThemeManager_supportsAllFiveThemesWithDistinctPalettesAndTints() {
        val modes = ReadingThemeMode.entries
        assertEquals(5, modes.size)

        val bgColors = modes.map { GlobalThemeManager.skyPalette(it).pageContainerBg }.toSet()
        assertEquals("Each of the 5 themes must have a distinct container color", 5, bgColors.size)

        val toolbarBgColors = modes.map { GlobalThemeManager.toolbarPalette(it).skyBottom }.toSet()
        assertEquals("Each of the 5 themes must have a distinct toolbar palette", 5, toolbarBgColors.size)

        assertTrue(GlobalThemeManager.isDark(ReadingThemeMode.EMERALD_DARK))
        assertTrue(GlobalThemeManager.isDark(ReadingThemeMode.NIGHT_DARK))
        assertFalse(GlobalThemeManager.isDark(ReadingThemeMode.TRADITIONAL_MUSHAF))
        assertFalse(GlobalThemeManager.isDark(ReadingThemeMode.DAY_LIGHT))
        assertFalse(GlobalThemeManager.isDark(ReadingThemeMode.SEPIA_PAPER))

        // Non-day-light themes must tint shared artwork so blue assets don't bleed into warm/dark/emerald UIs.
        assertNotNull(GlobalThemeManager.heroCardColorFilter(ReadingThemeMode.TRADITIONAL_MUSHAF))
        assertNotNull(GlobalThemeManager.heroCardColorFilter(ReadingThemeMode.EMERALD_DARK))
        assertNotNull(GlobalThemeManager.heroCardColorFilter(ReadingThemeMode.NIGHT_DARK))
        assertNotNull(GlobalThemeManager.heroCardColorFilter(ReadingThemeMode.SEPIA_PAPER))

        assertNotNull(GlobalThemeManager.bottomLatticeColorFilter(ReadingThemeMode.EMERALD_DARK))
        assertNotNull(GlobalThemeManager.bottomLatticeColorFilter(ReadingThemeMode.SEPIA_PAPER))

        assertNotEquals(
            GlobalThemeManager.mushafPalette(ReadingThemeMode.EMERALD_DARK).pageBackground,
            GlobalThemeManager.mushafPalette(ReadingThemeMode.NIGHT_DARK).pageBackground,
        )

        // All theme names must stay concise (<= 12 chars) and surah wing badges must match each theme with clear contrast
        for (mode in modes) {
            assertTrue(
                "Theme name '${mode.arabicName}' should remain concise",
                mode.arabicName.length <= 12,
            )
            val mPal = GlobalThemeManager.mushafPalette(mode)
            assertNotEquals(mPal.surahWingBg, mPal.surahWingText)
            if (mPal.isDark) {
                assertNotEquals(Color(0xFF38BDF8), mPal.surahWingBg)
                assertNotEquals(Color(0xFF4BE0A8), mPal.surahWingBg)
            }
        }
    }

    @Test
    fun readingPreferences_persistsAllThemeModesAndToggles() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ReadingPreferencesRepository(context)

        for (mode in ReadingThemeMode.entries) {
            repo.setThemeMode(mode)
            val saved = repo.settingsFlow.first()
            assertEquals(mode, saved.themeMode)
        }

        repo.setTajweedEnabled(false)
        repo.setPageScale(1.25f)
        val updated = repo.settingsFlow.first()
        assertFalse(updated.tajweedEnabled)
        assertEquals(1.25f, updated.pageScale, 0.01f)
    }

    @Test
    fun appUpdateManager_keepsValidEndpointAndLocalizedAppName() {
        assertEquals("صوت القرآن", AppUpdateManager.APP_NAME)
        assertTrue(AppUpdateManager.CURRENT_VERSION.startsWith("v"))
        assertTrue(AppUpdateManager.RELEASES_API_URL.startsWith("https://api.github.com/"))
        assertTrue(AppUpdateManager.REPO_URL.startsWith("https://github.com/"))
    }

    @Test
    fun settingsScreen_narrowCompactWidthAndLargeFont_rendersFullCopyWithoutEllipsisOrGitHub() {
        composeRule.setContent {
            var currentSettings by remember {
                mutableStateOf(
                    ReadingSettings(
                        themeMode = ReadingThemeMode.EMERALD_DARK,
                        tajweedEnabled = true,
                        pageScale = 1.0f,
                    ),
                )
            }
            val currentDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = currentDensity.density,
                    fontScale = 1.5f,
                ),
            ) {
                TajweedQuranTheme(themeMode = currentSettings.themeMode) {
                    Box(modifier = Modifier.width(340.dp)) {
                        SettingsScreen(
                            settings = currentSettings,
                            rules = emptyList(),
                            reciters = sampleReciters,
                            onThemeChange = { currentSettings = currentSettings.copy(themeMode = it) },
                            onTajweedToggle = { currentSettings = currentSettings.copy(tajweedEnabled = it) },
                            onOrnamentsToggle = {},
                            onPageScaleChange = {},
                            onBrightnessChange = {},
                            onKeepScreenOnToggle = {},
                            onAutoHideToolbarToggle = {},
                            onOrientationChange = {},
                            onReciterChange = {},
                            onFamilyToggle = { _, _ -> },
                            onCustomRuleColorChange = { _, _ -> },
                            onResetColors = {},
                            onResetAll = {},
                            onBack = {},
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // 1. Full header title & subtitle (no truncation)
        composeRule.onNodeWithText("إعدادات القراءة والتلاوة").assertIsDisplayed()
        composeRule.onNodeWithText("المظهر • التجويد • التلاوة والتحديثات").assertIsDisplayed()

        // 2. Hero stat pills show concise theme label, full Tajweed label, and zoom percentage
        composeRule.onNodeWithTag("settings_hero_theme_pill", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onAllNodesWithText(ReadingThemeMode.EMERALD_DARK.arabicName).let { nodes ->
            assertTrue("Expected full theme label visible", nodes.fetchSemanticsNodes().isNotEmpty())
        }
        composeRule.onNodeWithText("التجويد مفعّل").assertIsDisplayed()
        composeRule.onNodeWithText("تكبير ١٠٠٪").assertIsDisplayed()

        // 3. Scroll theme selector into view, switch theme live to Sepia Paper, and verify hero update
        composeRule.onNode(hasScrollToKeyAction())
            .performScrollToKey("settings_section_themes")
        composeRule.waitForIdle()

        composeRule.onNode(
            hasText(ReadingThemeMode.SEPIA_PAPER.arabicName),
            useUnmergedTree = true,
        ).performClick()
        composeRule.waitForIdle()

        composeRule.onNode(hasScrollToKeyAction())
            .performScrollToKey("settings_hero_overview")
        composeRule.waitForIdle()

        assertTrue(
            "Expected Sepia Paper theme label in hero pill after live switch",
            composeRule.onAllNodesWithText(ReadingThemeMode.SEPIA_PAPER.arabicName)
                .fetchSemanticsNodes().isNotEmpty(),
        )

        // 4. Scroll to About & Official Updates section and verify labels & zero "GitHub" string
        composeRule.onNode(hasScrollToKeyAction())
            .performScrollToKey("settings_section_about")
        composeRule.waitForIdle()

        composeRule.onNodeWithText("حول التطبيق والتحديثات").assertIsDisplayed()
        composeRule.onNodeWithText("صوت القرآن").assertIsDisplayed()
        composeRule.onNodeWithText("الموقع الرسمي للتحديثات").assertIsDisplayed()
        composeRule.onNodeWithText("التحقق من وجود تحديثات").assertIsDisplayed()

        val gitHubMatches = composeRule.onAllNodes(
            hasText("GitHub", substring = true, ignoreCase = true),
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertTrue("No visible UI node should expose the word GitHub", gitHubMatches.isEmpty())
    }

    @Test
    fun downloadsScreen_headerCardSpansFullCardWidth() {
        composeRule.setContent {
            TajweedQuranTheme(themeMode = ReadingThemeMode.EMERALD_DARK) {
                Box(modifier = Modifier.width(360.dp)) {
                    DownloadsScreen(
                        reciters = sampleReciters,
                        defaultReciterId = "husary_128",
                        surahs = emptyList(),
                        lastReadPage = 1,
                        downloadedRecords = emptyList(),
                        offlineSurahCountsByReciter = emptyMap(),
                        isFullSurahMp3Offline = { _, _ -> false },
                        downloadProgress = null,
                        fullAyahQuranProgress = null,
                        cachedQcfFontCount = 604,
                        qcfPackProgress = null,
                        onDownloadAllQcfFonts = {},
                        onCancelAllQcfFonts = {},
                        onDownloadFullQuranAudio = {},
                        onCancelFullQuranAudio = {},
                        onDeleteAllReciterAudio = {},
                        onDownloadSurah = { _, _ -> },
                        onCancelDownload = {},
                        onDeleteSurah = { _, _ -> },
                        onPlaySurah = { _, _ -> },
                        onOpenMushafPage = {},
                        onBack = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val headerCard = composeRule.onNodeWithTag("downloads_header_card", useUnmergedTree = true)
        val hubStrip = composeRule.onNodeWithTag("downloads_hub_strip", useUnmergedTree = true)
        headerCard.assertIsDisplayed()
        hubStrip.assertIsDisplayed()
        composeRule.onNodeWithText("مركز التحميلات", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("دون إنترنت", useUnmergedTree = true).assertIsDisplayed()
        val headerWidth = headerCard.getBoundsInRoot().width
        val stripWidth = hubStrip.getBoundsInRoot().width
        assertEquals(
            "Expected Downloads header card width ($headerWidth) to match hub card width ($stripWidth)",
            stripWidth.value,
            headerWidth.value,
            1.0f,
        )
    }

    @Test
    fun verseShareStudio_defaultsToFullMushafAndCompactActionLabel() {
        val defaultShareCfg = VerseCardShareConfig()
        assertFalse(
            "Verse share image must default to Full Mushaf mode (no colored Tajweed rules)",
            defaultShareCfg.showTajweedColors,
        )

        val sampleAyah = Ayah(
            globalId = 1821,
            surahNumber = 15,
            ayahNumber = 19,
            page = 263,
            juz = 14,
            hizbQuarter = 53,
            hasSajda = false,
            uthmaniText = "وَٱلْأَرْضَ مَدَدْنَٰهَا وَأَلْقَيْنَا فِيهَا رَوَٰسِىَ وَأَنۢبَتْنَا فِيهَا مِن كُلِّ شَىْءٍ مَّوْزُونٍ",
            tajweedSpans = emptyList(),
        )
        val sampleSurah = Surah(
            number = 15,
            name = "سُورَةُ الحِجْرِ",
            englishName = "Al-Hijr",
            englishNameTranslation = "The Rocky Tract",
            revelationType = "Meccan",
            ayahCount = 99,
            startPage = 262,
            endPage = 267,
            hasBasmalah = true,
        )
        val engine = TajweedEngine(emptyList())

        composeRule.setContent {
            TajweedQuranTheme(themeMode = ReadingThemeMode.EMERALD_DARK) {
                AyahActionBottomSheet(
                    ayah = sampleAyah,
                    surah = sampleSurah,
                    isFavorite = false,
                    isBookmarked = false,
                    tajweedEngine = engine,
                    renderConfig = TajweedRenderConfig(
                        enabled = false,
                        baseTextColor = Color.White,
                        ayahNumberColor = Color.Yellow,
                    ),
                    onPlayAyah = {},
                    onRepeatAyah = {},
                    onCopyAyah = {},
                    onShareText = {},
                    onShareImage = {},
                    onShareAudio = {},
                    onToggleFavorite = {},
                    onSaveBookmark = {},
                    onInspectRule = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ayah_action_share_image", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("مشاركة صورة", useUnmergedTree = true).assertIsDisplayed()
    }
}
