package com.example.qurancore.renderer

import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.engine.TajweedRenderConfig
import com.example.qurancore.fonts.QcfFontManager
import com.example.qurancore.fonts.QcfPaletteVariant
import com.example.qurancore.model.Ayah
import com.example.qurancore.model.MushafFixedLine
import com.example.qurancore.model.MushafFixedPage
import com.example.qurancore.model.MushafLineAlignment
import com.example.qurancore.model.MushafLineType
import com.example.qurancore.model.MushafWord
import com.example.qurancore.model.Surah
import com.example.ui.components.CalligraphicBasmalahLine
import com.example.ui.components.IlluminatedSurahHeaderLine
import com.example.ui.theme.LocalMushafPalette
import kotlin.math.min

/**
 * Recorded interactive bounding box for a single rendered word/glyph in a fixed Mushaf line.
 */
data class WordHitBox(
    val rect: RectF,
    val word: MushafWord,
)

/**
 * Standalone Fixed-Layout Glyph-Based Mushaf Page Renderer (`MushafPageRenderer`).
 *
 * Key Architectural Guarantees:
 * - Zero paragraph text reflow or automatic line-wrapping: every word is positioned on its
 *   exact canonical Madinah Mushaf line (`line_number = 1..15`, QUL Layout ID 19).
 * - Immune to Android system font-scale changes: calculates deterministic pixel textSize directly
 *   from available page slot dimensions so all 15 lines ALWAYS fit completely without clipping.
 * - Primary Engine: Official QCF V4 Tajweed COLRv0/CPAL glyph fonts (`p{page}.ttf`) with automatic
 *   CPAL palette switching (Traditional Paper Palette 2 matching the reference image, Dark Mode
 *   Palette 1, and Classic Monochrome Palettes 5/4 when Tajweed is OFF).
 * - Verified Offline Engine: Official KFGQPC Uthmanic Hafs (`kfgqpc_uthmanic_hafs.ttf`) rendering
 *   the EXACT same 15-line fixed word layout with verified Tajweed coloring and ornate circular
 *   green/rose Ayah end medallions — NEVER silently falls back to system Arabic fonts!
 * - Records live word bounding boxes for word/ayah tap, Tajweed inspection, long-press action menu,
 *   and real-time audio recitation ayah highlighting.
 */
@Composable
fun MushafPageRenderer(
    fixedPage: MushafFixedPage,
    surahsByNumber: Map<Int, Surah>,
    ayahsByKey: Map<Pair<Int, Int>, Ayah>,
    qcfFontManager: QcfFontManager,
    tajweedEngine: TajweedEngine,
    renderConfig: TajweedRenderConfig,
    showOrnaments: Boolean,
    highlightedAyahKey: Pair<Int, Int>?,
    focusedAyahKey: Pair<Int, Int>? = null,
    bookmarkedAyahKeys: Set<Pair<Int, Int>> = emptySet(),
    favoriteAyahKeys: Set<Pair<Int, Int>> = emptySet(),
    hifzMarkedAyahKeys: Set<Pair<Int, Int>> = emptySet(),
    fontRevision: Int,
    onWordTapped: (MushafWord) -> Unit,
    onWordLongPressed: (MushafWord) -> Unit,
    modifier: Modifier = Modifier,
    textScale: Float = 1.0f,
    referencePageHeight: Dp = 640.dp,
) {
    val palette = LocalMushafPalette.current
    val density = LocalDensity.current
    val clampedScale = textScale.coerceIn(0.85f, 1.65f)
    val isZoomedReflow = clampedScale > 1.03f

    val paletteVariant = remember(renderConfig.enabled, palette.isDark) {
        when {
            renderConfig.enabled && palette.isDark -> QcfPaletteVariant.DARK_TAJWEED
            renderConfig.enabled && !palette.isDark -> QcfPaletteVariant.PAPER_TAJWEED
            !renderConfig.enabled && palette.isDark -> QcfPaletteVariant.DARK_CLASSIC
            else -> QcfPaletteVariant.PAPER_CLASSIC
        }
    }

    var qcfTypeface by remember(fixedPage.pageNumber, paletteVariant, fontRevision) {
        mutableStateOf(qcfFontManager.getCachedQcfTypeface(fixedPage.pageNumber, paletteVariant))
    }

    LaunchedEffect(fixedPage.pageNumber, paletteVariant, fontRevision) {
        if (qcfTypeface == null) {
            qcfTypeface = qcfFontManager.loadQcfTypeface(
                page = fixedPage.pageNumber,
                palette = paletteVariant,
                allowNetworkDownload = true,
            )
        }
        qcfFontManager.preloadAdjacentPages(fixedPage.pageNumber, paletteVariant)
    }

    val kfgqpcTypeface = remember { qcfFontManager.getKfgqpcUthmanicTypeface() }

    BoxWithConstraints(
        modifier = modifier
            .then(
                if (isZoomedReflow) {
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                } else {
                    Modifier.fillMaxSize()
                },
            )
            .testTag("mushaf_fixed_renderer_page_${fixedPage.pageNumber}"),
    ) {
        val totalHeightDp = if (!isZoomedReflow && constraints.hasBoundedHeight) {
            maxHeight
        } else {
            referencePageHeight
        }
        val isOpening = fixedPage.isOpeningSpread
        val slotCount = if (isOpening) {
            fixedPage.lines.size.coerceAtLeast(8)
        } else {
            // Standard Madinah Mushaf has 15 fixed lines
            maxOf(15, fixedPage.lines.size)
        }

        val slotHeightDp: Dp = if (isOpening) {
            (totalHeightDp * 0.72f) / slotCount
        } else {
            totalHeightDp / slotCount
        }

        // Compute uniform harmonious page font size across all Ayah lines of this page
        val availableWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val slotHeightPx = with(density) { slotHeightDp.toPx() }.coerceAtLeast(1f)
        val usingQcf = qcfTypeface != null

        val uniformTextSizePx = remember(
            fixedPage.pageNumber,
            availableWidthPx,
            slotHeightPx,
            usingQcf,
        ) {
            computeOptimalPageFontSize(
                lines = fixedPage.lines,
                typeface = qcfTypeface ?: kfgqpcTypeface,
                usingQcfGlyphs = usingQcf,
                availableWidthPx = availableWidthPx,
                slotHeightPx = slotHeightPx,
                isOpeningSpread = isOpening,
            )
        }

        if (isZoomedReflow) {
            val zoomedTextSizePx = uniformTextSizePx * clampedScale
            val segments = remember(fixedPage.pageNumber, fixedPage.lines) {
                buildZoomedPageSegments(fixedPage.lines)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                segments.forEach { segment ->
                    when (segment) {
                        is ZoomedPageSegment.SurahHeader -> {
                            val surah = surahsByNumber[segment.surahNumber]
                            if (surah != null) {
                                IlluminatedSurahHeaderLine(
                                    surah = surah,
                                    showOrnaments = showOrnaments,
                                    slotHeight = slotHeightDp,
                                )
                            } else {
                                Box(modifier = Modifier.fillMaxWidth().height(slotHeightDp))
                            }
                        }

                        is ZoomedPageSegment.Basmallah -> {
                            CalligraphicBasmalahLine(slotHeight = slotHeightDp)
                        }

                        is ZoomedPageSegment.AyahWords -> {
                            MushafZoomedAyahBlockCanvas(
                                words = segment.words,
                                availableWidthPx = availableWidthPx,
                                qcfTypeface = qcfTypeface,
                                kfgqpcTypeface = kfgqpcTypeface,
                                textSizePx = zoomedTextSizePx,
                                isOpeningSpread = isOpening,
                                baseTextColor = palette.textPrimary,
                                highlightBgColor = palette.ayahHighlightBg,
                                ayahsByKey = ayahsByKey,
                                tajweedEngine = tajweedEngine,
                                renderConfig = renderConfig,
                                highlightedAyahKey = highlightedAyahKey,
                                focusedAyahKey = focusedAyahKey,
                                bookmarkedAyahKeys = bookmarkedAyahKeys,
                                favoriteAyahKeys = favoriteAyahKeys,
                                hifzMarkedAyahKeys = hifzMarkedAyahKeys,
                                onWordTapped = onWordTapped,
                                onWordLongPressed = onWordLongPressed,
                            )
                        }
                    }
                }
            }
        } else {
            val shrunkTextSizePx = uniformTextSizePx * clampedScale.coerceIn(0.80f, 1.0f)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = if (isOpening) 10.dp else 0.dp),
                verticalArrangement = if (isOpening) Arrangement.Center else Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                fixedPage.lines.forEach { line ->
                    when (line.type) {
                        MushafLineType.SURAH_NAME -> {
                            val surah = surahsByNumber[line.surahNumber]
                            if (surah != null) {
                                IlluminatedSurahHeaderLine(
                                    surah = surah,
                                    showOrnaments = showOrnaments,
                                    slotHeight = slotHeightDp,
                                )
                            } else {
                                Box(modifier = Modifier.fillMaxWidth().height(slotHeightDp))
                            }
                        }

                        MushafLineType.BASMALLAH -> {
                            CalligraphicBasmalahLine(
                                slotHeight = slotHeightDp,
                            )
                        }

                        MushafLineType.AYAH -> {
                            MushafFixedAyahLineCanvas(
                                line = line,
                                qcfTypeface = qcfTypeface,
                                kfgqpcTypeface = kfgqpcTypeface,
                                baseTextSizePx = shrunkTextSizePx,
                                slotHeightDp = slotHeightDp,
                                baseTextColor = palette.textPrimary,
                                highlightBgColor = palette.ayahHighlightBg,
                                ayahsByKey = ayahsByKey,
                                tajweedEngine = tajweedEngine,
                                renderConfig = renderConfig,
                                highlightedAyahKey = highlightedAyahKey,
                                focusedAyahKey = focusedAyahKey,
                                bookmarkedAyahKeys = bookmarkedAyahKeys,
                                favoriteAyahKeys = favoriteAyahKeys,
                                hifzMarkedAyahKeys = hifzMarkedAyahKeys,
                                onWordTapped = onWordTapped,
                                onWordLongPressed = onWordLongPressed,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Computes a single consistent text size for all Ayah lines on the page so line weights
 * match printed Madinah Mushaf typography, while guaranteeing zero horizontal overflow.
 */
private fun computeOptimalPageFontSize(
    lines: List<MushafFixedLine>,
    typeface: Typeface,
    usingQcfGlyphs: Boolean,
    availableWidthPx: Float,
    slotHeightPx: Float,
    isOpeningSpread: Boolean,
): Float {
    val probePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        textSize = 100f
    }

    // Target vertical ceiling so diacritics (tashkeel) NEVER clip between adjacent lines
    val verticalCap = slotHeightPx * (if (usingQcfGlyphs) 0.64f else 0.56f)
    var bestSize = if (isOpeningSpread) {
        min(verticalCap, availableWidthPx / 10.5f)
    } else {
        min(verticalCap, availableWidthPx / 12.2f)
    }

    val minGapRatio = if (usingQcfGlyphs) 0.04f else 0.14f
    val usableWidth = availableWidthPx * 0.992f

    for (line in lines) {
        if (line.type != MushafLineType.AYAH || line.words.isEmpty()) continue
        var totalAt100 = 0f
        for (w in line.words) {
            totalAt100 += if (usingQcfGlyphs) {
                probePaint.measureText(w.glyphCodeV2)
            } else if (w.isAyahEnd) {
                105f // Circular ayah end medallion width relative to 100px text
            } else {
                probePaint.measureText(w.textUthmani)
            }
        }
        val gapsAt100 = (line.words.size - 1).coerceAtLeast(0) * (100f * minGapRatio)
        val neededAt100 = totalAt100 + gapsAt100
        if (neededAt100 > 0f) {
            val maxLineSize = (usableWidth / neededAt100) * 100f
            // Let dense outlier lines shrink slightly individually later rather than shrinking the whole page too much
            val softFloor = maxLineSize * 1.06f
            if (softFloor < bestSize) {
                bestSize = softFloor
            }
        }
    }

    return bestSize.coerceIn(18f, verticalCap.coerceAtLeast(22f))
}

@Composable
private fun MushafFixedAyahLineCanvas(
    line: MushafFixedLine,
    qcfTypeface: Typeface?,
    kfgqpcTypeface: Typeface,
    baseTextSizePx: Float,
    slotHeightDp: Dp,
    baseTextColor: Color,
    highlightBgColor: Color,
    ayahsByKey: Map<Pair<Int, Int>, Ayah>,
    tajweedEngine: TajweedEngine,
    renderConfig: TajweedRenderConfig,
    highlightedAyahKey: Pair<Int, Int>?,
    focusedAyahKey: Pair<Int, Int>?,
    bookmarkedAyahKeys: Set<Pair<Int, Int>>,
    favoriteAyahKeys: Set<Pair<Int, Int>>,
    hifzMarkedAyahKeys: Set<Pair<Int, Int>>,
    onWordTapped: (MushafWord) -> Unit,
    onWordLongPressed: (MushafWord) -> Unit,
) {
    val hitBoxes = remember(line.lineNumber, line.words) { mutableListOf<WordHitBox>() }
    val usingQcf = qcfTypeface != null
    val activeTypeface = qcfTypeface ?: kfgqpcTypeface
    val baseInkArgb = baseTextColor.toArgb()
    val highlightArgb = highlightBgColor.toArgb()

    // Precompute character-exact Tajweed Spannables ONLY when rendering in offline KFGQPC mode
    val fallbackWordSpannables: List<android.text.SpannableString?> = remember(line.words, usingQcf, renderConfig, baseInkArgb) {
        if (usingQcf || !renderConfig.enabled) {
            List(line.words.size) { null }
        } else {
            line.words.map { word ->
                if (word.isAyahEnd) {
                    null
                } else {
                    buildOfflineWordTajweedSpannable(word, ayahsByKey, tajweedEngine, renderConfig)
                }
            }
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(slotHeightDp)
            .pointerInput(line.words) {
                detectTapGestures(
                    onTap = { tapOffset ->
                        val hit = findHitWord(hitBoxes, tapOffset.x, tapOffset.y)
                        if (hit != null) {
                            onWordTapped(hit)
                        } else if (line.words.isNotEmpty()) {
                            onWordTapped(line.words.first())
                        }
                    },
                    onLongPress = { pressOffset ->
                        val hit = findHitWord(hitBoxes, pressOffset.x, pressOffset.y)
                            ?: line.words.firstOrNull()
                        if (hit != null) {
                            onWordLongPressed(hit)
                        }
                    },
                )
            }
            .testTag("mushaf_line_${line.lineNumber}"),
    ) {
        if (line.words.isEmpty()) return@Canvas

        val paint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = activeTypeface
            textSize = baseTextSizePx
            color = baseInkArgb
            isSubpixelText = true
        }

        // Measure all words at baseTextSizePx; gently shrink ONLY this line if needed so ZERO words clip
        val rawWidths = FloatArray(line.words.size)
        var sumWidths = 0f
        for (i in line.words.indices) {
            val w = line.words[i]
            rawWidths[i] = if (usingQcf) {
                paint.measureText(w.glyphCodeV2)
            } else if (w.isAyahEnd) {
                baseTextSizePx * 1.06f
            } else {
                paint.measureText(w.textUthmani)
            }
            sumWidths += rawWidths[i]
        }

        val minGapPx = if (usingQcf) baseTextSizePx * 0.03f else baseTextSizePx * 0.13f
        val totalMinNeeded = sumWidths + minGapPx * (line.words.size - 1).coerceAtLeast(0)
        val lineScale = if (totalMinNeeded > size.width && totalMinNeeded > 0f) {
            (size.width / totalMinNeeded) * 0.992f
        } else {
            1f
        }

        if (lineScale < 1f) {
            paint.textSize = baseTextSizePx * lineScale
            sumWidths = 0f
            for (i in line.words.indices) {
                val w = line.words[i]
                rawWidths[i] = if (usingQcf) {
                    paint.measureText(w.glyphCodeV2)
                } else if (w.isAyahEnd) {
                    paint.textSize * 1.06f
                } else {
                    paint.measureText(w.textUthmani)
                }
                sumWidths += rawWidths[i]
            }
        }

        val fm = paint.fontMetrics
        // Vertically center the calligraphic baseline in the fixed line slot without clipping diacritics
        val baselineY = (size.height - (fm.ascent + fm.descent)) / 2f

        val isJustified = line.alignment == MushafLineAlignment.JUSTIFY && line.words.size > 1
        val naturalGap = if (usingQcf) paint.textSize * 0.08f else paint.textSize * 0.22f
        val gap = if (isJustified) {
            ((size.width - sumWidths) / (line.words.size - 1)).coerceAtLeast(0f)
        } else {
            naturalGap
        }

        val totalRowWidth = sumWidths + gap * (line.words.size - 1).coerceAtLeast(0)
        // RTL: Word 0 starts at the far RIGHT edge and advances leftward!
        var cursorRightX = if (isJustified) {
            size.width
        } else {
            (size.width + totalRowWidth) / 2f
        }

        val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = highlightArgb
            style = Paint.Style.FILL
        }
        val focusBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (renderConfig.isDarkSurface) 0x5CFBBF24.toInt() else 0x52F59E0B.toInt()
            style = Paint.Style.FILL
        }
        val focusLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (renderConfig.isDarkSurface) 0xFFFFD166.toInt() else 0xFFE07A00.toInt()
            style = Paint.Style.FILL
        }
        val bookmarkBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (renderConfig.isDarkSurface) 0x4222A89A.toInt() else 0x3316876B.toInt()
            style = Paint.Style.FILL
        }
        val bookmarkLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (renderConfig.isDarkSurface) 0xCC4ADBC8.toInt() else 0xBF127359.toInt()
            style = Paint.Style.FILL
        }
        val favoriteBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (renderConfig.isDarkSurface) 0x40E8BF5A.toInt() else 0x36D49B24.toInt()
            style = Paint.Style.FILL
        }
        val favoriteLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (renderConfig.isDarkSurface) 0xCCE8C774.toInt() else 0xC4B88412.toInt()
            style = Paint.Style.FILL
        }

        hitBoxes.clear()

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            for (i in line.words.indices) {
                val word = line.words[i]
                val wWidth = rawWidths[i]
                val leftX = (cursorRightX - wWidth).coerceAtLeast(0f)
                val rightX = cursorRightX

                val rect = RectF(leftX, 0f, rightX, size.height)
                hitBoxes.add(WordHitBox(rect = rect, word = word))

                val wordKey = word.surahNumber to word.ayahNumber
                val isReciting = highlightedAyahKey == wordKey
                val isFocused = focusedAyahKey == wordKey
                val isBookmarked = wordKey in bookmarkedAyahKeys
                val isFavorite = wordKey in favoriteAyahKeys || wordKey in hifzMarkedAyahKeys

                // Draw distinctive highlight behind recited, focused (searched/opened), bookmarked, or favorite Ayahs
                val bgRect = RectF(leftX - 2.5f, size.height * 0.08f, rightX + 2.5f, size.height * 0.92f)
                if (isFocused) {
                    native.drawRoundRect(bgRect, 8f, 8f, focusBgPaint)
                    native.drawRoundRect(
                        RectF(leftX - 1.5f, size.height * 0.88f, rightX + 1.5f, size.height * 0.94f),
                        3f,
                        3f,
                        focusLinePaint,
                    )
                    native.drawRoundRect(
                        RectF(leftX - 1.5f, size.height * 0.06f, rightX + 1.5f, size.height * 0.12f),
                        3f,
                        3f,
                        focusLinePaint,
                    )
                    if (word.isAyahEnd) {
                        native.drawCircle(
                            (leftX + rightX) / 2f,
                            size.height * 0.12f,
                            (size.height * 0.085f).coerceIn(3.5f, 6.5f),
                            focusLinePaint,
                        )
                    }
                } else if (isReciting) {
                    native.drawRoundRect(bgRect, 8f, 8f, highlightPaint)
                } else if (isBookmarked) {
                    native.drawRoundRect(bgRect, 8f, 8f, bookmarkBgPaint)
                    native.drawRoundRect(
                        RectF(leftX - 1f, size.height * 0.88f, rightX + 1f, size.height * 0.94f),
                        3f,
                        3f,
                        bookmarkLinePaint,
                    )
                    if (word.isAyahEnd) {
                        native.drawCircle(
                            (leftX + rightX) / 2f,
                            size.height * 0.13f,
                            (size.height * 0.075f).coerceIn(3f, 6f),
                            bookmarkLinePaint,
                        )
                    }
                } else if (isFavorite) {
                    native.drawRoundRect(bgRect, 8f, 8f, favoriteBgPaint)
                    native.drawRoundRect(
                        RectF(leftX - 1f, size.height * 0.88f, rightX + 1f, size.height * 0.94f),
                        3f,
                        3f,
                        favoriteLinePaint,
                    )
                    if (word.isAyahEnd) {
                        native.drawCircle(
                            (leftX + rightX) / 2f,
                            size.height * 0.13f,
                            (size.height * 0.075f).coerceIn(3f, 6f),
                            favoriteLinePaint,
                        )
                    }
                }
                if (isBookmarked && isFavorite && !isReciting && !isFocused) {
                    native.drawRoundRect(
                        RectF(leftX - 1f, size.height * 0.06f, rightX + 1f, size.height * 0.11f),
                        3f,
                        3f,
                        favoriteLinePaint,
                    )
                }

                if (usingQcf) {
                    // QCF V4 COLRv0/CPAL built-in multi-color glyph (includes exact Tajweed + circular medallion!)
                    paint.color = baseInkArgb
                    native.drawText(word.glyphCodeV2, leftX, baselineY, paint)
                } else {
                    if (word.isAyahEnd) {
                        drawOfflineAyahMedallion(
                            native = native,
                            centerX = (leftX + rightX) / 2f,
                            centerY = size.height / 2f,
                            radius = (min(wWidth, size.height) * 0.39f),
                            ayahNumber = word.ayahNumber,
                            isDark = renderConfig.isDarkSurface,
                            numberTypeface = kfgqpcTypeface,
                        )
                    } else {
                        val spannable = fallbackWordSpannables[i]
                        if (spannable != null) {
                            // Character-exact Tajweed coloring via StaticLayout preserves 100% Arabic cursive shaping
                            paint.color = baseInkArgb
                            val layoutWidth = (wWidth + 12f).toInt().coerceAtLeast(1)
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
                            paint.color = baseInkArgb
                            native.drawText(word.textUthmani, leftX, baselineY, paint)
                        }
                    }
                }

                cursorRightX = leftX - gap
            }
        }
    }
}

/**
 * Draws a crisp green-and-rose circular Madinah Ayah End Medallion (matching Image 2)
 * when rendering in 100% offline KFGQPC fallback mode before a page's QCF V4 font is cached.
 */
internal fun drawOfflineAyahMedallion(
    native: android.graphics.Canvas,
    centerX: Float,
    centerY: Float,
    radius: Float,
    ayahNumber: Int,
    isDark: Boolean,
    numberTypeface: Typeface,
) {
    val greenColor = if (isDark) 0xFF47B385.toInt() else 0xFF56A977.toInt()
    val roseColor = if (isDark) 0xFFE36B8B.toInt() else 0xFFD52B5E.toInt()
    val fillInner = if (isDark) 0xFF16241F.toInt() else 0xFFFFFDF5.toInt()
    val numColor = if (isDark) 0xFFFFFFFF.toInt() else 0xFF171711.toInt()

    val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = greenColor
        style = Paint.Style.STROKE
        strokeWidth = radius * 0.24f
    }
    val innerFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillInner
        style = Paint.Style.FILL
    }
    val roseDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = roseColor
        style = Paint.Style.FILL
    }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = numColor
        typeface = numberTypeface
        textSize = radius * (if (ayahNumber >= 100) 0.95f else 1.18f)
        textAlign = Paint.Align.CENTER
    }

    native.drawCircle(centerX, centerY, radius * 0.92f, innerFillPaint)
    native.drawCircle(centerX, centerY, radius * 0.92f, outerPaint)
    // Iconic top & bottom rose petals like the reference medallion
    native.drawCircle(centerX, centerY - radius * 0.95f, radius * 0.22f, roseDotPaint)
    native.drawCircle(centerX, centerY + radius * 0.95f, radius * 0.22f, roseDotPaint)

    val fm = textPaint.fontMetrics
    val numY = centerY - (fm.ascent + fm.descent) / 2f
    native.drawText(TajweedEngine.toArabicDigits(ayahNumber), centerX, numY, textPaint)
}

/**
 * Builds a character-exact Tajweed SpannableString for an individual Mushaf word when rendering
 * in offline KFGQPC fallback mode before that page's QCF V4 COLR/CPAL font is downloaded.
 */
internal fun buildOfflineWordTajweedSpannable(
    word: MushafWord,
    ayahsByKey: Map<Pair<Int, Int>, Ayah>,
    tajweedEngine: TajweedEngine,
    config: TajweedRenderConfig,
): android.text.SpannableString? {
    val ayah = ayahsByKey[word.surahNumber to word.ayahNumber] ?: return null
    if (ayah.tajweedSpans.isEmpty()) return null

    val tokens = ayah.uthmaniText.split(' ')
    val idx = (word.position - 1).coerceIn(0, tokens.lastIndex.coerceAtLeast(0))
    var offset = 0
    for (t in 0 until idx) {
        offset += tokens[t].length + 1
    }
    val tokenLen = tokens.getOrNull(idx)?.length ?: 0
    val endOffset = (offset + tokenLen).coerceAtMost(ayah.uthmaniText.length)

    val wordLen = word.textUthmani.length
    if (wordLen == 0) return null

    var spannable: android.text.SpannableString? = null
    for (sp in ayah.tajweedSpans) {
        if (sp.end <= offset || sp.start >= endOffset) continue
        val resolved = tajweedEngine.resolveColor(sp.ruleCode, config) ?: continue
        val localStart = (sp.start - offset).coerceIn(0, wordLen)
        val localEnd = (sp.end - offset).coerceIn(0, wordLen)
        if (localStart < localEnd) {
            if (spannable == null) {
                spannable = android.text.SpannableString(word.textUthmani)
            }
            spannable.setSpan(
                android.text.style.ForegroundColorSpan(resolved.toArgb()),
                localStart,
                localEnd,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
    }
    return spannable
}

private fun findHitWord(boxes: List<WordHitBox>, x: Float, y: Float): MushafWord? {
    for (box in boxes) {
        if (box.rect.contains(x, y)) return box.word
    }
    // Nearest distance fallback (supports multiline zoomed blocks accurately)
    return boxes.minByOrNull { box ->
        val cx = (box.rect.left + box.rect.right) / 2f
        val cy = (box.rect.top + box.rect.bottom) / 2f
        val dx = cx - x
        val dy = cy - y
        dx * dx + dy * dy
    }?.word
}

private sealed interface ZoomedPageSegment {
    data class SurahHeader(val surahNumber: Int) : ZoomedPageSegment
    data object Basmallah : ZoomedPageSegment
    data class AyahWords(val words: List<MushafWord>) : ZoomedPageSegment
}

private fun buildZoomedPageSegments(lines: List<MushafFixedLine>): List<ZoomedPageSegment> {
    val result = mutableListOf<ZoomedPageSegment>()
    var buffer = mutableListOf<MushafWord>()
    for (line in lines) {
        when (line.type) {
            MushafLineType.SURAH_NAME -> {
                if (buffer.isNotEmpty()) {
                    result.add(ZoomedPageSegment.AyahWords(buffer))
                    buffer = mutableListOf()
                }
                result.add(ZoomedPageSegment.SurahHeader(line.surahNumber))
            }

            MushafLineType.BASMALLAH -> {
                if (buffer.isNotEmpty()) {
                    result.add(ZoomedPageSegment.AyahWords(buffer))
                    buffer = mutableListOf()
                }
                result.add(ZoomedPageSegment.Basmallah)
            }

            MushafLineType.AYAH -> {
                buffer.addAll(line.words)
            }
        }
    }
    if (buffer.isNotEmpty()) {
        result.add(ZoomedPageSegment.AyahWords(buffer))
    }
    return result
}

private data class ZoomedMeasuredWord(
    val word: MushafWord,
    val widthPx: Float,
    val fallbackSpannable: android.text.SpannableString?,
)

@Composable
private fun MushafZoomedAyahBlockCanvas(
    words: List<MushafWord>,
    availableWidthPx: Float,
    qcfTypeface: Typeface?,
    kfgqpcTypeface: Typeface,
    textSizePx: Float,
    isOpeningSpread: Boolean,
    baseTextColor: Color,
    highlightBgColor: Color,
    ayahsByKey: Map<Pair<Int, Int>, Ayah>,
    tajweedEngine: TajweedEngine,
    renderConfig: TajweedRenderConfig,
    highlightedAyahKey: Pair<Int, Int>?,
    focusedAyahKey: Pair<Int, Int>?,
    bookmarkedAyahKeys: Set<Pair<Int, Int>>,
    favoriteAyahKeys: Set<Pair<Int, Int>>,
    hifzMarkedAyahKeys: Set<Pair<Int, Int>>,
    onWordTapped: (MushafWord) -> Unit,
    onWordLongPressed: (MushafWord) -> Unit,
) {
    if (words.isEmpty()) return
    val density = LocalDensity.current
    val hitBoxes = remember(words) { mutableListOf<WordHitBox>() }
    val usingQcf = qcfTypeface != null
    val activeTypeface = qcfTypeface ?: kfgqpcTypeface
    val baseInkArgb = baseTextColor.toArgb()
    val highlightArgb = highlightBgColor.toArgb()
    val usableWidthPx = availableWidthPx.coerceAtLeast(1f)
    val naturalGapPx = if (usingQcf) textSizePx * 0.10f else textSizePx * 0.22f
    val rowHeightPx = textSizePx * 1.92f

    val measuredRows = remember(
        words,
        usingQcf,
        activeTypeface,
        textSizePx,
        usableWidthPx,
        renderConfig,
        baseInkArgb,
    ) {
        val probePaint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = activeTypeface
            textSize = textSizePx
            isSubpixelText = true
        }
        val measured = words.map { word ->
            val rawW = if (usingQcf) {
                probePaint.measureText(word.glyphCodeV2)
            } else if (word.isAyahEnd) {
                textSizePx * 1.08f
            } else {
                probePaint.measureText(word.textUthmani)
            }
            val spannable = if (!usingQcf && renderConfig.enabled && !word.isAyahEnd) {
                buildOfflineWordTajweedSpannable(word, ayahsByKey, tajweedEngine, renderConfig)
            } else {
                null
            }
            ZoomedMeasuredWord(
                word = word,
                widthPx = rawW.coerceAtLeast(1f),
                fallbackSpannable = spannable,
            )
        }

        val rows = mutableListOf<List<ZoomedMeasuredWord>>()
        var currentRow = mutableListOf<ZoomedMeasuredWord>()
        var currentWidth = 0f

        for (item in measured) {
            val cappedWidth = item.widthPx.coerceAtMost(usableWidthPx * 0.98f)
            val neededGap = if (currentRow.isEmpty()) 0f else naturalGapPx
            if (currentRow.isNotEmpty() && currentWidth + neededGap + cappedWidth > usableWidthPx) {
                rows.add(currentRow)
                currentRow = mutableListOf(item)
                currentWidth = cappedWidth
            } else {
                currentRow.add(item)
                currentWidth += neededGap + cappedWidth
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
            .height(totalHeightDp)
            .pointerInput(words) {
                detectTapGestures(
                    onTap = { tapOffset ->
                        val hit = findHitWord(hitBoxes, tapOffset.x, tapOffset.y)
                        if (hit != null) {
                            onWordTapped(hit)
                        } else {
                            onWordTapped(words.first())
                        }
                    },
                    onLongPress = { pressOffset ->
                        val hit = findHitWord(hitBoxes, pressOffset.x, pressOffset.y)
                            ?: words.firstOrNull()
                        if (hit != null) {
                            onWordLongPressed(hit)
                        }
                    },
                )
            }
            .testTag("mushaf_zoomed_ayah_block"),
    ) {
        val paint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = activeTypeface
            textSize = textSizePx
            color = baseInkArgb
            isSubpixelText = true
        }
        val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = highlightArgb
            style = Paint.Style.FILL
        }
        val focusBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (renderConfig.isDarkSurface) 0x5CFBBF24.toInt() else 0x52F59E0B.toInt()
            style = Paint.Style.FILL
        }
        val focusLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (renderConfig.isDarkSurface) 0xFFFFD166.toInt() else 0xFFE07A00.toInt()
            style = Paint.Style.FILL
        }
        val bookmarkBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (renderConfig.isDarkSurface) 0x4222A89A.toInt() else 0x3316876B.toInt()
            style = Paint.Style.FILL
        }
        val bookmarkLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (renderConfig.isDarkSurface) 0xCC4ADBC8.toInt() else 0xBF127359.toInt()
            style = Paint.Style.FILL
        }
        val favoriteBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (renderConfig.isDarkSurface) 0x40E8BF5A.toInt() else 0x36D49B24.toInt()
            style = Paint.Style.FILL
        }
        val favoriteLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (renderConfig.isDarkSurface) 0xCCE8C774.toInt() else 0xC4B88412.toInt()
            style = Paint.Style.FILL
        }

        hitBoxes.clear()

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            measuredRows.forEachIndexed { rowIdx, row ->
                val rowTop = rowIdx * rowHeightPx
                val rowBottom = rowTop + rowHeightPx
                val isLastRow = rowIdx == measuredRows.lastIndex

                val drawnWidths = FloatArray(row.size) { idx ->
                    val w = row[idx].widthPx
                    if (w > size.width && w > 0f) size.width * 0.98f else w
                }
                val sumWidths = drawnWidths.sum()
                val rawGap = if (!isOpeningSpread && !isLastRow && row.size > 1) {
                    (size.width - sumWidths) / (row.size - 1)
                } else {
                    naturalGapPx
                }
                val gap = if (rawGap in naturalGapPx..(textSizePx * 0.85f)) rawGap else naturalGapPx
                val rowTotalWidth = sumWidths + gap * (row.size - 1).coerceAtLeast(0)

                var cursorRightX = if (isOpeningSpread) {
                    ((size.width + rowTotalWidth) / 2f).coerceAtMost(size.width)
                } else if (!isLastRow && rawGap in naturalGapPx..(textSizePx * 0.85f)) {
                    size.width
                } else {
                    size.width
                }

                for (i in row.indices) {
                    val item = row[i]
                    val word = item.word
                    val wordScale = if (item.widthPx > size.width && item.widthPx > 0f) {
                        (size.width / item.widthPx) * 0.98f
                    } else {
                        1f
                    }
                    paint.textSize = textSizePx * wordScale
                    val drawnWidth = item.widthPx * wordScale
                    val leftX = (cursorRightX - drawnWidth).coerceAtLeast(0f)
                    val rightX = cursorRightX

                    hitBoxes.add(WordHitBox(rect = RectF(leftX, rowTop, rightX, rowBottom), word = word))

                    val wordKey = word.surahNumber to word.ayahNumber
                    val isReciting = highlightedAyahKey == wordKey
                    val isFocused = focusedAyahKey == wordKey
                    val isBookmarked = wordKey in bookmarkedAyahKeys
                    val isFavorite = wordKey in favoriteAyahKeys || wordKey in hifzMarkedAyahKeys

                    val bgRect = RectF(
                        leftX - 2.5f,
                        rowTop + rowHeightPx * 0.08f,
                        rightX + 2.5f,
                        rowTop + rowHeightPx * 0.92f,
                    )
                    if (isFocused) {
                        native.drawRoundRect(bgRect, 8f, 8f, focusBgPaint)
                        native.drawRoundRect(
                            RectF(leftX - 1.5f, rowTop + rowHeightPx * 0.88f, rightX + 1.5f, rowTop + rowHeightPx * 0.94f),
                            3f, 3f, focusLinePaint,
                        )
                        native.drawRoundRect(
                            RectF(leftX - 1.5f, rowTop + rowHeightPx * 0.06f, rightX + 1.5f, rowTop + rowHeightPx * 0.12f),
                            3f, 3f, focusLinePaint,
                        )
                    } else if (isReciting) {
                        native.drawRoundRect(bgRect, 8f, 8f, highlightPaint)
                    } else if (isBookmarked) {
                        native.drawRoundRect(bgRect, 8f, 8f, bookmarkBgPaint)
                        native.drawRoundRect(
                            RectF(leftX - 1f, rowTop + rowHeightPx * 0.88f, rightX + 1f, rowTop + rowHeightPx * 0.94f),
                            3f, 3f, bookmarkLinePaint,
                        )
                    } else if (isFavorite) {
                        native.drawRoundRect(bgRect, 8f, 8f, favoriteBgPaint)
                        native.drawRoundRect(
                            RectF(leftX - 1f, rowTop + rowHeightPx * 0.88f, rightX + 1f, rowTop + rowHeightPx * 0.94f),
                            3f, 3f, favoriteLinePaint,
                        )
                    }
                    if (isBookmarked && isFavorite && !isReciting && !isFocused) {
                        native.drawRoundRect(
                            RectF(leftX - 1f, rowTop + rowHeightPx * 0.06f, rightX + 1f, rowTop + rowHeightPx * 0.11f),
                            3f, 3f, favoriteLinePaint,
                        )
                    }

                    val fm = paint.fontMetrics
                    val baselineY = rowTop + (rowHeightPx - (fm.ascent + fm.descent)) / 2f

                    if (usingQcf) {
                        paint.color = baseInkArgb
                        native.drawText(word.glyphCodeV2, leftX, baselineY, paint)
                    } else if (word.isAyahEnd) {
                        drawOfflineAyahMedallion(
                            native = native,
                            centerX = (leftX + rightX) / 2f,
                            centerY = rowTop + rowHeightPx / 2f,
                            radius = min(drawnWidth, rowHeightPx) * 0.37f,
                            ayahNumber = word.ayahNumber,
                            isDark = renderConfig.isDarkSurface,
                            numberTypeface = kfgqpcTypeface,
                        )
                    } else {
                        val spannable = item.fallbackSpannable
                        if (spannable != null) {
                            paint.color = baseInkArgb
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
                            paint.color = baseInkArgb
                            native.drawText(word.textUthmani, leftX, baselineY, paint)
                        }
                    }

                    cursorRightX = leftX - gap
                }
            }
        }
    }
}
