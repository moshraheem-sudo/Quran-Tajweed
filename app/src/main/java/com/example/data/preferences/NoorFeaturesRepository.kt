package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.qurancore.model.HifzMark
import com.example.qurancore.model.JuzKhatmaProgress
import com.example.qurancore.model.KhatmaJuzMeta
import com.example.qurancore.model.LastReciterPlayback
import com.example.qurancore.model.ReciterInfo
import com.example.qurancore.model.ReciterStyle
import com.example.qurancore.model.ReciterSurahBookmark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private val Context.noorFeaturesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tajweed_noor_features_store"
)

/**
 * Persistent local storage for:
 * 1. Dedicated Hifz (Memorization) Marks ("علامات الحفظ")
 * 2. 30-Juz Quran Khatmah progress ("الختمة القرآنية")
 * 3. Favorite Reciters & Reciter-Surah Bookmarks ("علامات الحفظ للقراء")
 * Plus real mp3quran.net v3 API client for fetching each reciter's Riwayat & Styles
 * (حفص عن عاصم، ورش، قالون، المصحف المجود، المرتل، المعلم).
 */
class NoorFeaturesRepository(private val context: Context) {

    private object Keys {
        val HIFZ_MARKS = stringPreferencesKey("hifz_marks_json")
        val KHATMA_PROGRESS = stringPreferencesKey("khatma_progress_json")
        val FAVORITE_RECITERS = stringSetPreferencesKey("favorite_reciter_ids")
        val RECITER_SURAH_BOOKMARKS = stringPreferencesKey("reciter_surah_bookmarks_json")
        val LAST_RECITER_PLAYBACK = stringPreferencesKey("last_reciter_playback_json")
    }

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val stylesCache = mutableMapOf<Int, List<ReciterStyle>>()

    val hifzMarksFlow: Flow<List<HifzMark>> = context.noorFeaturesDataStore.data.map { prefs ->
        parseHifzMarks(prefs[Keys.HIFZ_MARKS].orEmpty())
    }

    val khatmaProgressFlow: Flow<Map<Int, JuzKhatmaProgress>> = context.noorFeaturesDataStore.data.map { prefs ->
        parseKhatmaProgress(prefs[Keys.KHATMA_PROGRESS].orEmpty())
    }

    val favoriteReciterIdsFlow: Flow<Set<String>> = context.noorFeaturesDataStore.data.map { prefs ->
        prefs[Keys.FAVORITE_RECITERS].orEmpty()
    }

    val reciterSurahBookmarksFlow: Flow<List<ReciterSurahBookmark>> = context.noorFeaturesDataStore.data.map { prefs ->
        parseReciterSurahBookmarks(prefs[Keys.RECITER_SURAH_BOOKMARKS].orEmpty())
    }

    val lastReciterPlaybackFlow: Flow<LastReciterPlayback?> = context.noorFeaturesDataStore.data.map { prefs ->
        parseLastReciterPlayback(prefs[Keys.LAST_RECITER_PLAYBACK].orEmpty())
    }

    // --- Hifz (Memorization) Marks ---

    suspend fun toggleHifzMark(mark: HifzMark): Boolean {
        var added = false
        context.noorFeaturesDataStore.edit { prefs ->
            val list = parseHifzMarks(prefs[Keys.HIFZ_MARKS].orEmpty()).toMutableList()
            val idx = list.indexOfFirst { it.surahNumber == mark.surahNumber && it.ayahNumber == mark.ayahNumber }
            if (idx >= 0) {
                list.removeAt(idx)
                added = false
            } else {
                list.add(0, mark)
                added = true
            }
            prefs[Keys.HIFZ_MARKS] = serializeHifzMarks(list)
        }
        return added
    }

    suspend fun removeHifzMark(surahNumber: Int, ayahNumber: Int) {
        context.noorFeaturesDataStore.edit { prefs ->
            val list = parseHifzMarks(prefs[Keys.HIFZ_MARKS].orEmpty())
                .filterNot { it.surahNumber == surahNumber && it.ayahNumber == ayahNumber }
            prefs[Keys.HIFZ_MARKS] = serializeHifzMarks(list)
        }
    }

    // --- 30-Juz Khatmah Progress ---

    suspend fun updateKhatmaLocation(
        juzNumber: Int,
        pageNumber: Int,
        surahId: Int,
        surahName: String,
        ayahNumber: Int,
        allMetas: List<KhatmaJuzMeta>,
    ) {
        val clampedJuz = juzNumber.coerceIn(1, 30)
        val meta = allMetas.firstOrNull { it.juzNumber == clampedJuz } ?: return
        val reachedEnd = pageNumber >= meta.endPage

        context.noorFeaturesDataStore.edit { prefs ->
            val map = parseKhatmaProgress(prefs[Keys.KHATMA_PROGRESS].orEmpty()).toMutableMap()
            val existing = map[clampedJuz]
            val now = System.currentTimeMillis()
            map[clampedJuz] = JuzKhatmaProgress(
                juzNumber = clampedJuz,
                lastReadPage = pageNumber,
                lastReadSurahId = surahId,
                lastReadSurahName = surahName,
                lastReadAyah = ayahNumber,
                isCompleted = reachedEnd || (existing?.isCompleted == true),
                updatedAtMs = now,
            )
            // Auto-complete the immediately preceding Juz only if the user crossed its end boundary
            if (clampedJuz > 1) {
                val prevJuz = clampedJuz - 1
                val prevMeta = allMetas.firstOrNull { it.juzNumber == prevJuz }
                val prev = map[prevJuz]
                if (prevMeta != null &&
                    prev != null &&
                    !prev.isCompleted &&
                    prev.lastReadPage != null &&
                    prev.lastReadPage >= prevMeta.endPage - 1 &&
                    pageNumber <= meta.startPage + 1
                ) {
                    map[prevJuz] = prev.copy(
                        lastReadPage = prevMeta.endPage,
                        isCompleted = true,
                        updatedAtMs = now,
                    )
                }
            }
            prefs[Keys.KHATMA_PROGRESS] = serializeKhatmaProgress(map)
        }
    }

    suspend fun toggleJuzCompleted(meta: KhatmaJuzMeta) {
        context.noorFeaturesDataStore.edit { prefs ->
            val map = parseKhatmaProgress(prefs[Keys.KHATMA_PROGRESS].orEmpty()).toMutableMap()
            val existing = map[meta.juzNumber]
            if (existing?.isCompleted == true) {
                map.remove(meta.juzNumber)
            } else {
                map[meta.juzNumber] = JuzKhatmaProgress(
                    juzNumber = meta.juzNumber,
                    lastReadPage = meta.endPage,
                    lastReadSurahId = meta.startSurahNumber,
                    lastReadSurahName = meta.startSurahName,
                    lastReadAyah = meta.startAyah,
                    isCompleted = true,
                    updatedAtMs = System.currentTimeMillis(),
                )
            }
            prefs[Keys.KHATMA_PROGRESS] = serializeKhatmaProgress(map)
        }
    }

    suspend fun resetJuzProgress(juzNumber: Int) {
        context.noorFeaturesDataStore.edit { prefs ->
            val map = parseKhatmaProgress(prefs[Keys.KHATMA_PROGRESS].orEmpty()).toMutableMap()
            map.remove(juzNumber)
            prefs[Keys.KHATMA_PROGRESS] = serializeKhatmaProgress(map)
        }
    }

    suspend fun resetAllKhatma() {
        context.noorFeaturesDataStore.edit { prefs ->
            prefs.remove(Keys.KHATMA_PROGRESS)
        }
    }

    // --- Favorite Reciters & Reciter Surah Bookmarks ---

    suspend fun toggleFavoriteReciter(reciterId: String): Boolean {
        var added = false
        context.noorFeaturesDataStore.edit { prefs ->
            val set = prefs[Keys.FAVORITE_RECITERS].orEmpty().toMutableSet()
            if (set.contains(reciterId)) {
                set.remove(reciterId)
                added = false
            } else {
                set.add(reciterId)
                added = true
            }
            prefs[Keys.FAVORITE_RECITERS] = set
        }
        return added
    }

    suspend fun toggleReciterSurahBookmark(bookmark: ReciterSurahBookmark): Boolean {
        var added = false
        context.noorFeaturesDataStore.edit { prefs ->
            val list = parseReciterSurahBookmarks(prefs[Keys.RECITER_SURAH_BOOKMARKS].orEmpty()).toMutableList()
            val idx = list.indexOfFirst { it.key == bookmark.key }
            if (idx >= 0) {
                list.removeAt(idx)
                added = false
            } else {
                list.add(0, bookmark)
                added = true
            }
            prefs[Keys.RECITER_SURAH_BOOKMARKS] = serializeReciterSurahBookmarks(list)
        }
        return added
    }

    suspend fun removeReciterSurahBookmark(key: String) {
        context.noorFeaturesDataStore.edit { prefs ->
            val list = parseReciterSurahBookmarks(prefs[Keys.RECITER_SURAH_BOOKMARKS].orEmpty())
                .filterNot { it.key == key }
            prefs[Keys.RECITER_SURAH_BOOKMARKS] = serializeReciterSurahBookmarks(list)
        }
    }

    suspend fun saveLastReciterPlayback(last: LastReciterPlayback) {
        context.noorFeaturesDataStore.edit { prefs ->
            prefs[Keys.LAST_RECITER_PLAYBACK] = serializeLastReciterPlayback(last)
        }
    }

    // --- Live mp3quran.net v3 API for Reciter Riwayat & Styles ---

    suspend fun fetchReciterStyles(reciter: ReciterInfo): List<ReciterStyle> = withContext(Dispatchers.IO) {
        stylesCache[reciter.mp3QuranId]?.let { if (it.isNotEmpty()) return@withContext it }

        val fetched = runCatching {
            val url = "https://www.mp3quran.net/api/v3/reciters?language=ar&reciter=${reciter.mp3QuranId}"
            val req = Request.Builder().url(url).build()
            okHttp.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList<ReciterStyle>()
                val body = resp.body?.string().orEmpty()
                val root = JSONObject(body)
                val recitersArr = root.optJSONArray("reciters") ?: return@use emptyList<ReciterStyle>()
                if (recitersArr.length() == 0) return@use emptyList<ReciterStyle>()
                val moshafArr = recitersArr.getJSONObject(0).optJSONArray("moshaf")
                    ?: return@use emptyList<ReciterStyle>()
                val styles = mutableListOf<ReciterStyle>()
                for (i in 0 until moshafArr.length()) {
                    val m = moshafArr.getJSONObject(i)
                    val surahs = m.optString("surah_list", "")
                        .split(",")
                        .mapNotNull { it.trim().toIntOrNull() }
                        .ifEmpty { (1..114).toList() }
                    val srv = m.optString("server", reciter.defaultServer)
                    if (srv.isNotBlank()) {
                        styles.add(
                            ReciterStyle(
                                id = m.optInt("id", i + 1),
                                name = m.optString("name", "حفص عن عاصم - مرتل"),
                                server = if (srv.endsWith("/")) srv else "$srv/",
                                availableSurahs = surahs,
                            )
                        )
                    }
                }
                styles
            }
        }.getOrDefault(emptyList())

        val result = if (fetched.isNotEmpty()) {
            fetched
        } else {
            buildOfflineFallbackStyles(reciter)
        }
        stylesCache[reciter.mp3QuranId] = result
        result
    }

    private fun buildOfflineFallbackStyles(reciter: ReciterInfo): List<ReciterStyle> {
        val all114 = (1..114).toList()
        val list = mutableListOf(
            ReciterStyle(
                id = 1,
                name = "حفص عن عاصم - مرتل",
                server = reciter.defaultServer,
                availableSurahs = all114,
            )
        )
        when (reciter.mp3QuranId) {
            51 -> list.add(
                ReciterStyle(
                    id = 2,
                    name = "حفص عن عاصم - المصحف المجود",
                    server = "https://server7.mp3quran.net/basit/Almusshaf-Al-Mojawwad/",
                    availableSurahs = all114,
                )
            )
            112 -> list.add(
                ReciterStyle(
                    id = 2,
                    name = "حفص عن عاصم - المصحف المجود",
                    server = "https://server10.mp3quran.net/minsh/Almusshaf-Al-Mojawwad/",
                    availableSurahs = all114,
                )
            )
            118 -> list.add(
                ReciterStyle(
                    id = 2,
                    name = "حفص عن عاصم - المصحف المجود",
                    server = "https://server13.mp3quran.net/husr/Almusshaf-Al-Mojawwad/",
                    availableSurahs = all114,
                )
            )
        }
        return list
    }

    // --- JSON Serialization Helpers ---

    private fun parseHifzMarks(raw: String): List<HifzMark> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                HifzMark(
                    surahNumber = o.getInt("s"),
                    surahName = o.getString("sn"),
                    ayahNumber = o.getInt("a"),
                    pageNumber = o.optInt("p", 1),
                    ayahText = o.optString("t", ""),
                    createdAtMs = o.optLong("ts", System.currentTimeMillis()),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeHifzMarks(list: List<HifzMark>): String {
        val arr = JSONArray()
        for (m in list) {
            arr.put(
                JSONObject().apply {
                    put("s", m.surahNumber)
                    put("sn", m.surahName)
                    put("a", m.ayahNumber)
                    put("p", m.pageNumber)
                    put("t", m.ayahText)
                    put("ts", m.createdAtMs)
                }
            )
        }
        return arr.toString()
    }

    private fun parseKhatmaProgress(raw: String): Map<Int, JuzKhatmaProgress> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val map = LinkedHashMap<Int, JuzKhatmaProgress>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val juz = o.getInt("j")
                map[juz] = JuzKhatmaProgress(
                    juzNumber = juz,
                    lastReadPage = if (o.has("p") && !o.isNull("p")) o.getInt("p") else null,
                    lastReadSurahId = if (o.has("s") && !o.isNull("s")) o.getInt("s") else null,
                    lastReadSurahName = o.optString("sn", "").ifBlank { null },
                    lastReadAyah = if (o.has("a") && !o.isNull("a")) o.getInt("a") else null,
                    isCompleted = o.optBoolean("c", false),
                    updatedAtMs = o.optLong("ts", 0L),
                )
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun serializeKhatmaProgress(map: Map<Int, JuzKhatmaProgress>): String {
        val arr = JSONArray()
        for (v in map.values) {
            arr.put(
                JSONObject().apply {
                    put("j", v.juzNumber)
                    if (v.lastReadPage != null) put("p", v.lastReadPage)
                    if (v.lastReadSurahId != null) put("s", v.lastReadSurahId)
                    if (v.lastReadSurahName != null) put("sn", v.lastReadSurahName)
                    if (v.lastReadAyah != null) put("a", v.lastReadAyah)
                    put("c", v.isCompleted)
                    put("ts", v.updatedAtMs)
                }
            )
        }
        return arr.toString()
    }

    private fun parseReciterSurahBookmarks(raw: String): List<ReciterSurahBookmark> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ReciterSurahBookmark(
                    reciterId = o.getString("rid"),
                    reciterName = o.getString("rn"),
                    styleId = o.optInt("sid", 1),
                    styleName = o.optString("stn", "حفص عن عاصم - مرتل"),
                    serverUrl = o.optString("srv", ""),
                    surahNumber = o.getInt("s"),
                    surahName = o.getString("sn"),
                    createdAtMs = o.optLong("ts", System.currentTimeMillis()),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeReciterSurahBookmarks(list: List<ReciterSurahBookmark>): String {
        val arr = JSONArray()
        for (b in list) {
            arr.put(
                JSONObject().apply {
                    put("rid", b.reciterId)
                    put("rn", b.reciterName)
                    put("sid", b.styleId)
                    put("stn", b.styleName)
                    put("srv", b.serverUrl)
                    put("s", b.surahNumber)
                    put("sn", b.surahName)
                    put("ts", b.createdAtMs)
                }
            )
        }
        return arr.toString()
    }

    private fun parseLastReciterPlayback(raw: String): LastReciterPlayback? {
        if (raw.isBlank()) return null
        return runCatching {
            val o = JSONObject(raw)
            LastReciterPlayback(
                reciterId = o.getString("rid"),
                reciterName = o.getString("rn"),
                styleId = o.optInt("sid", 1),
                styleName = o.optString("stn", "حفص عن عاصم - مرتل"),
                serverUrl = o.optString("srv", ""),
                surahNumber = o.getInt("s"),
                surahName = o.getString("sn"),
                positionMs = o.optLong("pos", 0L).coerceAtLeast(0L),
                durationMs = o.optLong("dur", 0L).coerceAtLeast(0L),
                updatedAtMs = o.optLong("ts", System.currentTimeMillis()),
            )
        }.getOrNull()
    }

    private fun serializeLastReciterPlayback(last: LastReciterPlayback): String {
        return JSONObject().apply {
            put("rid", last.reciterId)
            put("rn", last.reciterName)
            put("sid", last.styleId)
            put("stn", last.styleName)
            put("srv", last.serverUrl)
            put("s", last.surahNumber)
            put("sn", last.surahName)
            put("pos", last.positionMs)
            put("dur", last.durationMs)
            put("ts", last.updatedAtMs)
        }.toString()
    }
}
