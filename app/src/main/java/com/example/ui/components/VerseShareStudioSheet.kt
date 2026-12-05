package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.Paint
import android.graphics.Typeface
import android.text.SpannableString
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.LaunchedEffect
import com.example.qurancore.fonts.QcfFontManager
import com.example.qurancore.fonts.QcfPaletteVariant
import com.example.qurancore.model.MushafFixedPage
import com.example.qurancore.model.MushafWord
import com.example.qurancore.renderer.buildOfflineWordTajweedSpannable
import com.example.qurancore.renderer.drawOfflineAyahMedallion
import kotlin.math.min
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.engine.TajweedRenderConfig
import com.example.qurancore.model.Ayah
import com.example.qurancore.model.CardAspectRatioOption
import com.example.qurancore.model.Surah
import com.example.qurancore.model.VerseCardShareConfig
import com.example.qurancore.model.VerseCardTheme
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.KfgqpcUthmanicFontFamily

/**
 * Interactive Luxury Verse Share Studio modeled 1:1 after Noor Al-Atra's QuranVerseShareSheet.
 * - Single cohesive full-canvas card whose background, outer border, inner gilded frame, corner
 *   filigree ornaments, and centered content all scale uniformly to any chosen aspect ratio
 *   (Auto, 9:16, 4:5, 1:1, 3:4, 16:9) with zero mismatched nested boxes.
 * - Supports 8 luxury themes, Basmala & Sadaqallah toggles, Tajweed colors toggle, font size slider,
 *   high-res PNG export, and real MP3 audio file sharing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerseShareStudioSheet(
    ayah: Ayah,
    surah: Surah,
    tajweedEngine: TajweedEngine,
    baseRenderConfig: TajweedRenderConfig,
    getFixedPage: ((Int) -> MushafFixedPage)? = null,
    qcfFontManager: QcfFontManager? = null,
    qcfFontRevision: Int = 0,
    ayahsByKey: Map<Pair<Int, Int>, Ayah> = emptyMap(),
    onShareImage: (VerseCardShareConfig) -> Unit,
    onShareAudio: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var config by remember { mutableStateOf(VerseCardShareConfig()) }

    val previewConfig = remember(
        baseRenderConfig,
        config.showTajweedColors,
        config.theme.isDark,
        config.theme.textColor,
    ) {
        baseRenderConfig.copy(
            enabled = config.showTajweedColors,
            baseTextColor = config.theme.textColor,
            isDarkSurface = config.theme.isDark,
        )
    }
    val styledPreview = remember(ayah.globalId, previewConfig) {
        tajweedEngine.buildStyledAyahText(ayah, previewConfig)
    }

    val mushafTokens = remember(ayah.surahNumber, ayah.ayahNumber, ayah.page, getFixedPage) {
        if (getFixedPage != null) {
            collectMushafAyahTokens(
                surahNumber = ayah.surahNumber,
                ayahNumber = ayah.ayahNumber,
                startPage = ayah.page,
                getFixedPage = getFixedPage,
            )
        } else {
            emptyList()
        }
    }

    val paletteVariant = remember(config.showTajweedColors, config.theme.isDark) {
        when {
            config.showTajweedColors && config.theme.isDark -> QcfPaletteVariant.DARK_TAJWEED
            config.showTajweedColors && !config.theme.isDark -> QcfPaletteVariant.PAPER_TAJWEED
            !config.showTajweedColors && config.theme.isDark -> QcfPaletteVariant.DARK_CLASSIC
            else -> QcfPaletteVariant.PAPER_CLASSIC
        }
    }

    val involvedPages = remember(mushafTokens) { mushafTokens.map { it.pageNumber }.distinct() }
    var typefacesByPage by remember(involvedPages, paletteVariant, qcfFontRevision) {
        mutableStateOf(
            involvedPages.associateWith { p ->
                qcfFontManager?.getCachedQcfTypeface(p, paletteVariant)
            },
        )
    }
    LaunchedEffect(involvedPages, paletteVariant, qcfFontRevision, qcfFontManager) {
        if (qcfFontManager == null || involvedPages.isEmpty()) return@LaunchedEffect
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "شارك الآية كصورة وصوت",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                ) {
                    Text(
                        text = "${config.aspectRatio.label} • ${config.aspectRatio.subLabel}",
                        fontFamily = CairoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
            }

            // Unified Single-Canvas Luxury Card Preview (matches exported PNG 1:1)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                val fixedRatio = config.aspectRatio.ratio
                val maxPreviewHeight = 360.dp
                val availableWidth = maxWidth

                val (cardModifier, previewScale) = if (fixedRatio != null && fixedRatio > 0f) {
                    val widthFromHeight = maxPreviewHeight * fixedRatio
                    val finalW = if (widthFromHeight <= availableWidth) widthFromHeight else availableWidth
                    val finalH = finalW / fixedRatio
                    val scale = (finalW / 340.dp).coerceIn(0.60f, 1.05f)
                    Modifier.size(width = finalW, height = finalH) to scale
                } else {
                    Modifier.fillMaxWidth() to 1.0f
                }

                // Auto-adjust preview font size gracefully for long ayahs inside compact fixed ratios
                val charCount = ayah.uthmaniText.length
                val lengthFactor = when {
                    fixedRatio == null -> 1f
                    fixedRatio > 1.3f && charCount > 120 -> 0.68f
                    fixedRatio > 1.3f && charCount > 65 -> 0.80f
                    charCount > 240 -> 0.70f
                    charCount > 140 -> 0.82f
                    else -> 1f
                }
                val effectiveAyahSp = (config.fontSizeSp * previewScale * lengthFactor).coerceIn(11f, 30f)
                val effectiveTitleSp = (13f * previewScale).coerceIn(9.5f, 14f)
                val effectiveBasmalaSp = (15.5f * previewScale).coerceIn(10.5f, 17f)
                val effectiveSadaqaSp = (12.5f * previewScale).coerceIn(9f, 14f)
                val effectiveFooterSp = (10f * previewScale).coerceIn(8f, 11f)
                val innerInset = (14.dp * previewScale).coerceAtLeast(10.dp)
                val isWide = fixedRatio != null && fixedRatio > 1.3f

                Box(
                    modifier = cardModifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.verticalGradient(listOf(config.theme.bgTop, config.theme.bgBottom))
                        )
                        .testTag("verse_studio_preview_card"),
                ) {
                    // Unified Canvas: Radial Sanctuary Glow + Outer Border + Inner Gilded Frame + Corner Filigree
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height

                        // Soft center radial illumination
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    config.theme.goldColor.copy(alpha = if (config.theme.isDark) 0.10f else 0.08f),
                                    Color.Transparent,
                                ),
                                center = Offset(w / 2f, h / 2f),
                                radius = maxOf(w, h) * 0.55f,
                            ),
                            radius = maxOf(w, h) * 0.55f,
                            center = Offset(w / 2f, h / 2f),
                        )

                        // Outer architectural border hugging card perimeter
                        val outerPad = 5.dp.toPx()
                        drawRoundRect(
                            color = config.theme.borderColor,
                            topLeft = Offset(outerPad, outerPad),
                            size = Size(w - outerPad * 2f, h - outerPad * 2f),
                            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                            style = Stroke(width = 1.6.dp.toPx()),
                        )

                        // Inner gilded hairline frame uniformly inset from ALL 4 edges
                        val innerPad = 10.dp.toPx()
                        drawRoundRect(
                            color = config.theme.goldColor.copy(alpha = 0.78f),
                            topLeft = Offset(innerPad, innerPad),
                            size = Size(w - innerPad * 2f, h - innerPad * 2f),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                            style = Stroke(width = 1.1.dp.toPx()),
                        )

                        // Corner golden medallions & subtle corner arcs
                        val dotR = 2.6.dp.toPx()
                        val cornerPts = listOf(
                            Offset(innerPad, innerPad),
                            Offset(w - innerPad, innerPad),
                            Offset(innerPad, h - innerPad),
                            Offset(w - innerPad, h - innerPad),
                        )
                        cornerPts.forEach { pt ->
                            drawCircle(color = config.theme.goldColor, radius = dotR, center = pt)
                        }
                    }

                    // Cohesive content filling the ENTIRE card uniformly
                    val contentModifier = if (fixedRatio != null) {
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = innerInset + 8.dp, vertical = innerInset + 6.dp)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 22.dp)
                    }

                    Column(
                        modifier = contentModifier,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = if (fixedRatio != null) Arrangement.SpaceBetween else Arrangement.Center,
                    ) {
                        // Top Header + Ornamental Flanking Lines + Optional Basmala
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(0.9f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(1.dp)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color.Transparent, config.theme.goldColor.copy(alpha = 0.7f))
                                            )
                                        ),
                                )
                                Text(
                                    text = "${surah.name} • الآية ${TajweedEngine.toArabicDigits(ayah.ayahNumber)}",
                                    fontFamily = CairoFontFamily,
                                    fontSize = effectiveTitleSp.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = config.theme.titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(1.dp)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(config.theme.goldColor.copy(alpha = 0.7f), Color.Transparent)
                                            )
                                        ),
                                )
                            }

                            if (config.showBasmala && surah.number != 9) {
                                Spacer(modifier = Modifier.height(if (isWide) 3.dp else 6.dp))
                                Text(
                                    text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                    fontFamily = AmiriFontFamily,
                                    fontSize = effectiveBasmalaSp.sp,
                                    color = config.theme.basmalaColor,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                )
                            }
                        }

                        // Middle Centered Quranic Verse (exact Mushaf script & verse numbering matching MushafReaderScreen)
                        Box(
                            modifier = if (fixedRatio != null) {
                                Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(vertical = if (isWide) 2.dp else 6.dp)
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (mushafTokens.isNotEmpty() && qcfFontManager != null) {
                                ShareStudioMushafAyahCanvas(
                                    tokens = mushafTokens,
                                    typefacesByPage = typefacesByPage,
                                    kfgqpcTypeface = remember(qcfFontManager) {
                                        qcfFontManager.getKfgqpcUthmanicTypeface()
                                    },
                                    desiredFontSizeSp = effectiveAyahSp * 1.12f,
                                    constrainToMaxHeight = fixedRatio != null,
                                    textColor = config.theme.textColor,
                                    isDarkTheme = config.theme.isDark,
                                    ayahsByKey = ayahsByKey,
                                    tajweedEngine = tajweedEngine,
                                    renderConfig = previewConfig,
                                )
                            } else {
                                UthmaniAyahWithMedallion(
                                    ayahText = ayah.uthmaniText,
                                    ayahNumber = ayah.ayahNumber,
                                    styledAyahText = styledPreview,
                                    hasSajda = ayah.hasSajda,
                                    fontSize = effectiveAyahSp.sp,
                                    lineHeight = (effectiveAyahSp * (if (isWide) 1.55f else 1.72f)).sp,
                                    textColor = config.theme.textColor,
                                    medallionTint = config.theme.goldColor,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        // Bottom Optional Sadaqallah + صوت القرءان Footer
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (config.showSadaqallah) {
                                Text(
                                    text = "صَدَقَ اللَّهُ العَلِيُّ العَظِيمُ",
                                    fontFamily = AmiriFontFamily,
                                    fontSize = effectiveSadaqaSp.sp,
                                    color = config.theme.basmalaColor,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                )
                                Spacer(modifier = Modifier.height(if (isWide) 2.dp else 4.dp))
                            }
                            Text(
                                text = "صوت القرآن • الجزء ${TajweedEngine.toArabicDigits(ayah.juz)} • صفحة ${TajweedEngine.toArabicDigits(ayah.page)}",
                                fontFamily = CairoFontFamily,
                                fontSize = effectiveFooterSp.sp,
                                color = config.theme.footerColor,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 8 Luxury Themes Selector
            Text(
                text = "اختر نمط ولون البطاقة (${config.theme.arabicName}):",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                VerseCardTheme.ALL_THEMES.forEach { t ->
                    val selected = t.id == config.theme.id
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(t.bgTop, t.bgBottom)))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) t.goldColor else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape,
                            )
                            .clickable { config = config.copy(theme = t) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = t.arabicName,
                                tint = t.goldColor,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // 6 Aspect Ratios Selector
            Text(
                text = "نسبة أبعاد الصورة (منشور / ستوري):",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CardAspectRatioOption.ALL_OPTIONS.forEach { opt ->
                    FilterChip(
                        selected = opt.id == config.aspectRatio.id,
                        onClick = { config = config.copy(aspectRatio = opt) },
                        label = { Text("${opt.label} (${opt.subLabel})", fontSize = 12.sp) },
                    )
                }
            }

            // Font size slider
            Column {
                Text(
                    text = "حجم نص الآية: ${config.fontSizeSp.toInt()}",
                    style = MaterialTheme.typography.labelMedium,
                )
                Slider(
                    value = config.fontSizeSp,
                    onValueChange = { config = config.copy(fontSizeSp = it) },
                    valueRange = 16f..30f,
                )
            }

            // Switches
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                    StudioToggleRow("إظهار البسملة أعلى الصورة", config.showBasmala) {
                        config = config.copy(showBasmala = it)
                    }
                    StudioToggleRow("إضافة صدق الله العلي العظيم", config.showSadaqallah) {
                        config = config.copy(showSadaqallah = it)
                    }
                    StudioToggleRow("إظهار ألوان أحكام التجويد", config.showTajweedColors) {
                        config = config.copy(showTajweedColors = it)
                    }
                }
            }

            // Share Image & Share Audio Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        onShareImage(config)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("verse_studio_share_image_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("مشاركة الصورة", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        onShareAudio()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("verse_studio_share_audio_btn"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("مشاركة صوت", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StudioToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private data class StudioMeasuredToken(
    val word: MushafWord,
    val qcfTypeface: Typeface?,
    val widthPx: Float,
    val gapAfterPx: Float,
    val fallbackSpannable: SpannableString?,
)

@Composable
private fun ShareStudioMushafAyahCanvas(
    tokens: List<MushafAyahWordToken>,
    typefacesByPage: Map<Int, Typeface?>,
    kfgqpcTypeface: Typeface,
    desiredFontSizeSp: Float,
    constrainToMaxHeight: Boolean,
    textColor: Color,
    isDarkTheme: Boolean,
    ayahsByKey: Map<Pair<Int, Int>, Ayah>,
    tajweedEngine: TajweedEngine,
    renderConfig: TajweedRenderConfig,
) {
    val density = LocalDensity.current
    val baseInkArgb = textColor.toArgb()

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val usableWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val maxHeightPx = if (constrainToMaxHeight && constraints.hasBoundedHeight) {
            with(density) { maxHeight.toPx() }.coerceAtLeast(40f)
        } else {
            Float.MAX_VALUE
        }
        val desiredPx = with(density) { desiredFontSizeSp.sp.toPx() }.coerceAtLeast(18f)
        val minPx = with(density) { 11.sp.toPx() }.coerceAtLeast(14f)

        val layoutResult = remember(
            tokens,
            typefacesByPage,
            usableWidthPx,
            maxHeightPx,
            desiredPx,
            renderConfig,
            baseInkArgb,
        ) {
            var currentPx = desiredPx
            var finalRows: List<List<StudioMeasuredToken>> = emptyList()
            var finalRowHeight = currentPx * 1.78f

            while (true) {
                val measurePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = currentPx
                    isSubpixelText = true
                }
                val measured = tokens.map { token ->
                    val qcfTf = typefacesByPage[token.pageNumber]
                    val usingQcf = qcfTf != null
                    measurePaint.typeface = qcfTf ?: kfgqpcTypeface
                    val wPx = if (usingQcf) {
                        measurePaint.measureText(token.word.glyphCodeV2)
                    } else if (token.word.isAyahEnd) {
                        currentPx * 1.10f
                    } else {
                        measurePaint.measureText(token.word.textUthmani)
                    }
                    val gapAfter = if (usingQcf) currentPx * 0.10f else currentPx * 0.22f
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
                    StudioMeasuredToken(
                        word = token.word,
                        qcfTypeface = qcfTf,
                        widthPx = wPx.coerceAtLeast(1f),
                        gapAfterPx = gapAfter,
                        fallbackSpannable = spannable,
                    )
                }

                val rows = mutableListOf<List<StudioMeasuredToken>>()
                var currentRow = mutableListOf<StudioMeasuredToken>()
                var currentRowWidth = 0f
                for (item in measured) {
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
                if (currentRow.isNotEmpty()) rows.add(currentRow)

                val rowH = currentPx * 1.78f
                finalRows = rows
                finalRowHeight = rowH
                if (rows.size * rowH <= maxHeightPx || currentPx <= minPx) {
                    break
                }
                currentPx = (currentPx - 1.5f).coerceAtLeast(minPx)
            }
            Triple(finalRows, currentPx, finalRowHeight)
        }

        val (rows, chosenTextSizePx, rowHeightPx) = layoutResult
        val totalHeightDp = with(density) { (rows.size * rowHeightPx).toDp() }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeightDp),
        ) {
            val paint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = chosenTextSizePx
                color = baseInkArgb
                isSubpixelText = true
            }

            rows.forEachIndexed { rowIndex, row ->
                val rowTop = rowIndex * rowHeightPx
                val rowCenterY = rowTop + rowHeightPx / 2f
                val rowWidth = row.indices.sumOf { idx ->
                    val w = min(row[idx].widthPx, size.width * 0.98f).toDouble()
                    val g = if (idx < row.lastIndex) row[idx].gapAfterPx.toDouble() else 0.0
                    w + g
                }.toFloat()
                // Horizontally centered RTL line (word 0 at right edge, advancing left)
                var cursorRightX = ((size.width + rowWidth) / 2f).coerceAtMost(size.width)

                for (item in row) {
                    val usingQcf = item.qcfTypeface != null
                    paint.typeface = item.qcfTypeface ?: kfgqpcTypeface
                    val wordScale = if (item.widthPx > size.width && item.widthPx > 0f) {
                        (size.width / item.widthPx) * 0.98f
                    } else {
                        1f
                    }
                    paint.textSize = chosenTextSizePx * wordScale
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
                                isDark = isDarkTheme,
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
