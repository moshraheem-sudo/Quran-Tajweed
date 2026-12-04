package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.model.Surah
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.LocalMushafPalette

val QcfSurahNamesFontFamily = FontFamily(
    Font(R.font.qcf_surah_names, FontWeight.Normal),
)

private val ARABIC_JUZ_ORDINALS = arrayOf(
    "",
    "الأول", "الثاني", "الثالث", "الرابع", "الخامس",
    "السادس", "السابع", "الثامن", "التاسع", "العاشر",
    "الحادي عشر", "الثاني عشر", "الثالث عشر", "الرابع عشر", "الخامس عشر",
    "السادس عشر", "السابع عشر", "الثامن عشر", "التاسع عشر", "العشرون",
    "الحادي والعشرون", "الثاني والعشرون", "الثالث والعشرون", "الرابع والعشرون", "الخامس والعشرون",
    "السادس والعشرون", "السابع والعشرون", "الثامن والعشرون", "التاسع والعشرون", "الثلاثون",
)

fun formatJuzArabicOrdinal(juzNumber: Int): String {
    val ord = ARABIC_JUZ_ORDINALS.getOrElse(juzNumber) { TajweedEngine.toArabicDigits(juzNumber) }
    return "الجزء $ord"
}

fun formatHizbQuarterArabic(hizbQuarter: Int): String {
    val hizb = ((hizbQuarter - 1) / 4) + 1
    val q = ((hizbQuarter - 1) % 4) + 1
    val hArabic = TajweedEngine.toArabicDigits(hizb)
    return when (q) {
        1 -> "الحزب $hArabic"
        2 -> "ربع الحزب $hArabic"
        3 -> "نصف الحزب $hArabic"
        else -> "ثلاثة أرباع الحزب $hArabic"
    }
}

private val SURAH_DIACRITICS_REGEX = Regex("[\u064B-\u065F\u0670]")

fun cleanSurahHeaderLabel(surah: Surah): String {
    val noDiacritics = SURAH_DIACRITICS_REGEX.replace(surah.name, "")
        .replace('ٱ', 'ا')
        .replace("سورة ", "")
        .trim()
    return "سورة $noDiacritics"
}

/**
 * Top full-bleed emerald-green & antique-gold geometric mosaic frieze with delicate scalloped
 * golden fringe beneath — modeled closely on the reference Madinah Tajweed Mushaf.
 */
@Composable
fun MushafTopMosaicFrieze(
    modifier: Modifier = Modifier,
) {
    val palette = LocalMushafPalette.current
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
    ) {
        val bandH = 15.dp.toPx()
        val laceY = bandH
        val emerald = palette.ornamentPrimary
        val gold = palette.ornamentGold
        val innerCream = if (palette.isDark) Color(0xFF14211C) else Color(0xFFFFFDF5)

        // Base emerald band
        drawRect(color = emerald, topLeft = Offset.Zero, size = Size(size.width, bandH))
        // Top and bottom gold rule lines
        drawLine(gold, Offset(0f, 1.dp.toPx()), Offset(size.width, 1.dp.toPx()), strokeWidth = 1.2.dp.toPx())
        drawLine(gold, Offset(0f, bandH - 1.dp.toPx()), Offset(size.width, bandH - 1.dp.toPx()), strokeWidth = 1.4.dp.toPx())

        // Repeating gold interlocking diamonds across the emerald band
        val tileW = 14.dp.toPx()
        val count = (size.width / tileW).toInt() + 2
        val cy = bandH / 2f
        val halfH = bandH * 0.34f
        val halfW = tileW * 0.44f

        for (i in 0 until count) {
            val cx = i * tileW + tileW / 2f
            val diamond = Path().apply {
                moveTo(cx, cy - halfH)
                lineTo(cx + halfW, cy)
                lineTo(cx, cy + halfH)
                lineTo(cx - halfW, cy)
                close()
            }
            drawPath(diamond, color = gold, style = Stroke(width = 1.3.dp.toPx()))
            drawCircle(color = innerCream, radius = 2.dp.toPx(), center = Offset(cx, cy))
            drawCircle(color = gold, radius = 1.dp.toPx(), center = Offset(cx + tileW / 2f, cy))
        }

        // Scalloped golden arch lace hanging beneath the frieze
        val archW = 14.dp.toPx()
        val archCount = (size.width / archW).toInt() + 2
        val archH = 5.5.dp.toPx()
        for (i in 0 until archCount) {
            val startX = i * archW
            val archPath = Path().apply {
                moveTo(startX, laceY)
                quadraticTo(startX + archW / 2f, laceY + archH * 1.4f, startX + archW, laceY)
            }
            drawPath(archPath, color = gold.copy(alpha = 0.85f), style = Stroke(width = 1.dp.toPx()))
        }
    }
}

/**
 * Bottom full-bleed emerald-green & gold mosaic frieze (mirroring top) with a centered
 * octagonal ivory-and-gold page number medallion.
 */
@Composable
fun MushafBottomMosaicFrieze(
    pageNumber: Int,
    showOrnaments: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMushafPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (showOrnaments) 32.dp else 26.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (showOrnaments) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
            ) {
                val laceH = 6.dp.toPx()
                val bandTop = laceH
                val bandH = size.height - bandTop
                val emerald = palette.ornamentPrimary
                val gold = palette.ornamentGold
                val innerCream = if (palette.isDark) Color(0xFF14211C) else Color(0xFFFFFDF5)

                // Upward scalloped golden lace above bottom band
                val archW = 14.dp.toPx()
                val archCount = (size.width / archW).toInt() + 2
                for (i in 0 until archCount) {
                    val startX = i * archW
                    val archPath = Path().apply {
                        moveTo(startX, bandTop)
                        quadraticTo(startX + archW / 2f, bandTop - laceH * 1.3f, startX + archW, bandTop)
                    }
                    drawPath(archPath, color = gold.copy(alpha = 0.85f), style = Stroke(width = 1.dp.toPx()))
                }

                // Emerald mosaic band
                drawRect(color = emerald, topLeft = Offset(0f, bandTop), size = Size(size.width, bandH))
                drawLine(gold, Offset(0f, bandTop + 1.dp.toPx()), Offset(size.width, bandTop + 1.dp.toPx()), strokeWidth = 1.4.dp.toPx())
                drawLine(gold, Offset(0f, size.height - 1.dp.toPx()), Offset(size.width, size.height - 1.dp.toPx()), strokeWidth = 1.2.dp.toPx())

                val tileW = 14.dp.toPx()
                val count = (size.width / tileW).toInt() + 2
                val cy = bandTop + bandH / 2f
                val halfH = bandH * 0.34f
                val halfW = tileW * 0.44f
                for (i in 0 until count) {
                    val cx = i * tileW + tileW / 2f
                    val diamond = Path().apply {
                        moveTo(cx, cy - halfH)
                        lineTo(cx + halfW, cy)
                        lineTo(cx, cy + halfH)
                        lineTo(cx - halfW, cy)
                        close()
                    }
                    drawPath(diamond, color = gold, style = Stroke(width = 1.3.dp.toPx()))
                    drawCircle(color = innerCream, radius = 2.dp.toPx(), center = Offset(cx, cy))
                }
            }
        }

        // Centered octagonal ivory-and-gold page number medallion
        Box(
            modifier = Modifier
                .size(width = 52.dp, height = 28.dp)
                .padding(bottom = 1.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cut = 8.dp.toPx()
                val oct = Path().apply {
                    moveTo(cut, 0f)
                    lineTo(w - cut, 0f)
                    lineTo(w, cut)
                    lineTo(w, h - cut)
                    lineTo(w - cut, h)
                    lineTo(cut, h)
                    lineTo(0f, h - cut)
                    lineTo(0f, cut)
                    close()
                }
                drawPath(oct, color = palette.pageBackground)
                drawPath(oct, color = palette.ornamentGold, style = Stroke(width = 1.6.dp.toPx()))

                val inset = 2.5.dp.toPx()
                val innerCut = 6.dp.toPx()
                val innerOct = Path().apply {
                    moveTo(inset + innerCut, inset)
                    lineTo(w - inset - innerCut, inset)
                    lineTo(w - inset, inset + innerCut)
                    lineTo(w - inset, h - inset - innerCut)
                    lineTo(w - inset - innerCut, h - inset)
                    lineTo(inset + innerCut, h - inset)
                    lineTo(inset, h - inset - innerCut)
                    lineTo(inset, inset + innerCut)
                    close()
                }
                drawPath(innerOct, color = palette.ornamentPrimary.copy(alpha = 0.5f), style = Stroke(width = 0.7.dp.toPx()))
            }
            Text(
                text = TajweedEngine.toArabicDigits(pageNumber),
                fontFamily = CairoFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
            )
        }
    }
}

/**
 * 3-Column illuminated ivory-and-gold header bar matching the reference Mushaf:
 * Right: Surah Name | Center: Hizb Quarter (e.g. ثلاثة أرباع الحزب ٥) | Left: Juz Ordinal (e.g. الجزء الثالث)
 */
@Composable
fun MushafReferenceTopHeaderBar(
    surah: Surah,
    juzNumber: Int,
    hizbQuarter: Int,
    showOrnaments: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMushafPalette.current
    val surahLabel = remember(surah.number) { cleanSurahHeaderLabel(surah) }
    val hizbLabel = remember(hizbQuarter) { formatHizbQuarterArabic(hizbQuarter) }
    val juzLabel = remember(juzNumber) { formatJuzArabicOrdinal(juzNumber) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .height(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (showOrnaments) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = 10.dp.toPx()
                // Warm parchment-gold fill
                drawRoundRect(
                    color = palette.surahBannerBg,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(r, r),
                )
                // Fine gold outer frame
                drawRoundRect(
                    color = palette.ornamentGold,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 1.dp.toPx()),
                )
                // Two subtle vertical gold column dividers (3 equal sections)
                val x1 = size.width * 0.32f
                val x2 = size.width * 0.68f
                val padY = 4.dp.toPx()
                drawLine(palette.ornamentGold, Offset(x1, padY), Offset(x1, size.height - padY), strokeWidth = 0.9.dp.toPx())
                drawLine(palette.ornamentGold, Offset(x2, padY), Offset(x2, size.height - padY), strokeWidth = 0.9.dp.toPx())
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Right column in RTL: Surah name
            Text(
                text = surahLabel,
                fontFamily = AmiriFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(0.32f),
            )
            // Center column: Hizb quarter
            Text(
                text = hizbLabel,
                fontFamily = AmiriFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(0.36f),
            )
            // Left column in RTL: Juz ordinal
            Text(
                text = juzLabel,
                fontFamily = AmiriFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(0.32f),
            )
        }
    }
}

/**
 * Illuminated emerald-green & antique-gold Madinah Surah header cartouche occupying its exact
 * fixed line slot (e.g. Line 1 of Page 2 or Page 50).
 *
 * Layout (strict RTL):
 * - Right wing (اليمين): Surah revelation type ("مكية" / "مدنية")
 * - Center medallion (الوسط): Authentic calligraphic Surah name via bundled `qcf_surah_names.ttf`
 * - Left wing (اليسار): Complete Ayah count ("آياتها ٢٨٦")
 */
@Composable
fun IlluminatedSurahHeaderLine(
    surah: Surah,
    showOrnaments: Boolean,
    slotHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMushafPalette.current
    val paddedNum = remember(surah.number) { surah.number.toString().padStart(3, '0') }
    val revelationLabel = remember(surah.number) { surah.arabicRevelationType }
    val ayahCountLabel = remember(surah.number) {
        "آياتها ${TajweedEngine.toArabicDigits(surah.ayahCount)}"
    }

    val wingGreen = palette.surahBannerBorder
    val wingCardBg = palette.surahWingBg
    val gold = palette.ornamentGold
    val wingTextColor = palette.surahWingText
    val metaFontSp = (slotHeight.value * 0.29f).coerceIn(10.5f, 13.5f).sp
    val surahGlyphSp = (slotHeight.value * 0.66f).coerceIn(18f, 33f).sp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(slotHeight)
            .padding(horizontal = 6.dp, vertical = 1.dp)
            .semantics {
                contentDescription = "${surah.name}، $revelationLabel، $ayahCountLabel"
            }
            .testTag("surah_header_${surah.number}"),
        contentAlignment = Alignment.Center,
    ) {
        if (showOrnaments) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val outerR = 6.dp.toPx()
                val inset = 2.dp.toPx()
                val innerPad = 3.5.dp.toPx()
                val panelH = (h - innerPad * 2).coerceAtLeast(6f)

                // Soft illuminated parchment base
                drawRoundRect(
                    color = palette.surahBannerBg,
                    topLeft = Offset.Zero,
                    size = Size(w, h),
                    cornerRadius = CornerRadius(outerR, outerR),
                )
                // Outer theme-harmonized frame
                drawRoundRect(
                    color = wingGreen.copy(alpha = 0.78f),
                    topLeft = Offset.Zero,
                    size = Size(w, h),
                    cornerRadius = CornerRadius(outerR, outerR),
                    style = Stroke(width = 1.4.dp.toPx()),
                )
                // Inner antique-gold hairline border
                drawRoundRect(
                    color = gold,
                    topLeft = Offset(inset, inset),
                    size = Size(w - inset * 2, h - inset * 2),
                    cornerRadius = CornerRadius((outerR - 1.5.dp.toPx()).coerceAtLeast(2f), (outerR - 1.5.dp.toPx()).coerceAtLeast(2f)),
                    style = Stroke(width = 0.85.dp.toPx()),
                )

                // Symmetrical left & right metadata wing panels (27.5% each) harmonized with the page theme
                val wingW = (w - innerPad * 2) * 0.275f
                val wingR = 4.dp.toPx()
                val leftWingX = innerPad
                val rightWingX = w - innerPad - wingW

                for (wx in listOf(leftWingX, rightWingX)) {
                    drawRoundRect(
                        color = wingCardBg,
                        topLeft = Offset(wx, innerPad),
                        size = Size(wingW, panelH),
                        cornerRadius = CornerRadius(wingR, wingR),
                    )
                    // Crisp inner gold border inside each metadata panel
                    val subInset = 1.8.dp.toPx()
                    drawRoundRect(
                        color = gold.copy(alpha = 0.82f),
                        topLeft = Offset(wx + subInset, innerPad + subInset),
                        size = Size((wingW - subInset * 2).coerceAtLeast(2f), (panelH - subInset * 2).coerceAtLeast(2f)),
                        cornerRadius = CornerRadius((wingR - 1.dp.toPx()).coerceAtLeast(1.5f), (wingR - 1.dp.toPx()).coerceAtLeast(1.5f)),
                        style = Stroke(width = 0.8.dp.toPx()),
                    )
                }

                // Scalloped central ivory cartouche framing the calligraphic Surah name
                val cartGap = 4.dp.toPx()
                val cartLeft = leftWingX + wingW + cartGap
                val cartRight = rightWingX - cartGap
                if (cartRight > cartLeft) {
                    val cartRectW = cartRight - cartLeft
                    val cartRadius = (panelH * 0.46f).coerceAtMost(cartRectW * 0.22f)
                    drawRoundRect(
                        color = palette.pageBackground,
                        topLeft = Offset(cartLeft, innerPad),
                        size = Size(cartRectW, panelH),
                        cornerRadius = CornerRadius(cartRadius, cartRadius),
                    )
                    drawRoundRect(
                        color = gold,
                        topLeft = Offset(cartLeft, innerPad),
                        size = Size(cartRectW, panelH),
                        cornerRadius = CornerRadius(cartRadius, cartRadius),
                        style = Stroke(width = 1.25.dp.toPx()),
                    )
                    // Subtle inner gold accent line
                    val innerCartPad = 2.dp.toPx()
                    drawRoundRect(
                        color = wingGreen.copy(alpha = 0.28f),
                        topLeft = Offset(cartLeft + innerCartPad, innerPad + innerCartPad),
                        size = Size((cartRectW - innerCartPad * 2).coerceAtLeast(2f), (panelH - innerCartPad * 2).coerceAtLeast(2f)),
                        cornerRadius = CornerRadius((cartRadius - 1.dp.toPx()).coerceAtLeast(2f), (cartRadius - 1.dp.toPx()).coerceAtLeast(2f)),
                        style = Stroke(width = 0.65.dp.toPx()),
                    )

                    // Small antique-gold diamond clasps connecting the wings to the center cartouche
                    val claspR = 2.3.dp.toPx()
                    val cy = h / 2f
                    for (cx in listOf(cartLeft - cartGap * 0.5f, cartRight + cartGap * 0.5f)) {
                        val diamond = Path().apply {
                            moveTo(cx, cy - claspR)
                            lineTo(cx + claspR, cy)
                            lineTo(cx, cy + claspR)
                            lineTo(cx - claspR, cy)
                            close()
                        }
                        drawPath(diamond, color = gold)
                    }
                }
            }
        } else {
            // Clean minimalist hairline frame when ornaments are disabled
            Canvas(modifier = Modifier.fillMaxSize()) {
                val yTop = 1.dp.toPx()
                val yBot = size.height - 1.dp.toPx()
                drawLine(gold.copy(alpha = 0.55f), Offset(0f, yTop), Offset(size.width, yTop), strokeWidth = 0.8.dp.toPx())
                drawLine(gold.copy(alpha = 0.55f), Offset(0f, yBot), Offset(size.width, yBot), strokeWidth = 0.8.dp.toPx())
            }
        }

        // Strict RTL 3-column metadata & calligraphic Surah title layout:
        // Right (Start) = مكية / مدنية  |  Center = Surah Name  |  Left (End) = آياتها ٢٨٦
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Right Wing (اليمين): Revelation Type (مكية / مدنية)
                Box(
                    modifier = Modifier
                        .weight(0.275f)
                        .fillMaxHeight()
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = revelationLabel,
                        fontFamily = AmiriFontFamily,
                        fontSize = metaFontSp,
                        fontWeight = FontWeight.Bold,
                        color = if (showOrnaments) wingTextColor else palette.textSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Center Medallion (الوسط): Calligraphic Surah Name via bundled qcf_surah_names.ttf
                Box(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = paddedNum,
                                fontFamily = QcfSurahNamesFontFamily,
                                fontSize = surahGlyphSp,
                                color = palette.surahBannerText,
                                maxLines = 1,
                            )
                            Text(
                                text = "surah",
                                fontFamily = QcfSurahNamesFontFamily,
                                fontSize = surahGlyphSp,
                                color = palette.surahBannerText,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Left Wing (اليسار): Full Ayah Count (آياتها ٢٨٦)
                Box(
                    modifier = Modifier
                        .weight(0.275f)
                        .fillMaxHeight()
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = ayahCountLabel,
                        fontFamily = AmiriFontFamily,
                        fontSize = metaFontSp,
                        fontWeight = FontWeight.Bold,
                        color = if (showOrnaments) wingTextColor else palette.textSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Sweeping authentic calligraphic Basmalah VectorDrawable occupying its exact fixed line slot
 * (e.g. Line 2 of Page 50) — zero generic font distortion.
 */
@Composable
fun CalligraphicBasmalahLine(
    slotHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMushafPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(slotHeight)
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_bismillah_calligraphy),
            contentDescription = "بسم الله الرحمن الرحيم",
            colorFilter = ColorFilter.tint(palette.textPrimary),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxHeight(0.84f)
                .fillMaxWidth(0.68f),
        )
    }
}

/**
 * Full Madinah Mushaf page chrome matching the reference image:
 * Top mosaic frieze + 3-column header bar + open minimal-margin body + bottom mosaic frieze & page badge.
 */
@Composable
fun MushafReferencePageScaffold(
    surah: Surah,
    pageNumber: Int,
    juzNumber: Int,
    hizbQuarter: Int,
    showOrnaments: Boolean,
    modifier: Modifier = Modifier,
    expandToContent: Boolean = false,
    body: @Composable () -> Unit,
) {
    val palette = LocalMushafPalette.current
    Column(
        modifier = (if (expandToContent) modifier.fillMaxWidth() else modifier.fillMaxSize())
            .background(palette.pageBackground),
    ) {
        if (showOrnaments) {
            MushafTopMosaicFrieze()
        }
        MushafReferenceTopHeaderBar(
            surah = surah,
            juzNumber = juzNumber,
            hizbQuarter = hizbQuarter,
            showOrnaments = showOrnaments,
        )
        Box(
            modifier = if (expandToContent) {
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            } else {
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
            },
        ) {
            body()
        }
        MushafBottomMosaicFrieze(
            pageNumber = pageNumber,
            showOrnaments = showOrnaments,
        )
    }
}
