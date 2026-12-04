package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.qurancore.engine.TajweedEngine
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.KfgqpcUthmanicFontFamily
import com.example.ui.theme.LocalMushafPalette

private const val AYAH_MEDALLION_INLINE_ID = "ayah_end_medallion"

/**
 * Renders an Uthmani Quranic Ayah in full (zero truncation / zero ellipsis) using authentic
 * KFGQPC Uthmanic Hafs typography, paired with a crisp Canvas-drawn circular Ayah End Medallion
 * so single-digit and multi-digit Arabic verse numbers are always 100% legible without missing
 * U+FD3E/U+FD3F bracket fallback artifacts.
 */
@Composable
fun UthmaniAyahWithMedallion(
    ayahText: String,
    ayahNumber: Int,
    modifier: Modifier = Modifier,
    styledAyahText: AnnotatedString? = null,
    hasSajda: Boolean = false,
    fontSize: TextUnit = 20.sp,
    lineHeight: TextUnit = 38.sp,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    medallionTint: Color = LocalMushafPalette.current.ayahNumberAccent,
    textAlign: TextAlign = TextAlign.Right,
) {
    val palette = LocalMushafPalette.current
    val digits = remember(ayahNumber) { TajweedEngine.toArabicDigits(ayahNumber) }
    val annotated = remember(ayahText, styledAyahText, hasSajda, digits) {
        buildAnnotatedString {
            if (styledAyahText != null && styledAyahText.text.isNotEmpty()) {
                append(styledAyahText)
            } else {
                append(ayahText)
            }
            if (hasSajda) {
                append(" ۩")
            }
            append(" ")
            appendInlineContent(AYAH_MEDALLION_INLINE_ID, "($digits)")
        }
    }

    val badgeWidthSp = remember(ayahNumber, fontSize) {
        val factor = when {
            ayahNumber >= 100 -> 1.72f
            ayahNumber >= 10 -> 1.50f
            else -> 1.38f
        }
        (fontSize.value * factor).sp
    }
    val badgeHeightSp = remember(fontSize) { (fontSize.value * 1.38f).sp }
    val numFontSize = remember(ayahNumber, fontSize) {
        val factor = when {
            ayahNumber >= 100 -> 0.50f
            ayahNumber >= 10 -> 0.56f
            else -> 0.62f
        }
        (fontSize.value * factor).sp
    }

    val inlineContent = remember(ayahNumber, digits, medallionTint, textColor, palette.isDark, badgeWidthSp, badgeHeightSp, numFontSize) {
        mapOf(
            AYAH_MEDALLION_INLINE_ID to InlineTextContent(
                placeholder = Placeholder(
                    width = badgeWidthSp,
                    height = badgeHeightSp,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.Center,
                ),
            ) {
                val roseAccent = if (palette.isDark) Color(0xFFE36B8B) else Color(0xFFD52B5E)
                val innerFill = if (palette.isDark) {
                    medallionTint.copy(alpha = 0.16f)
                } else {
                    medallionTint.copy(alpha = 0.08f)
                }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val minDim = size.minDimension
                        val radius = minDim * 0.42f
                        val center = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(
                            color = innerFill,
                            radius = radius,
                            center = center,
                        )
                        drawCircle(
                            color = medallionTint,
                            radius = radius,
                            center = center,
                            style = Stroke(width = (minDim * 0.075f).coerceAtLeast(1.8f)),
                        )
                        val dotRadius = (minDim * 0.068f).coerceAtLeast(1.6f)
                        drawCircle(
                            color = roseAccent,
                            radius = dotRadius,
                            center = Offset(center.x, center.y - radius * 0.98f),
                        )
                        drawCircle(
                            color = roseAccent,
                            radius = dotRadius,
                            center = Offset(center.x, center.y + radius * 0.98f),
                        )
                    }
                    Text(
                        text = digits,
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = numFontSize,
                        lineHeight = numFontSize,
                        color = textColor,
                        maxLines = 1,
                    )
                }
            },
        )
    }

    Text(
        text = annotated,
        inlineContent = inlineContent,
        style = TextStyle(
            fontFamily = KfgqpcUthmanicFontFamily,
            fontSize = fontSize,
            lineHeight = lineHeight,
            textAlign = textAlign,
            textDirection = TextDirection.Rtl,
            color = textColor,
        ),
        modifier = modifier,
    )
}
