package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.preferences.ReadingSettings
import com.example.data.preferences.ReadingThemeMode
import com.example.data.remote.AppUpdateManager
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.model.Surah
import com.example.ui.components.AdaptiveScreenContainer
import com.example.ui.components.GeometricCornerLatticeOverlay
import com.example.ui.components.GlobalThemeManager
import com.example.ui.components.GoldRosetteOrnamentDivider
import com.example.ui.components.SkySanctuaryPalette
import com.example.ui.components.SkySanctuaryTokens
import com.example.ui.components.headerBottomFeatherMask
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.LocalReadingThemeMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    settings: ReadingSettings,
    lastReadSurah: Surah?,
    bookmarkCount: Int,
    favoriteCount: Int,
    completedKhatmaJuzCount: Int = 0,
    recitersCount: Int = 15,
    displayLastPage: Int = settings.lastReadPage,
    onContinueReading: (Int) -> Unit,
    onListenFromLastRead: (() -> Unit)? = null,
    onOpenTajweedMushaf: () -> Unit,
    onOpenFullMushaf: () -> Unit,
    onOpenClassicMushaf: () -> Unit = {},
    onOpenReciters: () -> Unit = {},
    onOpenKhatma: () -> Unit = {},
    onOpenIndexTab: (Int) -> Unit,
    onOpenSavedTab: (Int) -> Unit = {},
    onOpenSearch: () -> Unit,
    onOpenLearnTajweed: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = SkySanctuaryTokens.current
    val themeMode = LocalReadingThemeMode.current

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        AdaptiveScreenContainer(
            showBottomLattice = true,
            showStatusBarScrim = true,
            applyHorizontalSafeDrawing = false,
        ) {
            // 1) Top Mosque Dome & Luminous Sky Header local asset adapted to active theme
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(246.dp)
                    .align(Alignment.TopCenter),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.bg_downloads_header),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    colorFilter = GlobalThemeManager.headerColorFilter(themeMode),
                    modifier = Modifier
                        .fillMaxSize()
                        .headerBottomFeatherMask(featherStartFraction = 0.65f)
                        .alpha(palette.headerImageAlpha),
                )
                if (palette.headerScrimColor != Color.Transparent) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.headerScrimColor),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, palette.headerBottomFade),
                            ),
                        ),
                )
            }

            // 2) Interactive Scrollable Home Content
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = SkySanctuaryTokens.MaxContentWidth),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 0.dp,
                        bottom = 22.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                // Top Brand Header Row over the Sky & Mosque Dome
                item {
                    HomeTopBrandHeader(
                        palette = palette,
                        onOpenSearch = onOpenSearch,
                        onOpenSettings = onOpenSettings,
                    )
                }

                // Open sky window revealing the Mosque Dome + Continue Reading Hero Card
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Spacer(modifier = Modifier.height(48.dp))

                        ContinueReadingHeroCard(
                            lastPage = displayLastPage,
                            lastAyah = settings.lastReadAyah,
                            surahName = lastReadSurah?.name ?: "سُورَةُ ٱلْفَاتِحَةِ",
                            palette = palette,
                            themeMode = themeMode,
                            onContinue = { onContinueReading(displayLastPage) },
                            onListen = onListenFromLastRead,
                        )
                    }
                }

                // Primary 2-Card Row: Tajweed Mushaf (Featured Photo Card) & Full Mushaf (Frosted Card)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        HomePrimaryModeCard(
                            title = "مصحف التجويد",
                            subtitle = "بألوان أحكام التجويد",
                            icon = Icons.Filled.Layers,
                            isFeaturedPhotoCard = true,
                            palette = palette,
                            themeMode = themeMode,
                            testTag = "home_tajweed_mushaf_card",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            onClick = onOpenTajweedMushaf,
                        )
                        HomePrimaryModeCard(
                            title = "المصحف الكامل",
                            subtitle = "الرسم العثماني النقي",
                            icon = Icons.Filled.AutoStories,
                            isFeaturedPhotoCard = false,
                            palette = palette,
                            themeMode = themeMode,
                            testTag = "home_full_mushaf_card",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            onClick = onOpenFullMushaf,
                        )
                    }
                }

                // Section Header 1: Quran & Recitation Windows with Gold Rosette Ornament
                item {
                    HomeOrnamentalSectionHeader(
                        title = "نوافذ القرآن والتلاوة",
                        caption = "تلاوة • ختمة • بحث",
                        palette = palette,
                    )
                }

                // 2x2 Grid: Reciters, Khatma, Classic Mushaf, Quran Search
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            HomeFrostedFeatureCard(
                                title = "القُرّاء",
                                subtitle = "${TajweedEngine.toArabicDigits(recitersCount)} قارئاً • روايات وتنزيل",
                                icon = Icons.Filled.Groups,
                                palette = palette,
                                testTag = "home_reciters_btn",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = onOpenReciters,
                            )
                            HomeFrostedFeatureCard(
                                title = "الختمة القرآنية",
                                subtitle = "مكتمل ${TajweedEngine.toArabicDigits(completedKhatmaJuzCount)} من ٣٠ جزءاً",
                                icon = Icons.Filled.TaskAlt,
                                palette = palette,
                                testTag = "home_khatma_btn",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = onOpenKhatma,
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            HomeFrostedFeatureCard(
                                title = "المصحف الكلاسيكي",
                                subtitle = "النسخة الثانية • مرتبة بالسور",
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                palette = palette,
                                testTag = "home_classic_mushaf_btn",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = onOpenClassicMushaf,
                            )
                            HomeFrostedFeatureCard(
                                title = "البحث القرآني",
                                subtitle = "فوري بالكلمات والآيات",
                                icon = Icons.Filled.Search,
                                palette = palette,
                                testTag = "home_search_btn",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = onOpenSearch,
                            )
                        }
                    }
                }

                // Section Header 2: Quick Access with Gold Rosette Ornament
                item {
                    HomeOrnamentalSectionHeader(
                        title = "الوصول السريع",
                        caption = "٦٠٤ صفحة • ١١٤ سورة",
                        palette = palette,
                    )
                }

                // Unified Mushaf Index Wide Hero Card + Direct 4-Tab Chips
                item {
                    HomeUnifiedMushafIndexCard(
                        palette = palette,
                        onOpenIndexTab = onOpenIndexTab,
                    )
                }

                // Remaining 2x2 Quick-Access Cards (Bookmarks, Favorites, Learn Tajweed, Downloads)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            HomeFrostedFeatureCard(
                                title = "العلامات المرجعية",
                                subtitle = "${TajweedEngine.toArabicDigits(bookmarkCount)} موضع محفوظ",
                                icon = Icons.Filled.Bookmarks,
                                palette = palette,
                                testTag = "home_bookmarks_unified_btn",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = { onOpenSavedTab(0) },
                            )
                            HomeFrostedFeatureCard(
                                title = "الآيات المفضلة",
                                subtitle = "${TajweedEngine.toArabicDigits(favoriteCount)} آية مفضلة",
                                icon = Icons.Filled.Favorite,
                                palette = palette,
                                testTag = "home_favorites_btn",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = { onOpenSavedTab(1) },
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            HomeFrostedFeatureCard(
                                title = "تعلم أحكام التجويد",
                                subtitle = "١٨ حكماً بأمثلة قرآنية",
                                icon = Icons.Filled.School,
                                palette = palette,
                                testTag = "home_learn_tajweed_btn",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = onOpenLearnTajweed,
                            )
                            HomeFrostedFeatureCard(
                                title = "التلاوات المحملة",
                                subtitle = "استماع دون إنترنت",
                                icon = Icons.Filled.Download,
                                palette = palette,
                                testTag = "home_downloads_btn",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = onOpenDownloads,
                            )
                        }
                    }
                }

                // Offline Integrity Footer Pill
                item {
                    HomeOfflineIntegrityPill(palette = palette)
                }

                item {
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
                }
            }
        }
        }
    }
}

@Composable
private fun HomeTopBrandHeader(
    palette: SkySanctuaryPalette,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val subtitleColor = if (palette.isDark) palette.goldHighlight else palette.inkSubtitle

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 12.dp, bottom = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                border = BorderStroke(1.8.dp, palette.goldOrnament),
                shadowElevation = 4.dp,
                color = palette.sapphireHeroBase,
                modifier = Modifier.size(48.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.icon),
                    contentDescription = "أيقونة صوت القرآن",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "صوت القرآن",
                    fontFamily = AmiriFontFamily,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.inkPrimary,
                    maxLines = 2,
                    softWrap = true,
                )
                val versionArabic = remember {
                    AppUpdateManager.CURRENT_VERSION
                        .map { ch -> if (ch in '0'..'9') ('٠'.code + (ch - '0')).toChar() else ch }
                        .joinToString("")
                }
                Text(
                    text = "الإصدار $versionArabic • مصحف المدينة المنورة",
                    fontFamily = CairoFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = subtitleColor,
                    maxLines = 2,
                    softWrap = true,
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FrostedCircleActionButton(
                icon = Icons.Filled.Search,
                contentDescription = "البحث في القرآن",
                palette = palette,
                testTag = "home_top_search_btn",
                onClick = onOpenSearch,
            )
            FrostedCircleActionButton(
                icon = Icons.Filled.Settings,
                contentDescription = "إعدادات القراءة",
                palette = palette,
                testTag = "home_top_settings_btn",
                onClick = onOpenSettings,
            )
        }
    }
}

@Composable
private fun FrostedCircleActionButton(
    icon: ImageVector,
    contentDescription: String,
    palette: SkySanctuaryPalette,
    testTag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = palette.frostedButtonBg,
            border = BorderStroke(1.dp, palette.frostedButtonBorder),
            shadowElevation = 3.dp,
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

@Composable
private fun ContinueReadingHeroCard(
    lastPage: Int,
    lastAyah: Int,
    surahName: String,
    palette: SkySanctuaryPalette,
    themeMode: ReadingThemeMode,
    onContinue: () -> Unit,
    onListen: (() -> Unit)? = null,
) {
    Surface(
        onClick = onContinue,
        shape = RoundedCornerShape(24.dp),
        color = palette.sapphireHeroBase,
        border = BorderStroke(1.dp, palette.sapphireHeroBorder),
        shadowElevation = 7.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_continue_reading_card"),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.bg_quran_card),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = GlobalThemeManager.heroCardColorFilter(themeMode),
                modifier = Modifier.matchParentSize(),
            )

            if (palette.heroCardScrimColor != Color.Transparent) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(palette.heroCardScrimColor),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start,
                ) {
                    Text(
                        text = surahName,
                        fontFamily = AmiriFontFamily,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "استئناف التلاوة من حيث توقفت",
                        fontFamily = CairoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.56f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "صفحة ${TajweedEngine.toArabicDigits(lastPage)} من ٦٠٤ • آية ${TajweedEngine.toArabicDigits(lastAyah)}",
                                fontFamily = CairoFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp)
                                .testTag("home_continue_reading_btn")
                                .clip(RoundedCornerShape(22.dp))
                                .background(Brush.verticalGradient(colors = palette.heroCtaGradient))
                                .border(
                                    width = 1.dp,
                                    color = palette.heroCtaBorder,
                                    shape = RoundedCornerShape(22.dp),
                                )
                                .clickable(onClick = onContinue),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = palette.heroPillText,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "متابعة القراءة",
                                    fontFamily = CairoFontFamily,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.heroPillText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (onListen != null) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .testTag("home_continue_listen_btn")
                                    .clip(CircleShape)
                                    .background(Brush.verticalGradient(colors = palette.heroCtaGradient))
                                    .border(
                                        width = 1.dp,
                                        color = palette.heroCtaBorder,
                                        shape = CircleShape,
                                    )
                                    .clickable(onClick = onListen),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "الاستماع من آخر موضع",
                                    tint = palette.heroPillText,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Image(
                    painter = painterResource(id = R.drawable.img_quran_rehal),
                    contentDescription = "المصحف الشريف على الرحل",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .width(122.dp)
                        .height(112.dp),
                )
            }
        }
    }
}

@Composable
private fun HomePrimaryModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isFeaturedPhotoCard: Boolean,
    palette: SkySanctuaryPalette,
    themeMode: ReadingThemeMode,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cardBg = if (isFeaturedPhotoCard) palette.sapphireHeroBase else palette.pearlCardBg
    val borderColor = if (isFeaturedPhotoCard) palette.sapphireHeroBorder else palette.pearlCardBorder
    val titleColor = if (isFeaturedPhotoCard) Color.White else palette.inkPrimary
    val subtitleColor = if (isFeaturedPhotoCard) Color.White.copy(alpha = 0.90f) else palette.inkSubtitle
    val chevronBg = if (isFeaturedPhotoCard) Color.White.copy(alpha = 0.24f) else palette.icyBadgeBg
    val chevronTint = if (isFeaturedPhotoCard) Color.White else palette.inkPrimary

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (isFeaturedPhotoCard) 5.dp else 4.dp,
        modifier = modifier
            .heightIn(min = 122.dp)
            .testTag(testTag),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isFeaturedPhotoCard) {
                Image(
                    painter = painterResource(id = R.drawable.bg_quran_card),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = GlobalThemeManager.heroCardColorFilter(themeMode),
                    modifier = Modifier.matchParentSize(),
                )
                if (palette.heroCardScrimColor != Color.Transparent) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(palette.heroCardScrimColor),
                    )
                }
            } else {
                GeometricCornerLatticeOverlay(
                    strokeColor = palette.sapphireAccent.copy(alpha = if (palette.isDark) 0.14f else 0.18f),
                    modifier = Modifier.matchParentSize(),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isFeaturedPhotoCard) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Color.White.copy(alpha = 0.22f))
                                .border(
                                    width = 0.9.dp,
                                    color = Color.White.copy(alpha = 0.36f),
                                    shape = RoundedCornerShape(13.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    Brush.verticalGradient(colors = palette.sapphireButtonGradient),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(chevronBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = chevronTint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column {
                    Text(
                        text = title,
                        fontFamily = CairoFontFamily,
                        fontSize = 15.5.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor,
                        maxLines = 2,
                        softWrap = true,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontFamily = CairoFontFamily,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = subtitleColor,
                        maxLines = 2,
                        softWrap = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeOrnamentalSectionHeader(
    title: String,
    caption: String,
    palette: SkySanctuaryPalette,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontFamily = CairoFontFamily,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold,
            color = palette.inkPrimary,
            maxLines = 1,
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            GoldRosetteOrnamentDivider(
                width = 92.dp,
                goldColor = palette.goldOrnament,
            )
        }

        Text(
            text = caption,
            fontFamily = CairoFontFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.inkSubtitle,
            maxLines = 1,
        )
    }
}

@Composable
private fun HomeFrostedFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    palette: SkySanctuaryPalette,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = palette.pearlCardBg,
        border = BorderStroke(1.dp, palette.pearlCardBorder),
        shadowElevation = 3.dp,
        modifier = modifier
            .heightIn(min = 108.dp)
            .testTag(testTag),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            GeometricCornerLatticeOverlay(
                strokeColor = palette.sapphireAccent.copy(alpha = if (palette.isDark) 0.12f else 0.16f),
                modifier = Modifier.matchParentSize(),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 13.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.icyBadgeBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = palette.sapphireDeepAccent,
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(palette.icyInsetBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column {
                    Text(
                        text = title,
                        fontFamily = CairoFontFamily,
                        fontSize = 14.5.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.inkPrimary,
                        maxLines = 2,
                        softWrap = true,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontFamily = CairoFontFamily,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.inkSubtitle,
                        maxLines = 2,
                        softWrap = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeUnifiedMushafIndexCard(
    palette: SkySanctuaryPalette,
    onOpenIndexTab: (Int) -> Unit,
) {
    val indexChips = listOf(
        0 to "السور ١١٤",
        1 to "الأجزاء ٣٠",
        2 to "الأحزاب ٦٠",
        3 to "الصفحات ٦٠٤",
    )

    Surface(
        onClick = { onOpenIndexTab(0) },
        shape = RoundedCornerShape(22.dp),
        color = palette.pearlCardBg,
        border = BorderStroke(1.dp, palette.pearlCardBorder),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_mushaf_index_btn"),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            GeometricCornerLatticeOverlay(
                strokeColor = palette.sapphireAccent.copy(alpha = if (palette.isDark) 0.12f else 0.16f),
                modifier = Modifier.matchParentSize(),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.icyBadgeBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FormatListNumbered,
                            contentDescription = null,
                            tint = palette.sapphireDeepAccent,
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "فهرس المصحف الشريف",
                            fontFamily = CairoFontFamily,
                            fontSize = 16.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.inkPrimary,
                            maxLines = 2,
                            softWrap = true,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "السور والأجزاء والأحزاب والصفحات في نافذة واحدة",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.inkSubtitle,
                            maxLines = 2,
                            softWrap = true,
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.icyInsetBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val fontScale = LocalDensity.current.fontScale
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val useSingleRow = maxWidth >= 250.dp && fontScale <= 1.35f
                    if (useSingleRow) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            indexChips.forEach { (tabIdx, label) ->
                                Surface(
                                    onClick = { onOpenIndexTab(tabIdx) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.icyInsetBg,
                                    border = BorderStroke(1.dp, palette.icyChipBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .testTag("home_mushaf_index_chip_$tabIdx"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            fontFamily = CairoFontFamily,
                                            fontSize = 10.5.sp,
                                            lineHeight = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.inkPrimary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val spacing = 6.dp
                        val chipWidth = ((maxWidth - spacing) / 2f).coerceAtLeast(72.dp)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing),
                            verticalArrangement = Arrangement.spacedBy(spacing),
                        ) {
                            indexChips.forEach { (tabIdx, label) ->
                                Surface(
                                    onClick = { onOpenIndexTab(tabIdx) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.icyInsetBg,
                                    border = BorderStroke(1.dp, palette.icyChipBorder),
                                    modifier = Modifier
                                        .width(chipWidth)
                                        .heightIn(min = 44.dp)
                                        .testTag("home_mushaf_index_chip_$tabIdx"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            fontFamily = CairoFontFamily,
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.inkPrimary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            softWrap = true,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeOfflineIntegrityPill(
    palette: SkySanctuaryPalette,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.icyChipBg,
        border = BorderStroke(1.dp, palette.icyChipBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.CloudDone,
                contentDescription = null,
                tint = palette.sapphireDeepAccent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "يعمل بالكامل دون إنترنت • ٦٠٤ صفحات • ٦٬٢٣٦ آية • دون تتبع",
                fontFamily = CairoFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.inkPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
