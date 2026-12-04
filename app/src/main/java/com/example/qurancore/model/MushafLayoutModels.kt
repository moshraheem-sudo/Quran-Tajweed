package com.example.qurancore.model

/**
 * Word-level & line-level fixed Madinah Mushaf layout models (QUL Layout ID 19 / QCF V4).
 * Strictly separates visual QCF glyph codes (`glyphCodeV2`) from canonical Uthmani text
 * (`textUthmani` and `Ayah.uthmaniText`) used for search, copy, and sharing.
 */
data class MushafWord(
    val wordId: Int,
    val position: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val glyphCodeV2: String,
    val textUthmani: String,
    val isAyahEnd: Boolean,
) {
    val verseKey: String get() = "$surahNumber:$ayahNumber"
}

enum class MushafLineType {
    SURAH_NAME,
    BASMALLAH,
    AYAH,
}

enum class MushafLineAlignment {
    CENTER,
    JUSTIFY,
}

data class MushafFixedLine(
    val lineNumber: Int,
    val type: MushafLineType,
    val alignment: MushafLineAlignment,
    val surahNumber: Int,
    val words: List<MushafWord>,
)

data class MushafFixedPage(
    val pageNumber: Int,
    val lines: List<MushafFixedLine>,
) {
    val isOpeningSpread: Boolean
        get() = pageNumber == 1 || pageNumber == 2
}

/**
 * Explicit rendering engine state — never silently falls back to system Arabic fonts.
 */
enum class MushafActiveFontEngine(val arabicLabel: String) {
    QCF_V4_COLR_CPAL("خط مصحف التجويد QCF V4"),
    KFGQPC_UTHMANIC_HAFS("خط مجمع الملك فهد (حفص)"),
}
