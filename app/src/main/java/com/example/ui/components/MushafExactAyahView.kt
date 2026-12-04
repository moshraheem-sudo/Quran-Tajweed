package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import android.text.SpannableString
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.engine.TajweedRenderConfig
import com.example.qurancore.fonts.QcfFontManager
import com.example.qurancore.fonts.QcfPaletteVariant
import com.example.qurancore.model.Ayah
import com.example.qurancore.model.MushafFixedPage
import com.example.qurancore.model.MushafWord
import com.example.qurancore.renderer.buildOfflineWordTajweedSpannable
import com.example.qurancore.renderer.drawOfflineAyahMedallion
import com.example.ui.theme.LocalMushafPalette
import kotlin.math.min

private data class MushafAyahWordToken(
    val pageNumber: Int,
    val word: MushafWord,
)

private data class MeasuredAyahWordToken(
    val pageNumber: Int,
    val word: MushafWord,
    val qcfTypeface: Typeface?,
    val widthPx: Float,
    val gapAfterPx: Float,
    val fallbackSpannable: SpannableString?,
)

private fun collectMushafAyahTokens(
    surahNumber: Int,
    ayahNumber: Int,
    startPage: Int,
    getFixedPage: (Int) -> MushafFixedPage,
): List<MushafAyahWordToken> {
    val result = mutableListOf<MushafAyahWordToken>()
    val firstPage = startPage.coerceIn(1, 604)
    val lastCandidate = (firstPage + 2).coerceAtMost(604)

    for (pageNum in firstPage..lastCandidate) {
        val fixed = getFixedPage(pageNum)
        for (line in fixed.lines) {
            for (word in line.words) {
                if (word.surahNumber == surahNumber && word.ayahNumber == ayahNumber) {
                    result.add(MushafAyahWordToken(pageNumber = pageNum, word = word))
                }
            }
        }
        if (result.any { it.word.isAyahEnd }) break
    }
    return result
}

/**
 * Pulls and renders the EXACT Mushaf word sequence, QCF V4 COLRv0/CPAL Tajweed colors,
 * and ornate circular Ayah-end medallion straight from the fixed Madinah Mushaf layout
 * (with seamless offline KFGQPC Tajweed + circular medallion parity when a page's QCF font
 * has not been cached yet).
 */
@Composable
fun MushafExactAyahView(
    surahNumber: Int,
    ayahNumber: Int,
    startPage: Int,
    fallbackText: String,
    ayahsByKey: Map<Pair<Int, Int>, Ayah>,
    tajweedEngine: TajweedEngine?,
    renderConfig: TajweedRenderConfig?,
    getFixedPage: ((Int) -> MushafFixedPage)?,
    qcfFontManager: QcfFontManager?,
    qcfFontRevision: Int,
    fallbackMedallionTint: Color,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMushafPalette.current
    val density = LocalDensity.current

    val liveAyah = ayahsByKey[surahNumber to ayahNumber]
    val effectiveStartPage = (liveAyah?.page ?: startPage).coerceIn(1, 604)

    val tokens = remember(surahNumber, ayahNumber, effectiveStartPage, getFixedPage) {
        if (getFixedPage != null) {
            collectMushafAyahTokens(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                startPage = effectiveStartPage,
                getFixedPage = getFixedPage,
            )
        } else {
            emptyList()
        }
    }

    if (tokens.isEmpty() || qcfFontManager == null || tajweedEngine == null || renderConfig == null) {
        val styledFallback = remember(liveAyah?.globalId, renderConfig) {
            if (liveAyah != null && tajweedEngine != null && renderConfig != null) {
                tajweedEngine.buildStyledAyahText(liveAyah, renderConfig)
            } else {
                null
            }
        }
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = palette.pageBackground,
            border = BorderStroke(1.dp, palette.ornamentGold.copy(alpha = 0.25f)),
        ) {
            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                UthmaniAyahWithMedallion(
                    ayahText = liveAyah?.uthmaniText?.takeIf { it.isNotBlank() } ?: fallbackText,
                    ayahNumber = ayahNumber,
                    styledAyahText = styledFallback,
                    hasSajda = liveAyah?.hasSajda == true,
                    fontSize = 20.sp,
                    lineHeight = 38.sp,
                    textColor = palette.textPrimary,
                    medallionTint = fallbackMedallionTint,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        return
    }

    val paletteVariant = remember(renderConfig.enabled, palette.isDark) {
        when {
            renderConfig.enabled && palette.isDark -> QcfPaletteVariant.DARK_TAJWEED
            renderConfig.enabled && !palette.isDark -> QcfPaletteVariant.PAPER_TAJWEED
            !renderConfig.enabled && palette.isDark -> QcfPaletteVariant.DARK_CLASSIC
            else -> QcfPaletteVariant.PAPER_CLASSIC
        }
    }

    val involvedPages = remember(tokens) { tokens.map { it.pageNumber }.distinct() }

    var typefacesByPage by remember(involvedPages, paletteVariant, qcfFontRevision) {
        mutableStateOf(
            involvedPages.associateWith { p ->
                qcfFontManager.getCachedQcfTypeface(p, paletteVariant)
            },
        )
    }

    LaunchedEffect(involvedPages, paletteVariant, qcfFontRevision) {
        val updated = typefacesByPage.toMutableMap()
        var changed = false
        for (p in involvedPages) {
            if (updated[p] == null) {
                val loaded = qcfFontManager.loadQcfTypeface(
                    page = p,
                    palette = paletteVariant,
                    allowNetworkDownload = true,
                )
                if (loaded != null) {
                    updated[p] = loaded
                    changed = true
                }
            }
        }
        if (changed) {
            typefacesByPage = updated
        }
    }

    val kfgqpcTypeface = remember { qcfFontManager.getKfgqpcUthmanicTypeface() }
    val baseInkArgb = palette.textPrimary.toArgb()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = palette.pageBackground,
        border = BorderStroke(1.dp, palette.ornamentGold.copy(alpha = 0.25f)),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            val usableWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val desiredPx = with(density) { 23.sp.toPx() }
            val baseTextSizePx = min(desiredPx, (usableWidthPx / 9.2f).coerceAtLeast(desiredPx * 0.78f))
            val rowHeightPx = baseTextSizePx * 1.92f

            val measuredRows = remember(
                tokens,
                typefacesByPage,
                usableWidthPx,
                baseTextSizePx,
                renderConfig,
                baseInkArgb,
            ) {
                val measurePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = baseTextSizePx
                    isSubpixelText = true
                }

                val measuredTokens = tokens.map { token ->
                    val qcfTf = typefacesByPage[token.pageNumber]
                    val usingQcf = qcfTf != null
                    measurePaint.typeface = qcfTf ?: kfgqpcTypeface
                    val wPx = if (usingQcf) {
                        measurePaint.measureText(token.word.glyphCodeV2)
                    } else if (token.word.isAyahEnd) {
                        baseTextSizePx * 1.08f
                    } else {
                        measurePaint.measureText(token.word.textUthmani)
                    }
                    val gapAfter = if (usingQcf) {
                        baseTextSizePx * 0.11f
                    } else {
                        baseTextSizePx * 0.22f
                    }
                    val spannable = if (!usingQcf && renderConfig.enabled && !token.word.isAyahEnd) {
                        buildOfflineWordTajweedSpannable(
                            word = token.word,
                            ayahsByKey = ayahsByKey,
                            tajweedEngine = tajweedEngine,
                            config = renderConfig,
                        )
                    } else {
                        null
                    }
                    MeasuredAyahWordToken(
                        pageNumber = token.pageNumber,
                        word = token.word,
                        qcfTypeface = qcfTf,
                        widthPx = wPx.coerceAtLeast(1f),
                        gapAfterPx = gapAfter,
                        fallbackSpannable = spannable,
                    )
                }

                val rows = mutableListOf<List<MeasuredAyahWordToken>>()
                var currentRow = mutableListOf<MeasuredAyahWordToken>()
                var currentRowWidth = 0f

                for (item in measuredTokens) {
                    val extraGap = if (currentRow.isEmpty()) 0f else currentRow.last().gapAfterPx
                    val projected = currentRowWidth + extraGap + item.widthPx
                    if (currentRow.isNotEmpty() && projected > usableWidthPx) {
                        rows.add(currentRow)
                        currentRow = mutableListOf(item)
                        currentRowWidth = item.widthPx
                    } else {
                        currentRow.add(item)
                        currentRowWidth = projected
                    }
                }
                if (currentRow.isNotEmpty()) {
                    rows.add(currentRow)
                }
                rows.toList()
            }

            val totalHeightDp = with(density) { (measuredRows.size * rowHeightPx).toDp() }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalHeightDp),
            ) {
                val paint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = baseTextSizePx
                    color = baseInkArgb
                    isSubpixelText = true
                }

                measuredRows.forEachIndexed { rowIndex, row ->
                    val rowTop = rowIndex * rowHeightPx
                    val rowCenterY = rowTop + rowHeightPx / 2f
                    var cursorRightX = size.width

                    for (item in row) {
                        val usingQcf = item.qcfTypeface != null
                        val activeTypeface = item.qcfTypeface ?: kfgqpcTypeface
                        val wordScale = if (item.widthPx > size.width && item.widthPx > 0f) {
                            (size.width / item.widthPx) * 0.98f
                        } else {
                            1f
                        }
                        paint.typeface = activeTypeface
                        paint.textSize = baseTextSizePx * wordScale
                        paint.color = baseInkArgb

                        val drawnWidth = item.widthPx * wordScale
                        val leftX = (cursorRightX - drawnWidth).coerceAtLeast(0f)
                        val fm = paint.fontMetrics
                        val baselineY = rowTop + (rowHeightPx - (fm.ascent + fm.descent)) / 2f

                        drawIntoCanvas { canvas ->
                            val native = canvas.nativeCanvas
                            if (usingQcf) {
                                native.drawText(item.word.glyphCodeV2, leftX, baselineY, paint)
                            } else if (item.word.isAyahEnd) {
                                drawOfflineAyahMedallion(
                                    native = native,
                                    centerX = leftX + drawnWidth / 2f,
                                    centerY = rowCenterY,
                                    radius = min(drawnWidth, rowHeightPx) * 0.38f,
                                    ayahNumber = item.word.ayahNumber,
                                    isDark = palette.isDark,
                                    numberTypeface = kfgqpcTypeface,
                                )
                            } else {
                                val spannable = item.fallbackSpannable
                                if (spannable != null) {
                                    val layoutWidth = (drawnWidth + 12f).toInt().coerceAtLeast(1)
                                    val wordLayout = android.text.StaticLayout.Builder
                                        .obtain(spannable, 0, spannable.length, paint, layoutWidth)
                                        .setAlignment(android.text.Layout.Alignment.ALIGN_NORMAL)
                                        .setIncludePad(false)
                                        .setMaxLines(1)
                                        .build()
                                    val lineBaseline = wordLayout.getLineBaseline(0).toFloat()
                                    native.save()
                                    native.translate(leftX, baselineY - lineBaseline)
                                    wordLayout.draw(native)
                                    native.restore()
                                } else {
                                    native.drawText(item.word.textUthmani, leftX, baselineY, paint)
                                }
                            }
                        }

                        cursorRightX = leftX - item.gapAfterPx
                    }
                }
            }
        }
    }
}
