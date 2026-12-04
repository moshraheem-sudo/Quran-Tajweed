package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.qurancore.model.TajweedFamily
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.readingDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tajweed_quran_reading_prefs"
)

enum class ReadingThemeMode(val arabicName: String, val subtitle: String) {
    TRADITIONAL_MUSHAF("التقليدي", "ورق عاجي وزخارف زمردية وذهبية"),
    DAY_LIGHT("الجليدي", "سماوي فاتح بنقاء عالٍ ووضوح نهاري"),
    EMERALD_DARK("الزمردي", "زمردي ليلي فاخر بلمسات ذهبية"),
    NIGHT_DARK("الملكي", "ليلي داكن أوبسيديان بلمسة سماوية"),
    SEPIA_PAPER("الورقي", "سيبيا هادئ يقلل إجهاد القراءة الطويلة"),
}

enum class ScreenOrientationPref(val arabicName: String) {
    AUTO("تلقائي"),
    PORTRAIT("عمودي"),
    LANDSCAPE("أفقي"),
}

data class ReadingSettings(
    val themeMode: ReadingThemeMode = ReadingThemeMode.TRADITIONAL_MUSHAF,
    val tajweedEnabled: Boolean = true,
    val ornamentsEnabled: Boolean = true,
    val pageScale: Float = 1.0f,
    val brightness: Float = -1f, // -1f = follow system brightness
    val keepScreenOn: Boolean = true,
    val autoHideToolbar: Boolean = true,
    val orientation: ScreenOrientationPref = ScreenOrientationPref.AUTO,
    val selectedReciterId: String = "husary_128",
    val lastReadPage: Int = 1,
    val lastReadSurah: Int = 1,
    val lastReadAyah: Int = 1,
    val customRuleColors: Map<String, Long> = emptyMap(),
    val disabledFamilies: Set<TajweedFamily> = emptySet(),
)

class ReadingPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TAJWEED_ENABLED = booleanPreferencesKey("tajweed_enabled")
        val ORNAMENTS_ENABLED = booleanPreferencesKey("ornaments_enabled")
        val PAGE_SCALE = floatPreferencesKey("page_scale")
        val BRIGHTNESS = floatPreferencesKey("brightness")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val AUTO_HIDE_TOOLBAR = booleanPreferencesKey("auto_hide_toolbar")
        val ORIENTATION = stringPreferencesKey("orientation")
        val SELECTED_RECITER = stringPreferencesKey("selected_reciter")
        val LAST_READ_PAGE = intPreferencesKey("last_read_page")
        val LAST_READ_SURAH = intPreferencesKey("last_read_surah")
        val LAST_READ_AYAH = intPreferencesKey("last_read_ayah")
        val CUSTOM_RULE_COLORS = stringPreferencesKey("custom_rule_colors")
        val DISABLED_FAMILIES = stringSetPreferencesKey("disabled_families")
    }

    val settingsFlow: Flow<ReadingSettings> = context.readingDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { saved ->
            runCatching { ReadingThemeMode.valueOf(saved) }.getOrNull()
        } ?: ReadingThemeMode.TRADITIONAL_MUSHAF

        val orient = prefs[Keys.ORIENTATION]?.let {
            runCatching { ScreenOrientationPref.valueOf(it) }.getOrNull()
        } ?: ScreenOrientationPref.AUTO

        val customColors = parseCustomColors(prefs[Keys.CUSTOM_RULE_COLORS].orEmpty())
        val disabledFams = prefs[Keys.DISABLED_FAMILIES].orEmpty()
            .mapNotNull { runCatching { TajweedFamily.valueOf(it) }.getOrNull() }
            .toSet()

        ReadingSettings(
            themeMode = theme,
            tajweedEnabled = prefs[Keys.TAJWEED_ENABLED] ?: true,
            ornamentsEnabled = prefs[Keys.ORNAMENTS_ENABLED] ?: true,
            pageScale = (prefs[Keys.PAGE_SCALE] ?: 1.0f).coerceIn(0.85f, 1.6f),
            brightness = prefs[Keys.BRIGHTNESS] ?: -1f,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            autoHideToolbar = prefs[Keys.AUTO_HIDE_TOOLBAR] ?: true,
            orientation = orient,
            selectedReciterId = prefs[Keys.SELECTED_RECITER] ?: "husary_128",
            lastReadPage = (prefs[Keys.LAST_READ_PAGE] ?: 1).coerceIn(1, 604),
            lastReadSurah = (prefs[Keys.LAST_READ_SURAH] ?: 1).coerceIn(1, 114),
            lastReadAyah = (prefs[Keys.LAST_READ_AYAH] ?: 1).coerceAtLeast(1),
            customRuleColors = customColors,
            disabledFamilies = disabledFams,
        )
    }

    suspend fun setThemeMode(mode: ReadingThemeMode) {
        context.readingDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setTajweedEnabled(enabled: Boolean) {
        context.readingDataStore.edit { it[Keys.TAJWEED_ENABLED] = enabled }
    }

    suspend fun setOrnamentsEnabled(enabled: Boolean) {
        context.readingDataStore.edit { it[Keys.ORNAMENTS_ENABLED] = enabled }
    }

    suspend fun setPageScale(scale: Float) {
        context.readingDataStore.edit { it[Keys.PAGE_SCALE] = scale.coerceIn(0.85f, 1.6f) }
    }

    suspend fun setBrightness(brightness: Float) {
        context.readingDataStore.edit { it[Keys.BRIGHTNESS] = brightness }
    }

    suspend fun setKeepScreenOn(keepOn: Boolean) {
        context.readingDataStore.edit { it[Keys.KEEP_SCREEN_ON] = keepOn }
    }

    suspend fun setAutoHideToolbar(autoHide: Boolean) {
        context.readingDataStore.edit { it[Keys.AUTO_HIDE_TOOLBAR] = autoHide }
    }

    suspend fun setOrientation(orientation: ScreenOrientationPref) {
        context.readingDataStore.edit { it[Keys.ORIENTATION] = orientation.name }
    }

    suspend fun setSelectedReciter(reciterId: String) {
        context.readingDataStore.edit { it[Keys.SELECTED_RECITER] = reciterId }
    }

    suspend fun saveLastRead(page: Int, surah: Int, ayah: Int) {
        context.readingDataStore.edit {
            it[Keys.LAST_READ_PAGE] = page.coerceIn(1, 604)
            it[Keys.LAST_READ_SURAH] = surah.coerceIn(1, 114)
            it[Keys.LAST_READ_AYAH] = ayah.coerceAtLeast(1)
        }
    }

    suspend fun setCustomRuleColor(ruleCode: String, argb: Long) {
        context.readingDataStore.edit { prefs ->
            val map = parseCustomColors(prefs[Keys.CUSTOM_RULE_COLORS].orEmpty()).toMutableMap()
            map[ruleCode] = argb
            prefs[Keys.CUSTOM_RULE_COLORS] = serializeCustomColors(map)
        }
    }

    suspend fun resetCustomRuleColors() {
        context.readingDataStore.edit { prefs ->
            prefs.remove(Keys.CUSTOM_RULE_COLORS)
            prefs.remove(Keys.DISABLED_FAMILIES)
        }
    }

    suspend fun toggleTajweedFamily(family: TajweedFamily, enabled: Boolean) {
        context.readingDataStore.edit { prefs ->
            val set = prefs[Keys.DISABLED_FAMILIES].orEmpty().toMutableSet()
            if (enabled) set.remove(family.name) else set.add(family.name)
            prefs[Keys.DISABLED_FAMILIES] = set
        }
    }

    suspend fun resetAllDefaults() {
        context.readingDataStore.edit { prefs ->
            val savedPage = prefs[Keys.LAST_READ_PAGE]
            val savedSurah = prefs[Keys.LAST_READ_SURAH]
            val savedAyah = prefs[Keys.LAST_READ_AYAH]
            prefs.clear()
            if (savedPage != null) prefs[Keys.LAST_READ_PAGE] = savedPage
            if (savedSurah != null) prefs[Keys.LAST_READ_SURAH] = savedSurah
            if (savedAyah != null) prefs[Keys.LAST_READ_AYAH] = savedAyah
        }
    }

    private fun parseCustomColors(raw: String): Map<String, Long> {
        if (raw.isBlank()) return emptyMap()
        val result = mutableMapOf<String, Long>()
        for (entry in raw.split(";")) {
            val parts = entry.split("=")
            if (parts.size == 2) {
                val colorVal = parts[1].toLongOrNull(16)
                if (colorVal != null) result[parts[0]] = colorVal
            }
        }
        return result
    }

    private fun serializeCustomColors(map: Map<String, Long>): String =
        map.entries.joinToString(";") { "${it.key}=${it.value.toString(16)}" }
}
