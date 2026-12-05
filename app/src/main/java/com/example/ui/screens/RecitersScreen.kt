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
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ReciterSurahPlayerState
import com.example.qurancore.engine.ArabicNormalizer
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.model.LastReciterPlayback
import com.example.qurancore.model.ReciterInfo
import com.example.qurancore.model.ReciterSurahBookmark
import com.example.ui.components.GoldRosetteOrnamentDivider
import com.example.ui.components.SkyHeroStatPill
import com.example.ui.components.SkyPearlSearchField
import com.example.ui.components.SkySanctuaryPageScaffoldBox
import com.example.ui.components.SkySanctuarySectionHeader
import com.example.ui.components.SkySanctuaryTokens
import com.example.ui.components.SkySapphireHeroCard
import com.example.ui.components.SkySectionLabelRow
import com.example.ui.components.SkySegmentedTabBar
import com.example.ui.components.SkySegmentedTabSpec
import com.example.ui.components.formatAudioDurationMs
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily

/**
 * Sky-Sanctuary Reciters Hub ("القُرّاء والتلاوات"):
 * - Exact visual cohesion with DownloadsScreen ("التلاوات المحملة"):
 *   Mosque Dome Sky Header, Royal Sapphire lattice Hero Card, Frosted Pearl cards, Gold accents.
 * - Preserves all features: search, segmented filter tabs (الكل • المفضلة • المحملة),
 *   "آخر تلاوة وصلت إليها" Resume Card, saved Reciter-Surah bookmarks, offline badges, and favorites.
 */
@Composable
fun RecitersScreen(
    reciters: List<ReciterInfo>,
    selectedReciterId: String,
    favoriteReciterIds: Set<String>,
    reciterSurahBookmarks: List<ReciterSurahBookmark>,
    lastReciterPlayback: LastReciterPlayback?,
    playerState: ReciterSurahPlayerState,
    reciterDownloadRevision: Int,
    countDownloadedSurahsForReciter: (String) -> Int,
    onSelectReciter: (ReciterInfo) -> Unit,
    onToggleFavoriteReciter: (ReciterInfo) -> Unit,
    onResumeLastRecitation: (LastReciterPlayback) -> Unit,
    onPlayBookmarkedSurah: (ReciterSurahBookmark) -> Unit,
    onRemoveSurahBookmark: (String) -> Unit,
    onOpenFullPlayer: () -> Unit,
    onBack: () -> Unit,
) {
    var selectedFilter by remember { mutableIntStateOf(0) } // 0: الكل, 1: المفضلة, 2: المحملة
    var searchQuery by remember { mutableStateOf("") }

    val downloadedCountsByReciter = remember(reciters, reciterDownloadRevision) {
        reciters.associate { it.id to countDownloadedSurahsForReciter(it.id) }
    }
    val downloadedRecitersCount = remember(downloadedCountsByReciter) {
        downloadedCountsByReciter.values.count { it > 0 }
    }

    val filteredReciters = remember(
        reciters,
        selectedFilter,
        searchQuery,
        favoriteReciterIds,
        downloadedCountsByReciter,
    ) {
        val rawQ = searchQuery.trim()
        val qNorm = ArabicNormalizer.normalizeForSearch(rawQ)
        val qLower = rawQ.lowercase()
        reciters.filter { rec ->
            val matchesQuery = rawQ.isBlank() ||
                ArabicNormalizer.normalizeForSearch(rec.arabicName).contains(qNorm) ||
                rec.englishName.lowercase().contains(qLower) ||
                ArabicNormalizer.normalizeForSearch(rec.tagsSubtitle).contains(qNorm)
            if (!matchesQuery) return@filter false
            when (selectedFilter) {
                1 -> favoriteReciterIds.contains(rec.id)
                2 -> (downloadedCountsByReciter[rec.id] ?: 0) > 0
                else -> true
            }
        }
    }

    val filterTabs = remember {
        listOf(
            SkySegmentedTabSpec(
                title = "الكل",
                icon = Icons.Filled.RecordVoiceOver,
                testTag = "reciters_filter_0",
            ),
            SkySegmentedTabSpec(
                title = "المفضلة",
                icon = Icons.Filled.Bookmark,
                testTag = "reciters_filter_1",
            ),
            SkySegmentedTabSpec(
                title = "المحملة",
                icon = Icons.Filled.DownloadDone,
                testTag = "reciters_filter_2",
            ),
        )
    }

    val showEmpty = if (selectedFilter == 1) {
        filteredReciters.isEmpty() && reciterSurahBookmarks.isEmpty()
    } else {
        filteredReciters.isEmpty()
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
                item(key = "reciters_header") {
                    SkySanctuarySectionHeader(
                        title = "القُرّاء والتلاوات",
                        subtitle = "${TajweedEngine.toArabicDigits(reciters.size)} قارئاً • روايات وتنزيل واستماع",
                        onBack = onBack,
                        backTestTag = "reciters_back_btn",
                    )
                }

                item(key = "reciters_hero_overview") {
                    RecitersOverviewHeroCard(
                        totalReciters = reciters.size,
                        favoritesCount = favoriteReciterIds.size + reciterSurahBookmarks.size,
                        downloadedRecitersCount = downloadedRecitersCount,
                    )
                }

                item(key = "reciters_search") {
                    SkyPearlSearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "ابحث عن قارئ أو رواية (حفص، مجود، مرتل)...",
                        testTagName = "reciters_search_input",
                    )
                }

                item(key = "reciters_filter_tabs") {
                    SkySegmentedTabBar(
                        tabs = filterTabs,
                        selectedIndex = selectedFilter,
                        onSelect = { selectedFilter = it },
                    )
                }

                if (selectedFilter == 0 && lastReciterPlayback != null) {
                    item(key = "last_reciter_resume_card") {
                        LastRecitationResumeCard(
                            last = lastReciterPlayback,
                            isCurrentlyPlaying = playerState.isActive &&
                                playerState.isPlaying &&
                                playerState.reciterId == lastReciterPlayback.reciterId &&
                                playerState.surahNumber == lastReciterPlayback.surahNumber,
                            onResume = {
                                onResumeLastRecitation(lastReciterPlayback)
                                onOpenFullPlayer()
                            },
                            onOpenReciter = {
                                reciters.firstOrNull { it.id == lastReciterPlayback.reciterId }
                                    ?.let(onSelectReciter)
                            },
                        )
                    }
                }

                if (selectedFilter == 1 && reciterSurahBookmarks.isNotEmpty()) {
                    item(key = "reciter_bookmarks_label") {
                        SkySectionLabelRow(
                            title = "علامات الحفظ للقراء",
                            badgeText = "${TajweedEngine.toArabicDigits(reciterSurahBookmarks.size)} علامة",
                        )
                    }
                    items(reciterSurahBookmarks, key = { "bm_${it.key}" }) { bm ->
                        ReciterSurahBookmarkCard(
                            bookmark = bm,
                            onPlay = {
                                onPlayBookmarkedSurah(bm)
                                onOpenFullPlayer()
                            },
                            onRemove = { onRemoveSurahBookmark(bm.key) },
                        )
                    }
                }

                if (showEmpty) {
                    item(key = "reciters_empty") {
                        RecitersEmptyStateCard(
                            message = when {
                                searchQuery.isNotBlank() ->
                                    "لا توجد نتائج مطابقة للبحث «${searchQuery.trim()}»"
                                selectedFilter == 1 ->
                                    "لا توجد سور أو قراء في المفضلة وعلامات الحفظ حالياً"
                                else ->
                                    "لا توجد تلاوات محملة بعد — اختر قارئاً لتحميل سوره للاستماع دون إنترنت"
                            },
                        )
                    }
                } else {
                    item(key = "reciters_list_label") {
                        val sectionTitle = when (selectedFilter) {
                            1 -> "القُرّاء المفضلون"
                            2 -> "القُرّاء المحملون"
                            else -> "قائمة القُرّاء"
                        }
                        SkySectionLabelRow(
                            title = sectionTitle,
                            badgeText = "${TajweedEngine.toArabicDigits(filteredReciters.size)} قارئ",
                        )
                    }
                    items(filteredReciters, key = { it.id }) { reciter ->
                        val isFav = favoriteReciterIds.contains(reciter.id)
                        val isCurrent = reciter.id == selectedReciterId
                        val dlCount = downloadedCountsByReciter[reciter.id] ?: 0
                        ReciterPearlRowCard(
                            reciter = reciter,
                            isCurrent = isCurrent,
                            isFavorite = isFav,
                            downloadedCount = dlCount,
                            onSelect = { onSelectReciter(reciter) },
                            onToggleFavorite = { onToggleFavoriteReciter(reciter) },
                        )
                    }
                }

                item(key = "reciters_bottom_safe") {
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecitersOverviewHeroCard(
    totalReciters: Int,
    favoritesCount: Int,
    downloadedRecitersCount: Int,
) {
    SkySapphireHeroCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = SkySanctuaryTokens.GoldHighlight,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "مكتبة القُرّاء الصوتية",
                    fontFamily = CairoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = Color.White,
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "استمع للقرآن الكريم بروايات متعددة وحمّل السور للعمل دون إنترنت",
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.88f),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            GoldRosetteOrnamentDivider(
                width = 160.dp,
                goldColor = SkySanctuaryTokens.GoldHighlight,
            )
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SkyHeroStatPill(
                    text = "${TajweedEngine.toArabicDigits(totalReciters)} قارئ",
                    icon = Icons.Filled.RecordVoiceOver,
                    modifier = Modifier.widthIn(min = 84.dp),
                )
                SkyHeroStatPill(
                    text = "${TajweedEngine.toArabicDigits(favoritesCount)} مفضلة",
                    icon = Icons.Filled.Bookmark,
                    modifier = Modifier.widthIn(min = 84.dp),
                )
                SkyHeroStatPill(
                    text = "${TajweedEngine.toArabicDigits(downloadedRecitersCount)} محمّل",
                    icon = Icons.Filled.DownloadDone,
                    modifier = Modifier.widthIn(min = 84.dp),
                )
            }
        }
    }
}

@Composable
private fun LastRecitationResumeCard(
    last: LastReciterPlayback,
    isCurrentlyPlaying: Boolean,
    onResume: () -> Unit,
    onOpenReciter: () -> Unit,
) {
    SkySapphireHeroCard(
        modifier = Modifier.testTag("reciters_last_recitation_card"),
        cornerRadius = 22.dp,
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = SkySanctuaryTokens.GoldHighlight,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "آخر تلاوة وصلت إليها",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SkySanctuaryTokens.GoldHighlight,
                        )
                    }
                }

                Surface(
                    onClick = onOpenReciter,
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "صفحة القارئ",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                        Icon(
                            imageVector = Icons.Filled.ChevronLeft,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = last.surahName,
                        fontFamily = AmiriFontFamily,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${last.reciterName} • ${last.styleName}",
                        fontFamily = CairoFontFamily,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (last.durationMs > 0L) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "${formatAudioDurationMs(last.positionMs)} / ${formatAudioDurationMs(last.durationMs)}",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SkySanctuaryTokens.GoldHighlight,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Surface(
                    onClick = onResume,
                    shape = RoundedCornerShape(16.dp),
                    color = SkySanctuaryTokens.HeroPillBg,
                    border = BorderStroke(1.dp, SkySanctuaryTokens.HeroPillBorder),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reciters_resume_last_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isCurrentlyPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = SkySanctuaryTokens.HeroPillText,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isCurrentlyPlaying) "المشغل" else "متابعة",
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp,
                            color = SkySanctuaryTokens.HeroPillText,
                        )
                    }
                }
            }

            if (last.durationMs > 0L) {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { last.progressRatio },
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
private fun ReciterSurahBookmarkCard(
    bookmark: ReciterSurahBookmark,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        onClick = onPlay,
        modifier = Modifier
            .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        color = SkySanctuaryTokens.PearlCardBg,
        border = BorderStroke(1.2.dp, SkySanctuaryTokens.GoldOrnament.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = SkySanctuaryTokens.GoldOrnament.copy(alpha = 0.16f),
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "تشغيل",
                        tint = SkySanctuaryTokens.GoldOrnament,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${bookmark.surahName} — ${bookmark.reciterName}",
                    fontFamily = CairoFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkySanctuaryTokens.InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkAdded,
                        contentDescription = null,
                        tint = SkySanctuaryTokens.GoldOrnament,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = bookmark.styleName,
                        fontFamily = CairoFontFamily,
                        fontSize = 11.5.sp,
                        color = SkySanctuaryTokens.SapphireAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "حذف العلامة",
                    tint = SkySanctuaryTokens.DangerRed,
                )
            }
        }
    }
}

@Composable
private fun ReciterPearlRowCard(
    reciter: ReciterInfo,
    isCurrent: Boolean,
    isFavorite: Boolean,
    downloadedCount: Int,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Surface(
        onClick = onSelect,
        modifier = Modifier
            .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("reciter_card_${reciter.id}"),
        shape = RoundedCornerShape(20.dp),
        color = SkySanctuaryTokens.PearlCardBg,
        border = BorderStroke(
            width = if (isCurrent) 1.6.dp else 1.dp,
            color = if (isCurrent) {
                SkySanctuaryTokens.SapphireAccent
            } else {
                SkySanctuaryTokens.PearlCardBorder
            },
        ),
        shadowElevation = if (isCurrent) 4.dp else 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .then(
                        if (isCurrent) {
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
                    imageVector = Icons.Filled.RecordVoiceOver,
                    contentDescription = null,
                    tint = if (isCurrent) Color.White else SkySanctuaryTokens.SapphireDeepAccent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reciter.arabicName,
                    fontFamily = CairoFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkySanctuaryTokens.InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = reciter.tagsSubtitle,
                    fontFamily = CairoFontFamily,
                    fontSize = 12.sp,
                    color = SkySanctuaryTokens.SapphireAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (downloadedCount > 0) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "محمّل ${TajweedEngine.toArabicDigits(downloadedCount)} سورة للاستماع دون إنترنت",
                        fontFamily = CairoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SkySanctuaryTokens.EmeraldSuccess,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                    tint = if (isFavorite) SkySanctuaryTokens.GoldOrnament else SkySanctuaryTokens.InkMuted,
                )
            }
            Surface(
                shape = CircleShape,
                color = SkySanctuaryTokens.IcyBadgeBg,
                modifier = Modifier.size(30.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.ChevronLeft,
                        contentDescription = null,
                        tint = SkySanctuaryTokens.SapphireDeepAccent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RecitersEmptyStateCard(message: String) {
    Surface(
        modifier = Modifier
            .widthIn(max = SkySanctuaryTokens.MaxContentWidth)
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(22.dp),
        color = SkySanctuaryTokens.PearlCardBg,
        border = BorderStroke(1.dp, SkySanctuaryTokens.PearlCardBorder),
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = CircleShape,
                color = SkySanctuaryTokens.IcyBadgeBg,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.RecordVoiceOver,
                        contentDescription = null,
                        tint = SkySanctuaryTokens.SapphireDeepAccent,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = message,
                fontFamily = CairoFontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = SkySanctuaryTokens.InkSubtitle,
                textAlign = TextAlign.Center,
            )
        }
    }
}
