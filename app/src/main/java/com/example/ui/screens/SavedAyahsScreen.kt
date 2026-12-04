package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.BookmarkEntity
import com.example.data.local.FavoriteAyahEntity
import com.example.data.preferences.ReadingSettings
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.engine.TajweedRenderConfig
import com.example.qurancore.fonts.QcfFontManager
import com.example.qurancore.model.Ayah
import com.example.qurancore.model.MushafFixedPage
import com.example.qurancore.model.Surah
import com.example.ui.components.MushafExactAyahView
import com.example.ui.components.SkyHeroStatPill
import com.example.ui.components.SkySanctuaryPageScaffoldBox
import com.example.ui.components.SkySanctuarySectionHeader
import com.example.ui.components.SkySanctuaryTokens
import com.example.ui.components.SkySapphireHeroCard
import com.example.ui.components.SkySectionLabelRow
import com.example.ui.components.SkySegmentedTabBar
import com.example.ui.components.SkySegmentedTabSpec
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SavedAyahsScreen(
    initialTab: Int,
    surahs: List<Surah>,
    favorites: List<FavoriteAyahEntity>,
    bookmarks: List<BookmarkEntity>,
    ayahsByKey: Map<Pair<Int, Int>, Ayah> = emptyMap(),
    tajweedEngine: TajweedEngine? = null,
    renderConfig: TajweedRenderConfig? = null,
    getFixedPage: ((Int) -> MushafFixedPage)? = null,
    qcfFontManager: QcfFontManager? = null,
    qcfFontRevision: Int = 0,
    settings: ReadingSettings,
    onNavigateToAyah: (page: Int, surah: Int, ayah: Int) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onRemoveFavorite: (FavoriteAyahEntity) -> Unit,
    onBack: () -> Unit,
) {
    val tabs = remember {
        listOf(
            SkySegmentedTabSpec("العلامات المرجعية", Icons.Filled.Bookmark, "saved_tab_0"),
            SkySegmentedTabSpec("الآيات المفضلة", Icons.Filled.Favorite, "saved_tab_1"),
            SkySegmentedTabSpec("آخر قراءة", Icons.Filled.History, "saved_tab_2"),
        )
    }
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, tabs.lastIndex)) }

    val headerTitle = when (selectedTab) {
        0 -> "العلامات المرجعية"
        1 -> "الآيات المفضلة"
        else -> "آخر موضع للقراءة"
    }

    Scaffold(
        containerColor = SkySanctuaryTokens.PageContainerBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        SkySanctuaryPageScaffoldBox(
            modifier = Modifier.padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SkySanctuarySectionHeader(
                    title = headerTitle,
                    subtitle = "العلامات المرجعية • الآيات المفضلة • آخر قراءة",
                    onBack = onBack,
                    backTestTag = "saved_back_btn",
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Compact Royal Sapphire Overview Strip matching Downloads Center
                SkySapphireHeroCard(cornerRadius = 22.dp, shadowElevation = 6.dp) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SkyHeroStatPill(
                            text = "${TajweedEngine.toArabicDigits(bookmarks.size)} علامة",
                            icon = Icons.Filled.Bookmark,
                            modifier = Modifier.widthIn(min = 84.dp),
                        )
                        SkyHeroStatPill(
                            text = "${TajweedEngine.toArabicDigits(favorites.size)} مفضلة",
                            icon = Icons.Filled.Favorite,
                            modifier = Modifier.widthIn(min = 84.dp),
                        )
                        SkyHeroStatPill(
                            text = "ص ${TajweedEngine.toArabicDigits(settings.lastReadPage)}",
                            icon = Icons.Filled.History,
                            modifier = Modifier.widthIn(min = 84.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                SkySegmentedTabBar(
                    tabs = tabs,
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    when (selectedTab) {
                        0 -> BookmarksSavedList(
                            bookmarks = bookmarks,
                            ayahsByKey = ayahsByKey,
                            tajweedEngine = tajweedEngine,
                            renderConfig = renderConfig,
                            getFixedPage = getFixedPage,
                            qcfFontManager = qcfFontManager,
                            qcfFontRevision = qcfFontRevision,
                            onNavigateToAyah = onNavigateToAyah,
                            onDeleteBookmark = onDeleteBookmark,
                        )
                        1 -> FavoritesSavedList(
                            favorites = favorites,
                            ayahsByKey = ayahsByKey,
                            tajweedEngine = tajweedEngine,
                            renderConfig = renderConfig,
                            getFixedPage = getFixedPage,
                            qcfFontManager = qcfFontManager,
                            qcfFontRevision = qcfFontRevision,
                            onNavigateToAyah = onNavigateToAyah,
                            onRemoveFavorite = onRemoveFavorite,
                        )
                        2 -> LastReadSavedTab(
                            settings = settings,
                            surahs = surahs,
                            onContinue = {
                                onNavigateToAyah(
                                    settings.lastReadPage,
                                    settings.lastReadSurah,
                                    settings.lastReadAyah,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoritesSavedList(
    favorites: List<FavoriteAyahEntity>,
    ayahsByKey: Map<Pair<Int, Int>, Ayah>,
    tajweedEngine: TajweedEngine?,
    renderConfig: TajweedRenderConfig?,
    getFixedPage: ((Int) -> MushafFixedPage)?,
    qcfFontManager: QcfFontManager?,
    qcfFontRevision: Int,
    onNavigateToAyah: (page: Int, surah: Int, ayah: Int) -> Unit,
    onRemoveFavorite: (FavoriteAyahEntity) -> Unit,
) {
    if (favorites.isEmpty()) {
        EmptySavedPlaceholder(
            icon = Icons.Filled.Favorite,
            accentColor = SkySanctuaryTokens.GoldTextAccent,
            title = "لا توجد آيات مفضلة بعد",
            subtitle = "اضغط على أي آية أثناء القراءة واختر «المفضلة» لإضافتها هنا.",
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 2.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "favorites_label") {
            SkySectionLabelRow(
                title = "الآيات المفضلة المحفوظة",
                badgeText = "${TajweedEngine.toArabicDigits(favorites.size)} آية",
            )
        }
        items(favorites, key = { it.globalAyahId }) { fav ->
            val liveAyah = ayahsByKey[fav.surah to fav.ayah]
            val fullAyahText = liveAyah?.uthmaniText?.takeIf { it.isNotBlank() } ?: fav.excerpt
            val favAccent = SkySanctuaryTokens.GoldTextAccent
            Surface(
                onClick = { onNavigateToAyah(fav.page, fav.surah, fav.ayah) },
                modifier = Modifier
                    .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("saved_favorite_item_${fav.globalAyahId}"),
                shape = RoundedCornerShape(20.dp),
                color = SkySanctuaryTokens.PearlCardBg,
                border = BorderStroke(1.2.dp, SkySanctuaryTokens.GoldOrnament.copy(alpha = 0.65f)),
                shadowElevation = 3.dp,
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SkySanctuaryTokens.GoldOrnament.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = favAccent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "${fav.surahName} • آية ${TajweedEngine.toArabicDigits(fav.ayah)}",
                                    fontFamily = CairoFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SkySanctuaryTokens.InkPrimary,
                                )
                                Text(
                                    text = "صفحة ${TajweedEngine.toArabicDigits(fav.page)} • آية ${TajweedEngine.toArabicDigits(fav.ayah)} • مميزة باللون الذهبي",
                                    fontFamily = CairoFontFamily,
                                    fontSize = 11.5.sp,
                                    color = favAccent,
                                )
                            }
                        }
                        IconButton(onClick = { onRemoveFavorite(fav) }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "إزالة من المفضلة",
                                tint = SkySanctuaryTokens.DangerRed,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    MushafExactAyahView(
                        surahNumber = fav.surah,
                        ayahNumber = fav.ayah,
                        startPage = fav.page,
                        fallbackText = fullAyahText,
                        ayahsByKey = ayahsByKey,
                        tajweedEngine = tajweedEngine,
                        renderConfig = renderConfig,
                        getFixedPage = getFixedPage,
                        qcfFontManager = qcfFontManager,
                        qcfFontRevision = qcfFontRevision,
                        fallbackMedallionTint = favAccent,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item(key = "favorites_bottom_safe") {
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
        }
    }
}

@Composable
private fun BookmarksSavedList(
    bookmarks: List<BookmarkEntity>,
    ayahsByKey: Map<Pair<Int, Int>, Ayah>,
    tajweedEngine: TajweedEngine?,
    renderConfig: TajweedRenderConfig?,
    getFixedPage: ((Int) -> MushafFixedPage)?,
    qcfFontManager: QcfFontManager?,
    qcfFontRevision: Int,
    onNavigateToAyah: (page: Int, surah: Int, ayah: Int) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
) {
    if (bookmarks.isEmpty()) {
        EmptySavedPlaceholder(
            icon = Icons.Filled.Bookmark,
            accentColor = SkySanctuaryTokens.EmeraldSuccess,
            title = "لا توجد علامات مرجعية محفوظة",
            subtitle = "اضغط على أي آية أثناء القراءة واختر «علامة مرجعية» لتمييز موضع الحفظ والرجوع إليه بسهولة.",
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 2.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "bookmarks_label") {
            SkySectionLabelRow(
                title = "العلامات المرجعية المحفوظة",
                badgeText = "${TajweedEngine.toArabicDigits(bookmarks.size)} علامة",
            )
        }
        items(bookmarks, key = { it.id }) { bm ->
            val bookmarkAccent = SkySanctuaryTokens.EmeraldSuccess
            val liveAyah = ayahsByKey[bm.surah to bm.ayah]
            Surface(
                onClick = { onNavigateToAyah(bm.page, bm.surah, bm.ayah) },
                modifier = Modifier
                    .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("index_bookmark_item_${bm.id}"),
                shape = RoundedCornerShape(20.dp),
                color = SkySanctuaryTokens.PearlCardBg,
                border = BorderStroke(1.2.dp, bookmarkAccent.copy(alpha = 0.50f)),
                shadowElevation = 3.dp,
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bookmarkAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bookmark,
                                    contentDescription = null,
                                    tint = bookmarkAccent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = bm.label,
                                    fontFamily = CairoFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SkySanctuaryTokens.InkPrimary,
                                )
                                Text(
                                    text = "صفحة ${TajweedEngine.toArabicDigits(bm.page)} • آية ${TajweedEngine.toArabicDigits(bm.ayah)} • مميزة باللون الزمردي",
                                    fontFamily = CairoFontFamily,
                                    fontSize = 11.5.sp,
                                    color = bookmarkAccent,
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "حذف العلامة",
                                tint = SkySanctuaryTokens.DangerRed,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    MushafExactAyahView(
                        surahNumber = bm.surah,
                        ayahNumber = bm.ayah,
                        startPage = bm.page,
                        fallbackText = liveAyah?.uthmaniText ?: bm.label,
                        ayahsByKey = ayahsByKey,
                        tajweedEngine = tajweedEngine,
                        renderConfig = renderConfig,
                        getFixedPage = getFixedPage,
                        qcfFontManager = qcfFontManager,
                        qcfFontRevision = qcfFontRevision,
                        fallbackMedallionTint = bookmarkAccent,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item(key = "bookmarks_bottom_safe") {
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
        }
    }
}

@Composable
private fun LastReadSavedTab(
    settings: ReadingSettings,
    surahs: List<Surah>,
    onContinue: () -> Unit,
) {
    val surah = surahs.firstOrNull { it.number == settings.lastReadSurah }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 8.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SkySapphireHeroCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "آخر موضع للتلاوة",
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = SkySanctuaryTokens.GoldHighlight,
                        )
                        Text(
                            text = surah?.name ?: "سُورَةُ ٱلْفَاتِحَةِ",
                            fontFamily = AmiriFontFamily,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Text(
                            text = "صفحة ${TajweedEngine.toArabicDigits(settings.lastReadPage)} • آية ${TajweedEngine.toArabicDigits(settings.lastReadAyah)}",
                            fontFamily = CairoFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.92f),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Image(
                        painter = painterResource(id = R.drawable.img_quran_rehal),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .width(108.dp)
                            .height(92.dp),
                    )
                }

                Surface(
                    onClick = onContinue,
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, SkySanctuaryTokens.HeroCtaBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = SkySanctuaryTokens.HeroCtaGradient,
                                ),
                            )
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = SkySanctuaryTokens.HeroPillText,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "متابعة القراءة الآن",
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = SkySanctuaryTokens.HeroPillText,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.ChevronLeft,
                            contentDescription = null,
                            tint = SkySanctuaryTokens.HeroPillIconTint,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySavedPlaceholder(
    icon: ImageVector,
    accentColor: Color,
    title: String,
    subtitle: String,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                .fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = SkySanctuaryTokens.PearlCardBg,
            border = BorderStroke(1.dp, SkySanctuaryTokens.PearlCardBorder),
            shadowElevation = 3.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Text(
                    text = title,
                    fontFamily = CairoFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkySanctuaryTokens.InkPrimary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = subtitle,
                    fontFamily = CairoFontFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    color = SkySanctuaryTokens.InkSubtitle,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
