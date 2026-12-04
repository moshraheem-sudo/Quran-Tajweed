package com.example.ui.navigation

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.preferences.ScreenOrientationPref
import com.example.data.remote.AppReleaseInfo
import com.example.data.remote.AppUpdateManager
import com.example.qurancore.engine.TajweedRenderConfig
import com.example.ui.QuranInitState
import com.example.ui.TajweedQuranViewModel
import com.example.ui.components.AppUpdateDialog
import com.example.ui.screens.ClassicMushafScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IndexScreen
import com.example.ui.screens.KhatmaScreen
import com.example.ui.screens.MushafReaderScreen
import com.example.ui.screens.ReciterDetailScreen
import com.example.ui.screens.RecitersScreen
import com.example.ui.screens.SavedAyahsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TajweedLearnScreen
import com.example.ui.components.GlobalThemeManager
import com.example.ui.components.NoorQuranFullAudioPlayerSheet
import com.example.ui.components.NoorQuranMiniAudioPlayer
import com.example.ui.theme.LocalMushafPalette
import com.example.ui.theme.TajweedQuranTheme

object Routes {
    const val HOME = "home"
    const val READER = "reader/{page}?hs={hs}&ha={ha}"
    const val KHATMA_READER = "khatma_reader/{page}"
    const val CLASSIC_MUSHAF = "classic_mushaf/{surah}"
    const val INDEX = "index/{tab}"
    const val SAVED_AYAHS = "saved_ayahs/{tab}"
    const val SEARCH = "search"
    const val LEARN_TAJWEED = "learn_tajweed"
    const val SETTINGS = "settings"
    const val DOWNLOADS = "downloads"
    const val RECITERS = "reciters"
    const val RECITER_DETAIL = "reciter_detail/{reciterId}"
    const val KHATMA = "khatma"

    fun reader(page: Int, highlightSurah: Int? = null, highlightAyah: Int? = null): String {
        val p = page.coerceIn(1, 604)
        return if (highlightSurah != null && highlightAyah != null) {
            "reader/$p?hs=$highlightSurah&ha=$highlightAyah"
        } else {
            "reader/$p"
        }
    }
    fun khatmaReader(page: Int) = "khatma_reader/${page.coerceIn(1, 604)}"
    fun classicMushaf(surah: Int) = "classic_mushaf/${surah.coerceIn(1, 114)}"
    fun index(tab: Int) = "index/${tab.coerceIn(0, 3)}"
    fun savedAyahs(tab: Int) = "saved_ayahs/${tab.coerceIn(0, 2)}"
    fun reciterDetail(reciterId: String) = "reciter_detail/$reciterId"
}

@Composable
fun TajweedQuranApp(
    viewModel: TajweedQuranViewModel = viewModel(),
) {
    val metadataReady by viewModel.metadataReady.collectAsStateWithLifecycle()
    val initState by viewModel.initState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val downloadedAudio by viewModel.downloadedAudio.collectAsStateWithLifecycle()
    val khatmaProgress by viewModel.khatmaProgress.collectAsStateWithLifecycle()
    val favoriteReciterIds by viewModel.favoriteReciterIds.collectAsStateWithLifecycle()
    val reciterSurahBookmarks by viewModel.reciterSurahBookmarks.collectAsStateWithLifecycle()
    val lastReciterPlayback by viewModel.lastReciterPlayback.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val reciterSurahState by viewModel.reciterSurahState.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val fullReciterDownloadProgress by viewModel.fullReciterDownloadProgress.collectAsStateWithLifecycle()
    val singleSurahDownloadProgress by viewModel.singleSurahDownloadProgress.collectAsStateWithLifecycle()
    val reciterDownloadRevision by viewModel.reciterDownloadRevision.collectAsStateWithLifecycle()
    val qcfFontRevision by viewModel.qcfFontRevision.collectAsStateWithLifecycle()
    val qcfPackProgress by viewModel.qcfPackProgress.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResponse by viewModel.searchResponse.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
    val statusToast by viewModel.statusToast.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val view = LocalView.current
    val isDarkSystemChrome = GlobalThemeManager.isDark(settings.themeMode)
    SideEffect {
        val window = (context as? Activity)?.window
        if (window != null && !view.isInEditMode) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDarkSystemChrome
            controller.isAppearanceLightNavigationBars = !isDarkSystemChrome
        }
    }
    LaunchedEffect(settings.orientation) {
        val activity = context as? Activity ?: return@LaunchedEffect
        activity.requestedOrientation = when (settings.orientation) {
            ScreenOrientationPref.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            ScreenOrientationPref.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            ScreenOrientationPref.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusToast) {
        val msg = statusToast ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    var pendingUpdateInfo by remember { mutableStateOf<AppReleaseInfo?>(null) }
    LaunchedEffect(Unit) {
        AppUpdateManager.checkForUpdate().onSuccess { info ->
            if (info.isNewerAvailable && !AppUpdateManager.isVersionPostponed(context, info.tagName)) {
                pendingUpdateInfo = info
            }
        }
    }

    TajweedQuranTheme(themeMode = settings.themeMode) {
        val palette = LocalMushafPalette.current
        Box(modifier = Modifier.fillMaxSize()) {
            when (val state = initState) {
                is QuranInitState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                else -> {
                    val isDataReady = state is QuranInitState.Ready
                    val navController = rememberNavController()
                    var showGlobalReciterPlayerSheet by remember { mutableStateOf(false) }
                    val favoriteIds = remember(favorites) { favorites.map { it.globalAyahId }.toSet() }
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

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .then(
                                    if (reciterSurahState.isActive) {
                                        Modifier.consumeWindowInsets(WindowInsets.navigationBars)
                                    } else {
                                        Modifier
                                    }
                                ),
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = Routes.HOME,
                            ) {
                        composable(Routes.HOME) {
                            val lastSurah = remember(settings.lastReadSurah, metadataReady) {
                                viewModel.getSurah(settings.lastReadSurah)
                            }
                            val lastReadTargetAyah = remember(
                                settings.lastReadSurah,
                                settings.lastReadAyah,
                                metadataReady,
                                isDataReady,
                            ) {
                                if (isDataReady) {
                                    viewModel.getAyah(settings.lastReadSurah, settings.lastReadAyah)
                                } else {
                                    null
                                }
                            }
                            val displayLastPage = lastReadTargetAyah?.page ?: settings.lastReadPage
                            val recitersCount = remember(metadataReady) {
                                val count = viewModel.getReciters().size
                                if (count > 0) count else 15
                            }
                            val completedKhatmaCount = remember(khatmaProgress) {
                                khatmaProgress.values.count { it.isCompleted }
                            }
                            fun dismissStalePausedAudioIfDifferent(targetSurah: Int, targetAyah: Int) {
                                if (playbackState.isActive && !playbackState.isPlaying) {
                                    val cur = playbackState.currentAyah
                                    if (cur == null || cur.surahNumber != targetSurah || cur.ayahNumber != targetAyah) {
                                        viewModel.audioManager.stopAndDismiss()
                                    }
                                }
                            }
                            HomeScreen(
                                settings = settings,
                                lastReadSurah = lastSurah,
                                bookmarkCount = bookmarks.size,
                                favoriteCount = favorites.size,
                                completedKhatmaJuzCount = completedKhatmaCount,
                                recitersCount = recitersCount,
                                displayLastPage = displayLastPage,
                                onContinueReading = { page ->
                                    val targetSurah = settings.lastReadSurah
                                    val targetAyah = settings.lastReadAyah
                                    dismissStalePausedAudioIfDifferent(targetSurah, targetAyah)
                                    navController.navigate(
                                        Routes.reader(page, targetSurah, targetAyah),
                                    )
                                },
                                onListenFromLastRead = {
                                    val s = settings.lastReadSurah
                                    val a = settings.lastReadAyah
                                    val target = viewModel.getAyah(s, a)
                                    val targetPage = target?.page ?: displayLastPage
                                    if (target != null) {
                                        viewModel.playAyah(target, repeatOnly = false)
                                    } else {
                                        viewModel.playPage(targetPage, preferredSurah = s, preferredAyah = a)
                                    }
                                    navController.navigate(Routes.reader(targetPage, s, a))
                                },
                                onOpenTajweedMushaf = {
                                    viewModel.setTajweedEnabled(true)
                                    dismissStalePausedAudioIfDifferent(settings.lastReadSurah, settings.lastReadAyah)
                                    navController.navigate(
                                        Routes.reader(displayLastPage, settings.lastReadSurah, settings.lastReadAyah),
                                    )
                                },
                                onOpenFullMushaf = {
                                    viewModel.setTajweedEnabled(false)
                                    dismissStalePausedAudioIfDifferent(settings.lastReadSurah, settings.lastReadAyah)
                                    navController.navigate(
                                        Routes.reader(displayLastPage, settings.lastReadSurah, settings.lastReadAyah),
                                    )
                                },
                                onOpenClassicMushaf = {
                                    dismissStalePausedAudioIfDifferent(settings.lastReadSurah, settings.lastReadAyah)
                                    navController.navigate(Routes.classicMushaf(settings.lastReadSurah))
                                },
                                onOpenReciters = {
                                    navController.navigate(Routes.RECITERS)
                                },
                                onOpenKhatma = {
                                    navController.navigate(Routes.KHATMA)
                                },
                                onOpenIndexTab = { tab ->
                                    navController.navigate(Routes.index(tab))
                                },
                                onOpenSavedTab = { tab ->
                                    navController.navigate(Routes.savedAyahs(tab))
                                },
                                onOpenSearch = {
                                    navController.navigate(Routes.SEARCH)
                                },
                                onOpenLearnTajweed = {
                                    navController.navigate(Routes.LEARN_TAJWEED)
                                },
                                onOpenDownloads = {
                                    navController.navigate(Routes.DOWNLOADS)
                                },
                                onOpenSettings = {
                                    navController.navigate(Routes.SETTINGS)
                                },
                            )
                        }

                        composable(
                            route = Routes.READER,
                            arguments = listOf(
                                navArgument("page") { type = NavType.IntType },
                                navArgument("hs") { type = NavType.IntType; defaultValue = -1 },
                                navArgument("ha") { type = NavType.IntType; defaultValue = -1 },
                            ),
                        ) { backStackEntry ->
                            if (isDataReady) {
                                val page = backStackEntry.arguments?.getInt("page") ?: settings.lastReadPage
                                val hs = backStackEntry.arguments?.getInt("hs")?.takeIf { it > 0 }
                                val ha = backStackEntry.arguments?.getInt("ha")?.takeIf { it > 0 }
                                MushafReaderScreen(
                                    initialPage = page,
                                    initialHighlightSurah = hs,
                                    initialHighlightAyah = ha,
                                    viewModel = viewModel,
                                    settings = settings,
                                    playbackState = playbackState,
                                    favoriteIds = favoriteIds,
                                    isKhatmaMode = false,
                                    onBack = { navController.popBackStack() },
                                    onOpenSearch = { navController.navigate(Routes.SEARCH) },
                                    onOpenIndex = { navController.navigate(Routes.index(0)) },
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                    onOpenLearnTajweed = { navController.navigate(Routes.LEARN_TAJWEED) },
                                )
                            } else {
                                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                            }
                        }

                        composable(
                            route = Routes.KHATMA_READER,
                            arguments = listOf(navArgument("page") { type = NavType.IntType }),
                        ) { backStackEntry ->
                            if (isDataReady) {
                                val page = backStackEntry.arguments?.getInt("page") ?: 1
                                MushafReaderScreen(
                                    initialPage = page,
                                    viewModel = viewModel,
                                    settings = settings,
                                    playbackState = playbackState,
                                    favoriteIds = favoriteIds,
                                    isKhatmaMode = true,
                                    onBack = { navController.popBackStack() },
                                    onOpenSearch = { navController.navigate(Routes.SEARCH) },
                                    onOpenIndex = { navController.navigate(Routes.index(0)) },
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                    onOpenLearnTajweed = { navController.navigate(Routes.LEARN_TAJWEED) },
                                )
                            } else {
                                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                            }
                        }

                        composable(
                            route = Routes.CLASSIC_MUSHAF,
                            arguments = listOf(navArgument("surah") { type = NavType.IntType }),
                        ) { backStackEntry ->
                            if (isDataReady) {
                                val surahNum = backStackEntry.arguments?.getInt("surah") ?: settings.lastReadSurah
                                ClassicMushafScreen(
                                    initialSurahNumber = surahNum,
                                    viewModel = viewModel,
                                    settings = settings,
                                    playbackState = playbackState,
                                    favoriteIds = favoriteIds,
                                    onBack = { navController.popBackStack() },
                                    onOpenSearch = { navController.navigate(Routes.SEARCH) },
                                    onOpenIndex = { navController.navigate(Routes.index(0)) },
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                    onOpenLearnTajweed = { navController.navigate(Routes.LEARN_TAJWEED) },
                                )
                            } else {
                                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                            }
                        }

                        composable(Routes.KHATMA) {
                            if (isDataReady) {
                                val metas = remember { viewModel.getKhatmaJuzMetas() }
                                KhatmaScreen(
                                    juzMetas = metas,
                                    progressMap = khatmaProgress,
                                    onOpenPage = { page -> navController.navigate(Routes.khatmaReader(page)) },
                                    onToggleJuzCompleted = { viewModel.toggleKhatmaJuzCompleted(it) },
                                    onResetJuz = { viewModel.resetKhatmaJuz(it) },
                                    onResetAll = { viewModel.resetAllKhatma() },
                                    onBack = { navController.popBackStack() },
                                )
                            } else {
                                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                            }
                        }

                        composable(Routes.RECITERS) {
                            RecitersScreen(
                                reciters = viewModel.getReciters(),
                                selectedReciterId = settings.selectedReciterId,
                                favoriteReciterIds = favoriteReciterIds,
                                reciterSurahBookmarks = reciterSurahBookmarks,
                                lastReciterPlayback = lastReciterPlayback,
                                playerState = reciterSurahState,
                                reciterDownloadRevision = reciterDownloadRevision,
                                countDownloadedSurahsForReciter = { recId ->
                                    viewModel.audioManager.countDownloadedReciterSurahMp3s(recId)
                                },
                                onSelectReciter = { rec ->
                                    viewModel.setSelectedReciter(rec.id)
                                    navController.navigate(Routes.reciterDetail(rec.id))
                                },
                                onToggleFavoriteReciter = { viewModel.toggleFavoriteReciter(it) },
                                onResumeLastRecitation = { last ->
                                    viewModel.resumeLastReciterPlayback(last)
                                },
                                onPlayBookmarkedSurah = { bm ->
                                    val rec = viewModel.quranRepository.getReciter(bm.reciterId)
                                    val style = com.example.qurancore.model.ReciterStyle(
                                        id = bm.styleId,
                                        name = bm.styleName,
                                        server = bm.serverUrl.ifBlank { rec.defaultServer },
                                        availableSurahs = (1..114).toList(),
                                    )
                                    viewModel.audioManager.playReciterSurahMp3(
                                        reciter = rec,
                                        style = style,
                                        surahNumber = bm.surahNumber,
                                        surahName = bm.surahName,
                                    )
                                },
                                onRemoveSurahBookmark = { viewModel.removeReciterSurahBookmark(it) },
                                onOpenFullPlayer = { showGlobalReciterPlayerSheet = true },
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(
                            route = Routes.RECITER_DETAIL,
                            arguments = listOf(navArgument("reciterId") { type = NavType.StringType }),
                        ) { backStackEntry ->
                            val reciterId = backStackEntry.arguments?.getString("reciterId") ?: settings.selectedReciterId
                            val reciter = remember(reciterId) { viewModel.quranRepository.getReciter(reciterId) }
                            ReciterDetailScreen(
                                reciter = reciter,
                                surahs = viewModel.getSurahs(),
                                playerState = reciterSurahState,
                                fullDownloadProgress = fullReciterDownloadProgress,
                                singleSurahDownloadProgress = singleSurahDownloadProgress,
                                reciterDownloadRevision = reciterDownloadRevision,
                                reciterSurahBookmarks = reciterSurahBookmarks,
                                fetchStyles = { viewModel.fetchReciterStyles(it) },
                                isSurahDownloaded = { rid, sid, snum ->
                                    viewModel.audioManager.isReciterSurahMp3Downloaded(rid, sid, snum)
                                },
                                countDownloadedForStyle = { rid, sid ->
                                    viewModel.audioManager.countDownloadedReciterSurahMp3s(rid, sid)
                                },
                                onPlaySurah = { rec, st, surah ->
                                    viewModel.audioManager.playReciterSurahMp3(rec, st, surah.number, surah.name)
                                },
                                onOpenFullPlayer = { showGlobalReciterPlayerSheet = true },
                                onDownloadSingleSurah = { rec, st, surah ->
                                    viewModel.downloadSingleReciterSurah(rec, st, surah)
                                },
                                onCancelSingleSurahDownload = { rid, sid, snum ->
                                    viewModel.cancelSingleReciterSurahDownload(rid, sid, snum)
                                },
                                onDeleteSingleSurah = { rid, sid, snum ->
                                    viewModel.deleteSingleReciterSurah(rid, sid, snum)
                                },
                                onDownloadFullMushaf = { rec, st ->
                                    viewModel.audioManager.downloadFullMushafForReciter(rec, st)
                                },
                                onCancelFullDownload = { viewModel.audioManager.cancelFullReciterDownload() },
                                onToggleSurahBookmark = { rec, st, surah ->
                                    viewModel.toggleReciterSurahBookmark(rec, st, surah)
                                },
                                onShareSurahMp3 = { ctx, rec, st, surah ->
                                    viewModel.shareReciterSurahMp3(ctx, rec, st, surah)
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(
                            route = Routes.INDEX,
                            arguments = listOf(navArgument("tab") { type = NavType.IntType }),
                        ) { backStackEntry ->
                            if (isDataReady) {
                                val tab = backStackEntry.arguments?.getInt("tab") ?: 0
                                IndexScreen(
                                    initialTab = tab,
                                    surahs = viewModel.getSurahs(),
                                    juzList = viewModel.getJuzList(),
                                    hizbList = viewModel.getHizbList(),
                                    resolveFirstAyahOfPage = { targetPage ->
                                        viewModel.getFixedPage(targetPage).lines.firstNotNullOfOrNull { line ->
                                            line.words.firstOrNull { it.surahNumber > 0 && it.ayahNumber > 0 }
                                                ?.let { it.surahNumber to it.ayahNumber }
                                        } ?: viewModel.getPage(targetPage).allAyahs.firstOrNull()?.let {
                                            it.surahNumber to it.ayahNumber
                                        }
                                    },
                                    onNavigateToPage = { targetPage ->
                                        navController.navigate(Routes.reader(targetPage)) {
                                            popUpTo(Routes.HOME) { inclusive = false }
                                        }
                                    },
                                    onNavigateToAyah = { targetPage, sNum, aNum ->
                                        navController.navigate(Routes.reader(targetPage, sNum, aNum)) {
                                            popUpTo(Routes.HOME) { inclusive = false }
                                        }
                                    },
                                    onBack = { navController.popBackStack() },
                                )
                            } else {
                                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                            }
                        }

                        composable(
                            route = Routes.SAVED_AYAHS,
                            arguments = listOf(navArgument("tab") { type = NavType.IntType }),
                        ) { backStackEntry ->
                            if (isDataReady) {
                                val tab = backStackEntry.arguments?.getInt("tab") ?: 0
                                SavedAyahsScreen(
                                    initialTab = tab,
                                    surahs = viewModel.getSurahs(),
                                    favorites = favorites,
                                    bookmarks = bookmarks,
                                    ayahsByKey = viewModel.getAyahsByKeyMap(),
                                    tajweedEngine = viewModel.getTajweedEngine(),
                                    renderConfig = renderConfig,
                                    getFixedPage = viewModel::getFixedPage,
                                    qcfFontManager = viewModel.qcfFontManager,
                                    qcfFontRevision = qcfFontRevision,
                                    settings = settings,
                                    onNavigateToAyah = { targetPage, sNum, aNum ->
                                        navController.navigate(Routes.reader(targetPage, sNum, aNum)) {
                                            popUpTo(Routes.HOME) { inclusive = false }
                                        }
                                    },
                                    onDeleteBookmark = { viewModel.deleteBookmark(it) },
                                    onRemoveFavorite = { fav ->
                                        viewModel.getAyahByGlobalId(fav.globalAyahId)?.let {
                                            viewModel.toggleFavoriteAyah(it)
                                        }
                                    },
                                    onBack = { navController.popBackStack() },
                                )
                            } else {
                                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                            }
                        }

                        composable(Routes.SEARCH) {
                            SearchScreen(
                                query = searchQuery,
                                response = searchResponse,
                                isSearching = isSearching,
                                ayahsByKey = if (isDataReady) viewModel.getAyahsByKeyMap() else emptyMap(),
                                tajweedEngine = if (isDataReady) viewModel.getTajweedEngine() else null,
                                renderConfig = renderConfig,
                                getFixedPage = if (isDataReady) viewModel::getFixedPage else null,
                                qcfFontManager = viewModel.qcfFontManager,
                                qcfFontRevision = qcfFontRevision,
                                onQueryChange = { viewModel.updateSearchQuery(it) },
                                onNavigateToPage = { targetPage ->
                                    navController.navigate(Routes.reader(targetPage)) {
                                        popUpTo(Routes.HOME) { inclusive = false }
                                    }
                                },
                                onNavigateToAyah = { targetPage, sNum, aNum ->
                                    navController.navigate(Routes.reader(targetPage, sNum, aNum)) {
                                        popUpTo(Routes.HOME) { inclusive = false }
                                    }
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(Routes.LEARN_TAJWEED) {
                            if (isDataReady) {
                                TajweedLearnScreen(
                                    rules = viewModel.getTajweedRules(),
                                    tajweedEngine = viewModel.getTajweedEngine(),
                                    renderConfig = renderConfig,
                                    onBack = { navController.popBackStack() },
                                )
                            } else {
                                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                            }
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                rules = viewModel.getTajweedRules(),
                                reciters = viewModel.getReciters(),
                                onThemeChange = { viewModel.setThemeMode(it) },
                                onTajweedToggle = { viewModel.setTajweedEnabled(it) },
                                onOrnamentsToggle = { viewModel.setOrnamentsEnabled(it) },
                                onPageScaleChange = { viewModel.setPageScale(it) },
                                onBrightnessChange = { viewModel.setBrightness(it) },
                                onKeepScreenOnToggle = { viewModel.setKeepScreenOn(it) },
                                onAutoHideToolbarToggle = { viewModel.setAutoHideToolbar(it) },
                                onOrientationChange = { viewModel.setOrientation(it) },
                                onReciterChange = { viewModel.setSelectedReciter(it) },
                                onFamilyToggle = { fam, enabled -> viewModel.toggleTajweedFamily(fam, enabled) },
                                onCustomRuleColorChange = { code, argb -> viewModel.setCustomRuleColor(code, argb) },
                                onResetColors = { viewModel.resetCustomRuleColors() },
                                onResetAll = { viewModel.resetAllSettings() },
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(Routes.DOWNLOADS) {
                            val cachedQcfCount = remember(qcfFontRevision, qcfPackProgress?.downloadedCount) {
                                viewModel.countLocallyCachedQcfPages()
                            }
                            val allSurahs = remember { viewModel.getSurahs() }
                            val allReciters = remember { viewModel.getReciters() }
                            val fullAyahQuranProgress by viewModel.fullAyahQuranProgress.collectAsStateWithLifecycle()
                            val offlineSurahCountsByReciter = remember(
                                downloadedAudio,
                                reciterDownloadRevision,
                            ) {
                                viewModel.buildOfflineSurahCountsMap(allReciters, allSurahs, downloadedAudio)
                            }
                            DownloadsScreen(
                                reciters = allReciters,
                                defaultReciterId = settings.selectedReciterId,
                                surahs = allSurahs,
                                lastReadPage = settings.lastReadPage,
                                downloadedRecords = downloadedAudio,
                                offlineSurahCountsByReciter = offlineSurahCountsByReciter,
                                isFullSurahMp3Offline = { rid, sNum ->
                                    viewModel.audioManager.findAnyOfflineSurahMp3(rid, sNum) != null
                                },
                                downloadProgress = downloadProgress,
                                fullAyahQuranProgress = fullAyahQuranProgress,
                                cachedQcfFontCount = cachedQcfCount,
                                qcfPackProgress = qcfPackProgress,
                                onDownloadAllQcfFonts = { viewModel.downloadAllQcfFonts() },
                                onCancelAllQcfFonts = { viewModel.cancelAllQcfFontsDownload() },
                                onDownloadFullQuranAudio = { recId ->
                                    viewModel.downloadFullQuranAudioForReciter(recId)
                                },
                                onCancelFullQuranAudio = { viewModel.cancelFullQuranAudioDownload() },
                                onDeleteAllReciterAudio = { recId ->
                                    viewModel.deleteAllAudioForReciter(recId)
                                },
                                onDownloadSurah = { reciterId, surahNum ->
                                    viewModel.downloadSurahAudio(reciterId, surahNum)
                                },
                                onCancelDownload = { viewModel.audioManager.cancelDownload() },
                                onDeleteSurah = { reciterId, surahNum ->
                                    viewModel.deleteDownloadedSurah(reciterId, surahNum)
                                },
                                onShareSurahAudio = { surah, reciterId ->
                                    viewModel.shareSurahAudioById(context, reciterId, surah)
                                },
                                onPlaySurah = { surahNum, reciterId ->
                                    viewModel.setSelectedReciter(reciterId)
                                    viewModel.playSurah(surahNum, reciterId)
                                    val startPage = viewModel.getSurah(surahNum)?.startPage ?: 1
                                    navController.navigate(Routes.reader(startPage))
                                },
                                onOpenMushafPage = { targetPage ->
                                    navController.navigate(Routes.reader(targetPage))
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }
                            }
                        }

                        // Persistent Global Mini Audio Player across ALL screens in the app
                        if (reciterSurahState.isActive) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.background)
                                    .navigationBarsPadding(),
                            ) {
                                NoorQuranMiniAudioPlayer(
                                    state = reciterSurahState,
                                    onExpand = { showGlobalReciterPlayerSheet = true },
                                    onTogglePlayPause = { viewModel.audioManager.toggleReciterSurahPlayPause() },
                                    onStop = {
                                        showGlobalReciterPlayerSheet = false
                                        viewModel.audioManager.stopReciterSurahMp3()
                                    },
                                )
                            }
                        }
                    }

                    if (showGlobalReciterPlayerSheet && reciterSurahState.isActive) {
                        val activeKey = reciterSurahState.reciterId?.let {
                            "${it}_${reciterSurahState.styleId}_${reciterSurahState.surahNumber}"
                        }
                        val isActiveBookmarked = remember(reciterSurahBookmarks, activeKey) {
                            activeKey != null && reciterSurahBookmarks.any { it.key == activeKey }
                        }
                        val isActiveDownloaded = remember(
                            reciterSurahState.reciterId,
                            reciterSurahState.styleId,
                            reciterSurahState.surahNumber,
                            reciterDownloadRevision,
                        ) {
                            val rid = reciterSurahState.reciterId ?: return@remember false
                            viewModel.audioManager.isReciterSurahMp3Downloaded(
                                rid,
                                reciterSurahState.styleId,
                                reciterSurahState.surahNumber,
                            )
                        }
                        val activeDlProg = activeKey?.let { singleSurahDownloadProgress[it] }

                        NoorQuranFullAudioPlayerSheet(
                            state = reciterSurahState,
                            isBookmarked = isActiveBookmarked,
                            isDownloaded = isActiveDownloaded,
                            downloadProgress = activeDlProg,
                            onTogglePlayPause = { viewModel.audioManager.toggleReciterSurahPlayPause() },
                            onSeekTo = { viewModel.audioManager.seekReciterSurahTo(it) },
                            onSkipBackward10 = { viewModel.audioManager.skipReciterSurahBy(-10_000L) },
                            onSkipForward10 = { viewModel.audioManager.skipReciterSurahBy(10_000L) },
                            onPrevSurah = { viewModel.audioManager.playPreviousReciterSurah() },
                            onNextSurah = { viewModel.audioManager.playNextReciterSurah() },
                            onCycleSpeed = { viewModel.audioManager.cycleReciterSurahSpeed() },
                            onToggleRepeat = { viewModel.audioManager.toggleReciterSurahRepeat() },
                            onToggleAutoPlayNext = { viewModel.audioManager.toggleReciterSurahAutoPlayNext() },
                            onToggleBookmark = { viewModel.toggleActiveReciterSurahBookmark() },
                            onDownload = { viewModel.downloadActiveReciterSurah() },
                            onCancelDownload = { viewModel.cancelActiveReciterSurahDownload() },
                            onShare = { viewModel.shareActiveReciterSurah(context) },
                            onStopAndClose = {
                                showGlobalReciterPlayerSheet = false
                                viewModel.audioManager.stopReciterSurahMp3()
                            },
                            onDismiss = { showGlobalReciterPlayerSheet = false },
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (reciterSurahState.isActive) 92.dp else 16.dp),
            )

            pendingUpdateInfo?.let { releaseInfo ->
                AppUpdateDialog(
                    releaseInfo = releaseInfo,
                    onDismiss = { pendingUpdateInfo = null },
                    onPostpone = {
                        AppUpdateManager.postponeVersion(context, releaseInfo.tagName)
                        pendingUpdateInfo = null
                    },
                )
            }
        }
    }
}
