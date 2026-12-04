package com.example.qurancore.engine

/**
 * Dedicated Arabic text normalizer strictly separated from the original Uthmani Quran script.
 * Used exclusively for diacritic-insensitive local search; NEVER modifies stored Quran text.
 *
 * Handles Uthmani dagger alif (\u0670) via dual search matching so both standard spelling
 * ("العالمين", "الكتاب") and concise Uthmani spelling ("الرحمن", "ذلك") match seamlessly.
 */
object ArabicNormalizer {

    // Strips harakat, Quranic annotation marks (06D6..06ED), dagger alif, tatweel, and zero-width chars.
    private val DIACRITICS_WITH_DAGGER_REGEX = Regex(
        "[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640\u200B-\u200F\uFEFF]"
    )

    // Same as above, keeping \u0670 so it can be mapped to 'ا' for standard orthographic queries.
    private val DIACRITICS_KEEP_DAGGER_REGEX = Regex(
        "[\u0610-\u061A\u064B-\u065F\u06D6-\u06ED\u0640\u200B-\u200F\uFEFF]"
    )

    fun normalizeForSearch(input: String): String =
        normalizeLetters(DIACRITICS_WITH_DAGGER_REGEX.replace(input, ""))

    fun normalizeWithDaggerAsAlef(input: String): String {
        val step = DIACRITICS_KEEP_DAGGER_REGEX.replace(input, "").replace('\u0670', 'ا')
        return normalizeLetters(step)
    }

    fun matchesQuery(uthmaniText: String, query: String): Boolean {
        val normQuery = normalizeForSearch(query)
        if (normQuery.isEmpty()) return false
        return normalizeForSearch(uthmaniText).contains(normQuery) ||
            normalizeWithDaggerAsAlef(uthmaniText).contains(normQuery)
    }

    private fun normalizeLetters(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val mapped = when (ch) {
                'أ', 'إ', 'آ', 'ٱ', 'ٲ', 'ٳ' -> 'ا'
                'ى', 'ی', 'ٮ' -> 'ي'
                'ة' -> 'ه'
                'ؤ' -> 'و'
                'ئ' -> 'ي'
                else -> ch
            }
            sb.append(mapped)
        }
        return sb.toString().trim().replace(Regex("\\s+"), " ")
    }

    fun toWesternDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val mapped = when (ch) {
                in '\u0660'..'\u0669' -> ('0'.code + (ch.code - 0x0660)).toChar()
                in '\u06F0'..'\u06F9' -> ('0'.code + (ch.code - 0x06F0)).toChar()
                else -> ch
            }
            sb.append(mapped)
        }
        return sb.toString()
    }
}
