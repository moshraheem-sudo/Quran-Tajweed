package com.example.qurancore.engine

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.example.qurancore.model.Ayah
import com.example.qurancore.model.TajweedFamily
import com.example.qurancore.model.TajweedRule
import com.example.qurancore.model.TajweedSpan

/**
 * Configuration for rendering Tajweed colors without coupling to app storage or branding.
 */
data class TajweedRenderConfig(
    val enabled: Boolean = true,
    val baseTextColor: Color = Color(0xFF171711),
    val ayahNumberColor: Color = Color(0xFF176B50),
    val customRuleColors: Map<String, Long> = emptyMap(),
    val disabledFamilies: Set<TajweedFamily> = emptySet(),
    val isDarkSurface: Boolean = false,
)

data class TajweedHitResult(
    val ayah: Ayah,
    val span: TajweedSpan,
    val rule: TajweedRule,
    val matchedExcerpt: String,
)

/**
 * Pure, deterministic Tajweed Engine operating on verified UTF-16 offsets.
 * Guarantees:
 * - Original Uthmani Quran text is NEVER altered when toggling Tajweed on or off.
 * - All span indices are strictly bounds-checked against text.length before applying SpanStyle.
 * - Arabic letter joining/ligatures and diacritics are preserved by applying color-only SpanStyles.
 */
class TajweedEngine(
    rules: List<TajweedRule>,
) {
    val rulesByCode: Map<String, TajweedRule> = rules.associateBy { it.code }
    val allRules: List<TajweedRule> = rules

    fun resolveColor(ruleCode: String, config: TajweedRenderConfig): Color? {
        val rule = rulesByCode[ruleCode] ?: return null
        if (rule.family in config.disabledFamilies) return null
        val customArgb = config.customRuleColors[ruleCode]
        val base = Color(customArgb ?: rule.defaultColorArgb)
        return if (config.isDarkSurface) brightenForDarkTheme(base) else base
    }

    /**
     * Adjusts deep ink Tajweed colors gently on dark backgrounds to maintain readable contrast
     * while preserving rule color identity.
     */
    private fun brightenForDarkTheme(color: Color): Color {
        val r = (color.red + (1f - color.red) * 0.28f).coerceIn(0f, 1f)
        val g = (color.green + (1f - color.green) * 0.28f).coerceIn(0f, 1f)
        val b = (color.blue + (1f - color.blue) * 0.28f).coerceIn(0f, 1f)
        return Color(r, g, b, color.alpha)
    }

    /**
     * Builds an AnnotatedString for a single Ayah using verified UTF-16 offsets.
     * Note: The plain text of the resulting AnnotatedString equals `ayah.uthmaniText` identically
     * whether Tajweed is enabled or disabled.
     */
    fun buildStyledAyahText(
        ayah: Ayah,
        config: TajweedRenderConfig,
    ): AnnotatedString {
        val text = ayah.uthmaniText
        val len = text.length
        return buildAnnotatedString {
            append(text)
            if (config.enabled) {
                for (span in ayah.tajweedSpans) {
                    if (span.start < 0 || span.end > len || span.start >= span.end) continue
                    val color = resolveColor(span.ruleCode, config) ?: continue
                    addStyle(
                        style = SpanStyle(color = color),
                        start = span.start,
                        end = span.end,
                    )
                }
            }
        }
    }

    /**
     * Builds a continuous flowing Mushaf paragraph for a section of Ayahs with ornate Ayah end
     * medallions (﴿١﴾), Sajda mark (۩), active-ayah highlight, and exact character-range tags
     * enabling tap-on-colored-letter and tap/long-press-on-ayah interactions!
     */
    fun buildFlowingSection(
        ayahs: List<Ayah>,
        config: TajweedRenderConfig,
        highlightedAyahId: Int? = null,
        highlightBackground: Color = Color(0x33C6A45D),
        sajdaAccentColor: Color = Color(0xFFC6A45D),
    ): AnnotatedString {
        return buildAnnotatedString {
            ayahs.forEachIndexed { idx, ayah ->
                val ayahStart = length
                val text = ayah.uthmaniText
                val textLen = text.length
                val isHighlighted = highlightedAyahId == ayah.globalId

                append(text)

                if (isHighlighted) {
                    addStyle(
                        style = SpanStyle(background = highlightBackground),
                        start = ayahStart,
                        end = ayahStart + textLen,
                    )
                }

                if (config.enabled) {
                    for (span in ayah.tajweedSpans) {
                        if (span.start < 0 || span.end > textLen || span.start >= span.end) continue
                        val color = resolveColor(span.ruleCode, config) ?: continue
                        val absStart = ayahStart + span.start
                        val absEnd = ayahStart + span.end
                        addStyle(
                            style = SpanStyle(color = color),
                            start = absStart,
                            end = absEnd,
                        )
                        addStringAnnotation(
                            tag = TAG_TAJWEED,
                            annotation = "${ayah.globalId}:${span.start}:${span.end}:${span.ruleCode}",
                            start = absStart,
                            end = absEnd,
                        )
                    }
                }

                // Ornate Ayah end marker
                val markerPrefix = if (ayah.hasSajda) " ۩ (" else " ("
                val marker = "$markerPrefix${toArabicDigits(ayah.ayahNumber)})"
                val markerStart = length
                append(marker)
                addStyle(
                    style = SpanStyle(
                        color = if (ayah.hasSajda) sajdaAccentColor else config.ayahNumberColor,
                        fontWeight = FontWeight.Medium,
                        background = if (isHighlighted) highlightBackground else Color.Unspecified,
                    ),
                    start = markerStart,
                    end = length,
                )

                // Tag the entire ayah range (text + marker) for ayah selection
                addStringAnnotation(
                    tag = TAG_AYAH,
                    annotation = ayah.globalId.toString(),
                    start = ayahStart,
                    end = length,
                )

                if (idx < ayahs.lastIndex) {
                    append(" ")
                }
            }
        }
    }

    /**
     * Finds the innermost Tajweed rule covering a UTF-16 character index within a single Ayah.
     */
    fun findRuleAtOffset(
        ayah: Ayah,
        charOffset: Int,
        disabledFamilies: Set<TajweedFamily> = emptySet(),
    ): TajweedHitResult? {
        if (charOffset < 0 || charOffset >= ayah.uthmaniText.length) return null
        val matching = ayah.tajweedSpans
            .filter { charOffset in it.start until it.end }
            .sortedBy { it.end - it.start }
        for (span in matching) {
            val rule = rulesByCode[span.ruleCode] ?: continue
            if (rule.family in disabledFamilies) continue
            val excerpt = ayah.uthmaniText.substring(
                span.start.coerceAtLeast(0),
                span.end.coerceAtMost(ayah.uthmaniText.length)
            )
            return TajweedHitResult(ayah, span, rule, excerpt)
        }
        return null
    }

    /**
     * Lists all distinct Tajweed rules present in an Ayah along with their matched excerpts.
     */
    fun analyzeAyahRules(ayah: Ayah): List<Pair<TajweedRule, List<String>>> {
        val grouped = linkedMapOf<String, MutableList<String>>()
        for (span in ayah.tajweedSpans) {
            if (span.start < 0 || span.end > ayah.uthmaniText.length || span.start >= span.end) continue
            val excerptStart = (span.start - 4).coerceAtLeast(0)
            val excerptEnd = (span.end + 4).coerceAtMost(ayah.uthmaniText.length)
            val excerpt = ayah.uthmaniText.substring(excerptStart, excerptEnd).trim()
            grouped.getOrPut(span.ruleCode) { mutableListOf() }.add(excerpt)
        }
        return grouped.mapNotNull { (code, excerpts) ->
            val rule = rulesByCode[code] ?: return@mapNotNull null
            rule to excerpts
        }
    }

    companion object {
        const val TAG_AYAH = "AYAH_ID"
        const val TAG_TAJWEED = "TAJWEED_SPAN"

        private val ARABIC_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

        fun toArabicDigits(number: Int): String {
            if (number == 0) return "٠"
            val str = number.toString()
            val sb = StringBuilder(str.length)
            for (ch in str) {
                if (ch in '0'..'9') sb.append(ARABIC_DIGITS[ch - '0']) else sb.append(ch)
            }
            return sb.toString()
        }

        fun parseHexColor(hex: String): Long {
            val clean = hex.removePrefix("#")
            return when (clean.length) {
                6 -> ("FF$clean").toLong(16)
                8 -> clean.toLong(16)
                else -> 0xFF176B50L
            }
        }
    }
}
