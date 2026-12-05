package com.example.qurancore.model

import androidx.compose.ui.graphics.Color
import java.util.Calendar

/**
 * Memorization (Hifz) bookmark attached to a specific Ayah — distinct from general bookmarks & favorites.
 */
data class HifzMark(
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val pageNumber: Int,
    val ayahText: String,
    val createdAtMs: Long,
) {
    val key: String get() = "${surahNumber}_$ayahNumber"

    val formattedDate: String
        get() {
            val arabicMonths = arrayOf(
                "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
                "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
            )
            val cal = Calendar.getInstance().apply { timeInMillis = createdAtMs }
            val day = cal.get(Calendar.DAY_OF_MONTH)
            val month = arabicMonths[cal.get(Calendar.MONTH).coerceIn(0, 11)]
            val year = cal.get(Calendar.YEAR)
            val hRaw = cal.get(Calendar.HOUR).let { if (it == 0) 12 else it }
            val hStr = hRaw.toString().padStart(2, '0')
            val mStr = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
            val period = if (cal.get(Calendar.AM_PM) == Calendar.PM) "م" else "ص"
            return "تاريخ الحفظ: $day $month $year • $hStr:$mStr $period"
        }
}

/**
 * Reciter narration / Riwayah & style fetched from mp3quran.net v3 API
 * (e.g., حفص عن عاصم - مرتل، المصحف المجود، ورش عن نافع، المصحف المعلم).
 */
data class ReciterStyle(
    val id: Int,
    val name: String,
    val server: String,
    val availableSurahs: List<Int>,
) {
    val displayName: String
        get() {
            val clean = name.trim()
            val riwayah = when {
                clean.contains("حفص") -> "حفص عن عاصم"
                clean.contains("ورش") -> "ورش عن نافع"
                clean.contains("قالون") -> "قالون عن نافع"
                clean.contains("الدوري") -> "الدوري عن أبي عمرو"
                clean.contains("السوسي") -> "السوسي عن أبي عمرو"
                clean.contains("شعبة") -> "شعبة عن عاصم"
                clean.contains("البزي") -> "البزي عن ابن كثير"
                clean.contains("قنبل") -> "قنبل عن ابن كثير"
                clean.contains("ابن ذكوان") || clean.contains("هشام") -> "ابن عامر الشامي"
                else -> null
            }
            val type = when {
                clean.contains("المجود") || clean.contains("مجود") || clean.contains("تجويد") -> "مجود"
                clean.contains("معلم") || clean.contains("المعلم") -> "معلم"
                clean.contains("مرتل") || clean.contains("المرتل") || clean.contains("ترتيل") -> "مرتل"
                else -> null
            }
            return when {
                riwayah != null && type != null -> "$riwayah ($type)"
                riwayah != null -> riwayah
                type == "مجود" -> "المصحف المجود"
                type == "مرتل" -> "المصحف المرتل"
                type == "معلم" -> "المصحف المعلم"
                type != null -> type
                else -> clean.ifBlank { "حفص عن عاصم (مرتل)" }
            }
        }
}

/**
 * Saved Surah bookmark belonging to a specific Reciter & Riwayah ("علامات الحفظ للقراء").
 */
data class ReciterSurahBookmark(
    val reciterId: String,
    val reciterName: String,
    val styleId: Int,
    val styleName: String,
    val serverUrl: String,
    val surahNumber: Int,
    val surahName: String,
    val createdAtMs: Long,
) {
    val key: String get() = "${reciterId}_${styleId}_$surahNumber"
}

/**
 * Persisted state of the last Surah recitation listened to in the Reciters Hub ("آخر تلاوة").
 */
data class LastReciterPlayback(
    val reciterId: String,
    val reciterName: String,
    val styleId: Int,
    val styleName: String,
    val serverUrl: String,
    val surahNumber: Int,
    val surahName: String,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updatedAtMs: Long = System.currentTimeMillis(),
) {
    val progressRatio: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

enum class KhatmaJuzStatus {
    NOT_STARTED,
    IN_PROGRESS,
    COMPLETED,
}

data class KhatmaJuzMeta(
    val juzNumber: Int,
    val arabicName: String,
    val startPage: Int,
    val endPage: Int,
    val startSurahName: String,
    val startSurahNumber: Int,
    val startAyah: Int,
) {
    val totalPages: Int get() = (endPage - startPage + 1).coerceAtLeast(1)

    companion object {
        private val ARABIC_ORDINALS = arrayOf(
            "الأول", "الثاني", "الثالث", "الرابع", "الخامس",
            "السادس", "السابع", "الثامن", "التاسع", "العاشر",
            "الحادي عشر", "الثاني عشر", "الثالث عشر", "الرابع عشر", "الخامس عشر",
            "السادس عشر", "السابع عشر", "الثامن عشر", "التاسع عشر", "العشرون",
            "الحادي والعشرون", "الثاني والعشرون", "الثالث والعشرون", "الرابع والعشرون", "الخامس والعشرون",
            "السادس والعشرون", "السابع والعشرون", "الثامن والعشرون", "التاسع والعشرون", "الثلاثون",
        )

        fun buildAllFromJuzList(juzList: List<JuzInfo>): List<KhatmaJuzMeta> {
            return juzList.mapIndexed { idx, j ->
                val nextStart = juzList.getOrNull(idx + 1)?.page ?: 605
                val endPage = (nextStart - 1).coerceIn(j.page, 604)
                KhatmaJuzMeta(
                    juzNumber = j.juz,
                    arabicName = "الجزء ${ARABIC_ORDINALS.getOrElse(j.juz - 1) { j.juz.toString() }}",
                    startPage = j.page,
                    endPage = if (j.juz == 30) 604 else endPage,
                    startSurahName = j.surahName,
                    startSurahNumber = j.surah,
                    startAyah = j.ayah,
                )
            }
        }
    }
}

data class JuzKhatmaProgress(
    val juzNumber: Int,
    val lastReadPage: Int? = null,
    val lastReadSurahId: Int? = null,
    val lastReadSurahName: String? = null,
    val lastReadAyah: Int? = null,
    val isCompleted: Boolean = false,
    val updatedAtMs: Long = 0L,
) {
    fun status(meta: KhatmaJuzMeta): KhatmaJuzStatus = when {
        isCompleted -> KhatmaJuzStatus.COMPLETED
        lastReadPage != null && lastReadPage >= meta.startPage -> KhatmaJuzStatus.IN_PROGRESS
        else -> KhatmaJuzStatus.NOT_STARTED
    }

    fun progressRatio(meta: KhatmaJuzMeta): Float = when {
        isCompleted -> 1f
        lastReadPage == null || lastReadPage < meta.startPage -> 0f
        else -> ((lastReadPage - meta.startPage + 1).toFloat() / meta.totalPages.toFloat()).coerceIn(0f, 1f)
    }

    fun progressPercentInt(meta: KhatmaJuzMeta): Int = (progressRatio(meta) * 100f).toInt().coerceIn(0, 100)

    fun locationDescription(meta: KhatmaJuzMeta): String = when {
        !lastReadSurahName.isNullOrBlank() && lastReadAyah != null && lastReadPage != null ->
            "$lastReadSurahName: آية $lastReadAyah • صفحة $lastReadPage"
        lastReadPage != null ->
            "صفحة $lastReadPage من ${meta.endPage}"
        else ->
            "${meta.startSurahName} • صفحة ${meta.startPage}"
    }
}

/**
 * 8 Luxury Verse Share Card Themes mirrored from Noor Al-Atra's QuranVerseShareSheet.
 */
data class VerseCardTheme(
    val id: String,
    val arabicName: String,
    val bgTop: Color,
    val bgBottom: Color,
    val goldColor: Color,
    val titleColor: Color,
    val basmalaColor: Color,
    val textColor: Color,
    val footerColor: Color,
    val borderColor: Color,
    val isDark: Boolean,
) {
    companion object {
        val ALL_THEMES: List<VerseCardTheme> = listOf(
            VerseCardTheme(
                id = "royal_navy",
                arabicName = "كحلي ليلي فاخر",
                bgTop = Color(0xFF0D213D),
                bgBottom = Color(0xFF050E1B),
                goldColor = Color(0xFFE2B855),
                titleColor = Color(0xFFE2B855),
                basmalaColor = Color(0xFFF3D27E),
                textColor = Color.White,
                footerColor = Color(0xFF94A3B8),
                borderColor = Color(0xFF1E3A5F),
                isDark = true,
            ),
            VerseCardTheme(
                id = "emerald_green",
                arabicName = "أخضر زمردي فاخر",
                bgTop = Color(0xFF093326),
                bgBottom = Color(0xFF031610),
                goldColor = Color(0xFFE5C07B),
                titleColor = Color(0xFFE5C07B),
                basmalaColor = Color(0xFFF7DCA4),
                textColor = Color.White,
                footerColor = Color(0xFF86A795),
                borderColor = Color(0xFF1B4D3A),
                isDark = true,
            ),
            VerseCardTheme(
                id = "ivory_classic",
                arabicName = "عاجي ورقي كلاسيكي",
                bgTop = Color(0xFFFFFDF8),
                bgBottom = Color(0xFFF9F5EC),
                goldColor = Color(0xFFC5A059),
                titleColor = Color(0xFF786028),
                basmalaColor = Color(0xFF2D2411),
                textColor = Color(0xFF1E1B18),
                footerColor = Color(0xFF9E8B63),
                borderColor = Color(0xFFDECBA0),
                isDark = false,
            ),
            VerseCardTheme(
                id = "ice_blue",
                arabicName = "سمائي ثلجي هادئ",
                bgTop = Color(0xFFF8FAFC),
                bgBottom = Color(0xFFE2F0FD),
                goldColor = Color(0xFF0284C7),
                titleColor = Color(0xFF0369A1),
                basmalaColor = Color(0xFF0C4A6E),
                textColor = Color(0xFF0F172A),
                footerColor = Color(0xFF64748B),
                borderColor = Color(0xFF7DD3FC),
                isDark = false,
            ),
            VerseCardTheme(
                id = "royal_burgundy",
                arabicName = "عنابي ملكي دافئ",
                bgTop = Color(0xFF330B17),
                bgBottom = Color(0xFF19040A),
                goldColor = Color(0xFFF5D061),
                titleColor = Color(0xFFF5D061),
                basmalaColor = Color(0xFFFBE296),
                textColor = Color.White,
                footerColor = Color(0xFFA88992),
                borderColor = Color(0xFF4A1422),
                isDark = true,
            ),
            VerseCardTheme(
                id = "royal_purple",
                arabicName = "بنفسجي ليلي فاخر",
                bgTop = Color(0xFF220E3D),
                bgBottom = Color(0xFF10051C),
                goldColor = Color(0xFFE0C068),
                titleColor = Color(0xFFE0C068),
                basmalaColor = Color(0xFFF5DE9C),
                textColor = Color.White,
                footerColor = Color(0xFFA193B5),
                borderColor = Color(0xFF361858),
                isDark = true,
            ),
            VerseCardTheme(
                id = "andalusian_teal",
                arabicName = "تركواز أندلسي راقي",
                bgTop = Color(0xFF073A40),
                bgBottom = Color(0xFF021B1E),
                goldColor = Color(0xFFE5C07B),
                titleColor = Color(0xFFE5C07B),
                basmalaColor = Color(0xFFF5E0B3),
                textColor = Color.White,
                footerColor = Color(0xFF88A8AB),
                borderColor = Color(0xFF0E4A52),
                isDark = true,
            ),
            VerseCardTheme(
                id = "charcoal_gold",
                arabicName = "فحمي داكن مع ذهب",
                bgTop = Color(0xFF1E1E22),
                bgBottom = Color(0xFF0E0E10),
                goldColor = Color(0xFFFBBF24),
                titleColor = Color(0xFFFBBF24),
                basmalaColor = Color(0xFFFDE68A),
                textColor = Color.White,
                footerColor = Color(0xFF9CA3AF),
                borderColor = Color(0xFF27272A),
                isDark = true,
            ),
        )
    }
}

data class CardAspectRatioOption(
    val id: String,
    val label: String,
    val subLabel: String,
    val ratio: Float?, // width / height, null = auto
) {
    companion object {
        val ALL_OPTIONS: List<CardAspectRatioOption> = listOf(
            CardAspectRatioOption("auto", "تلقائي", "حسب النص", null),
            CardAspectRatioOption("story", "9:16", "ستوري", 9f / 16f),
            CardAspectRatioOption("post_portrait", "4:5", "منشور", 4f / 5f),
            CardAspectRatioOption("square", "1:1", "مربع", 1f),
            CardAspectRatioOption("portrait_3_4", "3:4", "عمودي", 3f / 4f),
            CardAspectRatioOption("wide", "16:9", "عريض", 16f / 9f),
        )
    }
}

data class VerseCardShareConfig(
    val theme: VerseCardTheme = VerseCardTheme.ALL_THEMES.first(),
    val aspectRatio: CardAspectRatioOption = CardAspectRatioOption.ALL_OPTIONS.first(),
    val showBasmala: Boolean = true,
    val showSadaqallah: Boolean = true,
    val showTajweedColors: Boolean = false,
    val fontSizeSp: Float = 22f,
)
