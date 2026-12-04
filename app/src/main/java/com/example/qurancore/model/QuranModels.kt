package com.example.qurancore.model

/**
 * Core immutable domain models for the standalone Quran & Tajweed Engine.
 * Independent of app branding, UI theme, or local user databases so this package
 * can be extracted directly as an Android Library / AAR module.
 */
data class Surah(
    val number: Int,
    val name: String,
    val englishName: String,
    val englishNameTranslation: String,
    val revelationType: String,
    val ayahCount: Int,
    val startPage: Int,
    val endPage: Int,
    val hasBasmalah: Boolean,
) {
    val arabicRevelationType: String
        get() = if (revelationType.equals("Meccan", ignoreCase = true)) "مكية" else "مدنية"
}

data class TajweedSpan(
    val start: Int,
    val end: Int,
    val ruleCode: String,
)

data class Ayah(
    val globalId: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val page: Int,
    val juz: Int,
    val hizbQuarter: Int,
    val hasSajda: Boolean,
    val uthmaniText: String,
    val tajweedSpans: List<TajweedSpan>,
) {
    val hizbNumber: Int get() = ((hizbQuarter - 1) / 4) + 1
    val quarterInHizb: Int get() = ((hizbQuarter - 1) % 4) + 1
}

enum class TajweedFamily(val arabicLabel: String) {
    MADD("المدود"),
    GHUNNAH("الغنة"),
    NUN_SAKINAH("النون الساكنة"),
    MEEM_SAKINAH("الميم الساكنة"),
    IDGHAM("الإدغام"),
    QALQALAH("القلقلة"),
    SILENT("الحروف الصامتة والوصل"),
}

enum class TajweedContextType(val arabicLabel: String) {
    FIXED("حكم ثابت"),
    WASL_DEPENDENT("في حالة الوصل"),
    WAQF_DEPENDENT("في حالة الوقف"),
}

data class TajweedRule(
    val code: String,
    val id: String,
    val family: TajweedFamily,
    val arabicName: String,
    val englishName: String,
    val defaultColorHex: String,
    val defaultColorArgb: Long,
    val maddDuration: String,
    val contextType: TajweedContextType,
    val shortDescription: String,
    val detailedExplanation: String,
    val referenceSource: String,
    val exampleText: String,
    val exampleSurahAyah: String,
    val occurrences: Int,
)

data class JuzInfo(
    val juz: Int,
    val surah: Int,
    val ayah: Int,
    val page: Int,
    val surahName: String,
)

data class HizbInfo(
    val hizb: Int,
    val hizbQuarter: Int,
    val surah: Int,
    val ayah: Int,
    val page: Int,
    val juz: Int,
    val surahName: String,
)

data class ReciterInfo(
    val id: String,
    val arabicName: String,
    val englishName: String,
    val style: String,
    val bitrate: String,
    val baseUrl: String,
    val mp3QuranId: Int = 123,
    val defaultServer: String = "https://cdn.mp3quran.net/audio/mishary-alafasy/r2/",
    val tags: List<String> = emptyList(),
) {
    val tagsSubtitle: String
        get() = if (tags.isNotEmpty()) tags.joinToString(" • ") else style

    fun buildAyahUrl(surah: Int, ayah: Int): String {
        val sStr = surah.toString().padStart(3, '0')
        val aStr = ayah.toString().padStart(3, '0')
        val clean = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        return "$clean$sStr$aStr.mp3"
    }

    fun buildSurahUrl(surah: Int, serverUrl: String = defaultServer): String {
        val sStr = surah.toString().padStart(3, '0')
        val clean = if (serverUrl.endsWith("/")) serverUrl else "$serverUrl/"
        return "$clean$sStr.mp3"
    }

    fun ayahFileName(surah: Int, ayah: Int): String {
        val sStr = surah.toString().padStart(3, '0')
        val aStr = ayah.toString().padStart(3, '0')
        return "$sStr$aStr.mp3"
    }
}

/**
 * A structured block within a Madinah Mushaf page.
 * Preserves Surah headers, Basmalah placement, and grouped flowing ayahs without
 * altering the 604-page boundaries.
 */
data class MushafPageSection(
    val surah: Surah,
    val showSurahHeader: Boolean,
    val showBasmalah: Boolean,
    val ayahs: List<Ayah>,
)

data class MushafPage(
    val pageNumber: Int,
    val juzNumber: Int,
    val hizbNumber: Int,
    val hizbQuarter: Int,
    val primarySurah: Surah,
    val sections: List<MushafPageSection>,
    val allAyahs: List<Ayah>,
) {
    val isSpecialOpeningPage: Boolean
        get() = pageNumber == 1 || pageNumber == 2
}

data class QuranSearchResult(
    val ayah: Ayah,
    val surah: Surah,
)

data class SearchResponse(
    val query: String,
    val directPageMatch: Int? = null,
    val matchingSurahs: List<Surah> = emptyList(),
    val matchingAyahs: List<QuranSearchResult> = emptyList(),
)
