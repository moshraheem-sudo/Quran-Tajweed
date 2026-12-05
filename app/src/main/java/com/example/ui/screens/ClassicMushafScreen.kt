package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.data.preferences.ReadingSettings
import com.example.data.preferences.ReadingThemeMode
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.engine.TajweedRenderConfig
import com.example.qurancore.model.Ayah
import com.example.qurancore.model.TajweedRule
import com.example.ui.TajweedQuranViewModel
import com.example.ui.components.AyahActionBottomSheet
import com.example.ui.components.CollapsibleMushafAudioPlayer
import com.example.ui.components.GlobalThemeManager
import com.example.ui.components.ReciterPickerBottomSheet
import com.example.ui.components.RuleDetailDialog
import com.example.ui.components.TajweedLegendBottomSheet
import com.example.ui.components.VerseShareStudioSheet
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.KfgqpcUthmanicFontFamily
import com.example.ui.theme.LocalMushafPalette

/**
 * Second Mushaf Edition — Classic Surah-by-Surah Continuous Uthmani Reader.
 * Features 100% parity with MushafReaderScreen in audio playback (collapsible theme-matched
 * player, reciter switcher sheet, speed/repeat/skip, synchronized auto-scroll) AND reading
 * tools/settings (Tajweed color guide sheet, Search, Index, Theme switcher, Settings, inline
 * font zoom, keep-screen-on & brightness, unified emerald bookmarks, and Luxury Share Studio).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassicMushafScreen(
    initialSurahNumber: Int,
    viewModel: TajweedQuranViewModel,
    settings: ReadingSettings,
    playbackState: AudioPlaybackState,
    favoriteIds: Set<Int>,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenIndex: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLearnTajweed: () -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalMushafPalette.current
    val surahs = remember { viewModel.getSurahs() }
    val allRules = remember { viewModel.getTajweedRules() }
    val allReciters = remember { viewModel.getReciters() }
    val tajweedEngine = remember { viewModel.getTajweedEngine() }

    var currentSurahNumber by remember { mutableIntStateOf(initialSurahNumber.coerceIn(1, 114)) }
    var focusedAyahKey by remember(initialSurahNumber) {
        mutableStateOf<Pair<Int, Int>?>(
            if (initialSurahNumber == settings.lastReadSurah &&
                (settings.lastReadSurah > 1 || settings.lastReadAyah > 1)
            ) {
                settings.lastReadSurah to settings.lastReadAyah
            } else {
                null
            },
        )
    }
    var didInitialScroll by remember { mutableStateOf(false) }
    var fontSizeSp by remember { mutableFloatStateOf(25f) }
    var isAudioPlayerCollapsed by remember { mutableStateOf(false) }
    var hasAutoCollapsedSession by remember { mutableStateOf(false) }
    var showSurahPicker by remember { mutableStateOf(false) }
    var showLegendSheet by remember { mutableStateOf(false) }
    var showReciterPickerSheet by remember { mutableStateOf(false) }
    var selectedAyah by remember { mutableStateOf<Ayah?>(null) }
    var shareStudioAyah by remember { mutableStateOf<Ayah?>(null) }
    var inspectedRule by remember { mutableStateOf<TajweedRule?>(null) }

    val currentSurah = remember(currentSurahNumber) {
        viewModel.getSurah(currentSurahNumber) ?: surahs.first()
    }
    val ayahs = remember(currentSurahNumber) {
        viewModel.getAyahsOfSurah(currentSurahNumber)
    }
    val ayahsByKey = remember { viewModel.getAyahsByKeyMap() }
    val qcfFontRevision by viewModel.qcfFontRevision.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val bookmarkedKeys = remember(bookmarks) { bookmarks.map { it.surah to it.ayah }.toSet() }
    val listState = rememberLazyListState()

    val renderConfig = remember(settings, palette) {
        TajweedRenderConfig(
            enabled = settings.tajweedEnabled,
            baseTextColor = palette.textPrimary,
            ayahNumberColor = palette.ayahNumberAccent,
            customRuleColors = settings.customRuleColors,
            disabledFamilies = settings.disabledFamilies,
            isDarkSurface = palette.isDark,
        )
    }

    // Apply Keep-Screen-On & Brightness preferences identically to MushafReaderScreen
    DisposableEffect(settings.keepScreenOn, settings.brightness) {
        val window = (context as? Activity)?.window
        val previousBrightness = window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        if (window != null) {
            if (settings.keepScreenOn) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            if (settings.brightness in 0.05f..1.0f) {
                val attrs = window.attributes
                attrs.screenBrightness = settings.brightness
                window.attributes = attrs
            }
        }
        onDispose {
            if (window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val attrs = window.attributes
                attrs.screenBrightness = previousBrightness
                window.attributes = attrs
            }
        }
    }

    // Auto-collapse bottom audio player card cleanly 3 seconds after recitation begins playing
    LaunchedEffect(
        playbackState.isActive,
        playbackState.isPlaying,
        isAudioPlayerCollapsed,
        showReciterPickerSheet,
    ) {
        if (!playbackState.isActive) {
            hasAutoCollapsedSession = false
            isAudioPlayerCollapsed = false
        } else if (playbackState.isPlaying && !isAudioPlayerCollapsed && !hasAutoCollapsedSession && !showReciterPickerSheet) {
            kotlinx.coroutines.delay(3_000)
            isAudioPlayerCollapsed = true
            hasAutoCollapsedSession = true
        }
    }

    // Resume at saved Ayah on initial launch without wiping it; sync Surah switches thereafter
    LaunchedEffect(currentSurahNumber) {
        if (!didInitialScroll) {
            didInitialScroll = true
            if (currentSurahNumber == settings.lastReadSurah && settings.lastReadAyah > 1) {
                val targetIdx = ayahs.indexOfFirst { it.ayahNumber == settings.lastReadAyah }
                if (targetIdx >= 0) {
                    listState.scrollToItem(targetIdx + 1)
                }
            }
        } else {
            ayahs.firstOrNull()?.let { viewModel.saveLastReadAyah(it) }
            listState.scrollToItem(0)
        }
    }

    // Track exact Ayah scrolled to in Classic Mushaf
    LaunchedEffect(listState.firstVisibleItemIndex, listState.isScrollInProgress, currentSurahNumber) {
        if (didInitialScroll && listState.isScrollInProgress && listState.firstVisibleItemIndex > 0) {
            val ayahIdx = (listState.firstVisibleItemIndex - 1).coerceIn(0, (ayahs.size - 1).coerceAtLeast(0))
            ayahs.getOrNull(ayahIdx)?.let { viewModel.saveLastReadAyah(it) }
        }
    }

    // Save exact Ayah while audio is actively reciting
    LaunchedEffect(playbackState.currentAyah?.globalId, playbackState.isActive) {
        if (playbackState.isActive) {
            playbackState.currentAyah?.let { viewModel.saveLastReadAyah(it) }
        }
    }

    // Auto-scroll immediately to the active playing ayah (and follow across Surah boundaries)
    LaunchedEffect(
        playbackState.currentAyah?.globalId,
        playbackState.isPlaying,
        playbackState.isBuffering,
        currentSurahNumber,
    ) {
        if (!playbackState.isActive || (!playbackState.isPlaying && !playbackState.isBuffering)) {
            return@LaunchedEffect
        }
        val active = playbackState.currentAyah ?: return@LaunchedEffect
        if (active.surahNumber != currentSurahNumber) {
            currentSurahNumber = active.surahNumber
            return@LaunchedEffect
        }
        val idx = ayahs.indexOfFirst { it.globalId == active.globalId }
        if (idx >= 0) {
            listState.animateScrollToItem(idx + 1)
        }
    }

    Scaffold(
        containerColor = palette.pageBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            // Unified 5-Theme Mushaf Top Toolbar via GlobalThemeManager
            val toolbar = GlobalThemeManager.toolbarPalette(settings.themeMode)
            val skyTop = toolbar.skyTop
            val skyBottom = toolbar.skyBottom
            val borderColor = toolbar.borderColor
            val secondaryStripBg = toolbar.secondaryStripBg
            val iconChipBg = toolbar.iconChipBg
            val pillBg = toolbar.pillBg
            val pillBorder = toolbar.pillBorder
            val accentColor = toolbar.accentColor
            val goldHighlight = toolbar.goldHighlight
            val contentColor = toolbar.contentColor

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                color = skyBottom,
                border = BorderStroke(1.dp, borderColor),
                shadowElevation = 6.dp,
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Brush.verticalGradient(colors = listOf(skyTop, skyBottom))),
                    )
                    Image(
                        painter = painterResource(id = R.drawable.bg_downloads_header),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        colorFilter = toolbar.headerColorFilter,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(toolbar.headerImageAlpha),
                    )

                    Column(
                        modifier = Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                onClick = onBack,
                                shape = CircleShape,
                                color = iconChipBg,
                                border = BorderStroke(0.9.dp, pillBorder),
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("classic_mushaf_back_btn"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "رجوع",
                                        tint = contentColor,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showSurahPicker = true }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                    .testTag("classic_surah_picker_btn"),
                            ) {
                                Text(
                                    text = currentSurah.name,
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = contentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "المصحف الكلاسيكي • ${currentSurah.arabicRevelationType} • ${TajweedEngine.toArabicDigits(currentSurah.ayahCount)} آية",
                                    fontFamily = CairoFontFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    onClick = {
                                        isAudioPlayerCollapsed = false
                                        hasAutoCollapsedSession = false
                                        val targetAyah = focusedAyahKey?.let { (fs, fa) ->
                                            ayahs.firstOrNull { it.surahNumber == fs && it.ayahNumber == fa }
                                        } ?: if (settings.lastReadSurah == currentSurahNumber) {
                                            ayahs.firstOrNull { it.ayahNumber == settings.lastReadAyah }
                                        } else {
                                            null
                                        } ?: playbackState.currentAyah?.takeIf { it.surahNumber == currentSurahNumber }
                                        ?: ayahs.firstOrNull()
                                        if (targetAyah != null) {
                                            focusedAyahKey = targetAyah.surahNumber to targetAyah.ayahNumber
                                            viewModel.saveLastReadAyah(targetAyah)
                                            viewModel.playAyah(targetAyah, repeatOnly = false)
                                        } else {
                                            viewModel.playSurah(currentSurahNumber)
                                        }
                                    },
                                    shape = CircleShape,
                                    color = pillBg,
                                    border = BorderStroke(0.9.dp, accentColor.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("classic_play_btn"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.VolumeUp,
                                            contentDescription = "تشغيل التلاوة المتواصلة",
                                            tint = accentColor,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { showLegendSheet = true },
                                    shape = CircleShape,
                                    color = iconChipBg,
                                    border = BorderStroke(
                                        0.9.dp,
                                        if (settings.tajweedEnabled) goldHighlight.copy(alpha = 0.55f) else pillBorder,
                                    ),
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("classic_tajweed_legend_btn"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Palette,
                                            contentDescription = "دليل ألوان التجويد",
                                            tint = if (settings.tajweedEnabled) goldHighlight
                                            else contentColor.copy(alpha = 0.45f),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }

                                Surface(
                                    onClick = onOpenSearch,
                                    shape = CircleShape,
                                    color = iconChipBg,
                                    border = BorderStroke(0.9.dp, pillBorder),
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("classic_search_btn"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = "بحث",
                                            tint = contentColor,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            thickness = 1.dp,
                            color = borderColor.copy(alpha = 0.75f),
                        )

                        // Row 2: Responsive Frosted Pearl Quick Toolbar
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(secondaryStripBg)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                color = pillBg,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.9.dp, pillBorder),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp),
                                ) {
                                    IconButton(
                                        onClick = { fontSizeSp = (fontSizeSp + 2f).coerceAtMost(36f) },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("classic_zoom_in_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ZoomIn,
                                            contentDescription = "تكبير الخط",
                                            tint = contentColor,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Text(
                                        text = "${fontSizeSp.toInt()}",
                                        fontFamily = CairoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { fontSizeSp = 25f }
                                            .padding(horizontal = 4.dp, vertical = 2.dp),
                                    )
                                    IconButton(
                                        onClick = { fontSizeSp = (fontSizeSp - 2f).coerceAtLeast(18f) },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("classic_zoom_out_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ZoomOut,
                                            contentDescription = "تصغير الخط",
                                            tint = contentColor,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }

                            ClassicToolbarMiniAction(
                                icon = Icons.AutoMirrored.Filled.List,
                                label = "الفهرس",
                                iconTint = accentColor,
                                textColor = contentColor,
                                chipBg = pillBg.copy(alpha = 0.75f),
                                chipBorder = pillBorder,
                                testTag = "classic_index_btn",
                                onClick = onOpenIndex,
                            )
                            ClassicToolbarMiniAction(
                                icon = Icons.Filled.Contrast,
                                label = "الثيم",
                                iconTint = accentColor,
                                textColor = contentColor,
                                chipBg = pillBg.copy(alpha = 0.75f),
                                chipBorder = pillBorder,
                                testTag = "classic_theme_btn",
                                onClick = { viewModel.cycleThemeMode() },
                            )
                            ClassicToolbarMiniAction(
                                icon = Icons.Filled.Settings,
                                label = "الإعدادات",
                                iconTint = accentColor,
                                textColor = contentColor,
                                chipBg = pillBg.copy(alpha = 0.75f),
                                chipBorder = pillBorder,
                                testTag = "classic_settings_btn",
                                onClick = onOpenSettings,
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                        ),
                    ),
                horizontalAlignment = Alignment.End,
            ) {
                if (playbackState.isActive) {
                    CollapsibleMushafAudioPlayer(
                        state = playbackState,
                        isCollapsed = isAudioPlayerCollapsed,
                        onSetCollapsed = { isAudioPlayerCollapsed = it },
                        onOpenReciterPicker = { showReciterPickerSheet = true },
                        onTogglePlayPause = { viewModel.audioManager.togglePlayPause() },
                        onPrevAyah = { viewModel.audioManager.skipPreviousAyah() },
                        onNextAyah = { viewModel.audioManager.skipNextAyah() },
                        onCycleRepeat = { viewModel.audioManager.cycleRepeatMode() },
                        onCycleSpeed = { viewModel.audioManager.cyclePlaybackSpeed() },
                        onClose = {
                            isAudioPlayerCollapsed = false
                            hasAutoCollapsedSession = false
                            viewModel.audioManager.stopAndDismiss()
                        },
                    )
                }

                focusedAyahKey?.let { (fSurah, fAyah) ->
                    if (fSurah == currentSurahNumber) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .testTag("classic_focused_ayah_pill"),
                            shape = RoundedCornerShape(18.dp),
                            color = palette.audioCardContainer.copy(alpha = 0.96f),
                            contentColor = palette.audioCardContent,
                            border = BorderStroke(1.2.dp, palette.audioCardBorder),
                            shadowElevation = 4.dp,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "الآية المحددة: ${currentSurah.name} • آية ${TajweedEngine.toArabicDigits(fAyah)}",
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = palette.audioCardContent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(
                                        onClick = {
                                            val target = ayahs.firstOrNull { it.surahNumber == fSurah && it.ayahNumber == fAyah }
                                            if (target != null) {
                                                isAudioPlayerCollapsed = false
                                                hasAutoCollapsedSession = false
                                                viewModel.saveLastReadAyah(target)
                                                viewModel.playAyah(target, repeatOnly = false)
                                            }
                                        },
                                        color = palette.audioCardPlayBg,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .size(30.dp)
                                            .testTag("classic_focused_ayah_play_btn"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "تشغيل من هذه الآية",
                                                tint = palette.audioCardPlayIcon,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { focusedAyahKey = null },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "إلغاء التحديد",
                                            tint = palette.audioCardSecondary,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Slim Surah Navigation Bar
                Surface(
                    color = palette.audioCardContainer,
                    border = BorderStroke(1.dp, palette.audioCardBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { if (currentSurahNumber > 1) currentSurahNumber-- },
                            enabled = currentSurahNumber > 1,
                        ) {
                            Icon(
                                Icons.Filled.KeyboardArrowRight,
                                contentDescription = "السورة السابقة",
                                tint = palette.audioCardContent,
                            )
                        }
                        Text(
                            text = "السورة ${TajweedEngine.toArabicDigits(currentSurahNumber)} من ١١٤ — اضغط لاختيار سورة",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.audioCardContent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showSurahPicker = true }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                        IconButton(
                            onClick = { if (currentSurahNumber < 114) currentSurahNumber++ },
                            enabled = currentSurahNumber < 114,
                        ) {
                            Icon(
                                Icons.Filled.KeyboardArrowLeft,
                                contentDescription = "السورة التالية",
                                tint = palette.audioCardContent,
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Ornamental Surah Header Banner + Basmala
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surahBannerBg,
                    border = BorderStroke(1.3.dp, palette.ornamentGold.copy(alpha = 0.75f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.surahWingBg,
                                border = BorderStroke(0.8.dp, palette.ornamentGold.copy(alpha = 0.68f)),
                            ) {
                                Text(
                                    text = currentSurah.arabicRevelationType,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.surahWingText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = currentSurah.name,
                                fontFamily = AmiriFontFamily,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.surahWingBg,
                                border = BorderStroke(0.8.dp, palette.ornamentGold.copy(alpha = 0.68f)),
                            ) {
                                Text(
                                    text = "آياتها ${TajweedEngine.toArabicDigits(currentSurah.ayahCount)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.surahWingText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        if (currentSurah.hasBasmalah) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                                fontFamily = KfgqpcUthmanicFontFamily,
                                fontSize = 24.sp,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            // Ayah-by-Ayah Flowing Cards with Unified Bookmark + Favorite Highlight & Full Action Sheet
            items(ayahs, key = { it.globalId }) { ayah ->
                val isPlaying = playbackState.isActive && playbackState.currentAyah?.globalId == ayah.globalId
                val isFocused = focusedAyahKey == (ayah.surahNumber to ayah.ayahNumber)
                val isBookmarked = (ayah.surahNumber to ayah.ayahNumber) in bookmarkedKeys
                val isFavorite = ayah.globalId in favoriteIds
                val bookmarkTint = Color(0xFF16876B)
                val favoriteTint = Color(0xFFB88412)
                val focusTint = Color(0xFFF59E0B)
                val styled = remember(ayah.globalId, renderConfig) {
                    tajweedEngine.buildStyledAyahText(ayah, renderConfig)
                }

                Surface(
                    onClick = {
                        focusedAyahKey = ayah.surahNumber to ayah.ayahNumber
                        viewModel.saveLastReadAyah(ayah)
                        selectedAyah = ayah
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isPlaying -> palette.ayahHighlightBg
                        isFocused -> focusTint.copy(alpha = if (palette.isDark) 0.24f else 0.16f)
                        isBookmarked -> bookmarkTint.copy(alpha = if (palette.isDark) 0.24f else 0.13f)
                        isFavorite -> favoriteTint.copy(alpha = if (palette.isDark) 0.24f else 0.13f)
                        else -> palette.pageBackground
                    },
                    border = BorderStroke(
                        if (isPlaying || isFocused || isBookmarked || isFavorite) 1.5.dp else 0.8.dp,
                        when {
                            isPlaying -> palette.ornamentPrimary
                            isFocused -> focusTint
                            isBookmarked -> bookmarkTint
                            isFavorite -> favoriteTint
                            else -> palette.ornamentGold.copy(alpha = 0.35f)
                        },
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                color = palette.ornamentGold.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = "الآية ${TajweedEngine.toArabicDigits(ayah.ayahNumber)} • ص ${TajweedEngine.toArabicDigits(ayah.page)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.ayahNumberAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (ayah.hasSajda) {
                                    Text(
                                        text = "۩ سجدة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldAccent,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                if (isFavorite) {
                                    Surface(
                                        color = favoriteTint.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(
                                                Icons.Filled.Favorite,
                                                contentDescription = "مفضلة",
                                                tint = favoriteTint,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = "مفضلة",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = favoriteTint,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                                if (isBookmarked) {
                                    Surface(
                                        color = bookmarkTint.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(
                                                Icons.Filled.Bookmark,
                                                contentDescription = "علامة مرجعية",
                                                tint = bookmarkTint,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = "علامة مرجعية",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = bookmarkTint,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        com.example.ui.components.UthmaniAyahWithMedallion(
                            ayahText = ayah.uthmaniText,
                            ayahNumber = ayah.ayahNumber,
                            styledAyahText = styled,
                            hasSajda = ayah.hasSajda,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.85f).sp,
                            textColor = palette.textPrimary,
                            medallionTint = when {
                                isBookmarked -> bookmarkTint
                                isFavorite -> favoriteTint
                                else -> palette.ayahNumberAccent
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    if (showLegendSheet) {
        TajweedLegendBottomSheet(
            rules = allRules,
            tajweedEngine = tajweedEngine,
            renderConfig = renderConfig,
            onToggleTajweed = { viewModel.setTajweedEnabled(it) },
            onRuleClick = { rule -> inspectedRule = rule },
            onLearnTajweedClick = onOpenLearnTajweed,
            onDismiss = { showLegendSheet = false },
        )
    }

    if (showReciterPickerSheet) {
        ReciterPickerBottomSheet(
            reciters = allReciters,
            selectedReciterId = playbackState.reciter?.id ?: settings.selectedReciterId,
            onSelectReciter = { reciter ->
                showReciterPickerSheet = false
                isAudioPlayerCollapsed = false
                hasAutoCollapsedSession = false
                viewModel.switchActiveReciter(reciter)
            },
            onDismiss = { showReciterPickerSheet = false },
        )
    }

    if (showSurahPicker) {
        ModalBottomSheet(onDismissRequest = { showSurahPicker = false }) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item {
                    Text(
                        text = "اختر السورة الكريمة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                items(surahs, key = { it.number }) { s ->
                    Surface(
                        onClick = {
                            currentSurahNumber = s.number
                            showSurahPicker = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        color = if (s.number == currentSurahNumber) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${TajweedEngine.toArabicDigits(s.number)}. ${s.name}",
                                fontFamily = AmiriFontFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${s.arabicRevelationType} • ${TajweedEngine.toArabicDigits(s.ayahCount)} آية",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    selectedAyah?.let { ayah ->
        val surah = viewModel.getSurah(ayah.surahNumber) ?: currentSurah
        AyahActionBottomSheet(
            ayah = ayah,
            surah = surah,
            isFavorite = favoriteIds.contains(ayah.globalId),
            isBookmarked = (ayah.surahNumber to ayah.ayahNumber) in bookmarkedKeys,
            tajweedEngine = tajweedEngine,
            renderConfig = renderConfig,
            onPlayAyah = {
                isAudioPlayerCollapsed = false
                hasAutoCollapsedSession = false
                focusedAyahKey = ayah.surahNumber to ayah.ayahNumber
                viewModel.saveLastReadAyah(ayah)
                viewModel.playAyah(ayah, repeatOnly = false)
            },
            onRepeatAyah = {
                isAudioPlayerCollapsed = false
                hasAutoCollapsedSession = false
                focusedAyahKey = ayah.surahNumber to ayah.ayahNumber
                viewModel.saveLastReadAyah(ayah)
                viewModel.playAyah(ayah, repeatOnly = true)
            },
            onCopyAyah = { viewModel.copyAyahText(ayah) },
            onShareText = { viewModel.shareAyahAsText(context, ayah) },
            onShareImage = { shareStudioAyah = ayah },
            onShareAudio = { viewModel.shareAyahAsAudio(context, ayah) },
            onToggleFavorite = { viewModel.toggleFavoriteAyah(ayah) },
            onSaveBookmark = { viewModel.saveAyahBookmark(ayah) },
            onInspectRule = { rule ->
                selectedAyah = null
                inspectedRule = rule
            },
            onDismiss = { selectedAyah = null },
        )
    }

    shareStudioAyah?.let { ayah ->
        val surah = viewModel.getSurah(ayah.surahNumber) ?: currentSurah
        VerseShareStudioSheet(
            ayah = ayah,
            surah = surah,
            tajweedEngine = tajweedEngine,
            baseRenderConfig = renderConfig,
            getFixedPage = viewModel::getFixedPage,
            qcfFontManager = viewModel.qcfFontManager,
            qcfFontRevision = qcfFontRevision,
            ayahsByKey = ayahsByKey,
            onShareImage = { cfg ->
                viewModel.shareAyahAsLuxuryImage(context, ayah, renderConfig, cfg)
            },
            onShareAudio = { viewModel.shareAyahAsAudio(context, ayah) },
            onDismiss = { shareStudioAyah = null },
        )
    }

    inspectedRule?.let { rule ->
        val liveColor = tajweedEngine.resolveColor(rule.code, renderConfig.copy(enabled = true))
            ?: Color(rule.defaultColorArgb)
        RuleDetailDialog(
            rule = rule,
            liveColor = liveColor,
            onDismiss = { inspectedRule = null },
        )
    }
}

@Composable
private fun ClassicToolbarMiniAction(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    textColor: Color,
    chipBg: Color,
    chipBorder: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = chipBg,
        border = BorderStroke(0.8.dp, chipBorder),
        modifier = Modifier.testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontFamily = CairoFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
            )
        }
    }
}
