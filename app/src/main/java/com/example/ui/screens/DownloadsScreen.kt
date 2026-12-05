package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.FullAyahQuranDownloadProgress
import com.example.audio.SurahDownloadProgress
import com.example.data.local.DownloadedAudioEntity
import com.example.qurancore.engine.ArabicNormalizer
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.fonts.QcfFontPackProgress
import com.example.qurancore.model.ReciterInfo
import com.example.qurancore.model.Surah
import com.example.ui.components.AdaptiveScreenContainer
import com.example.ui.components.CircularDownloadCancelButton
import com.example.ui.components.GlobalThemeManager
import com.example.ui.components.GoldRosetteOrnamentDivider
import com.example.ui.components.ReciterPickerBottomSheet
import com.example.ui.components.SkySanctuaryPageScaffoldBox
import com.example.ui.components.SkySanctuarySectionHeader
import com.example.ui.components.SkySanctuaryTokens
import com.example.ui.components.SkySapphireHeroCard
import com.example.ui.components.headerBottomFeatherMask
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.LocalReadingThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    reciters: List<ReciterInfo>,
    defaultReciterId: String,
    surahs: List<Surah>,
    lastReadPage: Int,
    downloadedRecords: List<DownloadedAudioEntity>,
    offlineSurahCountsByReciter: Map<String, Int>,
    isFullSurahMp3Offline: (String, Int) -> Boolean,
    downloadProgress: SurahDownloadProgress?,
    fullAyahQuranProgress: FullAyahQuranDownloadProgress?,
    cachedQcfFontCount: Int,
    qcfPackProgress: QcfFontPackProgress?,
    onDownloadAllQcfFonts: () -> Unit,
    onCancelAllQcfFonts: () -> Unit,
    onDownloadFullQuranAudio: (String) -> Unit,
    onCancelFullQuranAudio: () -> Unit,
    onDeleteAllReciterAudio: (String) -> Unit,
    onDownloadSurah: (String, Int) -> Unit,
    onCancelDownload: () -> Unit,
    onDeleteSurah: (String, Int) -> Unit,
    onShareSurahAudio: (Surah, String) -> Unit = { _, _ -> },
    onPlaySurah: (Int, String) -> Unit,
    onOpenMushafPage: (Int) -> Unit,
    onBack: () -> Unit,
) {
    // null = Balanced 2-Card Full-Width Hub, 0 = Full Mushaf offline, 1 = Per-Reciter audio downloads
    var activeSection by remember { mutableStateOf<Int?>(null) }
    var activeReciterId by remember(defaultReciterId) { mutableStateOf(defaultReciterId) }
    var showReciterSheet by remember { mutableStateOf(false) }
    var mushafSearchQuery by remember { mutableStateOf("") }
    var audioSearchQuery by remember { mutableStateOf("") }

    BackHandler(enabled = activeSection != null) {
        activeSection = null
    }

    val activeReciter = remember(reciters, activeReciterId) {
        reciters.firstOrNull { it.id == activeReciterId } ?: reciters.firstOrNull()
    }
    val recordsForReciter = remember(downloadedRecords, activeReciterId) {
        downloadedRecords.filter { it.reciterId == activeReciterId }
    }
    val downloadedBySurah = remember(recordsForReciter) {
        recordsForReciter.groupBy { it.surah }
    }
    val totalBytes = remember(downloadedRecords) {
        downloadedRecords.sumOf { it.fileSizeBytes }
    }
    val reciterBytes = remember(recordsForReciter) {
        recordsForReciter.sumOf { it.fileSizeBytes }
    }
    val reciterCompletedSurahs = remember(downloadedBySurah, activeReciterId, surahs, offlineSurahCountsByReciter) {
        offlineSurahCountsByReciter[activeReciterId] ?: surahs.count { s ->
            (downloadedBySurah[s.number]?.size ?: 0) >= s.ayahCount || isFullSurahMp3Offline(activeReciterId, s.number)
        }
    }

    val liveQcfCount = maxOf(cachedQcfFontCount, qcfPackProgress?.downloadedCount ?: 0)
    val themeMode = LocalReadingThemeMode.current
    val palette = SkySanctuaryTokens.current

    Scaffold(
        containerColor = palette.pageContainerBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        when (activeSection) {
            null -> {
                // =========================================================================
                // HUB VIEW: THEME-ADAPTIVE LOCAL ASSET BACKGROUNDS
                // =========================================================================
                val isAudioDownloading = fullAyahQuranProgress?.inProgress == true ||
                    downloadProgress?.inProgress == true

                val mushafStatusLabel = if (qcfPackProgress?.inProgress == true) {
                    "جارٍ التنزيل"
                } else {
                    "جاهز دون نت"
                }

                val audioCountText = "${TajweedEngine.toArabicDigits(downloadedRecords.size)} آية"
                val reciterProgressText = "${TajweedEngine.toArabicDigits(reciterCompletedSurahs)} / ١١٤"
                val audioSpaceText = if (isAudioDownloading) "جارٍ التنزيل" else formatBytes(totalBytes)

                AdaptiveScreenContainer(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    showBottomLattice = true,
                    showStatusBarScrim = true,
                    applyHorizontalSafeDrawing = false,
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val viewportHeight = maxHeight

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = viewportHeight),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                // 1. Mosque Sky Header Image + Theme Scrim + Title + Overlapping Library Summary Strip
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(256.dp),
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
                                                .height(56.dp)
                                                .align(Alignment.BottomCenter)
                                                .background(
                                                    Brush.verticalGradient(
                                                        colors = listOf(Color.Transparent, palette.headerBottomFade),
                                                    ),
                                                ),
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .statusBarsPadding()
                                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                                            .padding(horizontal = 16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 6.dp),
                                            horizontalArrangement = Arrangement.Start,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Surface(
                                                onClick = onBack,
                                                shape = CircleShape,
                                                color = palette.frostedButtonBg,
                                                border = BorderStroke(1.dp, palette.frostedButtonBorder),
                                                shadowElevation = 2.dp,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("downloads_back_btn"),
                                            ) {
                                                Box(
                                                    modifier = Modifier.size(40.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                        contentDescription = "رجوع",
                                                        tint = palette.inkPrimary,
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = palette.headerBottomFade.copy(
                                                alpha = if (palette.isDark) 0.62f else 0.58f,
                                            ),
                                            border = BorderStroke(0.6.dp, palette.frostedButtonBorder.copy(alpha = 0.6f)),
                                            shadowElevation = 0.dp,
                                            modifier = Modifier
                                                .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                                                .fillMaxWidth()
                                                .testTag("downloads_header_card"),
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                Text(
                                                    text = "مركز التحميلات",
                                                    fontFamily = CairoFontFamily,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 23.sp,
                                                    lineHeight = 30.sp,
                                                    color = palette.inkPrimary,
                                                    textAlign = TextAlign.Center,
                                                )
                                                Text(
                                                    text = "دون إنترنت",
                                                    fontFamily = CairoFontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 14.5.sp,
                                                    lineHeight = 20.sp,
                                                    color = palette.inkSubtitle,
                                                    textAlign = TextAlign.Center,
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                GoldRosetteOrnamentDivider(
                                                    width = 148.dp,
                                                    goldColor = palette.goldOrnament,
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(14.dp))

                                        Box(
                                            modifier = Modifier
                                                .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                                                .fillMaxWidth()
                                                .testTag("downloads_hub_strip"),
                                        ) {
                                            DownloadsHubHeaderStrip(
                                                liveQcfCount = liveQcfCount,
                                                totalBytes = totalBytes,
                                            )
                                        }
                                    }
                                }

                                // 3. Main Two Hub Showcase Cards
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 680.dp)
                                        .fillMaxWidth()
                                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    FeaturedMushafHubCard(
                                        liveQcfCount = liveQcfCount,
                                        statusLabel = mushafStatusLabel,
                                        onOpenClick = { activeSection = 0 },
                                    )

                                    AudioRecitersHubCard(
                                        recitersCount = reciters.size.coerceAtLeast(15),
                                        downloadedAyahsText = audioCountText,
                                        reciterSurahsText = reciterProgressText,
                                        storageText = audioSpaceText,
                                        onOpenClick = { activeSection = 1 },
                                    )
                                }

                                // 4. Bottom Hint Pill cleanly above system nav bar / mini-player over bottom geometric corners
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .windowInsetsPadding(
                                            WindowInsets.safeDrawing.only(
                                                WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                                            ),
                                        )
                                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(24.dp),
                                        color = palette.icyChipBg,
                                        border = BorderStroke(1.dp, palette.icyChipBorder),
                                        shadowElevation = 1.dp,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = palette.sapphireAccent,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Text(
                                                text = "اضغط على زر فتح في أي بطاقة لإدارة تحميلاتها",
                                                fontFamily = CairoFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                lineHeight = 18.sp,
                                                color = palette.inkPrimary,
                                                maxLines = 2,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            0 -> {
                // =========================================================================
                // SECTION 1: FULL MUSHAF & SURAHS WITHOUT AUDIO (EXACT DOWNLOADS HUB STYLE)
                // =========================================================================
                val filteredMushafSurahs = remember(surahs, mushafSearchQuery) {
                    filterSurahsByQuery(surahs, mushafSearchQuery)
                }

                SkySanctuaryPageScaffoldBox(
                    modifier = Modifier.padding(innerPadding),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        item(key = "mushaf_sky_header") {
                            DownloadsSectionSkyHeader(
                                title = "المصحف كاملاً",
                                subtitle = "بدون صوت • قراءة دون إنترنت",
                                onBack = { activeSection = null },
                            )
                        }

                        item(key = "mushaf_offline_hero") {
                            SkySapphireHeroCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.White.copy(alpha = 0.20f)),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CheckCircle,
                                                        contentDescription = "متاح دون إنترنت",
                                                        tint = palette.goldHighlight,
                                                        modifier = Modifier.size(22.dp),
                                                    )
                                                }
                                                Text(
                                                    text = "المصحف الشريف كاملاً (بدون صوت)",
                                                    fontFamily = CairoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 16.5.sp,
                                                    lineHeight = 22.sp,
                                                    color = Color.White,
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "الرسم العثماني  •  ألوان التجويد",
                                                fontFamily = CairoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp,
                                                color = palette.goldHighlight,
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = "٦٬٢٣٦ آية • ١١٤ سورة • ٦٠٤ صفحة جاهزة بالكامل للقراءة دون إنترنت",
                                                fontFamily = CairoFontFamily,
                                                fontSize = 11.5.sp,
                                                lineHeight = 17.sp,
                                                color = Color.White.copy(alpha = 0.94f),
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Image(
                                            painter = painterResource(id = R.drawable.img_quran_rehal),
                                            contentDescription = "المصحف الشريف على الحامل الخشبي",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .width(104.dp)
                                                .height(88.dp),
                                        )
                                    }

                                    Surface(
                                        onClick = { onOpenMushafPage(lastReadPage) },
                                        shape = RoundedCornerShape(22.dp),
                                        color = Color.Transparent,
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f)),
                                        shadowElevation = 4.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("open_offline_continuous_mushaf_btn"),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    Brush.horizontalGradient(
                                                        colors = palette.sapphireButtonGradient,
                                                    ),
                                                )
                                                .padding(horizontal = 18.dp, vertical = 12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                                    contentDescription = null,
                                                    tint = palette.goldHighlight,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "فتح المصحف المستمر (تمرير الصفحات)",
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
                        }

                        item(key = "qcf_v4_offline_card") {
                            Surface(
                                modifier = Modifier
                                    .widthIn(max = 680.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                shape = RoundedCornerShape(22.dp),
                                color = palette.pearlCardBg,
                                border = BorderStroke(1.dp, palette.pearlCardBorder),
                                shadowElevation = 5.dp,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 15.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(palette.icyBadgeBg),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Layers,
                                                contentDescription = null,
                                                tint = palette.sapphireDeepAccent,
                                                modifier = Modifier.size(23.dp),
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "صفحات مصحف التجويد الملونة (QCF V4)",
                                                fontFamily = CairoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.5.sp,
                                                color = palette.inkPrimary,
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "محفوظ محلياً: ${TajweedEngine.toArabicDigits(liveQcfCount)} / ٦٠٤ صفحة (مع خط KFGQPC المدمج لكامل المصحف)",
                                                fontFamily = CairoFontFamily,
                                                fontSize = 11.5.sp,
                                                lineHeight = 16.5.sp,
                                                color = palette.inkSubtitle,
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = palette.icyChipBg,
                                            border = BorderStroke(1.dp, palette.icyChipBorder),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                if (liveQcfCount >= 604) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CheckCircle,
                                                        contentDescription = "مكتمل",
                                                        tint = palette.sapphireAccent,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                }
                                                Text(
                                                    text = "${TajweedEngine.toArabicDigits(liveQcfCount)} / ٦٠٤",
                                                    fontFamily = CairoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = palette.inkPrimary,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                    }

                                    if (qcfPackProgress?.inProgress == true) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        LinearProgressIndicator(
                                            progress = { (qcfPackProgress.downloadedCount / 604f).coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                            color = palette.sapphireAccent,
                                            trackColor = palette.icyBadgeBg,
                                            strokeCap = StrokeCap.Round,
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        OutlinedButton(
                                            onClick = onCancelAllQcfFonts,
                                            shape = RoundedCornerShape(20.dp),
                                            border = BorderStroke(1.dp, palette.skyPillBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("cancel_qcf_fonts_btn"),
                                        ) {
                                            Icon(
                                                Icons.Filled.Cancel,
                                                contentDescription = null,
                                                tint = palette.inkPrimary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "إلغاء تحميل الصفحات",
                                                fontFamily = CairoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = palette.inkPrimary,
                                            )
                                        }
                                    } else if (liveQcfCount < 604) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Surface(
                                            onClick = onDownloadAllQcfFonts,
                                            shape = RoundedCornerShape(22.dp),
                                            color = Color.Transparent,
                                            border = BorderStroke(1.dp, palette.skyPillBorder),
                                            shadowElevation = 2.dp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("download_qcf_fonts_btn"),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            colors = palette.sapphireButtonGradient,
                                                        ),
                                                    )
                                                    .padding(horizontal = 18.dp, vertical = 11.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Download,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = "تحميل باقي صفحات المصحف (٦٠٤ صفحة)",
                                                        fontFamily = CairoFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = Color.White,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    qcfPackProgress?.error?.let { err ->
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = err,
                                            fontFamily = CairoFontFamily,
                                            fontSize = 12.sp,
                                            color = palette.dangerRed,
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "mushaf_surahs_search") {
                            Surface(
                                modifier = Modifier
                                    .widthIn(max = 680.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                shape = RoundedCornerShape(20.dp),
                                color = palette.pearlCardBg,
                                border = BorderStroke(1.dp, palette.pearlCardStrongBorder),
                                shadowElevation = 3.dp,
                            ) {
                                OutlinedTextField(
                                    value = mushafSearchQuery,
                                    onValueChange = { mushafSearchQuery = it },
                                    placeholder = {
                                        Text(
                                            text = "ابحث عن سورة لقراءتها بدون صوت...",
                                            fontFamily = CairoFontFamily,
                                            fontSize = 13.sp,
                                            color = palette.inkMuted,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = null,
                                            tint = palette.sapphireDeepAccent,
                                        )
                                    },
                                    trailingIcon = {
                                        if (mushafSearchQuery.isNotEmpty()) {
                                            IconButton(onClick = { mushafSearchQuery = "" }) {
                                                Icon(
                                                    imageVector = Icons.Filled.Clear,
                                                    contentDescription = "مسح البحث",
                                                    tint = palette.inkSubtitle,
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(20.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = palette.inkPrimary,
                                        unfocusedTextColor = palette.inkPrimary,
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedBorderColor = palette.sapphireAccent,
                                        unfocusedBorderColor = Color.Transparent,
                                        cursorColor = palette.sapphireDeepAccent,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("downloads_mushaf_search"),
                                )
                            }
                        }

                        item(key = "mushaf_surahs_section_label") {
                            Row(
                                modifier = Modifier
                                    .widthIn(max = 680.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "فهرس السور دون إنترنت",
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = palette.inkPrimary,
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.icyChipBg,
                                    border = BorderStroke(1.dp, palette.icyChipBorder),
                                ) {
                                    Text(
                                        text = "${TajweedEngine.toArabicDigits(filteredMushafSurahs.size)} سورة",
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        color = palette.inkPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        items(filteredMushafSurahs, key = { "mushaf_${it.number}" }) { surah ->
                            Surface(
                                onClick = { onOpenMushafPage(surah.startPage) },
                                modifier = Modifier
                                    .widthIn(max = 680.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .testTag("offline_mushaf_surah_${surah.number}"),
                                shape = RoundedCornerShape(18.dp),
                                color = palette.pearlCardBg,
                                border = BorderStroke(1.dp, palette.pearlCardBorder),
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
                                            .background(palette.icyBadgeBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = TajweedEngine.toArabicDigits(surah.number),
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = palette.inkPrimary,
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = surah.name,
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.inkPrimary,
                                        )
                                        Text(
                                            text = "${surah.arabicRevelationType} • ${TajweedEngine.toArabicDigits(surah.ayahCount)} آية • ص ${TajweedEngine.toArabicDigits(surah.startPage)} - ${TajweedEngine.toArabicDigits(surah.endPage)} • متاح دون إنترنت",
                                            fontFamily = CairoFontFamily,
                                            fontSize = 11.5.sp,
                                            color = palette.sapphireAccent,
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = Color.Transparent,
                                        border = BorderStroke(1.dp, palette.skyPillBorder),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .background(
                                                    Brush.horizontalGradient(
                                                        colors = palette.skyPillGradient,
                                                    ),
                                                )
                                                .padding(horizontal = 13.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                                contentDescription = null,
                                                tint = palette.inkPrimary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = "قراءة",
                                                fontFamily = CairoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp,
                                                color = palette.inkPrimary,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "mushaf_bottom_spacer") {
                            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
                        }
                    }
                }
            }

            else -> {
                // =========================================================================
                // SECTION 2: PER-RECITER AUDIO DOWNLOADS (UNIFIED DOWNLOADS HUB STYLE)
                // =========================================================================
                val filteredAudioSurahs = remember(surahs, audioSearchQuery) {
                    filterSurahsByQuery(surahs, audioSearchQuery)
                }

                SkySanctuaryPageScaffoldBox(
                    modifier = Modifier.padding(innerPadding),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        item(key = "audio_sky_header") {
                            DownloadsSectionSkyHeader(
                                title = "التلاوات الصوتية",
                                subtitle = "لكل قارئ • تحميل ومشاركة",
                                onBack = { activeSection = null },
                            )
                        }

                        item(key = "audio_storage_banner") {
                            SkySapphireHeroCard(
                                cornerRadius = 22.dp,
                                shadowElevation = 6.dp,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.20f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Storage,
                                            contentDescription = null,
                                            tint = palette.goldHighlight,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "التلاوات المحفوظة محلياً (جميع القراء)",
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = "${TajweedEngine.toArabicDigits(downloadedRecords.size)} ملف آية جاهز للاستماع دون إنترنت",
                                            fontFamily = CairoFontFamily,
                                            fontSize = 11.5.sp,
                                            color = Color.White.copy(alpha = 0.90f),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        color = palette.heroPillBg,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, palette.heroPillBorder),
                                    ) {
                                        Text(
                                            text = formatBytes(totalBytes),
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = palette.heroPillText,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (activeReciter != null) {
                            item(key = "kashida_active_reciter_card") {
                                Surface(
                                    onClick = { showReciterSheet = true },
                                    modifier = Modifier
                                        .widthIn(max = 680.dp)
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .testTag("downloads_choose_reciter_card"),
                                    shape = RoundedCornerShape(20.dp),
                                    color = palette.pearlCardBg,
                                    border = BorderStroke(1.dp, palette.pearlCardStrongBorder),
                                    shadowElevation = 4.dp,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(13.dp))
                                                .background(palette.icyBadgeBg),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.RecordVoiceOver,
                                                contentDescription = null,
                                                tint = palette.sapphireDeepAccent,
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = activeReciter.arabicName,
                                                fontFamily = CairoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = palette.inkPrimary,
                                            )
                                            Text(
                                                text = "${activeReciter.style} • المحمل: ${TajweedEngine.toArabicDigits(reciterCompletedSurahs)} / ١١٤ سورة • ${formatBytes(reciterBytes)}",
                                                fontFamily = CairoFontFamily,
                                                fontSize = 11.5.sp,
                                                color = palette.sapphireAccent,
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            color = Color.Transparent,
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(1.dp, palette.skyPillBorder),
                                        ) {
                                            Text(
                                                text = "تغيير القارئ",
                                                fontFamily = CairoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = palette.inkPrimary,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            colors = palette.skyPillGradient,
                                                        ),
                                                    )
                                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "reciter_chips_row") {
                            LazyRow(
                                modifier = Modifier
                                    .widthIn(max = 680.dp)
                                    .fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(reciters, key = { it.id }) { reciter ->
                                    val recOfflineCount = offlineSurahCountsByReciter[reciter.id] ?: 0
                                    val isSelected = activeReciterId == reciter.id
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { activeReciterId = reciter.id },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = palette.pearlCardBg,
                                            labelColor = palette.inkPrimary,
                                            selectedContainerColor = palette.sapphireButtonGradient.first(),
                                            selectedLabelColor = Color.White,
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = isSelected,
                                            borderColor = palette.pearlCardStrongBorder,
                                            selectedBorderColor = palette.sapphireButtonGradient.last(),
                                        ),
                                        label = {
                                            Text(
                                                text = if (recOfflineCount > 0) {
                                                    "${reciter.arabicName} (${TajweedEngine.toArabicDigits(recOfflineCount)}/١١٤)"
                                                } else {
                                                    reciter.arabicName
                                                },
                                                fontFamily = CairoFontFamily,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            )
                                        },
                                    )
                                }
                            }
                        }

                        if (activeReciter != null) {
                            item(key = "full_quran_audio_card_${activeReciter.id}") {
                                val isThisReciterFullDownloading = fullAyahQuranProgress?.inProgress == true &&
                                    fullAyahQuranProgress.reciterId == activeReciter.id
                                Surface(
                                    modifier = Modifier
                                        .widthIn(max = 680.dp)
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    shape = RoundedCornerShape(22.dp),
                                    color = palette.pearlCardBg,
                                    border = BorderStroke(1.dp, palette.pearlCardBorder),
                                    shadowElevation = 5.dp,
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = "تحميل القرآن كاملاً صوتياً (١١٤ سورة)",
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = palette.inkPrimary,
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = "بصوت القارئ: ${activeReciter.arabicName} — ${TajweedEngine.toArabicDigits(reciterCompletedSurahs)} من ١١٤ سورة جاهزة دون إنترنت",
                                            fontFamily = CairoFontFamily,
                                            fontSize = 12.sp,
                                            color = palette.inkSubtitle,
                                        )

                                        if (isThisReciterFullDownloading) {
                                            val fullProg = fullAyahQuranProgress
                                            val sName = surahs.firstOrNull { it.number == fullProg.currentSurahNumber }?.name.orEmpty()
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = "جارٍ تحميل $sName (${TajweedEngine.toArabicDigits(fullAyahQuranProgress.completedSurahs)}/${TajweedEngine.toArabicDigits(fullAyahQuranProgress.totalSurahs)} سورة • آية ${TajweedEngine.toArabicDigits(fullAyahQuranProgress.currentAyahDownloaded)}/${TajweedEngine.toArabicDigits(fullAyahQuranProgress.currentSurahTotalAyahs)})",
                                                fontFamily = CairoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = palette.sapphireAccent,
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            LinearProgressIndicator(
                                                progress = {
                                                    (fullAyahQuranProgress.completedSurahs.toFloat() /
                                                        fullAyahQuranProgress.totalSurahs.coerceAtLeast(1)).coerceIn(0.02f, 1f)
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(8.dp)
                                                    .clip(RoundedCornerShape(8.dp)),
                                                color = palette.sapphireAccent,
                                                trackColor = palette.icyBadgeBg,
                                                strokeCap = StrokeCap.Round,
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            OutlinedButton(
                                                onClick = onCancelFullQuranAudio,
                                                shape = RoundedCornerShape(20.dp),
                                                border = BorderStroke(1.dp, palette.skyPillBorder),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("cancel_full_quran_audio_btn"),
                                            ) {
                                                Icon(Icons.Filled.Cancel, contentDescription = null, tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("إلغاء تحميل المصحف الصوتي", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, color = palette.inkPrimary)
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.height(12.dp))
                                            val primaryActionLabel = if (reciterCompletedSurahs >= 114) {
                                                "تشغيل القرآن كاملاً في المصحف المستمر"
                                            } else {
                                                "تحميل القرآن كاملاً (١١٤ سورة) لهذا القارئ"
                                            }
                                            val primaryActionIcon = if (reciterCompletedSurahs >= 114) {
                                                Icons.Filled.PlayArrow
                                            } else {
                                                Icons.Filled.Download
                                            }
                                            val primaryActionTag = if (reciterCompletedSurahs >= 114) {
                                                "play_offline_full_quran_btn"
                                            } else {
                                                "download_full_quran_audio_btn"
                                            }
                                            Surface(
                                                onClick = {
                                                    if (reciterCompletedSurahs >= 114) {
                                                        onPlaySurah(1, activeReciter.id)
                                                    } else {
                                                        onDownloadFullQuranAudio(activeReciter.id)
                                                    }
                                                },
                                                shape = RoundedCornerShape(22.dp),
                                                color = Color.Transparent,
                                                border = BorderStroke(1.dp, palette.skyPillBorder),
                                                shadowElevation = 2.dp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag(primaryActionTag),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .background(
                                                            Brush.horizontalGradient(
                                                                colors = palette.sapphireButtonGradient,
                                                            ),
                                                        )
                                                        .padding(horizontal = 18.dp, vertical = 11.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center,
                                                    ) {
                                                        Icon(primaryActionIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = primaryActionLabel,
                                                            fontFamily = CairoFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 13.sp,
                                                            color = Color.White,
                                                        )
                                                    }
                                                }
                                            }

                                            if (reciterCompletedSurahs > 0 || reciterBytes > 0) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                OutlinedButton(
                                                    onClick = { onDeleteAllReciterAudio(activeReciter.id) },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 46.dp)
                                                        .testTag("delete_all_reciter_audio_btn"),
                                                    shape = RoundedCornerShape(20.dp),
                                                    border = BorderStroke(1.dp, palette.dangerRed.copy(alpha = 0.45f)),
                                                ) {
                                                    Icon(
                                                        Icons.Filled.DeleteOutline,
                                                        contentDescription = null,
                                                        tint = palette.dangerRed,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "حذف جميع تلاوات القارئ المحملة (${formatBytes(reciterBytes)})",
                                                        color = palette.dangerRed,
                                                        fontFamily = CairoFontFamily,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 12.5.sp,
                                                    )
                                                }
                                            }
                                        }

                                        if (fullAyahQuranProgress?.error != null && fullAyahQuranProgress.reciterId == activeReciter.id) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = fullAyahQuranProgress.error,
                                                fontFamily = CairoFontFamily,
                                                fontSize = 12.sp,
                                                color = palette.dangerRed,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (downloadProgress != null && (downloadProgress.inProgress || downloadProgress.error != null)) {
                            item(key = "active_single_surah_banner") {
                                val surahName = surahs.firstOrNull { it.number == downloadProgress.surahNumber }?.name.orEmpty()
                                Surface(
                                    modifier = Modifier
                                        .widthIn(max = 680.dp)
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    color = palette.icyChipBg,
                                    border = BorderStroke(1.dp, palette.icyChipBorder),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = if (downloadProgress.inProgress) {
                                                    "جارٍ تنزيل $surahName (${downloadProgress.downloadedAyahs}/${downloadProgress.totalAyahs})"
                                                } else {
                                                    downloadProgress.error ?: "اكتمل التنزيل"
                                                },
                                                fontFamily = CairoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = palette.inkPrimary,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (downloadProgress.inProgress) {
                                                IconButton(onClick = onCancelDownload, modifier = Modifier.size(36.dp)) {
                                                    Icon(Icons.Filled.Cancel, contentDescription = "إلغاء التنزيل", tint = palette.inkPrimary)
                                                }
                                            }
                                        }
                                        if (downloadProgress.inProgress) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            LinearProgressIndicator(
                                                progress = {
                                                    (downloadProgress.downloadedAyahs.toFloat() / downloadProgress.totalAyahs.coerceAtLeast(1))
                                                        .coerceIn(0f, 1f)
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(7.dp)
                                                    .clip(RoundedCornerShape(7.dp)),
                                                color = palette.sapphireAccent,
                                                trackColor = palette.icyInsetBg,
                                                strokeCap = StrokeCap.Round,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "audio_surahs_search") {
                            Surface(
                                modifier = Modifier
                                    .widthIn(max = 680.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                shape = RoundedCornerShape(20.dp),
                                color = palette.pearlCardBg,
                                border = BorderStroke(1.dp, palette.pearlCardStrongBorder),
                                shadowElevation = 3.dp,
                            ) {
                                OutlinedTextField(
                                    value = audioSearchQuery,
                                    onValueChange = { audioSearchQuery = it },
                                    placeholder = {
                                        Text(
                                            text = "ابحث عن سورة لتحميلها أو تشغيلها صوتياً...",
                                            fontFamily = CairoFontFamily,
                                            fontSize = 13.sp,
                                            color = palette.inkMuted,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = null,
                                            tint = palette.sapphireDeepAccent,
                                        )
                                    },
                                    trailingIcon = {
                                        if (audioSearchQuery.isNotEmpty()) {
                                            IconButton(onClick = { audioSearchQuery = "" }) {
                                                Icon(
                                                    imageVector = Icons.Filled.Clear,
                                                    contentDescription = "مسح البحث",
                                                    tint = palette.inkSubtitle,
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(20.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = palette.inkPrimary,
                                        unfocusedTextColor = palette.inkPrimary,
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedBorderColor = palette.sapphireAccent,
                                        unfocusedBorderColor = Color.Transparent,
                                        cursorColor = palette.sapphireDeepAccent,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("downloads_audio_search"),
                                )
                            }
                        }

                        items(filteredAudioSurahs, key = { "audio_${activeReciterId}_${it.number}" }) { surah ->
                            val downloadedForSurah = downloadedBySurah[surah.number].orEmpty()
                            val fullMp3Offline = isFullSurahMp3Offline(activeReciterId, surah.number)
                            val isComplete = downloadedForSurah.size >= surah.ayahCount || fullMp3Offline
                            val surahSize = downloadedForSurah.sumOf { it.fileSizeBytes }

                            Surface(
                                modifier = Modifier
                                    .widthIn(max = 680.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                shape = RoundedCornerShape(18.dp),
                                color = palette.pearlCardBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isComplete) palette.sapphireAccent.copy(alpha = 0.55f) else palette.pearlCardBorder,
                                ),
                                shadowElevation = 3.dp,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(if (isComplete) palette.icyChipBg else palette.icyBadgeBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = TajweedEngine.toArabicDigits(surah.number),
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = palette.inkPrimary,
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = surah.name,
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.inkPrimary,
                                        )
                                        Text(
                                            text = when {
                                                downloadedForSurah.size >= surah.ayahCount ->
                                                    "${surah.arabicRevelationType} • ${TajweedEngine.toArabicDigits(downloadedForSurah.size)}/${TajweedEngine.toArabicDigits(surah.ayahCount)} آية • ${formatBytes(surahSize)}"
                                                fullMp3Offline ->
                                                    "${surah.arabicRevelationType} • تلاوة السورة كاملة محملة دون إنترنت"
                                                downloadedForSurah.isNotEmpty() ->
                                                    "${surah.arabicRevelationType} • ${TajweedEngine.toArabicDigits(downloadedForSurah.size)}/${TajweedEngine.toArabicDigits(surah.ayahCount)} آية • ${formatBytes(surahSize)}"
                                                else ->
                                                    "${surah.arabicRevelationType} • ${TajweedEngine.toArabicDigits(surah.ayahCount)} آية • غير محملة"
                                            },
                                            fontFamily = CairoFontFamily,
                                            fontSize = 11.5.sp,
                                            color = if (isComplete) palette.sapphireAccent else palette.inkSubtitle,
                                        )
                                    }

                                    val isDownloadingThisSurah = downloadProgress?.inProgress == true &&
                                        downloadProgress.reciterId == activeReciterId &&
                                        downloadProgress.surahNumber == surah.number
                                    val surahProgressFraction = if (isDownloadingThisSurah) {
                                        (downloadProgress.downloadedAyahs.toFloat() /
                                            downloadProgress.totalAyahs.coerceAtLeast(1)).coerceIn(0.03f, 1f)
                                    } else null

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onPlaySurah(surah.number, activeReciterId) },
                                            modifier = Modifier.testTag("download_play_surah_${surah.number}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "تشغيل السورة في المصحف",
                                                tint = palette.sapphireDeepAccent,
                                            )
                                        }

                                        IconButton(
                                            onClick = { onShareSurahAudio(surah, activeReciterId) },
                                            modifier = Modifier.testTag("download_share_surah_${surah.number}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Share,
                                                contentDescription = "مشاركة السورة كملف صوتي",
                                                tint = palette.sapphireDeepAccent,
                                            )
                                        }

                                        if (surahProgressFraction != null) {
                                            CircularDownloadCancelButton(
                                                progress = surahProgressFraction,
                                                onCancel = onCancelDownload,
                                                size = 40.dp,
                                            )
                                        } else if (isComplete) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "محملة بالكامل",
                                                tint = palette.sapphireAccent,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            IconButton(
                                                onClick = { onDeleteSurah(activeReciterId, surah.number) },
                                                modifier = Modifier.testTag("download_delete_surah_${surah.number}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.DeleteOutline,
                                                    contentDescription = "حذف التلاوة المحملة",
                                                    tint = palette.dangerRed,
                                                )
                                            }
                                        } else {
                                            IconButton(
                                                onClick = { onDownloadSurah(activeReciterId, surah.number) },
                                                modifier = Modifier.testTag("download_surah_btn_${surah.number}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Download,
                                                    contentDescription = "تنزيل السورة",
                                                    tint = palette.sapphireDeepAccent,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "audio_bottom_spacer") {
                            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
                        }
                    }
                }
            }
        }

        if (showReciterSheet) {
            ReciterPickerBottomSheet(
                reciters = reciters,
                selectedReciterId = activeReciterId,
                downloadedSurahCountsByReciter = offlineSurahCountsByReciter,
                onSelectReciter = { reciter ->
                    activeReciterId = reciter.id
                    showReciterSheet = false
                },
                onDismiss = { showReciterSheet = false },
            )
        }
    }
}

@Composable
private fun DownloadsSectionSkyHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
) {
    SkySanctuarySectionHeader(
        title = title,
        subtitle = subtitle,
        onBack = onBack,
        backTestTag = "downloads_back_btn",
    )
}

@Composable
private fun DownloadsHubHeaderStrip(
    liveQcfCount: Int,
    totalBytes: Long,
) {
    val palette = SkySanctuaryTokens.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = palette.pearlCardBg,
        border = BorderStroke(1.dp, palette.pearlCardBorder),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(palette.icyInsetBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "مكتبة العمل دون اتصال",
                    fontFamily = CairoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp,
                    color = palette.inkPrimary,
                )
                Text(
                    text = "تصفح المصحف الشريف أو إدارة تحميلات القراء الصوتية",
                    fontFamily = CairoFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = palette.inkSubtitle,
                )
            }

            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(54.dp)
                    .background(palette.pearlCardStrongBorder),
            )
            Spacer(modifier = Modifier.width(10.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 50.dp, height = 44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.icyBadgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Folder,
                        contentDescription = null,
                        tint = palette.sapphireAccent,
                        modifier = Modifier.size(32.dp),
                    )
                    Icon(
                        imageVector = Icons.Filled.ArrowDownward,
                        contentDescription = null,
                        tint = if (palette.isDark) Color(0xFF0B1120) else Color.White,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .size(14.dp),
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.icyChipBg,
                    border = BorderStroke(1.dp, palette.icyChipBorder),
                ) {
                    Text(
                        text = "${TajweedEngine.toArabicDigits(liveQcfCount)} ص  |  ${formatBytes(totalBytes)}",
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = palette.inkPrimary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedMushafHubCard(
    liveQcfCount: Int,
    statusLabel: String,
    onOpenClick: () -> Unit,
) {
    val mode = LocalReadingThemeMode.current
    val palette = SkySanctuaryTokens.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = palette.sapphireHeroBase,
        border = BorderStroke(1.dp, palette.sapphireHeroBorder),
        shadowElevation = 7.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.bg_quran_card),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = GlobalThemeManager.heroCardColorFilter(mode),
                modifier = Modifier.matchParentSize(),
            )
            if (palette.heroCardScrimColor != Color.Transparent) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(palette.heroCardScrimColor),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }

                            Column {
                                Text(
                                    text = "المصحف كاملاً",
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp,
                                    lineHeight = 24.sp,
                                    color = Color.White,
                                )
                                Text(
                                    text = "(بدون صوت)",
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    lineHeight = 20.sp,
                                    color = Color.White.copy(alpha = 0.94f),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "الرسم العثماني  •  ألوان التجويد",
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = palette.goldHighlight,
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "اقرأ السور الـ ١١٤ والـ ٦٠٤ صفحة كاملة مع تحميل صفحات مصحف التجويد الملونة (QCF V4) للعمل دون اتصال بالإنترنت.",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.5.sp,
                            lineHeight = 17.5.sp,
                            color = Color.White.copy(alpha = 0.94f),
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Image(
                        painter = painterResource(id = R.drawable.img_quran_rehal),
                        contentDescription = "المصحف الشريف على الحامل الخشبي",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .width(126.dp)
                            .height(106.dp),
                    )
                }

                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HubInlineStatPill(
                        text = "${TajweedEngine.toArabicDigits(liveQcfCount)} / ٦٠٤",
                        icon = Icons.Filled.Description,
                        bgColor = palette.heroPillBg,
                        borderColor = palette.heroPillBorder,
                        textColor = palette.heroPillText,
                        iconTint = palette.heroPillIconTint,
                        elevation = 2.dp,
                        modifier = Modifier.widthIn(min = 84.dp),
                    )
                    HubInlineStatPill(
                        text = "١١٤ سورة",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        bgColor = palette.heroPillBg,
                        borderColor = palette.heroPillBorder,
                        textColor = palette.heroPillText,
                        iconTint = palette.heroPillIconTint,
                        elevation = 2.dp,
                        modifier = Modifier.widthIn(min = 84.dp),
                    )
                    HubInlineStatPill(
                        text = statusLabel,
                        icon = Icons.Filled.Layers,
                        bgColor = palette.heroPillBg,
                        borderColor = palette.heroPillBorder,
                        textColor = palette.heroPillText,
                        iconTint = palette.heroPillIconTint,
                        elevation = 2.dp,
                        modifier = Modifier.widthIn(min = 84.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Surface(
                        onClick = onOpenClick,
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .widthIn(min = 148.dp)
                            .heightIn(min = 48.dp)
                            .testTag("downloads_tab_0"),
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    Brush.horizontalGradient(
                                        colors = palette.sapphireButtonGradient,
                                    ),
                                )
                                .padding(horizontal = 24.dp, vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = "فتح",
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Filled.ChevronLeft,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioRecitersHubCard(
    recitersCount: Int,
    downloadedAyahsText: String,
    reciterSurahsText: String,
    storageText: String,
    onOpenClick: () -> Unit,
) {
    val palette = SkySanctuaryTokens.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = palette.pearlCardBg,
        border = BorderStroke(1.dp, palette.pearlCardBorder),
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.icyBadgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = palette.sapphireDeepAccent,
                        modifier = Modifier.size(25.dp),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "التلاوات الصوتية",
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        lineHeight = 23.sp,
                        color = palette.inkPrimary,
                    )
                    Text(
                        text = "(لكل قارئ)",
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        color = palette.inkPrimary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${TajweedEngine.toArabicDigits(recitersCount)} قارئاً  •  تحميل ومشاركة",
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = palette.sapphireAccent,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(44.dp)
                        .background(palette.pearlCardStrongBorder),
                )
                Spacer(modifier = Modifier.width(10.dp))

                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.icyBadgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Headphones,
                        contentDescription = null,
                        tint = palette.sapphireDeepAccent,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            Text(
                text = "اختر قارئك المفضل وحمّل السور منفردة أو المصحف الصوتي كاملاً للاستماع والمشاركة في أي وقت دون إنترنت.",
                fontFamily = CairoFontFamily,
                fontSize = 12.5.sp,
                lineHeight = 19.sp,
                color = palette.inkBody,
            )

            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HubInlineStatPill(
                    text = downloadedAyahsText,
                    icon = Icons.Filled.PersonOutline,
                    bgColor = palette.icyInsetBg,
                    borderColor = palette.pearlCardStrongBorder,
                    textColor = palette.inkPrimary,
                    iconTint = palette.sapphireDeepAccent,
                    elevation = 0.dp,
                    modifier = Modifier.widthIn(min = 84.dp),
                )
                HubInlineStatPill(
                    text = reciterSurahsText,
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    bgColor = palette.icyInsetBg,
                    borderColor = palette.pearlCardStrongBorder,
                    textColor = palette.inkPrimary,
                    iconTint = palette.sapphireDeepAccent,
                    elevation = 0.dp,
                    modifier = Modifier.widthIn(min = 84.dp),
                )
                HubInlineStatPill(
                    text = storageText,
                    icon = Icons.Filled.Download,
                    bgColor = palette.icyInsetBg,
                    borderColor = palette.pearlCardStrongBorder,
                    textColor = palette.inkPrimary,
                    iconTint = palette.sapphireDeepAccent,
                    elevation = 0.dp,
                    modifier = Modifier.widthIn(min = 84.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Surface(
                    onClick = onOpenClick,
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, palette.skyPillBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .widthIn(min = 148.dp)
                        .heightIn(min = 48.dp)
                        .testTag("downloads_tab_1"),
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    colors = palette.skyPillGradient,
                                ),
                            )
                            .padding(horizontal = 24.dp, vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "فتح",
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = palette.inkPrimary,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Filled.ChevronLeft,
                                contentDescription = null,
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubInlineStatPill(
    text: String,
    icon: ImageVector,
    bgColor: Color,
    borderColor: Color,
    textColor: Color,
    iconTint: Color,
    elevation: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.heightIn(min = 42.dp),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = elevation,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                softWrap = true,
            )
        }
    }
}

private fun filterSurahsByQuery(surahs: List<Surah>, rawQuery: String): List<Surah> {
    val q = rawQuery.trim()
    if (q.isEmpty()) return surahs
    val normalizedQ = ArabicNormalizer.normalizeForSearch(q)
    val westernNum = ArabicNormalizer.toWesternDigits(q).toIntOrNull()
    return surahs.filter { s ->
        (westernNum != null && s.number == westernNum) ||
            ArabicNormalizer.normalizeForSearch(s.name).contains(normalizedQ) ||
            s.englishName.contains(q, ignoreCase = true)
    }
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> String.format(java.util.Locale.US, "%.1f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
}
