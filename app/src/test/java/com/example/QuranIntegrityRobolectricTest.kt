package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.qurancore.data.QuranRepository
import com.example.qurancore.engine.ArabicNormalizer
import com.example.qurancore.engine.TajweedRenderConfig
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Mandatory Quran & Tajweed Integrity Regression Test Suite (Section 22).
 * Verifies all 604 pages, 114 surahs, 6,236 ayahs, 30 juz, 60 hizb, Basmalah rules,
 * UTF-16 Tajweed span bounds, plain-text immutability, Page 50 (Aal-Imran), and search integrity.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranIntegrityRobolectricTest {

    @Test
    fun `complete quran structural integrity across 114 surahs 6236 ayahs 604 pages`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranRepository(context)
        repo.ensureInitialized()

        val surahs = repo.getSurahs()
        val ayahs = repo.getAllAyahs()
        val juzList = repo.getJuzList()
        val hizbList = repo.getHizbList()

        // 1. Exact canonical counts
        assertEquals("Must have exactly 114 Surahs", 114, surahs.size)
        assertEquals("Must have exactly 6,236 Ayahs", 6236, ayahs.size)
        assertEquals("Must have exactly 30 Juz", 30, juzList.size)
        assertEquals("Must have exactly 60 Hizb", 60, hizbList.size)

        // 2. Surah ordering & Basmalah placement
        surahs.forEachIndexed { idx, surah ->
            assertEquals("Surah number order", idx + 1, surah.number)
            val expectedBasmalah = surah.number != 1 && surah.number != 9
            assertEquals("Basmalah flag for Surah ${surah.number}", expectedBasmalah, surah.hasBasmalah)
        }

        // 3. Unique (surah, ayah) pairs & monotonic globalId 1..6236 & valid page/juz/hizb
        val seenKeys = HashSet<Pair<Int, Int>>(6236)
        val pagesCovered = HashSet<Int>(604)
        var prevPage = 1
        ayahs.forEachIndexed { idx, ayah ->
            assertEquals("Monotonic globalId", idx + 1, ayah.globalId)
            assertTrue("Duplicate ayah (${ayah.surahNumber}:${ayah.ayahNumber})", seenKeys.add(ayah.surahNumber to ayah.ayahNumber))
            assertTrue("Valid page range", ayah.page in 1..604)
            assertTrue("Valid juz range", ayah.juz in 1..30)
            assertTrue("Valid hizbQuarter range", ayah.hizbQuarter in 1..240)
            assertTrue("Non-empty Uthmani text", ayah.uthmaniText.isNotBlank())
            assertFalse("No leaked '[' markup in ${ayah.surahNumber}:${ayah.ayahNumber}", ayah.uthmaniText.contains('['))
            assertFalse("No leaked ']' markup in ${ayah.surahNumber}:${ayah.ayahNumber}", ayah.uthmaniText.contains(']'))
            assertTrue("Non-decreasing page order at ${ayah.surahNumber}:${ayah.ayahNumber}", ayah.page >= prevPage)
            prevPage = ayah.page
            pagesCovered.add(ayah.page)
        }
        assertEquals("All 604 pages must be populated", 604, pagesCovered.size)

        // 4. Verify every single page 1..604 assembles cleanly
        for (p in 1..604) {
            val page = repo.getPage(p)
            assertEquals(p, page.pageNumber)
            assertTrue("Page $p must contain ayahs", page.allAyahs.isNotEmpty())
            assertTrue("Page $p must have at least one section", page.sections.isNotEmpty())
        }
    }

    @Test
    fun `tajweed utf16 bounds safety and plain text immutability across all 6236 ayahs`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranRepository(context)
        repo.ensureInitialized()

        val engine = repo.getTajweedEngine()
        val ayahs = repo.getAllAyahs()
        val enabledCfg = TajweedRenderConfig(enabled = true)
        val disabledCfg = TajweedRenderConfig(enabled = false)

        var totalSpans = 0
        for (ayah in ayahs) {
            val len = ayah.uthmaniText.length
            for (span in ayah.tajweedSpans) {
                totalSpans++
                assertTrue(
                    "Invalid Tajweed span ${span.start}..${span.end} in ${ayah.surahNumber}:${ayah.ayahNumber} (len=$len)",
                    span.start in 0 until span.end && span.end <= len,
                )
                assertNotNull(
                    "Unknown Tajweed rule code '${span.ruleCode}' in ${ayah.surahNumber}:${ayah.ayahNumber}",
                    engine.rulesByCode[span.ruleCode],
                )
            }

            // Text MUST NOT change when toggling Tajweed on or off
            val withTajweed = engine.buildStyledAyahText(ayah, enabledCfg)
            val withoutTajweed = engine.buildStyledAyahText(ayah, disabledCfg)
            assertEquals(ayah.uthmaniText, withTajweed.text)
            assertEquals(ayah.uthmaniText, withoutTajweed.text)
        }

        assertTrue("Must have >50,000 verified Tajweed annotations", totalSpans > 50_000)
    }

    @Test
    fun `page 50 surah aal imran reference verification and search separation`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranRepository(context)
        repo.ensureInitialized()

        // Verify Page 50 (Surah Aal-Imran reference page)
        val page50 = repo.getPage(50)
        assertEquals(50, page50.pageNumber)
        assertEquals(3, page50.primarySurah.number)
        assertTrue(page50.sections.first().showSurahHeader)
        assertTrue(page50.sections.first().showBasmalah)
        val aalImran1 = page50.allAyahs.first()
        assertEquals(3, aalImran1.surahNumber)
        assertEquals(1, aalImran1.ayahNumber)
        assertTrue("Aal-Imran 3:1 must contain madd_6 annotations", aalImran1.tajweedSpans.any { it.ruleCode == "m" })

        // Verify diacritic-insensitive search without mutating stored Uthmani text
        val origBeforeSearch = repo.getAyah(1, 2)!!.uthmaniText
        val searchRes = repo.search("الحمد لله رب العالمين")
        assertTrue("Search must find Al-Fatihah 1:2", searchRes.matchingAyahs.any { it.ayah.surahNumber == 1 && it.ayah.ayahNumber == 2 })
        assertEquals("Stored Uthmani text must remain untouched", origBeforeSearch, repo.getAyah(1, 2)!!.uthmaniText)

        // Direct page number search (both Western and Arabic numerals)
        assertEquals(50, repo.search("50").directPageMatch)
        assertEquals(50, repo.search("٥٠").directPageMatch)
        assertEquals("ال عمران", ArabicNormalizer.normalizeForSearch("آلِ عِمْرَانَ"))
    }
}
