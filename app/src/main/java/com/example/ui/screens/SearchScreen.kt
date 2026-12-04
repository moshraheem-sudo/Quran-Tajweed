package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.engine.TajweedRenderConfig
import com.example.qurancore.fonts.QcfFontManager
import com.example.qurancore.model.Ayah
import com.example.qurancore.model.MushafFixedPage
import com.example.qurancore.model.SearchResponse
import com.example.ui.components.MushafExactAyahView
import com.example.ui.components.SkyGradientBadgePill
import com.example.ui.components.SkyPearlSearchField
import com.example.ui.components.SkySanctuaryPageScaffoldBox
import com.example.ui.components.SkySanctuarySectionHeader
import com.example.ui.components.SkySanctuaryTokens
import com.example.ui.components.SkySapphireHeroCard
import com.example.ui.components.SkySectionLabelRow
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    query: String,
    response: SearchResponse,
    isSearching: Boolean,
    ayahsByKey: Map<Pair<Int, Int>, Ayah> = emptyMap(),
    tajweedEngine: TajweedEngine? = null,
    renderConfig: TajweedRenderConfig? = null,
    getFixedPage: ((Int) -> MushafFixedPage)? = null,
    qcfFontManager: QcfFontManager? = null,
    qcfFontRevision: Int = 0,
    onQueryChange: (String) -> Unit,
    onNavigateToPage: (Int) -> Unit,
    onNavigateToAyah: (page: Int, surah: Int, ayah: Int) -> Unit = { page, _, _ -> onNavigateToPage(page) },
    onBack: () -> Unit,
) {
    val quickSamples = listOf("آل عمران", "الحمد لله", "الله لا اله الا هو", "الرحمن", "50", "يس")
    val totalResults = (if (response.directPageMatch != null) 1 else 0) +
        response.matchingSurahs.size +
        response.matchingAyahs.size

    Scaffold(
        containerColor = SkySanctuaryTokens.PageContainerBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        SkySanctuaryPageScaffoldBox(
            modifier = Modifier.padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item(key = "search_sky_header") {
                    SkySanctuarySectionHeader(
                        title = "البحث القرآني",
                        subtitle = "فوري دون إنترنت • بالكلمات والآيات",
                        onBack = onBack,
                        backTestTag = "search_back_btn",
                    )
                }

                // Sapphire Search Banner matching Downloads Center audio/mushaf banners
                item(key = "search_hero_banner") {
                    SkySapphireHeroCard(cornerRadius = 22.dp, shadowElevation = 6.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = SkySanctuaryTokens.GoldHighlight,
                                    modifier = Modifier.size(23.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "بحث محلي شامل في القرآن الكريم",
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = Color.White,
                                )
                                Text(
                                    text = "بالتشكيل أو بدونه • بالكلمة أو اسم السورة أو رقم الصفحة (١-٦٠٤)",
                                    fontFamily = CairoFontFamily,
                                    fontSize = 11.5.sp,
                                    color = Color.White.copy(alpha = 0.90f),
                                )
                            }
                            if (query.isNotBlank()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = SkySanctuaryTokens.HeroPillBg,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, SkySanctuaryTokens.HeroPillBorder),
                                ) {
                                    Text(
                                        text = "${TajweedEngine.toArabicDigits(totalResults)} نتيجة",
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        color = SkySanctuaryTokens.HeroPillText,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Frosted Pearl Search Field
                item(key = "search_input_box") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        SkyPearlSearchField(
                            value = query,
                            onValueChange = onQueryChange,
                            placeholder = "ابحث بكلمة، آية، اسم سورة، أو رقم صفحة (١-٦٠٤)...",
                            testTagName = "search_input_field",
                        )
                        if (isSearching) {
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = SkySanctuaryTokens.SapphireAccent,
                                trackColor = SkySanctuaryTokens.IcyBadgeBg,
                            )
                        }
                    }
                }

                if (query.isBlank()) {
                    item(key = "search_suggestions_card") {
                        Surface(
                            modifier = Modifier
                                .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(22.dp),
                            color = SkySanctuaryTokens.PearlCardBg,
                            border = BorderStroke(1.dp, SkySanctuaryTokens.PearlCardBorder),
                            shadowElevation = 4.dp,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(SkySanctuaryTokens.IcyBadgeBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = SkySanctuaryTokens.SapphireDeepAccent,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "اقتراحات بحث سريعة",
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = SkySanctuaryTokens.InkPrimary,
                                        )
                                        Text(
                                            text = "اضغط على أي عبارة للتجربة الفورية دون اتصال",
                                            fontFamily = CairoFontFamily,
                                            fontSize = 11.5.sp,
                                            color = SkySanctuaryTokens.InkSubtitle,
                                        )
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    quickSamples.forEach { sample ->
                                        Surface(
                                            onClick = { onQueryChange(sample) },
                                            shape = RoundedCornerShape(18.dp),
                                            color = Color.Transparent,
                                            border = BorderStroke(1.dp, SkySanctuaryTokens.SkyPillBorder),
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            colors = SkySanctuaryTokens.SkyPillGradient,
                                                        ),
                                                    )
                                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                            ) {
                                                Text(
                                                    text = sample,
                                                    fontFamily = CairoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.5.sp,
                                                    color = SkySanctuaryTokens.InkPrimary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Direct Page match
                    response.directPageMatch?.let { pageNum ->
                        item(key = "page_$pageNum") {
                            SkySapphireHeroCard(
                                cornerRadius = 20.dp,
                                shadowElevation = 5.dp,
                                modifier = Modifier.testTag("search_page_result_$pageNum"),
                            ) {
                                Surface(
                                    onClick = { onNavigateToPage(pageNum) },
                                    color = Color.Transparent,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.20f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                                contentDescription = null,
                                                tint = SkySanctuaryTokens.GoldHighlight,
                                                modifier = Modifier.size(21.dp),
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = "الانتقال مباشرة إلى صفحة ${TajweedEngine.toArabicDigits(pageNum)}",
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                            color = Color.White,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.ChevronLeft,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Matching Surahs
                    if (response.matchingSurahs.isNotEmpty()) {
                        item(key = "surahs_header") {
                            SkySectionLabelRow(
                                title = "السور المطابقة",
                                badgeText = "${TajweedEngine.toArabicDigits(response.matchingSurahs.size)} سورة",
                            )
                        }
                        items(response.matchingSurahs, key = { "surah_${it.number}" }) { surah ->
                            Surface(
                                onClick = { onNavigateToPage(surah.startPage) },
                                modifier = Modifier
                                    .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .testTag("search_surah_result_${surah.number}"),
                                shape = RoundedCornerShape(18.dp),
                                color = SkySanctuaryTokens.PearlCardBg,
                                border = BorderStroke(1.dp, SkySanctuaryTokens.PearlCardBorder),
                                shadowElevation = 3.dp,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(SkySanctuaryTokens.IcyBadgeBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = TajweedEngine.toArabicDigits(surah.number),
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = SkySanctuaryTokens.InkPrimary,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = surah.name,
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SkySanctuaryTokens.InkPrimary,
                                        )
                                        Text(
                                            text = "${surah.arabicRevelationType} • ${TajweedEngine.toArabicDigits(surah.ayahCount)} آية",
                                            fontFamily = CairoFontFamily,
                                            fontSize = 11.5.sp,
                                            color = SkySanctuaryTokens.SapphireAccent,
                                        )
                                    }
                                    SkyGradientBadgePill(
                                        text = "ص ${TajweedEngine.toArabicDigits(surah.startPage)}",
                                    )
                                }
                            }
                        }
                    }

                    // Matching Ayahs
                    if (response.matchingAyahs.isNotEmpty()) {
                        item(key = "ayahs_header") {
                            SkySectionLabelRow(
                                title = "الآيات المطابقة",
                                badgeText = "${TajweedEngine.toArabicDigits(response.matchingAyahs.size)} آية",
                            )
                        }
                        items(response.matchingAyahs, key = { "ayah_${it.ayah.globalId}" }) { item ->
                            Surface(
                                onClick = {
                                    onNavigateToAyah(
                                        item.ayah.page,
                                        item.ayah.surahNumber,
                                        item.ayah.ayahNumber,
                                    )
                                },
                                modifier = Modifier
                                    .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .testTag("search_ayah_result_${item.ayah.globalId}"),
                                shape = RoundedCornerShape(18.dp),
                                color = SkySanctuaryTokens.PearlCardBg,
                                border = BorderStroke(1.dp, SkySanctuaryTokens.PearlCardBorder),
                                shadowElevation = 3.dp,
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${item.surah.name} • آية ${TajweedEngine.toArabicDigits(item.ayah.ayahNumber)}",
                                            fontFamily = CairoFontFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SkySanctuaryTokens.SapphireDeepAccent,
                                        )
                                        SkyGradientBadgePill(
                                            text = "ص ${TajweedEngine.toArabicDigits(item.ayah.page)}",
                                        )
                                    }
                                    MushafExactAyahView(
                                        surahNumber = item.ayah.surahNumber,
                                        ayahNumber = item.ayah.ayahNumber,
                                        startPage = item.ayah.page,
                                        fallbackText = item.ayah.uthmaniText,
                                        ayahsByKey = ayahsByKey,
                                        tajweedEngine = tajweedEngine,
                                        renderConfig = renderConfig,
                                        getFixedPage = getFixedPage,
                                        qcfFontManager = qcfFontManager,
                                        qcfFontRevision = qcfFontRevision,
                                        fallbackMedallionTint = SkySanctuaryTokens.SapphireAccent,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }

                    if (!isSearching &&
                        response.directPageMatch == null &&
                        response.matchingSurahs.isEmpty() &&
                        response.matchingAyahs.isEmpty()
                    ) {
                        item(key = "search_empty_state") {
                            Surface(
                                modifier = Modifier
                                    .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(22.dp),
                                color = SkySanctuaryTokens.PearlCardBg,
                                border = BorderStroke(1.dp, SkySanctuaryTokens.PearlCardBorder),
                                shadowElevation = 3.dp,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 30.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(SkySanctuaryTokens.IcyBadgeBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = null,
                                            tint = SkySanctuaryTokens.GoldOrnament,
                                            modifier = Modifier.size(30.dp),
                                        )
                                    }
                                    Text(
                                        text = "لم يتم العثور على نتائج مطابقة",
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = SkySanctuaryTokens.InkPrimary,
                                    )
                                    Text(
                                        text = "جرب البحث بكلمة قرآنية أخرى أو اسم سورة أو رقم صفحة.",
                                        fontFamily = CairoFontFamily,
                                        fontSize = 12.5.sp,
                                        color = SkySanctuaryTokens.InkSubtitle,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "search_bottom_safe") {
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
                }
            }
        }
    }
}
