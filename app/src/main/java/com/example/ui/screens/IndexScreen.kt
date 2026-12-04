package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qurancore.data.QuranRepository
import com.example.qurancore.engine.ArabicNormalizer
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.model.HizbInfo
import com.example.qurancore.model.JuzInfo
import com.example.qurancore.model.Surah
import com.example.ui.components.SkyGradientBadgePill
import com.example.ui.components.SkyPearlSearchField
import com.example.ui.components.SkySanctuaryPageScaffoldBox
import com.example.ui.components.SkySanctuarySectionHeader
import com.example.ui.components.SkySanctuaryTokens
import com.example.ui.components.SkySectionLabelRow
import com.example.ui.components.SkySegmentedTabBar
import com.example.ui.components.SkySegmentedTabSpec
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IndexScreen(
    initialTab: Int,
    surahs: List<Surah>,
    juzList: List<JuzInfo>,
    hizbList: List<HizbInfo>,
    onNavigateToPage: (Int) -> Unit = {},
    resolveFirstAyahOfPage: (Int) -> Pair<Int, Int>? = { null },
    onNavigateToAyah: (page: Int, surah: Int, ayah: Int) -> Unit = { page, _, _ ->
        onNavigateToPage(page)
    },
    onBack: () -> Unit,
) {
    val tabs = remember {
        listOf(
            SkySegmentedTabSpec("السور", Icons.Filled.FormatListNumbered, "index_tab_0"),
            SkySegmentedTabSpec("الأجزاء", Icons.Filled.ViewModule, "index_tab_1"),
            SkySegmentedTabSpec("الأحزاب", Icons.AutoMirrored.Filled.MenuBook, "index_tab_2"),
            SkySegmentedTabSpec("الصفحات", Icons.Filled.GridView, "index_tab_3"),
        )
    }
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, tabs.lastIndex)) }

    val navigateToPageWithHighlight: (Int) -> Unit = { page ->
        val firstAyah = resolveFirstAyahOfPage(page)
        if (firstAyah != null) {
            onNavigateToAyah(page, firstAyah.first, firstAyah.second)
        } else {
            onNavigateToPage(page)
        }
    }

    Scaffold(
        containerColor = SkySanctuaryTokens.PageContainerBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        SkySanctuaryPageScaffoldBox(
            modifier = Modifier.padding(innerPadding),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentAlignment = Alignment.TopCenter,
            ) {
                when (selectedTab) {
                    0 -> SurahIndexList(
                        tabs = tabs,
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        onBack = onBack,
                        surahs = surahs,
                        onNavigateToAyah = onNavigateToAyah,
                    )
                    1 -> JuzIndexList(
                        tabs = tabs,
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        onBack = onBack,
                        juzList = juzList,
                        onNavigateToAyah = onNavigateToAyah,
                    )
                    2 -> HizbIndexList(
                        tabs = tabs,
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        onBack = onBack,
                        hizbList = hizbList,
                        onNavigateToAyah = onNavigateToAyah,
                    )
                    3 -> PagesIndexGrid(
                        tabs = tabs,
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        onBack = onBack,
                        onNavigateToPage = navigateToPageWithHighlight,
                    )
                }
            }
        }
    }
}

private fun LazyListScope.indexHeaderAndTabs(
    tabs: List<SkySegmentedTabSpec>,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onBack: () -> Unit,
) {
    item(key = "index_scrollable_header") {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SkySanctuarySectionHeader(
                title = "فهرس المصحف الشريف",
                subtitle = "١١٤ سورة • ٣٠ جزءاً • ٦٠ حزباً • ٦٠٤ صفحة",
                onBack = onBack,
                backTestTag = "index_back_btn",
            )
            Spacer(modifier = Modifier.height(10.dp))
            SkySegmentedTabBar(
                tabs = tabs,
                selectedIndex = selectedTab,
                onSelect = onSelectTab,
            )
        }
    }
}

@Composable
private fun SurahIndexList(
    tabs: List<SkySegmentedTabSpec>,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onBack: () -> Unit,
    surahs: List<Surah>,
    onNavigateToAyah: (page: Int, surah: Int, ayah: Int) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredSurahs = remember(surahs, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            surahs
        } else {
            val normQ = ArabicNormalizer.normalizeForSearch(q)
            val numQ = ArabicNormalizer.toWesternDigits(q).toIntOrNull()
            surahs.filter { s ->
                (numQ != null && s.number == numQ) ||
                    ArabicNormalizer.normalizeForSearch(s.name).contains(normQ) ||
                    s.englishName.contains(q, ignoreCase = true)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("index_scroll_list"),
        contentPadding = PaddingValues(top = 0.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        indexHeaderAndTabs(
            tabs = tabs,
            selectedTab = selectedTab,
            onSelectTab = onSelectTab,
            onBack = onBack,
        )

        item(key = "surah_filter_box") {
            SkyPearlSearchField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "ابحث باسم السورة أو رقمها...",
                testTagName = "index_surah_search_field",
            )
        }

        item(key = "surah_count_label") {
            SkySectionLabelRow(
                title = "فهرس سور القرآن الكريم",
                badgeText = "${TajweedEngine.toArabicDigits(filteredSurahs.size)} سورة",
            )
        }

        items(filteredSurahs, key = { it.number }) { surah ->
            Surface(
                onClick = { onNavigateToAyah(surah.startPage, surah.number, 1) },
                modifier = Modifier
                    .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("index_surah_item_${surah.number}"),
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
        item(key = "surah_index_bottom_safe") {
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
        }
    }
}

@Composable
private fun JuzIndexList(
    tabs: List<SkySegmentedTabSpec>,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onBack: () -> Unit,
    juzList: List<JuzInfo>,
    onNavigateToAyah: (page: Int, surah: Int, ayah: Int) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("index_scroll_list"),
        contentPadding = PaddingValues(top = 0.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        indexHeaderAndTabs(
            tabs = tabs,
            selectedTab = selectedTab,
            onSelectTab = onSelectTab,
            onBack = onBack,
        )

        item(key = "juz_count_label") {
            SkySectionLabelRow(
                title = "أجزاء المصحف الشريف",
                badgeText = "${TajweedEngine.toArabicDigits(juzList.size)} جزءاً",
            )
        }

        items(juzList, key = { it.juz }) { juz ->
            Surface(
                onClick = { onNavigateToAyah(juz.page, juz.surah, juz.ayah) },
                modifier = Modifier
                    .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("index_juz_item_${juz.juz}"),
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
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = SkySanctuaryTokens.SapphireButtonGradient,
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = TajweedEngine.toArabicDigits(juz.juz),
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الجزء ${TajweedEngine.toArabicDigits(juz.juz)}",
                            fontFamily = CairoFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkySanctuaryTokens.InkPrimary,
                        )
                        Text(
                            text = "يبدأ من ${juz.surahName} — آية ${TajweedEngine.toArabicDigits(juz.ayah)}",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.5.sp,
                            color = SkySanctuaryTokens.SapphireAccent,
                        )
                    }
                    SkyGradientBadgePill(
                        text = "ص ${TajweedEngine.toArabicDigits(juz.page)}",
                    )
                }
            }
        }
        item(key = "juz_index_bottom_safe") {
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
        }
    }
}

@Composable
private fun HizbIndexList(
    tabs: List<SkySegmentedTabSpec>,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onBack: () -> Unit,
    hizbList: List<HizbInfo>,
    onNavigateToAyah: (page: Int, surah: Int, ayah: Int) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("index_scroll_list"),
        contentPadding = PaddingValues(top = 0.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        indexHeaderAndTabs(
            tabs = tabs,
            selectedTab = selectedTab,
            onSelectTab = onSelectTab,
            onBack = onBack,
        )

        item(key = "hizb_count_label") {
            SkySectionLabelRow(
                title = "أحزاب المصحف الشريف",
                badgeText = "${TajweedEngine.toArabicDigits(hizbList.size)} حزباً",
            )
        }

        items(hizbList, key = { it.hizb }) { hizb ->
            Surface(
                onClick = { onNavigateToAyah(hizb.page, hizb.surah, hizb.ayah) },
                modifier = Modifier
                    .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("index_hizb_item_${hizb.hizb}"),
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
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SkySanctuaryTokens.IcyBadgeBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = TajweedEngine.toArabicDigits(hizb.hizb),
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = SkySanctuaryTokens.InkPrimary,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الحزب ${TajweedEngine.toArabicDigits(hizb.hizb)} • الجزء ${TajweedEngine.toArabicDigits(hizb.juz)}",
                            fontFamily = CairoFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkySanctuaryTokens.InkPrimary,
                        )
                        Text(
                            text = "${hizb.surahName} • آية ${TajweedEngine.toArabicDigits(hizb.ayah)}",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.5.sp,
                            color = SkySanctuaryTokens.SapphireAccent,
                        )
                    }
                    SkyGradientBadgePill(
                        text = "ص ${TajweedEngine.toArabicDigits(hizb.page)}",
                    )
                }
            }
        }
        item(key = "hizb_index_bottom_safe") {
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
        }
    }
}

@Composable
private fun PagesIndexGrid(
    tabs: List<SkySegmentedTabSpec>,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onBack: () -> Unit,
    onNavigateToPage: (Int) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val availableWidth = (maxWidth - 32.dp).coerceAtMost(SkySanctuaryTokens.MaxContentWidth - 32.dp)
        val columns = ((availableWidth + 8.dp) / 74.dp).toInt().coerceIn(4, 9)
        val pageRows = remember(columns) {
            (1..QuranRepository.TOTAL_PAGES).chunked(columns)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("index_scroll_list"),
            contentPadding = PaddingValues(top = 0.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            indexHeaderAndTabs(
                tabs = tabs,
                selectedTab = selectedTab,
                onSelectTab = onSelectTab,
                onBack = onBack,
            )

            item(key = "pages_jump_box") {
                Surface(
                    modifier = Modifier
                        .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = SkySanctuaryTokens.PearlCardBg,
                    border = BorderStroke(1.dp, SkySanctuaryTokens.PearlCardStrongBorder),
                    shadowElevation = 3.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            placeholder = {
                                Text(
                                    text = "انتقال مباشر لرقم الصفحة (١ - ٦٠٤)",
                                    fontFamily = CairoFontFamily,
                                    fontSize = 12.5.sp,
                                    color = SkySanctuaryTokens.InkMuted,
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = SkySanctuaryTokens.InkPrimary,
                                unfocusedTextColor = SkySanctuaryTokens.InkPrimary,
                                focusedContainerColor = SkySanctuaryTokens.IcyInsetBg,
                                unfocusedContainerColor = SkySanctuaryTokens.IcyInsetBg,
                                focusedBorderColor = SkySanctuaryTokens.SapphireAccent,
                                unfocusedBorderColor = SkySanctuaryTokens.PearlCardBorder,
                                cursorColor = SkySanctuaryTokens.SapphireDeepAccent,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("index_page_jump_field"),
                        )
                        Surface(
                            onClick = {
                                val p = ArabicNormalizer.toWesternDigits(input.trim()).toIntOrNull()
                                if (p != null && p in 1..QuranRepository.TOTAL_PAGES) {
                                    onNavigateToPage(p)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Transparent,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .heightIn(min = 50.dp)
                                .testTag("index_page_jump_btn"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = SkySanctuaryTokens.SapphireButtonGradient,
                                        ),
                                    )
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "انتقال",
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "pages_count_label") {
                SkySectionLabelRow(
                    title = "صفحات المصحف الشريف",
                    badgeText = "${TajweedEngine.toArabicDigits(QuranRepository.TOTAL_PAGES)} صفحة",
                )
            }

            items(pageRows, key = { it.first() }) { rowPages ->
                Row(
                    modifier = Modifier
                        .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowPages.forEach { p ->
                        Surface(
                            onClick = { onNavigateToPage(p) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("index_page_item_$p"),
                            shape = RoundedCornerShape(14.dp),
                            color = SkySanctuaryTokens.PearlCardBg,
                            border = BorderStroke(1.dp, SkySanctuaryTokens.PearlCardBorder),
                            shadowElevation = 2.dp,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = TajweedEngine.toArabicDigits(p),
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = SkySanctuaryTokens.InkPrimary,
                                )
                            }
                        }
                    }
                    repeat(columns - rowPages.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            item(key = "pages_index_bottom_safe") {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
            }
        }
    }
}
