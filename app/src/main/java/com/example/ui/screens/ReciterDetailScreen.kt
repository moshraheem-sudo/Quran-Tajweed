package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.FullReciterDownloadProgress
import com.example.audio.ReciterSurahPlayerState
import com.example.qurancore.engine.ArabicNormalizer
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.model.ReciterInfo
import com.example.qurancore.model.ReciterStyle
import com.example.qurancore.model.ReciterSurahBookmark
import com.example.qurancore.model.Surah
import com.example.ui.components.CircularDownloadCancelButton
import com.example.ui.components.SkyPearlSearchField
import com.example.ui.components.SkySanctuaryPageScaffoldBox
import com.example.ui.components.SkySanctuarySectionHeader
import com.example.ui.components.SkySanctuaryTokens
import com.example.ui.components.SkySapphireHeroCard
import com.example.ui.components.SkySectionLabelRow
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily

/**
 * Sky-Sanctuary Reciter Detail Screen:
 * - Mosque Dome Sky Header + dynamic Riwayah & Style tabs from mp3quran.net v3 API
 * - Royal Sapphire Full Mushaf Download Hero Card (X / 114 سورة) with live progress & cancel
 * - Frosted Pearl quick Surah search & per-surah cards with Play/Pause, Bookmark, Share MP3,
 *   and Download / Cancel / Delete.
 */
@Composable
fun ReciterDetailScreen(
    reciter: ReciterInfo,
    surahs: List<Surah>,
    playerState: ReciterSurahPlayerState,
    fullDownloadProgress: FullReciterDownloadProgress?,
    singleSurahDownloadProgress: Map<String, Float> = emptyMap(),
    reciterDownloadRevision: Int,
    reciterSurahBookmarks: List<ReciterSurahBookmark>,
    fetchStyles: suspend (ReciterInfo) -> List<ReciterStyle>,
    isSurahDownloaded: (String, Int, Int) -> Boolean,
    countDownloadedForStyle: (String, Int) -> Int,
    onPlaySurah: (ReciterInfo, ReciterStyle, Surah) -> Unit,
    onOpenFullPlayer: () -> Unit,
    onDownloadSingleSurah: (ReciterInfo, ReciterStyle, Surah) -> Unit,
    onCancelSingleSurahDownload: (String, Int, Int) -> Unit = { _, _, _ -> },
    onDeleteSingleSurah: (String, Int, Int) -> Unit,
    onDownloadFullMushaf: (ReciterInfo, ReciterStyle) -> Unit,
    onCancelFullDownload: () -> Unit,
    onToggleSurahBookmark: (ReciterInfo, ReciterStyle, Surah) -> Unit,
    onShareSurahMp3: (android.content.Context, ReciterInfo, ReciterStyle, Surah) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var styles by remember(reciter.id) { mutableStateOf<List<ReciterStyle>>(emptyList()) }
    var isLoadingStyles by remember(reciter.id) { mutableStateOf(true) }
    var selectedStyleIndex by remember(reciter.id) { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(reciter.id) {
        isLoadingStyles = true
        styles = fetchStyles(reciter)
        selectedStyleIndex = 0
        isLoadingStyles = false
    }

    val currentStyle = styles.getOrNull(selectedStyleIndex)
    val bookmarkedKeys = remember(reciterSurahBookmarks) { reciterSurahBookmarks.map { it.key }.toSet() }
    val downloadedCount = remember(reciter.id, currentStyle?.id, reciterDownloadRevision) {
        if (currentStyle != null) countDownloadedForStyle(reciter.id, currentStyle.id) else 0
    }

    val availableSurahs = remember(surahs, currentStyle, searchQuery) {
        val allowed = currentStyle?.availableSurahs?.toSet()
        val qNorm = ArabicNormalizer.normalizeForSearch(searchQuery.trim())
        val qWest = ArabicNormalizer.toWesternDigits(searchQuery.trim())
        surahs.filter { s ->
            val inStyle = allowed == null || allowed.contains(s.number)
            val matches = qNorm.isBlank() ||
                ArabicNormalizer.normalizeForSearch(s.name).contains(qNorm) ||
                s.number.toString() == qWest
            inStyle && matches
        }
    }

    Scaffold(
        containerColor = SkySanctuaryTokens.PageContainerBg,
        contentWindowInsets = WindowInsets(0),
    ) { innerPadding ->
        SkySanctuaryPageScaffoldBox(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item(key = "reciter_detail_header") {
                    SkySanctuarySectionHeader(
                        title = reciter.arabicName,
                        subtitle = currentStyle?.displayName ?: reciter.tagsSubtitle,
                        onBack = onBack,
                        backTestTag = "reciter_detail_back_btn",
                    )
                }

                if (styles.isNotEmpty()) {
                    item(key = "reciter_styles_bar") {
                        ReciterStylesSelectorBar(
                            styles = styles,
                            selectedIndex = selectedStyleIndex,
                            onSelect = { selectedStyleIndex = it },
                        )
                    }
                }

                if (currentStyle != null) {
                    item(key = "reciter_full_download_hero") {
                        val isDownloadingThis = fullDownloadProgress?.inProgress == true &&
                            fullDownloadProgress.reciterId == reciter.id &&
                            fullDownloadProgress.styleId == currentStyle.id

                        ReciterFullDownloadHeroCard(
                            style = currentStyle,
                            downloadedCount = downloadedCount,
                            isDownloadingThis = isDownloadingThis,
                            progress = fullDownloadProgress,
                            onDownloadAll = { onDownloadFullMushaf(reciter, currentStyle) },
                            onCancel = onCancelFullDownload,
                        )
                    }
                }

                item(key = "reciter_surah_search") {
                    SkyPearlSearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "ابحث عن سورة بالاسم أو الرقم...",
                        testTagName = "reciter_detail_search_input",
                    )
                }

                if (isLoadingStyles) {
                    item(key = "reciter_styles_loading") {
                        Surface(
                            modifier = Modifier
                                .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = SkySanctuaryTokens.PearlCardBg,
                            border = BorderStroke(1.dp, SkySanctuaryTokens.PearlCardBorder),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = SkySanctuaryTokens.SapphireDeepAccent)
                            }
                        }
                    }
                } else if (currentStyle != null) {
                    item(key = "reciter_surahs_label") {
                        SkySectionLabelRow(
                            title = "سور التلاوة",
                            badgeText = "${TajweedEngine.toArabicDigits(availableSurahs.size)} سورة",
                        )
                    }

                    items(availableSurahs, key = { it.number }) { surah ->
                        val isPlayingThis = playerState.isActive &&
                            playerState.isPlaying &&
                            playerState.reciterId == reciter.id &&
                            playerState.styleId == currentStyle.id &&
                            playerState.surahNumber == surah.number
                        val downloaded = isSurahDownloaded(reciter.id, currentStyle.id, surah.number)
                        val bmKey = "${reciter.id}_${currentStyle.id}_${surah.number}"
                        val isBookmarked = bookmarkedKeys.contains(bmKey)
                        val singleDlProgress = singleSurahDownloadProgress[bmKey]

                        ReciterSurahPearlCard(
                            surah = surah,
                            isPlayingThis = isPlayingThis,
                            isDownloaded = downloaded,
                            isBookmarked = isBookmarked,
                            singleDownloadProgress = singleDlProgress,
                            onCardClick = {
                                onPlaySurah(reciter, currentStyle, surah)
                                onOpenFullPlayer()
                            },
                            onPlayToggle = { onPlaySurah(reciter, currentStyle, surah) },
                            onBookmarkToggle = { onToggleSurahBookmark(reciter, currentStyle, surah) },
                            onShareMp3 = { onShareSurahMp3(context, reciter, currentStyle, surah) },
                            onDownload = { onDownloadSingleSurah(reciter, currentStyle, surah) },
                            onCancelDownload = {
                                onCancelSingleSurahDownload(reciter.id, currentStyle.id, surah.number)
                            },
                            onDeleteDownload = {
                                onDeleteSingleSurah(reciter.id, currentStyle.id, surah.number)
                            },
                        )
                    }
                }

                item(key = "reciter_detail_bottom_safe") {
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
                }
            }
        }
    }
}

@Composable
private fun ReciterStylesSelectorBar(
    styles: List<ReciterStyle>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    if (styles.size <= 3) {
        Surface(
            modifier = Modifier
                .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = SkySanctuaryTokens.PearlCardBg,
            border = BorderStroke(1.dp, SkySanctuaryTokens.PearlCardStrongBorder),
            shadowElevation = 3.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                styles.forEachIndexed { idx, st ->
                    val isSelected = idx == selectedIndex
                    Surface(
                        onClick = { onSelect(idx) },
                        shape = RoundedCornerShape(15.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(15.dp))
                                .then(
                                    if (isSelected) {
                                        Modifier.background(
                                            Brush.horizontalGradient(
                                                colors = SkySanctuaryTokens.SapphireButtonGradient,
                                            ),
                                        )
                                    } else {
                                        Modifier.background(Color.Transparent)
                                    },
                                )
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = st.displayName,
                                fontFamily = CairoFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) Color.White else SkySanctuaryTokens.InkPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                softWrap = true,
                            )
                        }
                    }
                }
            }
        }
    } else {
        Row(
            modifier = Modifier
                .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            styles.forEachIndexed { idx, st ->
                val isSelected = idx == selectedIndex
                Surface(
                    onClick = { onSelect(idx) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) Color.Transparent else SkySanctuaryTokens.PearlCardBg,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) {
                            SkySanctuaryTokens.SapphireHeroBorder
                        } else {
                            SkySanctuaryTokens.PearlCardStrongBorder
                        },
                    ),
                    shadowElevation = if (isSelected) 3.dp else 1.dp,
                    modifier = Modifier.heightIn(min = 42.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .then(
                                if (isSelected) {
                                    Modifier.background(
                                        Brush.horizontalGradient(
                                            colors = SkySanctuaryTokens.SapphireButtonGradient,
                                        ),
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = st.displayName,
                            fontFamily = CairoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSelected) Color.White else SkySanctuaryTokens.InkPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReciterFullDownloadHeroCard(
    style: ReciterStyle,
    downloadedCount: Int,
    isDownloadingThis: Boolean,
    progress: FullReciterDownloadProgress?,
    onDownloadAll: () -> Unit,
    onCancel: () -> Unit,
) {
    val totalCount = style.availableSurahs.size
    val isComplete = totalCount > 0 && downloadedCount >= totalCount

    SkySapphireHeroCard(cornerRadius = 22.dp, shadowElevation = 6.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier.size(42.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isComplete) Icons.Filled.CheckCircle else Icons.Filled.CloudDownload,
                                contentDescription = null,
                                tint = SkySanctuaryTokens.GoldHighlight,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isDownloadingThis && progress != null) {
                                "جاري التنزيل (${TajweedEngine.toArabicDigits(progress.downloadedCount)} / ${TajweedEngine.toArabicDigits(progress.totalSurahs)})"
                            } else {
                                "تنزيل المصحف بالكامل (${TajweedEngine.toArabicDigits(downloadedCount)} / ${TajweedEngine.toArabicDigits(totalCount)} سورة)"
                            },
                            fontFamily = CairoFontFamily,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 2,
                            softWrap = true,
                        )
                        Text(
                            text = if (isComplete) {
                                "المصحف محمّل بالكامل وجاهز للاستماع دون إنترنت"
                            } else {
                                "للاستماع للتلاوة دون الحاجة للاتصال بالإنترنت"
                            },
                            fontFamily = CairoFontFamily,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = Color.White.copy(alpha = 0.86f),
                            maxLines = 2,
                            softWrap = true,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (isDownloadingThis) {
                    Surface(
                        onClick = onCancel,
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إلغاء",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "إيقاف",
                                fontFamily = CairoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }
                } else if (!isComplete) {
                    Surface(
                        onClick = onDownloadAll,
                        shape = RoundedCornerShape(16.dp),
                        color = SkySanctuaryTokens.HeroPillBg,
                        border = BorderStroke(1.dp, SkySanctuaryTokens.HeroPillBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                tint = SkySanctuaryTokens.HeroPillText,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "تنزيل الكل",
                                fontFamily = CairoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SkySanctuaryTokens.HeroPillText,
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SkySanctuaryTokens.HeroPillBg,
                        border = BorderStroke(1.dp, SkySanctuaryTokens.HeroPillBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "مكتمل",
                                tint = SkySanctuaryTokens.EmeraldSuccess,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "مكتمل",
                                fontFamily = CairoFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = SkySanctuaryTokens.EmeraldSuccess,
                            )
                        }
                    }
                }
            }

            if (isDownloadingThis && progress != null) {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = {
                        (progress.downloadedCount.toFloat() /
                            progress.totalSurahs.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = SkySanctuaryTokens.GoldHighlight,
                    trackColor = Color.White.copy(alpha = 0.24f),
                )
            }
        }
    }
}

@Composable
private fun ReciterSurahPearlCard(
    surah: Surah,
    isPlayingThis: Boolean,
    isDownloaded: Boolean,
    isBookmarked: Boolean,
    singleDownloadProgress: Float?,
    onCardClick: () -> Unit,
    onPlayToggle: () -> Unit,
    onBookmarkToggle: () -> Unit,
    onShareMp3: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onDeleteDownload: () -> Unit,
) {
    Surface(
        onClick = onCardClick,
        modifier = Modifier
            .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        color = SkySanctuaryTokens.PearlCardBg,
        border = BorderStroke(
            width = if (isPlayingThis) 1.6.dp else 1.dp,
            color = if (isPlayingThis) {
                SkySanctuaryTokens.SapphireAccent
            } else {
                SkySanctuaryTokens.PearlCardBorder
            },
        ),
        shadowElevation = if (isPlayingThis) 4.dp else 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onPlayToggle,
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier.size(44.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .then(
                            if (isPlayingThis) {
                                Modifier.background(
                                    Brush.linearGradient(colors = SkySanctuaryTokens.SapphireButtonGradient),
                                )
                            } else {
                                Modifier.background(SkySanctuaryTokens.IcyBadgeBg)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlayingThis) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "تشغيل السورة",
                        tint = if (isPlayingThis) Color.White else SkySanctuaryTokens.SapphireDeepAccent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${TajweedEngine.toArabicDigits(surah.number)}. ${surah.name}",
                    fontFamily = AmiriFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkySanctuaryTokens.InkPrimary,
                    maxLines = 2,
                    softWrap = true,
                )
                Text(
                    text = "${surah.arabicRevelationType} • ${TajweedEngine.toArabicDigits(surah.ayahCount)} آية" +
                        if (isDownloaded) " • محملة" else "",
                    fontFamily = CairoFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = if (isDownloaded) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isDownloaded) {
                        SkySanctuaryTokens.EmeraldSuccess
                    } else {
                        SkySanctuaryTokens.InkSubtitle
                    },
                    maxLines = 2,
                    softWrap = true,
                )
            }

            IconButton(onClick = onBookmarkToggle) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = "حفظ السورة في علامات القراء",
                    tint = if (isBookmarked) SkySanctuaryTokens.GoldOrnament else SkySanctuaryTokens.InkMuted,
                )
            }

            IconButton(onClick = onShareMp3) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = "مشاركة السورة كملف صوتي",
                    tint = SkySanctuaryTokens.SapphireDeepAccent,
                )
            }

            if (singleDownloadProgress != null) {
                CircularDownloadCancelButton(
                    progress = singleDownloadProgress,
                    onCancel = onCancelDownload,
                    size = 40.dp,
                )
            } else if (isDownloaded) {
                IconButton(onClick = onDeleteDownload) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "حذف التحميل",
                        tint = SkySanctuaryTokens.DangerRed,
                    )
                }
            } else {
                IconButton(onClick = onDownload) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = "تنزيل السورة",
                        tint = SkySanctuaryTokens.SapphireDeepAccent,
                    )
                }
            }
        }
    }
}
