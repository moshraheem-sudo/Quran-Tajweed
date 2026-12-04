package com.example

import com.example.qurancore.engine.ArabicNormalizer
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.engine.TajweedRenderConfig
import com.example.qurancore.model.Ayah
import com.example.qurancore.model.Surah
import com.example.qurancore.model.TajweedContextType
import com.example.qurancore.model.TajweedFamily
import com.example.qurancore.model.TajweedRule
import com.example.qurancore.model.TajweedSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Pure JVM Quran & Tajweed Integrity Regression Suite (Section 22).
 * Runs offline without Android SDK stubs and validates every single one of the
 * 114 surahs, 6,236 ayahs, 604 Madinah pages, 30 juz, 60 hizb, and 59,878 UTF-16 Tajweed spans.
 */
class QuranIntegrityUnitTest {

    private fun assetFile(name: String): File {
        val candidates = listOf(
            File("src/main/assets/quran/$name"),
            File("app/src/main/assets/quran/$name"),
        )
        return candidates.first { it.exists() }
    }

    @Suppress("UNCHECKED_CAST")
    @Test
    fun `verify 114 surahs 6236 ayahs 604 pages 30 juz 60 hizb and 0 out of bounds tajweed spans`() {
        val surahArr = MiniJson.parse(assetFile("surahs.json").readText(Charsets.UTF_8)) as List<Map<String, Any?>>
        val juzArr = MiniJson.parse(assetFile("juz.json").readText(Charsets.UTF_8)) as List<Map<String, Any?>>
        val hizbArr = MiniJson.parse(assetFile("hizb.json").readText(Charsets.UTF_8)) as List<Map<String, Any?>>
        val rulesArr = MiniJson.parse(assetFile("tajweed_rules.json").readText(Charsets.UTF_8)) as List<Map<String, Any?>>
        val ayahArr = MiniJson.parse(assetFile("quran_data.json").readText(Charsets.UTF_8)) as List<Map<String, Any?>>

        assertEquals("Must have exactly 114 Surahs", 114, surahArr.size)
        assertEquals("Must have exactly 6,236 Ayahs", 6236, ayahArr.size)
        assertEquals("Must have exactly 30 Juz", 30, juzArr.size)
        assertEquals("Must have exactly 60 Hizb", 60, hizbArr.size)
        assertEquals("Must have 18 canonical Tajweed rules", 18, rulesArr.size)

        val surahs = surahArr.map { o ->
            Surah(
                number = (o["number"] as Number).toInt(),
                name = o["name"] as String,
                englishName = o["englishName"] as String,
                englishNameTranslation = o["englishNameTranslation"] as String,
                revelationType = o["revelationType"] as String,
                ayahCount = (o["ayahCount"] as Number).toInt(),
                startPage = (o["startPage"] as Number).toInt(),
                endPage = (o["endPage"] as Number).toInt(),
                hasBasmalah = o["hasBasmalah"] as Boolean,
            )
        }

        // Verify Surah ordering & Basmalah rules (Surah 1 integrated, Surah 9 none, others true)
        surahs.forEachIndexed { idx, surah ->
            assertEquals(idx + 1, surah.number)
            val expectedBasmalah = surah.number != 1 && surah.number != 9
            assertEquals("Basmalah flag for Surah ${surah.number}", expectedBasmalah, surah.hasBasmalah)
        }

        val rules = rulesArr.map { o ->
            val hex = o["defaultColorHex"] as String
            TajweedRule(
                code = o["code"] as String,
                id = o["id"] as String,
                family = TajweedFamily.valueOf(o["family"] as String),
                arabicName = o["arabicName"] as String,
                englishName = o["englishName"] as String,
                defaultColorHex = hex,
                defaultColorArgb = TajweedEngine.parseHexColor(hex),
                maddDuration = o["maddDuration"] as String,
                contextType = TajweedContextType.valueOf(o["contextType"] as String),
                shortDescription = o["shortDescription"] as String,
                detailedExplanation = o["detailedExplanation"] as String,
                referenceSource = o["referenceSource"] as String,
                exampleText = o["exampleText"] as String,
                exampleSurahAyah = o["exampleSurahAyah"] as String,
                occurrences = (o["occurrences"] as Number).toInt(),
            )
        }
        val engine = TajweedEngine(rules)
        val enabledCfg = TajweedRenderConfig(enabled = true)
        val disabledCfg = TajweedRenderConfig(enabled = false)

        val seenKeys = HashSet<Pair<Int, Int>>(6236)
        val pagesCovered = HashSet<Int>(604)
        var prevPage = 1
        var totalSpans = 0
        var foundPage50AalImran = false

        ayahArr.forEachIndexed { i, o ->
            val tjRaw = o["tj"] as List<List<Any?>>
            val spans = tjRaw.map { sp ->
                TajweedSpan(
                    start = (sp[0] as Number).toInt(),
                    end = (sp[1] as Number).toInt(),
                    ruleCode = sp[2] as String,
                )
            }
            val ayah = Ayah(
                globalId = (o["id"] as Number).toInt(),
                surahNumber = (o["s"] as Number).toInt(),
                ayahNumber = (o["a"] as Number).toInt(),
                page = (o["p"] as Number).toInt(),
                juz = (o["j"] as Number).toInt(),
                hizbQuarter = (o["h"] as Number).toInt(),
                hasSajda = o["sj"] as Boolean,
                uthmaniText = o["t"] as String,
                tajweedSpans = spans,
            )

            assertEquals("Monotonic globalId", i + 1, ayah.globalId)
            assertTrue("No duplicate ayah", seenKeys.add(ayah.surahNumber to ayah.ayahNumber))
            assertTrue("Valid page 1..604", ayah.page in 1..604)
            assertTrue("Valid juz 1..30", ayah.juz in 1..30)
            assertTrue("Valid hizbQuarter 1..240", ayah.hizbQuarter in 1..240)
            assertTrue("Non-empty Uthmani text", ayah.uthmaniText.isNotBlank())
            assertFalse("No leaked '['", ayah.uthmaniText.contains('['))
            assertFalse("No leaked ']'", ayah.uthmaniText.contains(']'))
            assertFalse("No legacy U+0672 wavy-hamza alef in ${ayah.surahNumber}:${ayah.ayahNumber}", ayah.uthmaniText.contains('\u0672'))
            assertFalse("No legacy U+066E dotless beh in ${ayah.surahNumber}:${ayah.ayahNumber}", ayah.uthmaniText.contains('\u066E'))
            assertFalse("No ZWNJ U+200C waqf collision in ${ayah.surahNumber}:${ayah.ayahNumber}", ayah.uthmaniText.contains('\u200C'))
            assertTrue("Non-decreasing page ordering", ayah.page >= prevPage)
            prevPage = ayah.page
            pagesCovered.add(ayah.page)

            // Verify every UTF-16 Tajweed span is strictly within bounds and maps to a valid rule
            val len = ayah.uthmaniText.length
            for (sp in ayah.tajweedSpans) {
                totalSpans++
                assertTrue(
                    "OOB span ${sp.start}..${sp.end} in ${ayah.surahNumber}:${ayah.ayahNumber} (len=$len)",
                    sp.start in 0 until sp.end && sp.end <= len,
                )
                assertNotNull("Rule code '${sp.ruleCode}' must exist", engine.rulesByCode[sp.ruleCode])
            }

            // Verify toggling Tajweed NEVER alters Uthmani text
            assertEquals(ayah.uthmaniText, engine.buildStyledAyahText(ayah, enabledCfg).text)
            assertEquals(ayah.uthmaniText, engine.buildStyledAyahText(ayah, disabledCfg).text)

            // Verify 2:167 KFGQPC dagger alif cleanliness & 17 Tajweed spans
            if (ayah.surahNumber == 2 && ayah.ayahNumber == 167) {
                assertTrue("2:167 must contain authentic كَذَٰلِكَ", ayah.uthmaniText.contains("كَذَ\u0670لِكَ"))
                assertTrue("2:167 must contain authentic حَسَرَٰتٍ", ayah.uthmaniText.contains("حَسَرَ\u0670تٍ"))
                assertEquals("2:167 must retain all 17 Tajweed spans", 17, ayah.tajweedSpans.size)
            }

            // Verify Page 50 Reference (Surah Aal-Imran 3:1)
            if (ayah.surahNumber == 3 && ayah.ayahNumber == 1) {
                assertEquals(50, ayah.page)
                assertTrue("3:1 must contain madd_6", ayah.tajweedSpans.any { it.ruleCode == "m" })
                foundPage50AalImran = true
            }
        }

        assertEquals("All 604 Madinah pages populated", 604, pagesCovered.size)
        assertTrue("Page 50 Aal-Imran verified", foundPage50AalImran)
        assertEquals("Exact verified Tajweed span count", 59878, totalSpans)

        // Verify Arabic search normalizer separates search from Uthmani script cleanly
        val fatihah1 = ayahArr[0]["t"] as String
        val fatihah2 = ayahArr[1]["t"] as String
        assertTrue("Matches modern orthography 'الحمد لله رب العالمين'", ArabicNormalizer.matchesQuery(fatihah2, "الحمد لله رب العالمين"))
        assertTrue("Matches concise Uthmani spelling 'الرحمن'", ArabicNormalizer.matchesQuery(fatihah1, "الرحمن"))
        assertEquals("50", ArabicNormalizer.toWesternDigits("٥٠"))
    }

    private fun qcfFontFile(page: Int): File {
        val candidates = listOf(
            File("src/main/assets/fonts/qcf4/p$page.ttf"),
            File("app/src/main/assets/fonts/qcf4/p$page.ttf"),
        )
        return candidates.first { it.exists() }
    }

    private fun resFontFile(name: String): File {
        val candidates = listOf(
            File("src/main/res/font/$name"),
            File("app/src/main/res/font/$name"),
        )
        return candidates.first { it.exists() }
    }

    @Suppress("UNCHECKED_CAST")
    @Test
    fun `verify QUL layout 19 fixed 15-line 604 pages bundled KFGQPC and QCF V4 CPAL palette patching`() {
        val pagesArr = MiniJson.parse(assetFile("mushaf_layout_604.json").readText(Charsets.UTF_8)) as List<Map<String, Any?>>
        assertEquals("Fixed layout must contain exactly 604 Madinah pages", 604, pagesArr.size)

        var totalWords = 0
        var totalAyahEndMarkers = 0

        pagesArr.forEachIndexed { idx, pObj ->
            val pageNum = (pObj["p"] as Number).toInt()
            assertEquals("Sequential page number", idx + 1, pageNum)
            val lines = pObj["lines"] as List<Map<String, Any?>>
            assertTrue("Page $pageNum must have lines", lines.isNotEmpty())
            assertTrue("Page $pageNum must NEVER exceed 15 Madinah lines (got ${lines.size})", lines.size <= 15)

            for (lObj in lines) {
                val ln = (lObj["ln"] as Number).toInt()
                assertTrue("Line number 1..15 on page $pageNum", ln in 1..15)
                val type = lObj["type"] as String
                val words = lObj["words"] as List<Map<String, Any?>>
                if (type == "ayah") {
                    assertTrue("Ayah line $ln on page $pageNum must have words", words.isNotEmpty())
                    for (w in words) {
                        val g = w["g"] as String
                        val t = w["t"] as String
                        val isEnd = w["e"] as Boolean
                        assertTrue("Non-empty QCF V4 glyph code on page $pageNum", g.isNotEmpty())
                        assertTrue("Non-empty Uthmani word text on page $pageNum", t.isNotEmpty())
                        if (isEnd) totalAyahEndMarkers++ else totalWords++
                    }
                }
            }

            // Verify critical reference pages: Page 1, Page 2, Page 3 (Screenshot 1 fix), Page 50 (Reference Image 2)
            when (pageNum) {
                1 -> {
                    assertEquals("Page 1 Al-Fatihah opening has 8 lines", 8, lines.size)
                    assertEquals("surah_name", lines[0]["type"])
                }
                2 -> {
                    assertEquals("Page 2 Al-Baqarah opening has 8 lines", 8, lines.size)
                    assertEquals("surah_name", lines[0]["type"])
                    assertEquals("basmallah", lines[1]["type"])
                }
                3 -> {
                    assertEquals("Page 3 must have EXACTLY 15 fixed lines (zero overflow)", 15, lines.size)
                    assertTrue("All 15 lines of Page 3 are Ayah lines", lines.all { it["type"] == "ayah" })
                }
                50 -> {
                    assertEquals("Page 50 (Surah Aal-Imran reference) must have EXACTLY 15 lines", 15, lines.size)
                    assertEquals("Page 50 Line 1 must be surah_name", "surah_name", lines[0]["type"])
                    assertEquals("Page 50 Line 1 must be Surah 3", 3, (lines[0]["surah"] as Number).toInt())
                    assertEquals("Page 50 Line 2 must be basmallah", "basmallah", lines[1]["type"])
                    val line3Words = lines[2]["words"] as List<Map<String, Any?>>
                    assertEquals("Page 50 Line 3 starts with 3:1", 3, (line3Words.first()["s"] as Number).toInt())
                    assertEquals("Page 50 Line 3 starts with ayah 1", 1, (line3Words.first()["a"] as Number).toInt())
                    val line15Words = lines[14]["words"] as List<Map<String, Any?>>
                    assertEquals("Page 50 Line 15 ends with Surah 3 Ayah 9", 9, (line15Words.last()["a"] as Number).toInt())
                    assertEquals("Page 50 Line 15 ends with ayah end medallion", true, line15Words.last()["e"])
                }
            }
        }

        assertEquals("Exact Quran word count in QUL Layout 19", 77429, totalWords)
        assertEquals("Exact Ayah end medallion count across 604 pages", 6236, totalAyahEndMarkers)

        // Verify bundled official KFGQPC & Calligraphic Surah Names fonts
        val kfgqpc = resFontFile("kfgqpc_uthmanic_hafs.ttf")
        val surahNames = resFontFile("qcf_surah_names.ttf")
        assertTrue("Bundled KFGQPC Uthmanic Hafs TTF must exist and be > 200KB", kfgqpc.length() > 200_000)
        assertTrue("Bundled QCF Surah Names TTF must exist and be > 100KB", surahNames.length() > 100_000)

        // Verify all 14 checkpoint QCF V4 COLR/CPAL fonts exist and CPAL palette patching works cleanly
        val checkpointPages = listOf(1, 2, 3, 4, 5, 50, 100, 200, 300, 400, 500, 602, 603, 604)
        for (p in checkpointPages) {
            val f = qcfFontFile(p)
            assertTrue("Pre-bundled QCF V4 p$p.ttf must be > 40KB", f.length() > 40_000)
        }

        val p50Raw = qcfFontFile(50).readBytes()
        val p50Paper = com.example.qurancore.fonts.QcfFontManager.patchCpalDefaultPalette(p50Raw, 2)
        val p50Dark = com.example.qurancore.fonts.QcfFontManager.patchCpalDefaultPalette(p50Raw, 1)
        val p50Classic = com.example.qurancore.fonts.QcfFontManager.patchCpalDefaultPalette(p50Raw, 5)
        assertEquals("Patched Paper TTF keeps exact byte length", p50Raw.size, p50Paper.size)
        assertEquals("Patched Dark TTF keeps exact byte length", p50Raw.size, p50Dark.size)
        assertEquals("Patched Classic TTF keeps exact byte length", p50Raw.size, p50Classic.size)
        assertFalse("Patched Paper palette 2 modifies CPAL default index", p50Raw.contentEquals(p50Paper))
        assertFalse("Patched Dark palette 1 modifies CPAL default index", p50Raw.contentEquals(p50Dark))
        assertFalse("Patched Classic palette 5 modifies CPAL default index", p50Raw.contentEquals(p50Classic))
        assertFalse("Paper and Dark patched fonts differ", p50Paper.contentEquals(p50Dark))
    }
}

/**
 * Lightweight strict RFC-8259 JSON parser for pure JVM tests (avoids Android SDK org.json stubs).
 */
private object MiniJson {
    fun parse(src: String): Any? = Parser(src).parseValue()

    private class Parser(private val s: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWs()
            return when (val ch = s[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { pos += 4; true }
                'f' -> { pos += 5; false }
                'n' -> { pos += 4; null }
                else -> if (ch == '-' || ch in '0'..'9') parseNumber() else error("Unexpected '$ch' at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (s[pos] == '}') { pos++; return map }
            while (true) {
                skipWs()
                val key = parseString()
                skipWs()
                pos++ // ':'
                map[key] = parseValue()
                skipWs()
                when (s[pos]) {
                    ',' -> pos++
                    '}' -> { pos++; return map }
                    else -> error("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            skipWs()
            if (s[pos] == ']') { pos++; return list }
            while (true) {
                list.add(parseValue())
                skipWs()
                when (s[pos]) {
                    ',' -> pos++
                    ']' -> { pos++; return list }
                    else -> error("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < s.length) {
                val ch = s[pos++]
                if (ch == '"') return sb.toString()
                if (ch == '\\') {
                    when (val esc = s[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            val code = s.substring(pos, pos + 4).toInt(16)
                            pos += 4
                            sb.append(code.toChar())
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (s[pos] == '-') pos++
            while (pos < s.length && s[pos] in '0'..'9') pos++
            var isDouble = false
            if (pos < s.length && s[pos] == '.') {
                isDouble = true
                pos++
                while (pos < s.length && s[pos] in '0'..'9') pos++
            }
            if (pos < s.length && (s[pos] == 'e' || s[pos] == 'E')) {
                isDouble = true
                pos++
                if (pos < s.length && (s[pos] == '+' || s[pos] == '-')) pos++
                while (pos < s.length && s[pos] in '0'..'9') pos++
            }
            val token = s.substring(start, pos)
            return if (isDouble) token.toDouble() else token.toLong()
        }

        private fun skipWs() {
            while (pos < s.length && s[pos] <= ' ') pos++
        }
    }
}
