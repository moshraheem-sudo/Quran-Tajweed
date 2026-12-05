package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.items
import com.example.ui.components.GlobalThemeManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.audio.RepeatModeState
import com.example.data.preferences.ReadingSettings
import com.example.data.preferences.ReadingThemeMode
import com.example.qurancore.data.QuranRepository
import com.example.qurancore.engine.ArabicNormalizer
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.engine.TajweedRenderConfig
import com.example.qurancore.fonts.QcfFontManager
import com.example.qurancore.model.Ayah
import com.example.qurancore.model.MushafFixedPage
import com.example.qurancore.model.MushafPage
import com.example.qurancore.model.ReciterInfo
import com.example.qurancore.model.Surah
import com.example.qurancore.model.TajweedRule
import com.example.qurancore.renderer.MushafPageRenderer
import com.example.ui.TajweedQuranViewModel
import com.example.ui.components.AyahActionBottomSheet
import com.example.ui.components.CollapsibleMushafAudioPlayer
import com.example.ui.components.MushafReferencePageScaffold
import com.example.ui.components.ReciterPickerBottomSheet
import com.example.ui.components.RuleDetailDialog
import com.example.ui.components.TajweedLegendBottomSheet
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalMushafPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun MushafReaderScreen(
    initialPage: Int,
    initialHighlightSurah: Int? = null,
    initialHighlightAyah: Int? = null,
    viewModel: TajweedQuranViewModel,
    settings: ReadingSettings,
    playbackState: AudioPlaybackState,
    favoriteIds: Set<Int>,
    isKhatmaMode: Boolean = false,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenIndex: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLearnTajweed: () -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalMushafPalette.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val tajweedEngine = remember { viewModel.getTajweedEngine() }
    val allRules = remember { viewModel.getTajweedRules() }
    val allReciters = remember { viewModel.getReciters() }
    val surahsByNumber = remember { viewModel.getSurahsMap() }
    val ayahsByKey = remember { viewModel.getAyahsByKeyMap() }
    val qcfFontRevision by viewModel.qcfFontRevision.collectAsStateWithLifecycle()
    val downloadedAudio by viewModel.downloadedAudio.collectAsStateWithLifecycle()
    val reciterDownloadRevision by viewModel.reciterDownloadRevision.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val favoritesList by viewModel.favorites.collectAsStateWithLifecycle()
    val bookmarkedAyahKeys = remember(bookmarks) {
        bookmarks.map { it.surah to it.ayah }.toSet()
    }
    val favoriteAyahKeys = remember(favoritesList) {
        favoritesList.map { it.surah to it.ayah }.toSet()
    }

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

    val canonicalPage = remember(initialPage, initialHighlightSurah, initialHighlightAyah) {
        val fromAyah = if (initialHighlightSurah != null && initialHighlightAyah != null &&
            initialHighlightSurah > 0 && initialHighlightAyah > 0
        ) {
            (ayahsByKey[initialHighlightSurah to initialHighlightAyah]
                ?: viewModel.getAyah(initialHighlightSurah, initialHighlightAyah))?.page
        } else {
            null
        }
        (fromAyah ?: initialPage).coerceIn(1, QuranRepository.TOTAL_PAGES)
    }

    var toolbarVisible by remember { mutableStateOf(true) }
    var isAudioPlayerCollapsed by remember { mutableStateOf(false) }
    var hasAutoCollapsedSession by remember { mutableStateOf(false) }
    var focusedAyahKey by remember(canonicalPage, initialHighlightSurah, initialHighlightAyah) {
        mutableStateOf(
            if (initialHighlightSurah != null && initialHighlightAyah != null &&
                initialHighlightSurah > 0 && initialHighlightAyah > 0
            ) {
                initialHighlightSurah to initialHighlightAyah
            } else {
                null
            },
        )
    }
    var showLegendSheet by remember { mutableStateOf(false) }
    var showReciterPickerSheet by remember { mutableStateOf(false) }
    var showPageJumpDialog by remember { mutableStateOf(false) }
    var selectedAyahForSheet by remember { mutableStateOf<Ayah?>(null) }
    var shareStudioAyah by remember { mutableStateOf<Ayah?>(null) }
    var inspectedRuleState by remember { mutableStateOf<Pair<TajweedRule, String?>?>(null) }

    // Keep screen on & brightness control while reading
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

    // Auto-collapse bottom audio player card smoothly 3 seconds after audio begins playing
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
            delay(3_000)
            isAudioPlayerCollapsed = true
            hasAutoCollapsedSession = true
        }
    }

    // Auto-hide toolbar cleanly when enabled
    LaunchedEffect(
        toolbarVisible,
        settings.autoHideToolbar,
        showLegendSheet,
        showReciterPickerSheet,
        selectedAyahForSheet,
    ) {
        if (toolbarVisible && settings.autoHideToolbar && !showLegendSheet && !showReciterPickerSheet && selectedAyahForSheet == null) {
            delay(5_000)
            toolbarVisible = false
        }
    }

    val initialListIdx = remember(canonicalPage) {
        (canonicalPage - 1).coerceIn(0, QuranRepository.TOTAL_PAGES - 1)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialListIdx)
    var hasCompletedInitialScroll by remember(canonicalPage, initialHighlightSurah, initialHighlightAyah) {
        mutableStateOf(false)
    }

    // Determine dominant visible page cleanly during continuous vertical scrolling
    val currentPageNumber by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visible = layoutInfo.visibleItemsInfo
            if (visible.isEmpty()) {
                (listState.firstVisibleItemIndex + 1).coerceIn(1, QuranRepository.TOTAL_PAGES)
            } else {
                val vpStart = layoutInfo.viewportStartOffset
                val vpEnd = layoutInfo.viewportEndOffset
                val bestItem = visible.maxByOrNull { item ->
                    val overlapStart = max(item.offset, vpStart)
                    val overlapEnd = min(item.offset + item.size, vpEnd)
                    (overlapEnd - overlapStart).coerceAtLeast(0)
                }
                ((bestItem?.index ?: listState.firstVisibleItemIndex) + 1)
                    .coerceIn(1, QuranRepository.TOTAL_PAGES)
            }
        }
    }

    // Persist reading progress strictly isolated by mode:
    // - Khatma mode updates ONLY Khatma tracker (never general lastReadPage)
    // - General Mushaf mode updates ONLY general lastReadPage (never Khatma tracker)
    LaunchedEffect(currentPageNumber, isKhatmaMode, hasCompletedInitialScroll) {
        if (!hasCompletedInitialScroll) return@LaunchedEffect
        if (!isKhatmaMode && currentPageNumber == canonicalPage && focusedAyahKey != null) {
            viewModel.preloadAdjacent(currentPageNumber)
            return@LaunchedEffect
        }
        if (isKhatmaMode) {
            viewModel.saveKhatmaProgress(currentPageNumber)
        } else {
            viewModel.saveLastRead(currentPageNumber)
        }
        viewModel.preloadAdjacent(currentPageNumber)
    }

    LaunchedEffect(initialHighlightSurah, initialHighlightAyah, isKhatmaMode) {
        if (!isKhatmaMode && initialHighlightSurah != null && initialHighlightAyah != null &&
            initialHighlightSurah > 0 && initialHighlightAyah > 0
        ) {
            (ayahsByKey[initialHighlightSurah to initialHighlightAyah]
                ?: viewModel.getAyah(initialHighlightSurah, initialHighlightAyah))?.let {
                viewModel.saveLastReadAyah(it)
            }
        }
    }

    LaunchedEffect(playbackState.currentAyah?.globalId, playbackState.isActive, isKhatmaMode) {
        if (!isKhatmaMode && playbackState.isActive) {
            playbackState.currentAyah?.let { viewModel.saveLastReadAyah(it) }
        }
    }

    val currentMushafPage = remember(currentPageNumber) {
        viewModel.getPage(currentPageNumber)
    }
    val highlightedAyahKey = if (playbackState.isActive) {
        playbackState.currentAyah?.let { it.surahNumber to it.ayahNumber }
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageOuterBackground),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            // Continuous Vertical Scrolling Mushaf Viewport (604 Fixed 15-Line Madinah Pages)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .then(
                        if (focusedAyahKey == null) {
                            Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                        } else {
                            Modifier
                        },
                    ),
            ) {
                val pageHeightDp = maxHeight.coerceAtLeast(520.dp)
                val pageHeightPx = with(density) { pageHeightDp.toPx() }
                val spacingPx = with(density) { 6.dp.toPx() }
                val effectiveScale = settings.pageScale.coerceIn(0.85f, 1.6f)

                // Unified deterministic jump directly to the target Page & exact Ayah line,
                // keeping top-of-page lines (0..4) clear below the floating Top Toolbar and
                // bottom-of-page lines within the visible reading zone without flipping currentPageNumber.
                LaunchedEffect(canonicalPage, initialHighlightSurah, initialHighlightAyah, pageHeightPx) {
                    val fixedPage = viewModel.getFixedPage(canonicalPage)
                    val firstLineIdx = if (initialHighlightSurah != null && initialHighlightAyah != null &&
                        initialHighlightSurah > 0 && initialHighlightAyah > 0
                    ) {
                        val exact = fixedPage.lines.indexOfFirst { line ->
                            line.words.any {
                                it.surahNumber == initialHighlightSurah && it.ayahNumber == initialHighlightAyah
                            }
                        }
                        if (exact >= 0) {
                            exact
                        } else {
                            fixedPage.lines.indexOfFirst {
                                it.type == com.example.qurancore.model.MushafLineType.SURAH_NAME &&
                                    it.surahNumber == initialHighlightSurah
                            }.coerceAtLeast(0)
                        }
                    } else {
                        0
                    }

                    val (scrollIdx, scrollOffset) = computeAyahViewportTarget(
                        pageNumber = canonicalPage,
                        firstLineIdx = firstLineIdx,
                        pageHeightPx = pageHeightPx,
                        spacingPx = spacingPx,
                        isOpeningSpread = fixedPage.isOpeningSpread,
                        textScale = effectiveScale,
                    )
                    listState.scrollToItem(scrollIdx, scrollOffset)
                    hasCompletedInitialScroll = true
                }

                // Immediate synchronized auto-scroll following every recited Ayah across lines & pages.
                // Triggers immediately when playback starts/resumes OR whenever the recited Ayah changes,
                // while never overriding Index/Continue navigation when audio is merely paused.
                var lastAutoScrolledGlobalId by remember { mutableStateOf<Int?>(null) }
                var wasActivelyPlaying by remember { mutableStateOf(false) }
                LaunchedEffect(
                    playbackState.currentAyah?.globalId,
                    playbackState.isPlaying,
                    playbackState.isBuffering,
                    playbackState.isActive,
                    pageHeightPx,
                ) {
                    val activeNow = playbackState.isActive && (playbackState.isPlaying || playbackState.isBuffering)
                    if (!activeNow) {
                        wasActivelyPlaying = false
                        if (!playbackState.isActive) {
                            lastAutoScrolledGlobalId = null
                        }
                        return@LaunchedEffect
                    }
                    val activeAyah = playbackState.currentAyah ?: return@LaunchedEffect
                    val justStartedOrResumed = !wasActivelyPlaying
                    val ayahChanged = activeAyah.globalId != lastAutoScrolledGlobalId
                    if (!justStartedOrResumed && !ayahChanged) return@LaunchedEffect

                    wasActivelyPlaying = true
                    lastAutoScrolledGlobalId = activeAyah.globalId

                    val fixedPage = viewModel.getFixedPage(activeAyah.page)
                    val firstLineIdx = fixedPage.lines.indexOfFirst { line ->
                        line.words.any {
                            it.surahNumber == activeAyah.surahNumber && it.ayahNumber == activeAyah.ayahNumber
                        }
                    }.coerceAtLeast(0)

                    val (scrollIdx, scrollOffset) = computeAyahViewportTarget(
                        pageNumber = activeAyah.page,
                        firstLineIdx = firstLineIdx,
                        pageHeightPx = pageHeightPx,
                        spacingPx = spacingPx,
                        isOpeningSpread = fixedPage.isOpeningSpread,
                        textScale = effectiveScale,
                    )

                    val distance = abs(scrollIdx - listState.firstVisibleItemIndex)
                    if (distance > 3) {
                        listState.scrollToItem(scrollIdx, scrollOffset)
                    } else {
                        listState.animateScrollToItem(scrollIdx, scrollOffset)
                    }
                }

                LazyColumn(
                    state = listState,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .testTag("mushaf_continuous_list"),
                ) {
                    items(
                        count = QuranRepository.TOTAL_PAGES,
                        key = { idx -> idx + 1 },
                    ) { index ->
                        val pageNum = index + 1
                        val pageData = remember(pageNum) { viewModel.getPage(pageNum) }
                        val fixedPage = remember(pageNum) { viewModel.getFixedPage(pageNum) }

                        MushafFixedSinglePageView(
                            page = pageData,
                            fixedPage = fixedPage,
                            surahsByNumber = surahsByNumber,
                            ayahsByKey = ayahsByKey,
                            qcfFontManager = viewModel.qcfFontManager,
                            tajweedEngine = tajweedEngine,
                            renderConfig = renderConfig,
                            showOrnaments = settings.ornamentsEnabled,
                            highlightedAyahKey = highlightedAyahKey,
                            focusedAyahKey = focusedAyahKey,
                            bookmarkedAyahKeys = bookmarkedAyahKeys,
                            favoriteAyahKeys = favoriteAyahKeys,
                            hifzMarkedAyahKeys = emptySet(),
                            qcfFontRevision = qcfFontRevision,
                            textScale = effectiveScale,
                            referencePageHeight = pageHeightDp,
                            onToggleToolbar = { toolbarVisible = !toolbarVisible },
                            onOpenAyahMenu = { ayah ->
                                focusedAyahKey = ayah.surahNumber to ayah.ayahNumber
                                if (!isKhatmaMode) {
                                    viewModel.saveLastReadAyah(ayah)
                                }
                                selectedAyahForSheet = ayah
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 660.dp)
                                .then(
                                    if (effectiveScale > 1.03f) {
                                        Modifier.heightIn(min = pageHeightDp)
                                    } else {
                                        Modifier.height(pageHeightDp)
                                    },
                                ),
                        )
                    }
                }
            }

            // Top Floating Mushaf Toolbar
            androidx.compose.animation.AnimatedVisibility(
                visible = toolbarVisible,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                MushafTopToolbar(
                    surahName = currentMushafPage.primarySurah.name,
                    pageNumber = currentPageNumber,
                    juzNumber = currentMushafPage.juzNumber,
                    tajweedEnabled = settings.tajweedEnabled,
                    pageScale = settings.pageScale,
                    themeMode = settings.themeMode,
                    isKhatmaMode = isKhatmaMode,
                    onBack = onBack,
                    onJumpClick = { showPageJumpDialog = true },
                    onSearchClick = onOpenSearch,
                    onPlayClick = {
                        isAudioPlayerCollapsed = false
                        hasAutoCollapsedSession = false
                        val pageAyahs = currentMushafPage.allAyahs
                        val targetAyah = focusedAyahKey?.let { (fs, fa) ->
                            ayahsByKey[fs to fa] ?: viewModel.getAyah(fs, fa)
                        } ?: if (!isKhatmaMode && settings.lastReadPage == currentPageNumber) {
                            ayahsByKey[settings.lastReadSurah to settings.lastReadAyah]
                                ?: viewModel.getAyah(settings.lastReadSurah, settings.lastReadAyah)
                        } else {
                            null
                        } ?: playbackState.currentAyah?.takeIf { it.page == currentPageNumber }
                        ?: pageAyahs.firstOrNull()

                        if (targetAyah != null) {
                            focusedAyahKey = targetAyah.surahNumber to targetAyah.ayahNumber
                            if (!isKhatmaMode) viewModel.saveLastReadAyah(targetAyah)
                            viewModel.playAyah(targetAyah, repeatOnly = false)
                        } else {
                            viewModel.playPage(currentPageNumber)
                        }
                    },
                    onPickReciterClick = { showReciterPickerSheet = true },
                    onLegendClick = { showLegendSheet = true },
                    onZoomIn = { viewModel.setPageScale((settings.pageScale + 0.1f).coerceAtMost(1.6f)) },
                    onZoomOut = { viewModel.setPageScale((settings.pageScale - 0.1f).coerceAtLeast(0.85f)) },
                    onResetZoom = { viewModel.setPageScale(1.0f) },
                    onIndexClick = onOpenIndex,
                    onThemeSwitch = { viewModel.cycleThemeMode() },
                    onSettingsClick = onOpenSettings,
                )
            }

            if (playbackState.isActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                if (focusedAyahKey == null) {
                                    WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                                } else {
                                    WindowInsetsSides.Horizontal
                                },
                            ),
                        ),
                ) {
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
            }
        }

        // Dedicated Outer Bar outside the Mushaf viewport so verses are never covered or distracted
        focusedAyahKey?.let { (fSurah, fAyah) ->
            val fSurahName = surahsByNumber[fSurah]?.name.orEmpty()
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                        ),
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("focused_ayah_pill"),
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
                        text = "الآية المحددة: $fSurahName • آية ${TajweedEngine.toArabicDigits(fAyah)}",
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
                                val target = ayahsByKey[fSurah to fAyah] ?: viewModel.getAyah(fSurah, fAyah)
                                if (target != null) {
                                    isAudioPlayerCollapsed = false
                                    hasAutoCollapsedSession = false
                                    if (!isKhatmaMode) viewModel.saveLastReadAyah(target)
                                    viewModel.playAyah(target, repeatOnly = false)
                                }
                            },
                            color = palette.audioCardPlayBg,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("focused_ayah_play_btn"),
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

    Box(modifier = Modifier.fillMaxSize()) {

        // Tajweed Color Guide Modal Bottom Sheet
        if (showLegendSheet) {
            TajweedLegendBottomSheet(
                rules = allRules,
                tajweedEngine = tajweedEngine,
                renderConfig = renderConfig,
                onToggleTajweed = { viewModel.setTajweedEnabled(it) },
                onRuleClick = { rule -> inspectedRuleState = rule to null },
                onLearnTajweedClick = onOpenLearnTajweed,
                onDismiss = { showLegendSheet = false },
            )
        }

        // Ayah Action & Tajweed Inspector Sheet (Long-press any Ayah OR tap Ayah medallion)
        selectedAyahForSheet?.let { ayah ->
            val surah = viewModel.getSurah(ayah.surahNumber)
            if (surah != null) {
                AyahActionBottomSheet(
                    ayah = ayah,
                    surah = surah,
                    isFavorite = ayah.globalId in favoriteIds,
                    isBookmarked = (ayah.surahNumber to ayah.ayahNumber) in bookmarkedAyahKeys,
                    tajweedEngine = tajweedEngine,
                    renderConfig = renderConfig,
                    onPlayAyah = {
                        isAudioPlayerCollapsed = false
                        hasAutoCollapsedSession = false
                        focusedAyahKey = ayah.surahNumber to ayah.ayahNumber
                        if (!isKhatmaMode) viewModel.saveLastReadAyah(ayah)
                        viewModel.playAyah(ayah, repeatOnly = false)
                    },
                    onRepeatAyah = {
                        isAudioPlayerCollapsed = false
                        hasAutoCollapsedSession = false
                        focusedAyahKey = ayah.surahNumber to ayah.ayahNumber
                        if (!isKhatmaMode) viewModel.saveLastReadAyah(ayah)
                        viewModel.playAyah(ayah, repeatOnly = true)
                    },
                    onCopyAyah = { viewModel.copyAyahText(ayah) },
                    onShareText = { viewModel.shareAyahAsText(context, ayah) },
                    onShareImage = { shareStudioAyah = ayah },
                    onShareAudio = { viewModel.shareAyahAsAudio(context, ayah) },
                    onToggleFavorite = { viewModel.toggleFavoriteAyah(ayah) },
                    onSaveBookmark = { viewModel.saveAyahBookmark(ayah) },
                    onInspectRule = { rule -> inspectedRuleState = rule to null },
                    onDismiss = { selectedAyahForSheet = null },
                )
            }
        }

        // Luxury Verse Share Studio Sheet (8 Noor Al-Atra Themes + 6 Aspect Ratios + Audio Share)
        shareStudioAyah?.let { ayah ->
            val surah = viewModel.getSurah(ayah.surahNumber)
            if (surah != null) {
                com.example.ui.components.VerseShareStudioSheet(
                    ayah = ayah,
                    surah = surah,
                    tajweedEngine = tajweedEngine,
                    baseRenderConfig = renderConfig,
                    getFixedPage = viewModel::getFixedPage,
                    qcfFontManager = viewModel.qcfFontManager,
                    qcfFontRevision = qcfFontRevision,
                    ayahsByKey = ayahsByKey,
                    onShareImage = { shareCfg ->
                        viewModel.shareAyahAsLuxuryImage(context, ayah, renderConfig, shareCfg)
                    },
                    onShareAudio = { viewModel.shareAyahAsAudio(context, ayah) },
                    onDismiss = { shareStudioAyah = null },
                )
            }
        }

        // Tapped Tajweed Rule Detail Dialog
        inspectedRuleState?.let { (rule, excerpt) ->
            val liveColor = tajweedEngine.resolveColor(rule.code, renderConfig)
                ?: Color(rule.defaultColorArgb)
            RuleDetailDialog(
                rule = rule,
                liveColor = liveColor,
                matchedExcerpt = excerpt,
                onDismiss = { inspectedRuleState = null },
            )
        }

        // Direct Page Jump Dialog
        if (showPageJumpDialog) {
            DirectPageJumpDialog(
                currentPage = currentPageNumber,
                onJump = { page ->
                    showPageJumpDialog = false
                    scope.launch {
                        val idx = (page - 1).coerceIn(0, QuranRepository.TOTAL_PAGES - 1)
                        listState.scrollToItem(idx)
                    }
                },
                onDismiss = { showPageJumpDialog = false },
            )
        }

        // Reciter Picker Bottom Sheet (opened directly from toolbar or bottom audio card)
        if (showReciterPickerSheet) {
            val allSurahsList = remember { viewModel.getSurahs() }
            val offlineCountsByReciter = remember(downloadedAudio, reciterDownloadRevision) {
                viewModel.buildOfflineSurahCountsMap(allReciters, allSurahsList, downloadedAudio)
            }
            ReciterPickerBottomSheet(
                reciters = allReciters,
                selectedReciterId = playbackState.reciter?.id ?: settings.selectedReciterId,
                downloadedSurahCountsByReciter = offlineCountsByReciter,
                onSelectReciter = { reciter ->
                    showReciterPickerSheet = false
                    hasAutoCollapsedSession = false
                    viewModel.switchActiveReciter(reciter)
                },
                onDismiss = { showReciterPickerSheet = false },
            )
        }
    }
}

@Composable
private fun MushafFixedSinglePageView(
    page: MushafPage,
    fixedPage: MushafFixedPage,
    surahsByNumber: Map<Int, Surah>,
    ayahsByKey: Map<Pair<Int, Int>, Ayah>,
    qcfFontManager: QcfFontManager,
    tajweedEngine: TajweedEngine,
    renderConfig: TajweedRenderConfig,
    showOrnaments: Boolean,
    highlightedAyahKey: Pair<Int, Int>?,
    focusedAyahKey: Pair<Int, Int>?,
    bookmarkedAyahKeys: Set<Pair<Int, Int>>,
    favoriteAyahKeys: Set<Pair<Int, Int>>,
    hifzMarkedAyahKeys: Set<Pair<Int, Int>>,
    qcfFontRevision: Int,
    textScale: Float,
    referencePageHeight: Dp,
    onToggleToolbar: () -> Unit,
    onOpenAyahMenu: (Ayah) -> Unit,
    modifier: Modifier = Modifier,
) {
    val expandToContent = textScale > 1.03f
    Box(
        modifier = modifier.pointerInput(page.pageNumber) {
            detectTapGestures(onTap = { onToggleToolbar() })
        },
    ) {
        MushafReferencePageScaffold(
            surah = page.primarySurah,
            pageNumber = page.pageNumber,
            juzNumber = page.juzNumber,
            hizbQuarter = page.hizbQuarter,
            showOrnaments = showOrnaments,
            expandToContent = expandToContent,
            modifier = if (expandToContent) Modifier.fillMaxWidth() else Modifier.fillMaxSize(),
        ) {
            MushafPageRenderer(
                fixedPage = fixedPage,
                surahsByNumber = surahsByNumber,
                ayahsByKey = ayahsByKey,
                qcfFontManager = qcfFontManager,
                tajweedEngine = tajweedEngine,
                renderConfig = renderConfig,
                showOrnaments = showOrnaments,
                highlightedAyahKey = highlightedAyahKey,
                focusedAyahKey = focusedAyahKey,
                bookmarkedAyahKeys = bookmarkedAyahKeys,
                favoriteAyahKeys = favoriteAyahKeys,
                hifzMarkedAyahKeys = hifzMarkedAyahKeys,
                fontRevision = qcfFontRevision,
                textScale = textScale,
                referencePageHeight = referencePageHeight,
                onWordTapped = { word ->
                    if (word.isAyahEnd) {
                        val ayah = ayahsByKey[word.surahNumber to word.ayahNumber]
                            ?: page.allAyahs.firstOrNull()
                        if (ayah != null) onOpenAyahMenu(ayah)
                    } else {
                        onToggleToolbar()
                    }
                },
                onWordLongPressed = { word ->
                    val ayah = ayahsByKey[word.surahNumber to word.ayahNumber]
                        ?: page.allAyahs.firstOrNull()
                    if (ayah != null) {
                        onOpenAyahMenu(ayah)
                    }
                },
            )
        }
    }
}

@Composable
private fun MushafTopToolbar(
    surahName: String,
    pageNumber: Int,
    juzNumber: Int,
    tajweedEnabled: Boolean,
    pageScale: Float,
    themeMode: ReadingThemeMode = ReadingThemeMode.TRADITIONAL_MUSHAF,
    isKhatmaMode: Boolean = false,
    onBack: () -> Unit,
    onJumpClick: () -> Unit,
    onSearchClick: () -> Unit,
    onPlayClick: () -> Unit,
    onPickReciterClick: () -> Unit,
    onLegendClick: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetZoom: () -> Unit,
    onIndexClick: () -> Unit,
    onThemeSwitch: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    val palette = LocalMushafPalette.current
    val toolbar = GlobalThemeManager.toolbarPalette(themeMode)
    val isDark = GlobalThemeManager.isDark(themeMode)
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
            // Subtle Home-Screen Sky & Mosque Dome tint behind Row 1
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
                if (isKhatmaMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isDark) GoldAccent.copy(alpha = 0.22f)
                                else Color(0xFFFEF5DF).copy(alpha = 0.94f),
                            )
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                            .testTag("reader_khatma_mode_banner"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "وضع الختمة المستقل • الجزء ${TajweedEngine.toArabicDigits(juzNumber)} • ص ${TajweedEngine.toArabicDigits(pageNumber)}",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) palette.ornamentGold else contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            onClick = onBack,
                            color = if (isDark) palette.ornamentGold.copy(alpha = 0.20f) else Color.White,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, goldHighlight.copy(alpha = 0.7f)),
                        ) {
                            Text(
                                text = "العودة للختمة",
                                fontFamily = CairoFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = contentColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                // Row 1: Back + Surah Title/Page + Crisp Frosted Primary Actions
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
                            .testTag("reader_back_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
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
                            .clickable(onClick = onJumpClick)
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("reader_surah_jump_btn"),
                    ) {
                        Text(
                            text = surahName,
                            fontFamily = AmiriFontFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "صفحة ${TajweedEngine.toArabicDigits(pageNumber)} • الجزء ${TajweedEngine.toArabicDigits(juzNumber)} (للانتقال)",
                            fontFamily = CairoFontFamily,
                            fontSize = 10.sp,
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
                        ToolbarCircleIconChip(
                            icon = Icons.Filled.RecordVoiceOver,
                            contentDescription = "اختيار القارئ",
                            tint = contentColor,
                            bgColor = iconChipBg,
                            borderColor = pillBorder,
                            testTag = "reader_reciter_btn",
                            onClick = onPickReciterClick,
                        )
                        ToolbarCircleIconChip(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "تشغيل التلاوة المتواصلة",
                            tint = accentColor,
                            bgColor = pillBg,
                            borderColor = accentColor.copy(alpha = 0.45f),
                            testTag = "reader_play_btn",
                            onClick = onPlayClick,
                        )
                        ToolbarCircleIconChip(
                            icon = Icons.Filled.Palette,
                            contentDescription = "دليل ألوان التجويد",
                            tint = if (tajweedEnabled) goldHighlight else contentColor.copy(alpha = 0.45f),
                            bgColor = iconChipBg,
                            borderColor = if (tajweedEnabled) goldHighlight.copy(alpha = 0.55f) else pillBorder,
                            testTag = "reader_tajweed_legend_btn",
                            onClick = onLegendClick,
                        )
                        ToolbarCircleIconChip(
                            icon = Icons.Filled.Search,
                            contentDescription = "بحث",
                            tint = contentColor,
                            bgColor = iconChipBg,
                            borderColor = pillBorder,
                            testTag = "reader_search_btn",
                            onClick = onSearchClick,
                        )
                    }
                }

                // Hairline separator matching Home Screen cards
                HorizontalDivider(
                    thickness = 1.dp,
                    color = borderColor.copy(alpha = 0.75f),
                )

                // Row 2: Responsive Frosted Pearl Quick Toolbar (Zoom Pill, Index, Theme, Settings)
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
                                onClick = onZoomIn,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("reader_zoom_in_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ZoomIn,
                                    contentDescription = "تكبير",
                                    tint = contentColor,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = "${(pageScale * 100).toInt()}%",
                                fontFamily = CairoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(onClick = onResetZoom)
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                    .testTag("reader_zoom_reset_btn"),
                            )
                            IconButton(
                                onClick = onZoomOut,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("reader_zoom_out_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ZoomOut,
                                    contentDescription = "تصغير",
                                    tint = contentColor,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    ToolbarMiniAction(
                        icon = Icons.AutoMirrored.Filled.List,
                        label = "الفهرس",
                        iconTint = accentColor,
                        textColor = contentColor,
                        chipBg = pillBg.copy(alpha = 0.75f),
                        chipBorder = pillBorder,
                        testTag = "reader_index_btn",
                        onClick = onIndexClick,
                    )
                    ToolbarMiniAction(
                        icon = Icons.Filled.Contrast,
                        label = "الثيم",
                        iconTint = accentColor,
                        textColor = contentColor,
                        chipBg = pillBg.copy(alpha = 0.75f),
                        chipBorder = pillBorder,
                        testTag = "reader_theme_btn",
                        onClick = onThemeSwitch,
                    )
                    ToolbarMiniAction(
                        icon = Icons.Filled.Settings,
                        label = "الإعدادات",
                        iconTint = accentColor,
                        textColor = contentColor,
                        chipBg = pillBg.copy(alpha = 0.75f),
                        chipBorder = pillBorder,
                        testTag = "reader_settings_btn",
                        onClick = onSettingsClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolbarCircleIconChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    bgColor: Color,
    borderColor: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(0.9.dp, borderColor),
        modifier = Modifier
            .size(36.dp)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ToolbarMiniAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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

@Composable
private fun DirectPageJumpDialog(
    currentPage: Int,
    onJump: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var pageInput by remember { mutableStateOf(currentPage.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("الانتقال المباشر إلى صفحة") },
        text = {
            Column {
                Text(
                    text = "أدخل رقم الصفحة من ١ إلى ٦٠٤ (مثال: ٥٠ لسورة آل عمران)",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { pageInput = it },
                    label = { Text("رقم الصفحة") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("direct_page_jump_input"),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = ArabicNormalizer.toWesternDigits(pageInput.trim()).toIntOrNull()
                    if (parsed != null && parsed in 1..QuranRepository.TOTAL_PAGES) {
                        onJump(parsed)
                    }
                },
                modifier = Modifier.testTag("direct_page_jump_confirm"),
            ) {
                Text("انتقال")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}

internal fun computeAyahViewportTarget(
    pageNumber: Int,
    firstLineIdx: Int,
    pageHeightPx: Float,
    spacingPx: Float,
    isOpeningSpread: Boolean,
    textScale: Float = 1.0f,
): Pair<Int, Int> {
    val targetPageIdx = (pageNumber - 1).coerceIn(0, QuranRepository.TOTAL_PAGES - 1)
    if (isOpeningSpread) {
        return targetPageIdx to 0
    }
    if (textScale > 1.03f) {
        if (firstLineIdx <= 3) return targetPageIdx to 0
        val estPageHeight = pageHeightPx * textScale * 0.85f
        val lineFrac = (firstLineIdx.toFloat() / 15f).coerceIn(0f, 1f)
        val offset = ((lineFrac - 0.18f) * estPageHeight).toInt().coerceAtLeast(0)
        return targetPageIdx to offset
    }
    if (firstLineIdx <= 4 && targetPageIdx > 0) {
        val prevOffset = (pageHeightPx + spacingPx - pageHeightPx * 0.17f).toInt().coerceAtLeast(0)
        return (targetPageIdx - 1) to prevOffset
    }
    val lineCenterFrac = 0.10f + ((firstLineIdx + 0.5f) / 15f) * 0.80f
    val offset = ((lineCenterFrac - 0.34f) * pageHeightPx).toInt()
        .coerceIn(0, (pageHeightPx * 0.44f).toInt())
    return targetPageIdx to offset
}
