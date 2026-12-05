package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlaybackState
import com.example.audio.FullAyahQuranDownloadProgress
import com.example.audio.FullReciterDownloadProgress
import com.example.audio.QuranAudioManager
import com.example.audio.ReciterSurahPlayerState
import com.example.audio.SurahDownloadProgress
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadedAudioEntity
import com.example.data.local.FavoriteAyahEntity
import com.example.data.local.QuranDatabase
import com.example.data.local.UserDataRepository
import com.example.data.preferences.NoorFeaturesRepository
import com.example.data.preferences.ReadingPreferencesRepository
import com.example.data.preferences.ReadingSettings
import com.example.data.preferences.ReadingThemeMode
import com.example.data.preferences.ScreenOrientationPref
import com.example.qurancore.data.QuranRepository
import com.example.qurancore.engine.TajweedEngine
import com.example.qurancore.engine.TajweedRenderConfig
import com.example.qurancore.export.AyahImageRenderer
import com.example.qurancore.fonts.QcfFontManager
import com.example.qurancore.fonts.QcfFontPackProgress
import com.example.qurancore.fonts.QcfPaletteVariant
import com.example.qurancore.model.Ayah
import com.example.qurancore.model.HifzMark
import com.example.qurancore.model.HizbInfo
import com.example.qurancore.model.JuzInfo
import com.example.qurancore.model.JuzKhatmaProgress
import com.example.qurancore.model.KhatmaJuzMeta
import com.example.qurancore.model.LastReciterPlayback
import com.example.qurancore.model.MushafFixedPage
import com.example.qurancore.model.MushafPage
import com.example.qurancore.model.ReciterInfo
import com.example.qurancore.model.ReciterStyle
import com.example.qurancore.model.ReciterSurahBookmark
import com.example.qurancore.model.SearchResponse
import com.example.qurancore.model.Surah
import com.example.qurancore.model.TajweedFamily
import com.example.qurancore.model.TajweedRule
import com.example.qurancore.model.VerseCardShareConfig
import com.example.ui.components.collectMushafAyahTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface QuranInitState {
    data object Loading : QuranInitState
    data object Ready : QuranInitState
    data class Error(val message: String) : QuranInitState
}

/**
 * Central MVVM ViewModel coordinating the standalone QuranRepository, TajweedEngine,
 * Room local user data, DataStore reading settings, and Media3 Audio Manager.
 */
class TajweedQuranViewModel(application: Application) : AndroidViewModel(application) {

    val quranRepository = QuranRepository(application.applicationContext)
    val qcfFontManager = QcfFontManager(application.applicationContext)
    private val database = QuranDatabase.getInstance(application.applicationContext)
    private val userDataRepository = UserDataRepository(database.userDataDao())
    private val prefsRepository = ReadingPreferencesRepository(application.applicationContext)
    val noorFeaturesRepository = NoorFeaturesRepository(application.applicationContext)
    val audioManager = QuranAudioManager(
        context = application.applicationContext,
        quranRepository = quranRepository,
        userDataRepository = userDataRepository,
    )

    private val _metadataReady = MutableStateFlow(false)
    val metadataReady: StateFlow<Boolean> = _metadataReady.asStateFlow()

    private val _initState = MutableStateFlow<QuranInitState>(QuranInitState.Loading)
    val initState: StateFlow<QuranInitState> = _initState.asStateFlow()

    val settings: StateFlow<ReadingSettings> = prefsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReadingSettings(),
    )

    val bookmarks: StateFlow<List<BookmarkEntity>> = userDataRepository.bookmarks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val favorites: StateFlow<List<FavoriteAyahEntity>> = userDataRepository.favorites.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val downloadedAudio: StateFlow<List<DownloadedAudioEntity>> = userDataRepository.downloadedAudio.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val hifzMarks: StateFlow<List<HifzMark>> = noorFeaturesRepository.hifzMarksFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val khatmaProgress: StateFlow<Map<Int, JuzKhatmaProgress>> = noorFeaturesRepository.khatmaProgressFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyMap(),
    )

    val favoriteReciterIds: StateFlow<Set<String>> = noorFeaturesRepository.favoriteReciterIdsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptySet(),
    )

    val reciterSurahBookmarks: StateFlow<List<ReciterSurahBookmark>> = noorFeaturesRepository.reciterSurahBookmarksFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val lastReciterPlayback: StateFlow<LastReciterPlayback?> = noorFeaturesRepository.lastReciterPlaybackFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    val playbackState: StateFlow<AudioPlaybackState> = audioManager.playbackState
    val downloadProgress: StateFlow<SurahDownloadProgress?> = audioManager.downloadProgress
    val reciterSurahState: StateFlow<ReciterSurahPlayerState> = audioManager.reciterSurahState
    val fullReciterDownloadProgress: StateFlow<FullReciterDownloadProgress?> = audioManager.fullReciterDownloadProgress
    val fullAyahQuranProgress: StateFlow<FullAyahQuranDownloadProgress?> = audioManager.fullAyahQuranProgress
    val singleSurahDownloadProgress: StateFlow<Map<String, Float>> = audioManager.singleSurahDownloadProgress
    val reciterDownloadRevision: StateFlow<Int> = audioManager.reciterDownloadRevision
    val qcfFontRevision: StateFlow<Int> = qcfFontManager.fontRevision
    val qcfPackProgress: StateFlow<QcfFontPackProgress?> = qcfFontManager.packProgress

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResponse = MutableStateFlow(SearchResponse(query = ""))
    val searchResponse: StateFlow<SearchResponse> = _searchResponse.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    private var searchJob: Job? = null

    init {
        audioManager.onLastReciterPlaybackUpdated = { last ->
            viewModelScope.launch {
                noorFeaturesRepository.saveLastReciterPlayback(last)
            }
        }
        viewModelScope.launch {
            runCatching {
                quranRepository.ensureMetadataLoaded()
                _metadataReady.value = true
                quranRepository.ensureInitialized()
                audioManager.initializeSession()
                // Warm-preload bundled QCF V4 fonts for instant zero-flicker Page 1, 2, 3, and 50 display
                listOf(1, 2, 3, 50).forEach { p ->
                    qcfFontManager.loadQcfTypeface(p, QcfPaletteVariant.PAPER_TAJWEED, allowNetworkDownload = false)
                }
            }.onSuccess {
                _initState.value = QuranInitState.Ready
            }.onFailure { err ->
                _initState.value = QuranInitState.Error(
                    err.localizedMessage ?: "تعذر تحميل بيانات المصحف الشريف."
                )
            }
        }
    }

    fun getSurahs(): List<Surah> = quranRepository.getSurahs()
    fun getSurahsMap(): Map<Int, Surah> = quranRepository.getSurahsMap()
    fun getAyahsByKeyMap(): Map<Pair<Int, Int>, Ayah> = quranRepository.getAyahsByKeyMap()
    fun getSurah(number: Int): Surah? = quranRepository.getSurah(number)
    fun getJuzList(): List<JuzInfo> = quranRepository.getJuzList()
    fun getHizbList(): List<HizbInfo> = quranRepository.getHizbList()
    fun getReciters(): List<ReciterInfo> = quranRepository.getReciters()
    fun getTajweedRules(): List<TajweedRule> = quranRepository.getTajweedRules()
    fun getTajweedEngine(): TajweedEngine = quranRepository.getTajweedEngine()
    fun getPage(pageNumber: Int): MushafPage = quranRepository.getPage(pageNumber)
    fun getFixedPage(pageNumber: Int): MushafFixedPage = quranRepository.getFixedPage(pageNumber)
    fun getAyah(surah: Int, ayah: Int): Ayah? = quranRepository.getAyah(surah, ayah)
    fun getAyahByGlobalId(id: Int): Ayah? = quranRepository.getAyahByGlobalId(id)
    fun countLocallyCachedQcfPages(): Int = qcfFontManager.countLocallyAvailableQcfPages()

    fun downloadAllQcfFonts() {
        viewModelScope.launch {
            qcfFontManager.downloadAllQcfFonts()
            val p = qcfFontManager.packProgress.value
            if (p != null && !p.inProgress && p.error == null) {
                showToast("اكتمل تحميل خطوط QCF V4 لجميع الصفحات (٦٠٤ صفحة)")
            }
        }
    }

    fun cancelAllQcfFontsDownload() {
        qcfFontManager.cancelQcfFontDownload()
        showToast("تم إلغاء تحميل صفحات المصحف")
    }

    fun preloadAdjacent(page: Int) {
        viewModelScope.launch {
            quranRepository.preloadAdjacentPages(page)
        }
    }

    fun saveLastRead(page: Int) {
        viewModelScope.launch {
            if (_initState.value !is QuranInitState.Ready) return@launch
            val clamped = page.coerceIn(1, QuranRepository.TOTAL_PAGES)
            // Never overwrite an already-saved exact Ayah on the same page
            if (clamped == settings.value.lastReadPage) return@launch
            val pageData = quranRepository.getPage(clamped)
            val first = pageData.allAyahs.firstOrNull()
            val surahNum = first?.surahNumber ?: 1
            val ayahNum = first?.ayahNumber ?: 1
            prefsRepository.saveLastRead(
                page = clamped,
                surah = surahNum,
                ayah = ayahNum,
            )
        }
    }

    fun saveLastReadAyah(ayah: Ayah) {
        viewModelScope.launch {
            if (_initState.value !is QuranInitState.Ready) return@launch
            val cur = settings.value
            if (cur.lastReadPage == ayah.page &&
                cur.lastReadSurah == ayah.surahNumber &&
                cur.lastReadAyah == ayah.ayahNumber
            ) {
                return@launch
            }
            prefsRepository.saveLastRead(
                page = ayah.page,
                surah = ayah.surahNumber,
                ayah = ayah.ayahNumber,
            )
        }
    }

    /**
     * Updates Khatma reading progress ONLY when reading inside the dedicated Khatma session.
     * Completely isolated from general Mushaf browsing, Index, Search, and Classic Mushaf.
     */
    fun saveKhatmaProgress(page: Int) {
        viewModelScope.launch {
            if (_initState.value !is QuranInitState.Ready) return@launch
            val pageData = quranRepository.getPage(page)
            val first = pageData.allAyahs.firstOrNull()
            val surahNum = first?.surahNumber ?: 1
            val ayahNum = first?.ayahNumber ?: 1
            val juzNum = first?.juz ?: pageData.juzNumber
            val surahName = quranRepository.getSurah(surahNum)?.name ?: pageData.primarySurah.name
            noorFeaturesRepository.updateKhatmaLocation(
                juzNumber = juzNum,
                pageNumber = page,
                surahId = surahNum,
                surahName = surahName,
                ayahNumber = ayahNum,
                allMetas = getKhatmaJuzMetas(),
            )
        }
    }

    fun getKhatmaJuzMetas(): List<KhatmaJuzMeta> =
        KhatmaJuzMeta.buildAllFromJuzList(quranRepository.getJuzList())

    fun getAyahsOfSurah(surahNumber: Int): List<Ayah> =
        quranRepository.getAyahsOfSurah(surahNumber)

    fun toggleHifzMark(ayah: Ayah) = viewModelScope.launch {
        val surahName = quranRepository.getSurah(ayah.surahNumber)?.name.orEmpty()
        val added = noorFeaturesRepository.toggleHifzMark(
            HifzMark(
                surahNumber = ayah.surahNumber,
                surahName = surahName,
                ayahNumber = ayah.ayahNumber,
                pageNumber = ayah.page,
                ayahText = ayah.uthmaniText,
                createdAtMs = System.currentTimeMillis(),
            )
        )
        showToast(
            if (added) "تم حفظ الآية في علامات الحفظ"
            else "تمت إزالة الآية من علامات الحفظ"
        )
    }

    fun removeHifzMark(surahNumber: Int, ayahNumber: Int) = viewModelScope.launch {
        noorFeaturesRepository.removeHifzMark(surahNumber, ayahNumber)
        showToast("تم حذف علامة الحفظ")
    }

    fun toggleKhatmaJuzCompleted(meta: KhatmaJuzMeta) = viewModelScope.launch {
        noorFeaturesRepository.toggleJuzCompleted(meta)
    }

    fun resetKhatmaJuz(juzNumber: Int) = viewModelScope.launch {
        noorFeaturesRepository.resetJuzProgress(juzNumber)
        showToast("تمت إعادة ضبط تقدم الجزء")
    }

    fun resetAllKhatma() = viewModelScope.launch {
        noorFeaturesRepository.resetAllKhatma()
        showToast("تم بدء ختمة قرآنية جديدة")
    }

    fun toggleFavoriteReciter(reciter: ReciterInfo) = viewModelScope.launch {
        val added = noorFeaturesRepository.toggleFavoriteReciter(reciter.id)
        showToast(if (added) "تمت إضافة ${reciter.arabicName} للمفضلة" else "تمت إزالة القارئ من المفضلة")
    }

    fun toggleReciterSurahBookmark(
        reciter: ReciterInfo,
        style: ReciterStyle,
        surah: Surah,
    ) = viewModelScope.launch {
        val added = noorFeaturesRepository.toggleReciterSurahBookmark(
            ReciterSurahBookmark(
                reciterId = reciter.id,
                reciterName = reciter.arabicName,
                styleId = style.id,
                styleName = style.displayName,
                serverUrl = style.server,
                surahNumber = surah.number,
                surahName = surah.name,
                createdAtMs = System.currentTimeMillis(),
            )
        )
        showToast(if (added) "تم حفظ السورة في علامات القراء" else "تمت إزالة السورة من علامات القراء")
    }

    fun removeReciterSurahBookmark(key: String) = viewModelScope.launch {
        noorFeaturesRepository.removeReciterSurahBookmark(key)
    }

    suspend fun fetchReciterStyles(reciter: ReciterInfo): List<ReciterStyle> =
        noorFeaturesRepository.fetchReciterStyles(reciter)

    fun resumeLastReciterPlayback(last: LastReciterPlayback) {
        val reciter = quranRepository.getReciter(last.reciterId)
        val style = ReciterStyle(
            id = last.styleId,
            name = last.styleName,
            server = last.serverUrl.ifBlank { reciter.defaultServer },
            availableSurahs = (1..114).toList(),
        )
        val startPos = if (last.durationMs > 0L && last.positionMs >= last.durationMs - 2_000L) {
            0L
        } else {
            last.positionMs
        }
        audioManager.playReciterSurahMp3(
            reciter = reciter,
            style = style,
            surahNumber = last.surahNumber,
            surahName = last.surahName,
            startPositionMs = startPos,
        )
    }

    fun toggleActiveReciterSurahBookmark() {
        val st = reciterSurahState.value
        val recId = st.reciterId ?: return
        val reciter = quranRepository.getReciter(recId)
        val surah = quranRepository.getSurah(st.surahNumber) ?: return
        val style = ReciterStyle(
            id = st.styleId,
            name = st.styleName,
            server = st.serverUrl.ifBlank { reciter.defaultServer },
            availableSurahs = st.availableSurahs,
        )
        toggleReciterSurahBookmark(reciter, style, surah)
    }

    fun downloadActiveReciterSurah() {
        val st = reciterSurahState.value
        val recId = st.reciterId ?: return
        val reciter = quranRepository.getReciter(recId)
        val surah = quranRepository.getSurah(st.surahNumber) ?: return
        val style = ReciterStyle(
            id = st.styleId,
            name = st.styleName,
            server = st.serverUrl.ifBlank { reciter.defaultServer },
            availableSurahs = st.availableSurahs,
        )
        downloadSingleReciterSurah(reciter, style, surah)
    }

    fun cancelActiveReciterSurahDownload() {
        val st = reciterSurahState.value
        val recId = st.reciterId ?: return
        audioManager.cancelSingleReciterSurahDownload(recId, st.styleId, st.surahNumber)
        showToast("تم إلغاء التنزيل")
    }

    fun shareActiveReciterSurah(context: Context) {
        val st = reciterSurahState.value
        val recId = st.reciterId ?: return
        val reciter = quranRepository.getReciter(recId)
        val surah = quranRepository.getSurah(st.surahNumber) ?: return
        val style = ReciterStyle(
            id = st.styleId,
            name = st.styleName,
            server = st.serverUrl.ifBlank { reciter.defaultServer },
            availableSurahs = st.availableSurahs,
        )
        shareReciterSurahMp3(context, reciter, style, surah)
    }

    // --- Settings Actions ---

    fun setThemeMode(mode: ReadingThemeMode) = viewModelScope.launch {
        prefsRepository.setThemeMode(mode)
    }

    fun cycleThemeMode() {
        val all = ReadingThemeMode.entries
        val next = all[(all.indexOf(settings.value.themeMode) + 1) % all.size]
        setThemeMode(next)
    }

    fun setTajweedEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setTajweedEnabled(enabled)
    }

    fun setOrnamentsEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setOrnamentsEnabled(enabled)
    }

    fun setPageScale(scale: Float) = viewModelScope.launch {
        prefsRepository.setPageScale(scale)
    }

    fun setBrightness(brightness: Float) = viewModelScope.launch {
        prefsRepository.setBrightness(brightness)
    }

    fun setKeepScreenOn(keepOn: Boolean) = viewModelScope.launch {
        prefsRepository.setKeepScreenOn(keepOn)
    }

    fun setAutoHideToolbar(autoHide: Boolean) = viewModelScope.launch {
        prefsRepository.setAutoHideToolbar(autoHide)
    }

    fun setOrientation(orientation: ScreenOrientationPref) = viewModelScope.launch {
        prefsRepository.setOrientation(orientation)
    }

    fun setSelectedReciter(reciterId: String) = viewModelScope.launch {
        prefsRepository.setSelectedReciter(reciterId)
    }

    fun switchActiveReciter(reciter: ReciterInfo) = viewModelScope.launch {
        prefsRepository.setSelectedReciter(reciter.id)
        val currentState = playbackState.value
        val activeAyah = currentState.currentAyah
        if (currentState.isActive && activeAyah != null) {
            audioManager.playAyah(
                ayah = activeAyah,
                reciter = reciter,
                repeatAyahOnly = currentState.repeatMode == com.example.audio.RepeatModeState.REPEAT_AYAH,
            )
        }
        showToast("تم اختيار القارئ: ${reciter.arabicName}")
    }

    fun setCustomRuleColor(ruleCode: String, argb: Long) = viewModelScope.launch {
        prefsRepository.setCustomRuleColor(ruleCode, argb)
    }

    fun resetCustomRuleColors() = viewModelScope.launch {
        prefsRepository.resetCustomRuleColors()
        showToast("تمت استعادة ألوان التجويد الافتراضية")
    }

    fun toggleTajweedFamily(family: TajweedFamily, enabled: Boolean) = viewModelScope.launch {
        prefsRepository.toggleTajweedFamily(family, enabled)
    }

    fun resetAllSettings() = viewModelScope.launch {
        prefsRepository.resetAllDefaults()
        showToast("تمت استعادة الإعدادات الافتراضية")
    }

    // --- Bookmarks & Favorites ---

    fun savePageBookmark(pageNumber: Int) = viewModelScope.launch {
        val page = quranRepository.getPage(pageNumber)
        val firstAyah = page.allAyahs.firstOrNull() ?: return@launch
        userDataRepository.saveBookmark(
            page = pageNumber,
            surah = firstAyah.surahNumber,
            ayah = firstAyah.ayahNumber,
            surahName = page.primarySurah.name,
            label = "صفحة ${TajweedEngine.toArabicDigits(pageNumber)} • ${page.primarySurah.name}",
        )
        showToast("تم حفظ العلامة المرجعية للصفحة ${TajweedEngine.toArabicDigits(pageNumber)}")
    }

    fun saveAyahBookmark(ayah: Ayah) = viewModelScope.launch {
        val existing = bookmarks.value.firstOrNull {
            it.surah == ayah.surahNumber && it.ayah == ayah.ayahNumber
        }
        if (existing != null) {
            userDataRepository.deleteBookmark(existing.id)
            showToast("تمت إزالة العلامة المرجعية من الآية")
        } else {
            val surahName = quranRepository.getSurah(ayah.surahNumber)?.name.orEmpty()
            userDataRepository.saveBookmark(
                page = ayah.page,
                surah = ayah.surahNumber,
                ayah = ayah.ayahNumber,
                surahName = surahName,
                label = "$surahName • آية ${TajweedEngine.toArabicDigits(ayah.ayahNumber)}",
            )
            showToast("تم تمييز الآية وحفظها كعلامة مرجعية")
        }
    }

    fun deleteBookmark(id: Long) = viewModelScope.launch {
        userDataRepository.deleteBookmark(id)
    }

    fun toggleFavoriteAyah(ayah: Ayah) = viewModelScope.launch {
        val isFav = favorites.value.any { it.globalAyahId == ayah.globalId }
        val surahName = quranRepository.getSurah(ayah.surahNumber)?.name.orEmpty()
        userDataRepository.toggleFavorite(
            globalAyahId = ayah.globalId,
            surah = ayah.surahNumber,
            ayah = ayah.ayahNumber,
            page = ayah.page,
            surahName = surahName,
            excerpt = ayah.uthmaniText,
            currentlyFavorite = isFav,
        )
        showToast(if (isFav) "تمت الإزالة من المفضلة" else "تمت الإضافة إلى المفضلة")
    }

    // --- Search ---

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchResponse.value = SearchResponse(query = "")
            _isSearching.value = false
            return
        }
        searchJob = viewModelScope.launch {
            _isSearching.value = true
            delay(140)
            val result = quranRepository.search(query)
            _searchResponse.value = result
            _isSearching.value = false
        }
    }

    // --- Ayah Copy & Share (Exact Uthmani text & Canvas-rendered PNG card) ---

    fun copyAyahText(ayah: Ayah) {
        val ctx = getApplication<Application>()
        val surahName = quranRepository.getSurah(ayah.surahNumber)?.name.orEmpty()
        val formatted = "${ayah.uthmaniText} ﴿${TajweedEngine.toArabicDigits(ayah.ayahNumber)}﴾ [$surahName]"
        val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Quran Ayah", formatted))
        showToast("تم نسخ الآية الكريمة بالرسم العثماني")
    }

    fun shareAyahAsText(context: Context, ayah: Ayah) {
        val surahName = quranRepository.getSurah(ayah.surahNumber)?.name.orEmpty()
        val payload = "${ayah.uthmaniText}\n﴿ $surahName : ${TajweedEngine.toArabicDigits(ayah.ayahNumber)} ﴾\nصوت القرءان"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, payload)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة الآية الكريمة"))
    }

    fun shareAyahAsImage(context: Context, ayah: Ayah, renderConfig: TajweedRenderConfig) {
        viewModelScope.launch {
            val surah = quranRepository.getSurah(ayah.surahNumber) ?: return@launch
            val uri = withContext(Dispatchers.IO) {
                AyahImageRenderer.renderAndSaveShareUri(
                    context = context,
                    ayah = ayah,
                    surah = surah,
                    tajweedEngine = quranRepository.getTajweedEngine(),
                    config = renderConfig.copy(enabled = false, isDarkSurface = false),
                )
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة الآية كصورة"))
        }
    }

    fun shareAyahAsLuxuryImage(
        context: Context,
        ayah: Ayah,
        renderConfig: TajweedRenderConfig,
        shareConfig: VerseCardShareConfig,
    ) {
        viewModelScope.launch {
            val surah = quranRepository.getSurah(ayah.surahNumber) ?: return@launch
            val uri = withContext(Dispatchers.IO) {
                val tokens = collectMushafAyahTokens(
                    surahNumber = ayah.surahNumber,
                    ayahNumber = ayah.ayahNumber,
                    startPage = ayah.page,
                    getFixedPage = quranRepository::getFixedPage,
                )
                val variant = when {
                    shareConfig.showTajweedColors && shareConfig.theme.isDark -> QcfPaletteVariant.DARK_TAJWEED
                    shareConfig.showTajweedColors && !shareConfig.theme.isDark -> QcfPaletteVariant.PAPER_TAJWEED
                    !shareConfig.showTajweedColors && shareConfig.theme.isDark -> QcfPaletteVariant.DARK_CLASSIC
                    else -> QcfPaletteVariant.PAPER_CLASSIC
                }
                val pages = tokens.map { it.pageNumber }.distinct()
                val typefacesByPage = pages.associateWith { p ->
                    qcfFontManager.loadQcfTypeface(
                        page = p,
                        palette = variant,
                        allowNetworkDownload = true,
                    )
                }
                AyahImageRenderer.renderLuxuryCardAndSaveShareUri(
                    context = context,
                    ayah = ayah,
                    surah = surah,
                    tajweedEngine = quranRepository.getTajweedEngine(),
                    tajweedConfig = renderConfig,
                    shareConfig = shareConfig,
                    mushafTokens = tokens,
                    typefacesByPage = typefacesByPage,
                    ayahsByKey = quranRepository.getAyahsByKeyMap(),
                )
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "${surah.name} • الآية ${TajweedEngine.toArabicDigits(ayah.ayahNumber)}",
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة بطاقة الآية كصورة"))
        }
    }

    fun shareAyahAsAudio(context: Context, ayah: Ayah) {
        viewModelScope.launch {
            val surah = quranRepository.getSurah(ayah.surahNumber) ?: return@launch
            val reciter = quranRepository.getReciter(settings.value.selectedReciterId)
            showToast("جارٍ تجهيز ملف التلاوة الصوتية للآية بصوت ${reciter.arabicName}...")
            val res = audioManager.prepareAyahAudioShareUri(ayah, reciter)
            res.onSuccess { uri ->
                val caption = "تلاوة ${surah.name} — الآية ${TajweedEngine.toArabicDigits(ayah.ayahNumber)} بصوت ${reciter.arabicName}\n﴿ ${ayah.uthmaniText} ﴾"
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "audio/mpeg"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, caption)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "مشاركة الآية كصوت"))
            }.onFailure {
                showToast("تعذر تحميل ملف الصوت للمشاركة. تحقق من الاتصال بالإنترنت.")
            }
        }
    }

    fun shareReciterSurahMp3(context: Context, reciter: ReciterInfo, style: ReciterStyle, surah: Surah) {
        viewModelScope.launch {
            showToast("جارٍ تجهيز ملف ${surah.name} الصوتي للمشاركة...")
            val res = audioManager.prepareSurahAudioShareUri(reciter, style, surah.number)
            res.onSuccess { uri ->
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "audio/mpeg"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, "${surah.name} بصوت ${reciter.arabicName} (${style.displayName})")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "مشاركة التلاوة كملف صوتي"))
            }.onFailure {
                showToast("تعذر تحميل ملف السورة للمشاركة.")
            }
        }
    }

    fun downloadSingleReciterSurah(reciter: ReciterInfo, style: ReciterStyle, surah: Surah) {
        audioManager.startSingleReciterSurahDownload(
            reciter = reciter,
            style = style,
            surahNumber = surah.number,
        ) { ok, wasCancelled ->
            when {
                wasCancelled -> showToast("تم إلغاء تنزيل ${surah.name}")
                ok -> showToast("تم تنزيل ${surah.name} للاستماع دون إنترنت")
                else -> showToast("تعذر تنزيل ${surah.name} — تحقق من الاتصال بالإنترنت")
            }
        }
    }

    fun cancelSingleReciterSurahDownload(reciterId: String, styleId: Int, surahNumber: Int) {
        audioManager.cancelSingleReciterSurahDownload(reciterId, styleId, surahNumber)
        showToast("تم إلغاء التنزيل")
    }

    fun shareSurahAudioById(context: Context, reciterId: String, surah: Surah) {
        viewModelScope.launch {
            val reciter = quranRepository.getReciter(reciterId)
            showToast("جارٍ تجهيز ملف ${surah.name} الصوتي للمشاركة...")
            val res = audioManager.prepareDownloadedSurahShareUri(reciter, surah.number)
            res.onSuccess { uri ->
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "audio/mpeg"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, "${surah.name} بصوت ${reciter.arabicName}\nصوت القرءان")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "مشاركة التلاوة كملف صوتي"))
            }.onFailure {
                showToast("تعذر تحميل ملف السورة للمشاركة — تحقق من الاتصال بالإنترنت.")
            }
        }
    }

    fun deleteSingleReciterSurah(reciterId: String, styleId: Int, surahNumber: Int) {
        viewModelScope.launch {
            audioManager.deleteReciterSurahMp3(reciterId, styleId, surahNumber)
            showToast("تم حذف ملف السورة المحمل")
        }
    }

    // --- Audio Recitation & Offline Downloads ---

    fun playAyah(ayah: Ayah, repeatOnly: Boolean = false) {
        val reciter = quranRepository.getReciter(settings.value.selectedReciterId)
        audioManager.playAyah(ayah, reciter, repeatAyahOnly = repeatOnly)
    }

    fun playPage(
        pageNumber: Int,
        preferredSurah: Int? = null,
        preferredAyah: Int? = null,
    ) {
        val reciter = quranRepository.getReciter(settings.value.selectedReciterId)
        if (preferredSurah != null && preferredAyah != null) {
            val target = quranRepository.getPage(pageNumber).allAyahs.firstOrNull {
                it.surahNumber == preferredSurah && it.ayahNumber == preferredAyah
            }
            if (target != null) {
                audioManager.playAyah(target, reciter, repeatAyahOnly = false)
                return
            }
        }
        audioManager.playPage(pageNumber, reciter)
    }

    fun playSurah(surahNumber: Int, reciterId: String? = null) {
        val reciter = quranRepository.getReciter(reciterId ?: settings.value.selectedReciterId)
        audioManager.playSurah(surahNumber, reciter)
    }

    fun downloadSurahAudio(reciterId: String, surahNumber: Int) {
        val reciter = quranRepository.getReciter(reciterId)
        audioManager.downloadSurah(reciter, surahNumber)
    }

    fun downloadFullQuranAudioForReciter(reciterId: String) {
        val reciter = quranRepository.getReciter(reciterId)
        audioManager.downloadFullQuranAyahs(reciter)
    }

    fun cancelFullQuranAudioDownload() {
        audioManager.cancelFullQuranAyahDownload()
        showToast("تم إلغاء تحميل القرآن الكريم لهذا القارئ")
    }

    fun deleteDownloadedSurah(reciterId: String, surahNumber: Int) = viewModelScope.launch {
        audioManager.deleteDownloadedSurah(reciterId, surahNumber)
        showToast("تم حذف ملفات التلاوة المحملة")
    }

    fun deleteAllAudioForReciter(reciterId: String) = viewModelScope.launch {
        audioManager.deleteAllAudioForReciter(reciterId)
        showToast("تم حذف جميع التلاوات المحملة لهذا القارئ")
    }

    fun buildOfflineSurahCountsMap(
        reciters: List<ReciterInfo>,
        surahs: List<Surah>,
        records: List<DownloadedAudioEntity>,
    ): Map<String, Int> {
        val ayahCountsByReciterSurah = records.groupBy { it.reciterId }
            .mapValues { (_, list) -> list.groupBy { it.surah }.mapValues { (_, items) -> items.size } }
        return reciters.associate { rec ->
            val surahMap = ayahCountsByReciterSurah[rec.id].orEmpty()
            var count = 0
            for (s in surahs) {
                val ayahsDone = (surahMap[s.number] ?: 0) >= s.ayahCount
                val mp3Done = audioManager.findAnyOfflineSurahMp3(rec.id, s.number) != null
                if (ayahsDone || mp3Done) count++
            }
            rec.id to count
        }
    }

    fun showToast(message: String) {
        _statusToast.value = message
    }

    fun clearToast() {
        _statusToast.value = null
    }

    override fun onCleared() {
        audioManager.release()
        super.onCleared()
    }
}
