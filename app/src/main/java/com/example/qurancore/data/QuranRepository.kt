package com.example.qurancore.data

import android.content.Context
import android.util.LruCache
import com.example.qurancore.engine.ArabicNormalizer
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.model.Ayah
import com.example.qurancore.model.HizbInfo
import com.example.qurancore.model.JuzInfo
import com.example.qurancore.model.MushafFixedLine
import com.example.qurancore.model.MushafFixedPage
import com.example.qurancore.model.MushafLineAlignment
import com.example.qurancore.model.MushafLineType
import com.example.qurancore.model.MushafPage
import com.example.qurancore.model.MushafPageSection
import com.example.qurancore.model.MushafWord
import com.example.qurancore.model.QuranSearchResult
import com.example.qurancore.model.ReciterInfo
import com.example.qurancore.model.SearchResponse
import com.example.qurancore.model.Surah
import com.example.qurancore.model.TajweedContextType
import com.example.qurancore.model.TajweedFamily
import com.example.qurancore.model.TajweedRule
import com.example.qurancore.model.TajweedSpan
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Offline-first, lazy-loading Quran & Tajweed Repository backed by verified bundled JSON assets.
 * Features:
 * - Full 604 Madinah Mushaf pages, 114 Surahs, 6,236 Ayahs, 30 Juz, 60 Hizb.
 * - LRU Page Cache + adjacent page preloading for zero-jank RTL page swiping.
 * - Strictly separated normalized search index so Uthmani script is never mutated.
 */
class QuranRepository(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val initMutex = Mutex()
    private val metadataMutex = Mutex()
    @Volatile
    private var metadataLoaded = false
    @Volatile
    private var initialized = false

    private var surahsList: List<Surah> = emptyList()
    private var surahsByNumber: Map<Int, Surah> = emptyMap()
    private var juzList: List<JuzInfo> = emptyList()
    private var hizbList: List<HizbInfo> = emptyList()
    private var recitersList: List<ReciterInfo> = emptyList()
    private var tajweedRulesList: List<TajweedRule> = emptyList()
    private var tajweedEngineInstance: TajweedEngine? = null

    private var allAyahsList: List<Ayah> = emptyList()
    private var ayahsByGlobalId: Map<Int, Ayah> = emptyMap()
    private var ayahsByKeyMap: Map<Pair<Int, Int>, Ayah> = emptyMap()
    private var ayahsByPage: Map<Int, List<Ayah>> = emptyMap()
    private var ayahsBySurah: Map<Int, List<Ayah>> = emptyMap()

    // Strictly separate normalized search strings (never shown in UI)
    private var normalizedAyahTexts: Array<String> = emptyArray()
    private var normalizedAyahTextsWithAlef: Array<String> = emptyArray()
    private var normalizedSurahNames: Map<Int, String> = emptyMap()

    // Bounded LRU caches of assembled Mushaf pages (keeps memory footprint low)
    private val pageCache = LruCache<Int, MushafPage>(32)
    private val fixedPageCache = LruCache<Int, MushafFixedPage>(32)
    private var fixedLayoutRawPages: JSONArray? = null

    suspend fun ensureMetadataLoaded() {
        if (metadataLoaded) return
        metadataMutex.withLock {
            if (metadataLoaded) return
            withContext(ioDispatcher) {
                loadMetadataAssets()
                metadataLoaded = true
            }
        }
    }

    suspend fun ensureInitialized() {
        if (initialized) return
        ensureMetadataLoaded()
        initMutex.withLock {
            if (initialized) return
            withContext(ioDispatcher) {
                loadHeavyQuranAssets()
                initialized = true
            }
        }
    }

    private fun readAsset(name: String): String {
        return context.assets.open("quran/$name").bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    private fun loadMetadataAssets() {
        // 1. Surahs
        val surahArr = JSONArray(readAsset("surahs.json"))
        val surahs = ArrayList<Surah>(surahArr.length())
        val normSurahMap = HashMap<Int, String>(surahArr.length())
        for (i in 0 until surahArr.length()) {
            val o = surahArr.getJSONObject(i)
            val s = Surah(
                number = o.getInt("number"),
                name = o.getString("name"),
                englishName = o.getString("englishName"),
                englishNameTranslation = o.getString("englishNameTranslation"),
                revelationType = o.getString("revelationType"),
                ayahCount = o.getInt("ayahCount"),
                startPage = o.getInt("startPage"),
                endPage = o.getInt("endPage"),
                hasBasmalah = o.getBoolean("hasBasmalah"),
            )
            surahs.add(s)
            normSurahMap[s.number] = ArabicNormalizer.normalizeForSearch(s.name)
        }
        surahsList = surahs
        surahsByNumber = surahs.associateBy { it.number }
        normalizedSurahNames = normSurahMap

        // 2. Juz & Hizb
        val juzArr = JSONArray(readAsset("juz.json"))
        juzList = List(juzArr.length()) { idx ->
            val o = juzArr.getJSONObject(idx)
            JuzInfo(
                juz = o.getInt("juz"),
                surah = o.getInt("surah"),
                ayah = o.getInt("ayah"),
                page = o.getInt("page"),
                surahName = o.getString("surahName"),
            )
        }

        val hizbArr = JSONArray(readAsset("hizb.json"))
        hizbList = List(hizbArr.length()) { idx ->
            val o = hizbArr.getJSONObject(idx)
            HizbInfo(
                hizb = o.getInt("hizb"),
                hizbQuarter = o.getInt("hizbQuarter"),
                surah = o.getInt("surah"),
                ayah = o.getInt("ayah"),
                page = o.getInt("page"),
                juz = o.getInt("juz"),
                surahName = o.getString("surahName"),
            )
        }

        // 3. Reciters
        val recArr = JSONArray(readAsset("reciters.json"))
        recitersList = List(recArr.length()) { idx ->
            val o = recArr.getJSONObject(idx)
            val tagsArr = o.optJSONArray("tags")
            val tags = if (tagsArr != null) {
                List(tagsArr.length()) { tIdx -> tagsArr.getString(tIdx) }
            } else {
                emptyList()
            }
            ReciterInfo(
                id = o.getString("id"),
                arabicName = o.getString("arabicName"),
                englishName = o.getString("englishName"),
                style = o.getString("style"),
                bitrate = o.getString("bitrate"),
                baseUrl = o.getString("baseUrl"),
                mp3QuranId = o.optInt("mp3QuranId", 123),
                defaultServer = o.optString("defaultServer", "https://cdn.mp3quran.net/audio/mishary-alafasy/r2/"),
                tags = tags,
            )
        }

        // 4. Tajweed Rules
        val rulesArr = JSONArray(readAsset("tajweed_rules.json"))
        tajweedRulesList = List(rulesArr.length()) { idx ->
            val o = rulesArr.getJSONObject(idx)
            val hex = o.getString("defaultColorHex")
            TajweedRule(
                code = o.getString("code"),
                id = o.getString("id"),
                family = runCatching { TajweedFamily.valueOf(o.getString("family")) }
                    .getOrDefault(TajweedFamily.MADD),
                arabicName = o.getString("arabicName"),
                englishName = o.getString("englishName"),
                defaultColorHex = hex,
                defaultColorArgb = TajweedEngine.parseHexColor(hex),
                maddDuration = o.getString("maddDuration"),
                contextType = runCatching { TajweedContextType.valueOf(o.getString("contextType")) }
                    .getOrDefault(TajweedContextType.FIXED),
                shortDescription = o.getString("shortDescription"),
                detailedExplanation = o.getString("detailedExplanation"),
                referenceSource = o.getString("referenceSource"),
                exampleText = o.getString("exampleText"),
                exampleSurahAyah = o.getString("exampleSurahAyah"),
                occurrences = o.getInt("occurrences"),
            )
        }
        tajweedEngineInstance = TajweedEngine(tajweedRulesList)
    }

    private fun loadHeavyQuranAssets() {
        // 5. All 6,236 Ayahs with verified Tajweed UTF-16 spans
        val ayahArr = JSONArray(readAsset("quran_data.json"))
        val ayahs = ArrayList<Ayah>(ayahArr.length())
        val byPage = HashMap<Int, MutableList<Ayah>>(604)
        val bySurah = HashMap<Int, MutableList<Ayah>>(114)
        val byGlobal = HashMap<Int, Ayah>(ayahArr.length())
        val byKey = HashMap<Pair<Int, Int>, Ayah>(ayahArr.length())
        val normTexts = Array(ayahArr.length()) { "" }
        val normTextsWithAlef = Array(ayahArr.length()) { "" }

        for (i in 0 until ayahArr.length()) {
            val o: JSONObject = ayahArr.getJSONObject(i)
            val tjArr = o.getJSONArray("tj")
            val spans = ArrayList<TajweedSpan>(tjArr.length())
            for (j in 0 until tjArr.length()) {
                val sp = tjArr.getJSONArray(j)
                spans.add(
                    TajweedSpan(
                        start = sp.getInt(0),
                        end = sp.getInt(1),
                        ruleCode = sp.getString(2),
                    )
                )
            }
            val text = o.getString("t")
            val ayah = Ayah(
                globalId = o.getInt("id"),
                surahNumber = o.getInt("s"),
                ayahNumber = o.getInt("a"),
                page = o.getInt("p"),
                juz = o.getInt("j"),
                hizbQuarter = o.getInt("h"),
                hasSajda = o.getBoolean("sj"),
                uthmaniText = text,
                tajweedSpans = spans,
            )
            ayahs.add(ayah)
            byGlobal[ayah.globalId] = ayah
            byKey[ayah.surahNumber to ayah.ayahNumber] = ayah
            byPage.getOrPut(ayah.page) { mutableListOf() }.add(ayah)
            bySurah.getOrPut(ayah.surahNumber) { mutableListOf() }.add(ayah)
            normTexts[i] = ArabicNormalizer.normalizeForSearch(text)
            normTextsWithAlef[i] = ArabicNormalizer.normalizeWithDaggerAsAlef(text)
        }

        allAyahsList = ayahs
        ayahsByGlobalId = byGlobal
        ayahsByKeyMap = byKey
        ayahsByPage = byPage
        ayahsBySurah = bySurah
        normalizedAyahTexts = normTexts
        normalizedAyahTextsWithAlef = normTextsWithAlef

        // 6. Load 604-page Fixed Madinah Mushaf Layout index (QUL Layout ID 19 / QCF V4)
        // Kept as raw JSONArray and parsed lazily per-page into fixedPageCache for fast startup
        fixedLayoutRawPages = JSONArray(readAsset("mushaf_layout_604.json"))
    }

    fun getSurahs(): List<Surah> = surahsList
    fun getSurahsMap(): Map<Int, Surah> = surahsByNumber
    fun getSurah(surahNumber: Int): Surah? = surahsByNumber[surahNumber]
    fun getJuzList(): List<JuzInfo> = juzList
    fun getHizbList(): List<HizbInfo> = hizbList
    fun getReciters(): List<ReciterInfo> = recitersList
    fun getReciter(id: String): ReciterInfo = recitersList.firstOrNull { it.id == id } ?: recitersList.first()
    fun getTajweedRules(): List<TajweedRule> = tajweedRulesList
    fun getTajweedEngine(): TajweedEngine = checkNotNull(tajweedEngineInstance) { "Repository not initialized" }
    fun getAllAyahs(): List<Ayah> = allAyahsList
    fun getAyahsByKeyMap(): Map<Pair<Int, Int>, Ayah> = ayahsByKeyMap
    fun getAyahByGlobalId(globalId: Int): Ayah? = ayahsByGlobalId[globalId]
    fun getAyah(surah: Int, ayah: Int): Ayah? = ayahsBySurah[surah]?.firstOrNull { it.ayahNumber == ayah }
    fun getAyahsOfSurah(surahNumber: Int): List<Ayah> = ayahsBySurah[surahNumber].orEmpty()

    fun getPage(pageNumber: Int): MushafPage {
        val clamped = pageNumber.coerceIn(1, TOTAL_PAGES)
        pageCache.get(clamped)?.let { return it }

        val pageAyahs = ayahsByPage[clamped].orEmpty()
        val sections = mutableListOf<MushafPageSection>()

        var currentSurahNum = -1
        var currentGroup = mutableListOf<Ayah>()

        fun flushSection() {
            if (currentGroup.isEmpty()) return
            val surah = surahsByNumber[currentSurahNum] ?: return
            val firstAyah = currentGroup.first()
            val showHeader = firstAyah.ayahNumber == 1
            val showBasmalah = showHeader && surah.hasBasmalah
            sections.add(
                MushafPageSection(
                    surah = surah,
                    showSurahHeader = showHeader,
                    showBasmalah = showBasmalah,
                    ayahs = currentGroup.toList(),
                )
            )
            currentGroup = mutableListOf()
        }

        for (ayah in pageAyahs) {
            if (ayah.surahNumber != currentSurahNum) {
                flushSection()
                currentSurahNum = ayah.surahNumber
            }
            currentGroup.add(ayah)
        }
        flushSection()

        val firstAyah = pageAyahs.firstOrNull()
        val primarySurah = firstAyah?.let { surahsByNumber[it.surahNumber] } ?: surahsList.first()

        val assembled = MushafPage(
            pageNumber = clamped,
            juzNumber = firstAyah?.juz ?: 1,
            hizbNumber = firstAyah?.hizbNumber ?: 1,
            hizbQuarter = firstAyah?.hizbQuarter ?: 1,
            primarySurah = primarySurah,
            sections = sections,
            allAyahs = pageAyahs,
        )
        pageCache.put(clamped, assembled)
        return assembled
    }

    /**
     * Returns the fixed Madinah Mushaf 15-line / QCF V4 word-level layout for [pageNumber] (1..604).
     * Lazily parses the target page JSON into a bounded LRU cache.
     */
    fun getFixedPage(pageNumber: Int): MushafFixedPage {
        val clamped = pageNumber.coerceIn(1, TOTAL_PAGES)
        fixedPageCache.get(clamped)?.let { return it }

        val rawArr = fixedLayoutRawPages ?: return MushafFixedPage(clamped, emptyList())
        val pageObj = rawArr.getJSONObject(clamped - 1)
        val linesArr = pageObj.getJSONArray("lines")
        val lines = ArrayList<MushafFixedLine>(linesArr.length())

        for (i in 0 until linesArr.length()) {
            val lObj = linesArr.getJSONObject(i)
            val type = when (lObj.getString("type")) {
                "surah_name" -> MushafLineType.SURAH_NAME
                "basmallah" -> MushafLineType.BASMALLAH
                else -> MushafLineType.AYAH
            }
            val align = when (lObj.getString("align")) {
                "center" -> MushafLineAlignment.CENTER
                else -> MushafLineAlignment.JUSTIFY
            }
            val wordsArr = lObj.getJSONArray("words")
            val words = ArrayList<MushafWord>(wordsArr.length())
            for (j in 0 until wordsArr.length()) {
                val wObj = wordsArr.getJSONObject(j)
                words.add(
                    MushafWord(
                        wordId = wObj.getInt("id"),
                        position = wObj.getInt("pos"),
                        surahNumber = wObj.getInt("s"),
                        ayahNumber = wObj.getInt("a"),
                        glyphCodeV2 = wObj.getString("g"),
                        textUthmani = wObj.getString("t"),
                        isAyahEnd = wObj.getBoolean("e"),
                    )
                )
            }
            lines.add(
                MushafFixedLine(
                    lineNumber = lObj.getInt("ln"),
                    type = type,
                    alignment = align,
                    surahNumber = lObj.getInt("surah"),
                    words = words,
                )
            )
        }

        val fixed = MushafFixedPage(pageNumber = clamped, lines = lines)
        fixedPageCache.put(clamped, fixed)
        return fixed
    }

    /**
     * Preloads adjacent pages into both metadata and fixed-layout LRU caches on a background thread.
     */
    suspend fun preloadAdjacentPages(currentPage: Int) = withContext(ioDispatcher) {
        if (!initialized) return@withContext
        for (delta in listOf(-1, 1, -2, 2)) {
            val target = currentPage + delta
            if (target in 1..TOTAL_PAGES) {
                if (pageCache.get(target) == null) getPage(target)
                if (fixedPageCache.get(target) == null) getFixedPage(target)
            }
        }
    }

    /**
     * Local diacritic-insensitive search across Page numbers (1..604), Surah names, and all 6,236 Ayahs.
     */
    suspend fun search(rawQuery: String, limit: Int = 80): SearchResponse = withContext(ioDispatcher) {
        ensureInitialized()
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return@withContext SearchResponse(query = rawQuery)

        // Direct page number match (supports Arabic or Western digits)
        val western = ArabicNormalizer.toWesternDigits(trimmed)
        val directPage = western.toIntOrNull()?.takeIf { it in 1..TOTAL_PAGES }

        val normalizedQuery = ArabicNormalizer.normalizeForSearch(trimmed)
        val lowerQuery = trimmed.lowercase()

        val surahMatches = surahsList.filter { s ->
            (normalizedQuery.isNotEmpty() && (normalizedSurahNames[s.number]?.contains(normalizedQuery) == true)) ||
                s.englishName.lowercase().contains(lowerQuery) ||
                s.number.toString() == western
        }

        val ayahMatches = mutableListOf<QuranSearchResult>()
        if (normalizedQuery.length >= 2) {
            for (i in allAyahsList.indices) {
                if (normalizedAyahTexts[i].contains(normalizedQuery) ||
                    normalizedAyahTextsWithAlef[i].contains(normalizedQuery)
                ) {
                    val ayah = allAyahsList[i]
                    val surah = surahsByNumber[ayah.surahNumber] ?: continue
                    ayahMatches.add(QuranSearchResult(ayah = ayah, surah = surah))
                    if (ayahMatches.size >= limit) break
                }
            }
        }

        SearchResponse(
            query = rawQuery,
            directPageMatch = directPage,
            matchingSurahs = surahMatches,
            matchingAyahs = ayahMatches,
        )
    }

    companion object {
        const val TOTAL_PAGES = 604
        const val TOTAL_SURAHS = 114
        const val TOTAL_AYAHS = 6236
    }
}
