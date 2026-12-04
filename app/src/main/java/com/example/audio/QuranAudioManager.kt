package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.DownloadedAudioEntity
import com.example.data.local.UserDataRepository
import com.example.qurancore.data.QuranRepository
import com.example.qurancore.model.Ayah
import com.example.qurancore.model.LastReciterPlayback
import com.example.qurancore.model.ReciterInfo
import com.example.qurancore.model.ReciterStyle
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class RepeatModeState(val arabicLabel: String) {
    OFF("تلاوة متواصلة"),
    REPEAT_AYAH("تكرار الآية"),
    REPEAT_SURAH("تكرار السورة"),
}

data class AudioPlaybackState(
    val isActive: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentAyah: Ayah? = null,
    val currentSurahName: String = "",
    val reciter: ReciterInfo? = null,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val playbackSpeed: Float = 1.0f,
    val playingFromOfflineFile: Boolean = false,
    val errorMessage: String? = null,
)

data class SurahDownloadProgress(
    val reciterId: String,
    val surahNumber: Int,
    val downloadedAyahs: Int,
    val totalAyahs: Int,
    val inProgress: Boolean,
    val error: String? = null,
)

data class ReciterSurahPlayerState(
    val isActive: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val reciterId: String? = null,
    val reciterName: String = "",
    val styleId: Int = 1,
    val styleName: String = "",
    val serverUrl: String = "",
    val surahNumber: Int = 0,
    val surahName: String = "",
    val isOffline: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val repeatSurah: Boolean = false,
    val autoPlayNext: Boolean = true,
    val availableSurahs: List<Int> = (1..114).toList(),
    val errorMessage: String? = null,
)

data class FullReciterDownloadProgress(
    val reciterId: String,
    val styleId: Int,
    val currentSurahNumber: Int,
    val downloadedCount: Int,
    val totalSurahs: Int,
    val inProgress: Boolean,
    val error: String? = null,
)

data class FullAyahQuranDownloadProgress(
    val reciterId: String,
    val currentSurahNumber: Int,
    val completedSurahs: Int,
    val totalSurahs: Int,
    val currentAyahDownloaded: Int,
    val currentSurahTotalAyahs: Int,
    val inProgress: Boolean,
    val error: String? = null,
)

/**
 * Full-featured Media3 Continuous Synchronized Audio Recitation & Offline Download Engine.
 * - Queues the full Surah playlist into ExoPlayer for gapless continuous ayah-by-ayah playback
 *   with automatic pre-buffering and real-time `onMediaItemTransition` synchronization.
 * - Automatically advances seamlessly into the next Surah (1..114) in continuous mode (`OFF`)
 *   so recitation never stops unexpectedly at Surah boundaries.
 * - Resolves offline downloaded MP3 files first; streams online only if not downloaded.
 * - Supports ayah highlighting, ayah/surah repeat, playback speed 0.75x..1.5x,
 *   download manager with progress, storage accounting, and file deletion.
 */
class QuranAudioManager(
    private val context: Context,
    private val quranRepository: QuranRepository,
    private val userDataRepository: UserDataRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val _playbackState = MutableStateFlow(AudioPlaybackState())
    val playbackState: StateFlow<AudioPlaybackState> = _playbackState.asStateFlow()

    private val _downloadProgress = MutableStateFlow<SurahDownloadProgress?>(null)
    val downloadProgress: StateFlow<SurahDownloadProgress?> = _downloadProgress.asStateFlow()

    private val _reciterSurahState = MutableStateFlow(ReciterSurahPlayerState())
    val reciterSurahState: StateFlow<ReciterSurahPlayerState> = _reciterSurahState.asStateFlow()

    private val _fullReciterDownloadProgress = MutableStateFlow<FullReciterDownloadProgress?>(null)
    val fullReciterDownloadProgress: StateFlow<FullReciterDownloadProgress?> = _fullReciterDownloadProgress.asStateFlow()

    private val _fullAyahQuranProgress = MutableStateFlow<FullAyahQuranDownloadProgress?>(null)
    val fullAyahQuranProgress: StateFlow<FullAyahQuranDownloadProgress?> = _fullAyahQuranProgress.asStateFlow()

    private val _reciterDownloadRevision = MutableStateFlow(0)
    val reciterDownloadRevision: StateFlow<Int> = _reciterDownloadRevision.asStateFlow()

    /** Real-time per-surah download progress map: key = "${reciterId}_${styleId}_${surahNumber}" -> 0f..1f (-1f indeterminate). */
    private val _singleSurahDownloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val singleSurahDownloadProgress: StateFlow<Map<String, Float>> = _singleSurahDownloadProgress.asStateFlow()

    private val activeSingleDownloadCalls = ConcurrentHashMap<String, Call>()
    private val activeSingleDownloadJobs = ConcurrentHashMap<String, Job>()
    private val cancelledSingleDownloadKeys = ConcurrentHashMap.newKeySet<String>()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var activePlayer: Player? = null
    private var localFallbackPlayer: ExoPlayer? = null

    private var currentQueue: List<Ayah> = emptyList()
    private var currentQueueIndex: Int = 0
    private var currentReciter: ReciterInfo? = null
    private var currentReciterStyle: ReciterStyle? = null
    private var reciterSurahRetriedFallback: Boolean = false
    private var ayahRetriedSurahFallback: Boolean = false
    private var pendingReciterSeekMs: Long = 0L
    private var pendingAyahSeekFraction: Float? = null
    private var downloadJob: Job? = null
    private var fullReciterDownloadJob: Job? = null
    private var fullAyahQuranJob: Job? = null
    private var loadQueueJob: Job? = null
    private var reciterPositionJob: Job? = null
    @Volatile
    private var isLoadingPlaylist: Boolean = false
    private var playGeneration: Long = 0L

    /** Callback invoked periodically & on key playback events to persist LastReciterPlayback ("آخر تلاوة"). */
    var onLastReciterPlaybackUpdated: ((LastReciterPlayback) -> Unit)? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _playbackState.update { it.copy(isPlaying = isPlaying) }
            val curRec = _reciterSurahState.value
            if (curRec.isActive) {
                val player = activePlayer
                val pos = player?.currentPosition?.coerceAtLeast(0L) ?: curRec.positionMs
                val dur = player?.duration?.takeIf { it > 0L } ?: curRec.durationMs
                _reciterSurahState.update {
                    it.copy(isPlaying = isPlaying, positionMs = pos, durationMs = dur)
                }
                persistCurrentReciterProgress(pos, dur)
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (isLoadingPlaylist) return
            if (!_playbackState.value.isActive || currentQueue.isEmpty()) return
            val player = activePlayer ?: return
            val mediaId = mediaItem?.mediaId.orEmpty()
            if (mediaId.startsWith("offline_full_") || mediaId.startsWith("ayah_surah_fallback_")) {
                return
            }
            val idx = player.currentMediaItemIndex
            val ayah = currentQueue.getOrNull(idx) ?: return
            val recId = currentReciter?.id
            if (recId != null && mediaId.isNotEmpty()) {
                val expectedId = "${recId}_${ayah.surahNumber}_${ayah.ayahNumber}"
                if (mediaId != expectedId) {
                    val matchedIdx = currentQueue.indexOfFirst {
                        "${recId}_${it.surahNumber}_${it.ayahNumber}" == mediaId
                    }
                    if (matchedIdx < 0) return
                    val matchedAyah = currentQueue[matchedIdx]
                    currentQueueIndex = matchedIdx
                    val surahName = quranRepository.getSurah(matchedAyah.surahNumber)?.name.orEmpty()
                    val isOffline = mediaItem?.localConfiguration?.uri?.scheme == "file"
                    _playbackState.update {
                        it.copy(
                            isActive = true,
                            currentAyah = matchedAyah,
                            currentSurahName = surahName,
                            playingFromOfflineFile = isOffline,
                            errorMessage = null,
                        )
                    }
                    return
                }
            }
            currentQueueIndex = idx
            val surahName = quranRepository.getSurah(ayah.surahNumber)?.name.orEmpty()
            val isOffline = mediaItem?.localConfiguration?.uri?.scheme == "file"
            _playbackState.update {
                it.copy(
                    isActive = true,
                    currentAyah = ayah,
                    currentSurahName = surahName,
                    playingFromOfflineFile = isOffline,
                    errorMessage = null,
                )
            }
        }

        override fun onPlaybackStateChanged(state: Int) {
            when (state) {
                Player.STATE_BUFFERING -> {
                    _playbackState.update { it.copy(isBuffering = true, errorMessage = null) }
                    _reciterSurahState.update { if (it.isActive) it.copy(isBuffering = true) else it }
                }
                Player.STATE_READY -> {
                    val player = activePlayer
                    val frac = pendingAyahSeekFraction
                    if (!_reciterSurahState.value.isActive && frac != null && player != null) {
                        val dur = player.duration
                        if (dur > 0L) {
                            pendingAyahSeekFraction = null
                            val targetMs = (dur * frac).toLong().coerceIn(0L, (dur - 1_500L).coerceAtLeast(0L))
                            if (targetMs > 0L) player.seekTo(targetMs)
                        }
                    }
                    _playbackState.update { it.copy(isBuffering = false, errorMessage = null) }
                    val curRec = _reciterSurahState.value
                    if (curRec.isActive) {
                        if (pendingReciterSeekMs > 0L && player != null) {
                            val target = pendingReciterSeekMs
                            pendingReciterSeekMs = 0L
                            val maxDur = player.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                            player.seekTo(target.coerceIn(0L, maxDur))
                        }
                        val pos = player?.currentPosition?.coerceAtLeast(0L) ?: curRec.positionMs
                        val dur = player?.duration?.takeIf { it > 0L } ?: curRec.durationMs
                        _reciterSurahState.update {
                            it.copy(
                                isBuffering = false,
                                positionMs = pos,
                                durationMs = dur,
                                errorMessage = null,
                            )
                        }
                    }
                }
                Player.STATE_ENDED -> {
                    if (isLoadingPlaylist) return
                    if (_reciterSurahState.value.isActive) {
                        handleReciterSurahEnded()
                    } else {
                        handlePlaylistEnded()
                    }
                }
                Player.STATE_IDLE -> {
                    _playbackState.update { it.copy(isBuffering = false) }
                    _reciterSurahState.update { if (it.isActive) it.copy(isBuffering = false) else it }
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val surahState = _reciterSurahState.value
            if (surahState.isActive && !reciterSurahRetriedFallback && surahState.reciterId != null) {
                val rec = quranRepository.getReciter(surahState.reciterId)
                if (rec.defaultServer.isNotBlank()) {
                    reciterSurahRetriedFallback = true
                    val fallbackUri = Uri.parse(rec.buildSurahUrl(surahState.surahNumber, rec.defaultServer))
                    val player = ensurePlayer()
                    player.setMediaItem(
                        MediaItem.Builder()
                            .setUri(fallbackUri)
                            .setMediaId("full_fallback_${rec.id}_${surahState.surahNumber}")
                            .build()
                    )
                    player.prepare()
                    player.play()
                    return
                }
            }

            // Automatic fallback for ayah-by-ayah playback when offline or when a reciter's archive
            // lacks a specific surah -> check offline full-surah MP3 first, otherwise stream CDN.
            val playState = _playbackState.value
            val activeAyah = playState.currentAyah
            val activeRec = playState.reciter ?: currentReciter
            if (playState.isActive &&
                !ayahRetriedSurahFallback &&
                activeAyah != null &&
                activeRec != null
            ) {
                val offlineSurahMp3 = findAnyOfflineSurahMp3(activeRec.id, activeAyah.surahNumber)
                val fallbackSurahUri = when {
                    offlineSurahMp3 != null -> Uri.fromFile(offlineSurahMp3)
                    activeRec.defaultServer.isNotBlank() -> Uri.parse(activeRec.buildSurahUrl(activeAyah.surahNumber, activeRec.defaultServer))
                    else -> null
                }
                if (fallbackSurahUri != null) {
                    ayahRetriedSurahFallback = true
                    val targetIdx = currentQueue.indexOfFirst { it.globalId == activeAyah.globalId }
                        .coerceAtLeast(currentQueueIndex)
                    pendingAyahSeekFraction = computeAyahSeekFraction(currentQueue, targetIdx)
                    val surahName = quranRepository.getSurah(activeAyah.surahNumber)?.name.orEmpty()
                    val isOfflineFile = offlineSurahMp3 != null
                    val player = ensurePlayer()
                    player.setMediaItem(
                        MediaItem.Builder()
                            .setUri(fallbackSurahUri)
                            .setMediaId("ayah_surah_fallback_${activeRec.id}_${activeAyah.surahNumber}")
                            .setMediaMetadata(
                                MediaMetadata.Builder()
                                    .setTitle("$surahName — آية ${activeAyah.ayahNumber}")
                                    .setArtist(activeRec.arabicName)
                                    .setAlbumTitle("صوت القرءان")
                                    .build()
                            )
                            .build()
                    )
                    player.repeatMode = Player.REPEAT_MODE_OFF
                    player.playbackParameters = PlaybackParameters(playState.playbackSpeed)
                    player.prepare()
                    player.play()
                    _playbackState.update {
                        it.copy(
                            isBuffering = !isOfflineFile,
                            playingFromOfflineFile = isOfflineFile,
                            errorMessage = null,
                        )
                    }
                    return
                }
            }

            _reciterSurahState.update {
                if (it.isActive) {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = "تعذر تشغيل السورة. تحقق من الاتصال بالإنترنت أو جرّب رواية أخرى.",
                    )
                } else it
            }
            _playbackState.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "تعذر تشغيل التلاوة. تحقق من الاتصال بالإنترنت أو اختر قارئاً آخر.",
                )
            }
        }
    }

    fun initializeSession() {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, QuranPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }
                    .onSuccess { controller ->
                        attachPlayer(controller)
                    }
                    .onFailure {
                        ensureFallbackPlayer()
                    }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    private fun attachPlayer(player: Player) {
        if (localFallbackPlayer != null && player !== localFallbackPlayer) {
            val oldFallback = localFallbackPlayer
            localFallbackPlayer = null
            oldFallback?.removeListener(playerListener)
            oldFallback?.stop()
            oldFallback?.release()
        }
        activePlayer?.removeListener(playerListener)
        activePlayer = player
        player.addListener(playerListener)
    }

    private fun ensurePlayer(): Player {
        activePlayer?.let { return it }
        return ensureFallbackPlayer()
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun ensureFallbackPlayer(): ExoPlayer {
        localFallbackPlayer?.let { return it }
        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 14) TajweedQuran/1.0")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(25_000)
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
        val exo = ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(attrs, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
        localFallbackPlayer = exo
        attachPlayer(exo)
        return exo
    }

    fun playAyah(
        ayah: Ayah,
        reciter: ReciterInfo,
        repeatAyahOnly: Boolean = false,
    ) {
        loadQueueJob?.cancel()
        val gen = ++playGeneration
        loadQueueJob = scope.launch {
            quranRepository.ensureInitialized()
            if (gen != playGeneration) return@launch
            val surahAyahs = quranRepository.getAyahsOfSurah(ayah.surahNumber)
            val startIdx = surahAyahs.indexOfFirst { it.globalId == ayah.globalId }.coerceAtLeast(0)
            currentReciter = reciter

            val targetRepeat = if (repeatAyahOnly) RepeatModeState.REPEAT_AYAH else RepeatModeState.OFF
            _playbackState.update { it.copy(repeatMode = targetRepeat) }
            loadSurahPlaylistAndPlay(surahAyahs, startIdx, reciter, targetRepeat, gen)
        }
    }

    fun playPage(pageNumber: Int, reciter: ReciterInfo) {
        loadQueueJob?.cancel()
        val gen = ++playGeneration
        loadQueueJob = scope.launch {
            quranRepository.ensureInitialized()
            if (gen != playGeneration) return@launch
            val page = quranRepository.getPage(pageNumber)
            val firstAyah = page.allAyahs.firstOrNull() ?: return@launch
            val surahAyahs = quranRepository.getAyahsOfSurah(firstAyah.surahNumber)
            val startIdx = surahAyahs.indexOfFirst { it.globalId == firstAyah.globalId }.coerceAtLeast(0)
            currentReciter = reciter
            _playbackState.update { it.copy(repeatMode = RepeatModeState.OFF) }
            loadSurahPlaylistAndPlay(surahAyahs, startIdx, reciter, RepeatModeState.OFF, gen)
        }
    }

    fun playSurah(surahNumber: Int, reciter: ReciterInfo) {
        loadQueueJob?.cancel()
        val gen = ++playGeneration
        loadQueueJob = scope.launch {
            quranRepository.ensureInitialized()
            if (gen != playGeneration) return@launch
            val ayahs = quranRepository.getAyahsOfSurah(surahNumber)
            if (ayahs.isEmpty()) return@launch
            currentReciter = reciter
            loadSurahPlaylistAndPlay(ayahs, 0, reciter, _playbackState.value.repeatMode, gen)
        }
    }

    private suspend fun loadSurahPlaylistAndPlay(
        surahAyahs: List<Ayah>,
        startIndex: Int,
        reciter: ReciterInfo,
        repeatMode: RepeatModeState,
        expectedGen: Long = playGeneration,
    ) {
        if (surahAyahs.isEmpty() || expectedGen != playGeneration) return
        reciterPositionJob?.cancel()
        if (_reciterSurahState.value.isActive) {
            _reciterSurahState.value = ReciterSurahPlayerState()
        }
        isLoadingPlaylist = true
        ayahRetriedSurahFallback = false
        pendingAyahSeekFraction = null
        val clampedStart = startIndex.coerceIn(0, surahAyahs.lastIndex)
        val surahNumber = surahAyahs.first().surahNumber
        val surahName = quranRepository.getSurah(surahNumber)?.name.orEmpty()

        val player = ensurePlayer()
        player.stop()
        player.clearMediaItems()

        // Resolve all offline files for this Surah (Room + direct disk check + full-surah MP3 fallback)
        val offlinePathByAyah: Map<Int, File> = withContext(Dispatchers.IO) {
            val map = HashMap<Int, File>()
            val records = userDataRepository.getDownloadedSurahAudio(reciter.id, surahNumber)
            for (rec in records) {
                val f = File(rec.localFilePath)
                if (f.exists() && f.length() > 0) map[rec.ayah] = f
            }
            for (ayah in surahAyahs) {
                if (!map.containsKey(ayah.ayahNumber)) {
                    val diskFile = File(context.filesDir, "recitations/${reciter.id}/${reciter.ayahFileName(surahNumber, ayah.ayahNumber)}")
                    if (diskFile.exists() && diskFile.length() > 512L) {
                        map[ayah.ayahNumber] = diskFile
                    }
                }
            }
            map
        }
        if (expectedGen != playGeneration) return

        // Only play the single full-surah MP3 upfront when starting from Ayah 1 (clampedStart == 0).
        // When starting from a specific Ayah (clampedStart > 0), always build the exact per-ayah playlist
        // so playback starts on that exact Ayah and auto-scrolls per Ayah (falling back proportionally only on error).
        val offlineFullSurahMp3 = if (offlinePathByAyah.isEmpty() && clampedStart == 0) {
            withContext(Dispatchers.IO) { findAnyOfflineSurahMp3(reciter.id, surahNumber) }
        } else null
        if (expectedGen != playGeneration) return

        if (offlineFullSurahMp3 != null) {
            currentQueue = surahAyahs
            currentQueueIndex = clampedStart
            val startAyah = surahAyahs[clampedStart]
            val mediaItem = MediaItem.Builder()
                .setUri(Uri.fromFile(offlineFullSurahMp3))
                .setMediaId("offline_full_${reciter.id}_$surahNumber")
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("$surahName — تلاوة السورة كاملة (محلي)")
                        .setArtist(reciter.arabicName)
                        .setAlbumTitle("صوت القرءان")
                        .build()
                )
                .build()
            player.setMediaItem(mediaItem)
            player.repeatMode = if (repeatMode == RepeatModeState.REPEAT_SURAH) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            player.playbackParameters = PlaybackParameters(_playbackState.value.playbackSpeed)
            player.prepare()
            player.play()
            isLoadingPlaylist = false
            _playbackState.update {
                it.copy(
                    isActive = true,
                    isBuffering = false,
                    currentAyah = startAyah,
                    currentSurahName = surahName,
                    reciter = reciter,
                    repeatMode = repeatMode,
                    playingFromOfflineFile = true,
                    errorMessage = null,
                )
            }
            return
        }

        val mediaItems = surahAyahs.map { ayah ->
            val offlineFile = offlinePathByAyah[ayah.ayahNumber]
            val uri = if (offlineFile != null) {
                Uri.fromFile(offlineFile)
            } else {
                Uri.parse(reciter.buildAyahUrl(ayah.surahNumber, ayah.ayahNumber))
            }
            MediaItem.Builder()
                .setUri(uri)
                .setMediaId("${reciter.id}_${ayah.surahNumber}_${ayah.ayahNumber}")
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("$surahName — آية ${ayah.ayahNumber}")
                        .setArtist(reciter.arabicName)
                        .setAlbumTitle("صوت القرءان")
                        .build()
                )
                .build()
        }

        currentQueue = surahAyahs
        currentQueueIndex = clampedStart

        val startAyah = surahAyahs[clampedStart]
        val startOffline = offlinePathByAyah.containsKey(startAyah.ayahNumber)

        _playbackState.update {
            it.copy(
                isActive = true,
                isBuffering = !startOffline,
                currentAyah = startAyah,
                currentSurahName = surahName,
                reciter = reciter,
                repeatMode = repeatMode,
                playingFromOfflineFile = startOffline,
                errorMessage = null,
            )
        }

        player.setMediaItems(mediaItems, clampedStart, 0L)
        player.repeatMode = mapPlayerRepeatMode(repeatMode)
        player.playbackParameters = PlaybackParameters(_playbackState.value.playbackSpeed)
        player.prepare()
        player.play()
        isLoadingPlaylist = false
    }

    internal fun computeAyahSeekFraction(surahAyahs: List<Ayah>, ayahIndex: Int): Float? =
        Companion.computeAyahSeekFraction(surahAyahs, ayahIndex)

    companion object {
        private val ARABIC_MARKS_REGEX = Regex(
            "[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640\u200B-\u200F\uFEFF]"
        )

        fun computeAyahSeekFraction(surahAyahs: List<Ayah>, ayahIndex: Int): Float? {
            if (surahAyahs.isEmpty() || ayahIndex <= 0) return null
            val clamped = ayahIndex.coerceIn(0, surahAyahs.lastIndex)
            val surahNum = surahAyahs.first().surahNumber
            val openingWeight = if (surahNum != 1 && surahNum != 9) 40L else 16L
            var prefixWeight = openingWeight
            var totalWeight = openingWeight
            for (i in surahAyahs.indices) {
                val spokenLetters = ARABIC_MARKS_REGEX
                    .replace(surahAyahs[i].uthmaniText, "")
                    .count { !it.isWhitespace() }
                    .coerceAtLeast(4)
                val weight = spokenLetters.toLong() + 14L
                if (i < clamped) prefixWeight += weight
                totalWeight += weight
            }
            if (totalWeight <= 0L) return null
            return (prefixWeight.toFloat() / totalWeight.toFloat()).coerceIn(0.01f, 0.97f)
        }
    }

    private fun mapPlayerRepeatMode(mode: RepeatModeState): Int = when (mode) {
        RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
        RepeatModeState.REPEAT_AYAH -> Player.REPEAT_MODE_ONE
        RepeatModeState.REPEAT_SURAH -> Player.REPEAT_MODE_ALL
    }

    /**
     * When the last Ayah of a Surah finishes in continuous mode (`OFF`), seamlessly advance
     * into Surah `surahNumber + 1` (up to Surah 114 An-Nas) without interrupting playback.
     */
    private fun handlePlaylistEnded() {
        val currentAyah = currentQueue.getOrNull(currentQueueIndex)
        val reciter = currentReciter
        if (_playbackState.value.repeatMode == RepeatModeState.OFF &&
            currentAyah != null &&
            reciter != null &&
            currentAyah.surahNumber < QuranRepository.TOTAL_SURAHS
        ) {
            val nextSurahNum = currentAyah.surahNumber + 1
            loadQueueJob?.cancel()
            val gen = ++playGeneration
            loadQueueJob = scope.launch {
                val nextAyahs = quranRepository.getAyahsOfSurah(nextSurahNum)
                if (gen != playGeneration) return@launch
                if (nextAyahs.isNotEmpty()) {
                    loadSurahPlaylistAndPlay(nextAyahs, 0, reciter, RepeatModeState.OFF, gen)
                } else {
                    _playbackState.update { it.copy(isPlaying = false, isBuffering = false) }
                }
            }
        } else {
            _playbackState.update { it.copy(isPlaying = false, isBuffering = false) }
        }
    }

    fun togglePlayPause() {
        val player = activePlayer ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED || player.playbackState == Player.STATE_IDLE) {
                val ayah = _playbackState.value.currentAyah
                val reciter = currentReciter
                if (ayah != null && reciter != null) {
                    playAyah(ayah, reciter, repeatAyahOnly = _playbackState.value.repeatMode == RepeatModeState.REPEAT_AYAH)
                }
            } else {
                player.play()
            }
        }
    }

    fun skipNextAyah() {
        val player = activePlayer ?: return
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
            if (!player.isPlaying) player.play()
        } else {
            val currentAyah = currentQueue.getOrNull(currentQueueIndex) ?: return
            val reciter = currentReciter ?: return
            if (currentAyah.surahNumber < QuranRepository.TOTAL_SURAHS) {
                playSurah(currentAyah.surahNumber + 1, reciter)
            }
        }
    }

    fun skipPreviousAyah() {
        val player = activePlayer ?: return
        if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
            if (!player.isPlaying) player.play()
        } else {
            val currentAyah = currentQueue.getOrNull(currentQueueIndex) ?: return
            val reciter = currentReciter ?: return
            if (currentAyah.surahNumber > 1) {
                loadQueueJob?.cancel()
                val gen = ++playGeneration
                loadQueueJob = scope.launch {
                    val prevAyahs = quranRepository.getAyahsOfSurah(currentAyah.surahNumber - 1)
                    if (gen != playGeneration) return@launch
                    if (prevAyahs.isNotEmpty()) {
                        loadSurahPlaylistAndPlay(prevAyahs, prevAyahs.lastIndex, reciter, _playbackState.value.repeatMode, gen)
                    }
                }
            }
        }
    }

    fun cycleRepeatMode() {
        val next = when (_playbackState.value.repeatMode) {
            RepeatModeState.OFF -> RepeatModeState.REPEAT_AYAH
            RepeatModeState.REPEAT_AYAH -> RepeatModeState.REPEAT_SURAH
            RepeatModeState.REPEAT_SURAH -> RepeatModeState.OFF
        }
        activePlayer?.repeatMode = mapPlayerRepeatMode(next)
        _playbackState.update { it.copy(repeatMode = next) }
    }

    fun cyclePlaybackSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
        val idx = speeds.indexOfFirst { it == _playbackState.value.playbackSpeed }
        val nextSpeed = speeds[(idx + 1) % speeds.size]
        activePlayer?.playbackParameters = PlaybackParameters(nextSpeed)
        _playbackState.update { it.copy(playbackSpeed = nextSpeed) }
    }

    fun stopAndDismiss() {
        loadQueueJob?.cancel()
        ++playGeneration
        isLoadingPlaylist = false
        pendingAyahSeekFraction = null
        ayahRetriedSurahFallback = false
        currentQueue = emptyList()
        currentQueueIndex = 0
        activePlayer?.stop()
        activePlayer?.clearMediaItems()
        _playbackState.update {
            it.copy(
                isActive = false,
                isPlaying = false,
                isBuffering = false,
                currentAyah = null,
                errorMessage = null,
            )
        }
    }

    fun clearError() {
        _playbackState.update { it.copy(errorMessage = null) }
    }

    // --- Offline Recitation Download Management ---

    fun downloadSurah(reciter: ReciterInfo, surahNumber: Int) {
        downloadJob?.cancel()
        downloadJob = scope.launch {
            quranRepository.ensureInitialized()
            val ayahs = quranRepository.getAyahsOfSurah(surahNumber)
            if (ayahs.isEmpty()) return@launch

            _downloadProgress.value = SurahDownloadProgress(
                reciterId = reciter.id,
                surahNumber = surahNumber,
                downloadedAyahs = 0,
                totalAyahs = ayahs.size,
                inProgress = true,
            )

            val reciterDir = File(context.filesDir, "recitations/${reciter.id}").apply { mkdirs() }
            var completed = 0

            val errorMsg = withContext(Dispatchers.IO) {
                for (ayah in ayahs) {
                    val outFile = File(reciterDir, reciter.ayahFileName(ayah.surahNumber, ayah.ayahNumber))
                    if (outFile.exists() && outFile.length() > 0) {
                        userDataRepository.recordDownloadedAudio(
                            DownloadedAudioEntity(
                                reciterId = reciter.id,
                                surah = ayah.surahNumber,
                                ayah = ayah.ayahNumber,
                                localFilePath = outFile.absolutePath,
                                fileSizeBytes = outFile.length(),
                            )
                        )
                        completed++
                        _downloadProgress.value = SurahDownloadProgress(
                            reciterId = reciter.id,
                            surahNumber = surahNumber,
                            downloadedAyahs = completed,
                            totalAyahs = ayahs.size,
                            inProgress = true,
                        )
                        continue
                    }

                    val url = reciter.buildAyahUrl(ayah.surahNumber, ayah.ayahNumber)
                    val result = runCatching {
                        val req = Request.Builder().url(url).build()
                        okHttp.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) error("HTTP ${resp.code}")
                            val body = resp.body ?: error("Empty body")
                            val tempFile = File(reciterDir, "${outFile.name}.tmp")
                            FileOutputStream(tempFile).use { fos ->
                                body.byteStream().copyTo(fos)
                            }
                            tempFile.renameTo(outFile)
                            userDataRepository.recordDownloadedAudio(
                                DownloadedAudioEntity(
                                    reciterId = reciter.id,
                                    surah = ayah.surahNumber,
                                    ayah = ayah.ayahNumber,
                                    localFilePath = outFile.absolutePath,
                                    fileSizeBytes = outFile.length(),
                                )
                            )
                        }
                    }

                    if (result.isFailure) {
                        return@withContext "انقطع الاتصال أثناء تنزيل التلاوة. تم حفظ $completed من ${ayahs.size} آية."
                    }

                    completed++
                    _downloadProgress.value = SurahDownloadProgress(
                        reciterId = reciter.id,
                        surahNumber = surahNumber,
                        downloadedAyahs = completed,
                        totalAyahs = ayahs.size,
                        inProgress = true,
                    )
                }
                null
            }

            _downloadProgress.value = SurahDownloadProgress(
                reciterId = reciter.id,
                surahNumber = surahNumber,
                downloadedAyahs = completed,
                totalAyahs = ayahs.size,
                inProgress = false,
                error = errorMsg,
            )
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        _downloadProgress.value = null
    }

    fun downloadFullQuranAyahs(reciter: ReciterInfo) {
        fullAyahQuranJob?.cancel()
        fullAyahQuranJob = scope.launch {
            quranRepository.ensureInitialized()
            val allSurahs = quranRepository.getSurahs().ifEmpty {
                (1..QuranRepository.TOTAL_SURAHS).mapNotNull { quranRepository.getSurah(it) }
            }
            if (allSurahs.isEmpty()) return@launch
            val reciterDir = File(context.filesDir, "recitations/${reciter.id}").apply { mkdirs() }
            var completedSurahs = 0
            var errorText: String? = null

            _fullAyahQuranProgress.value = FullAyahQuranDownloadProgress(
                reciterId = reciter.id,
                currentSurahNumber = 1,
                completedSurahs = 0,
                totalSurahs = allSurahs.size,
                currentAyahDownloaded = 0,
                currentSurahTotalAyahs = allSurahs.first().ayahCount,
                inProgress = true,
            )

            outer@ for (surah in allSurahs) {
                val ayahs = quranRepository.getAyahsOfSurah(surah.number)
                var ayahsDone = 0
                for (ayah in ayahs) {
                    if (!isActive) break@outer
                    val outFile = File(reciterDir, reciter.ayahFileName(ayah.surahNumber, ayah.ayahNumber))
                    val ok = withContext(Dispatchers.IO) {
                        if (outFile.exists() && outFile.length() > 512L) {
                            userDataRepository.recordDownloadedAudio(
                                DownloadedAudioEntity(
                                    reciterId = reciter.id,
                                    surah = ayah.surahNumber,
                                    ayah = ayah.ayahNumber,
                                    localFilePath = outFile.absolutePath,
                                    fileSizeBytes = outFile.length(),
                                )
                            )
                            true
                        } else {
                            runCatching {
                                val req = Request.Builder().url(reciter.buildAyahUrl(ayah.surahNumber, ayah.ayahNumber)).build()
                                okHttp.newCall(req).execute().use { resp ->
                                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                                    val body = resp.body ?: error("Empty body")
                                    val tempFile = File(reciterDir, "${outFile.name}.tmp")
                                    FileOutputStream(tempFile).use { fos ->
                                        body.byteStream().copyTo(fos)
                                    }
                                    if (tempFile.length() <= 512L) {
                                        tempFile.delete()
                                        error("Invalid audio")
                                    }
                                    tempFile.renameTo(outFile)
                                    userDataRepository.recordDownloadedAudio(
                                        DownloadedAudioEntity(
                                            reciterId = reciter.id,
                                            surah = ayah.surahNumber,
                                            ayah = ayah.ayahNumber,
                                            localFilePath = outFile.absolutePath,
                                            fileSizeBytes = outFile.length(),
                                        )
                                    )
                                }
                            }.isSuccess
                        }
                    }

                    if (!ok) {
                        errorText = "توقف التحميل عند ${surah.name}. تم حفظ $completedSurahs من ${allSurahs.size} سورة."
                        break@outer
                    }
                    ayahsDone++
                    _fullAyahQuranProgress.value = FullAyahQuranDownloadProgress(
                        reciterId = reciter.id,
                        currentSurahNumber = surah.number,
                        completedSurahs = completedSurahs,
                        totalSurahs = allSurahs.size,
                        currentAyahDownloaded = ayahsDone,
                        currentSurahTotalAyahs = ayahs.size,
                        inProgress = true,
                    )
                }
                completedSurahs++
                _reciterDownloadRevision.update { it + 1 }
            }

            _fullAyahQuranProgress.value = FullAyahQuranDownloadProgress(
                reciterId = reciter.id,
                currentSurahNumber = allSurahs.lastOrNull()?.number ?: 114,
                completedSurahs = completedSurahs,
                totalSurahs = allSurahs.size,
                currentAyahDownloaded = 0,
                currentSurahTotalAyahs = 0,
                inProgress = false,
                error = errorText,
            )
        }
    }

    fun cancelFullQuranAyahDownload() {
        fullAyahQuranJob?.cancel()
        fullAyahQuranJob = null
        _fullAyahQuranProgress.value = null
    }

    suspend fun deleteDownloadedSurah(reciterId: String, surahNumber: Int) = withContext(Dispatchers.IO) {
        val records = userDataRepository.getDownloadedSurahAudio(reciterId, surahNumber)
        for (rec in records) {
            runCatching { File(rec.localFilePath).delete() }
        }
        val baseDir = File(context.filesDir, "recitations/$reciterId")
        val prefix = surahNumber.toString().padStart(3, '0')
        baseDir.listFiles { f -> f.name.startsWith(prefix) && f.name.endsWith(".mp3") }
            ?.forEach { runCatching { it.delete() } }
        val recRoot = File(context.filesDir, "recitations")
        if (recRoot.exists()) {
            recRoot.listFiles { f -> f.isDirectory && f.name.startsWith("full_${reciterId}_s") }
                ?.forEach { dir ->
                    runCatching { File(dir, "$prefix.mp3").delete() }
                }
        }
        userDataRepository.deleteDownloadedSurah(reciterId, surahNumber)
        _reciterDownloadRevision.update { it + 1 }
    }

    suspend fun deleteAllAudioForReciter(reciterId: String) = withContext(Dispatchers.IO) {
        userDataRepository.deleteDownloadedReciter(reciterId)
        val recDir = File(context.filesDir, "recitations/$reciterId")
        if (recDir.exists()) runCatching { recDir.deleteRecursively() }
        val base = File(context.filesDir, "recitations")
        if (base.exists()) {
            base.listFiles { f -> f.isDirectory && f.name.startsWith("full_${reciterId}_s") }
                ?.forEach { runCatching { it.deleteRecursively() } }
        }
        _reciterDownloadRevision.update { it + 1 }
    }

    // --- Ayah & Surah Audio Sharing (MP3 FileProvider) + Reciters Hub Full-Surah Playback & Downloads ---

    suspend fun prepareAyahAudioShareUri(ayah: Ayah, reciter: ReciterInfo): Result<Uri> =
        withContext(Dispatchers.IO) {
            runCatching {
                val offlineDir = File(context.filesDir, "recitations/${reciter.id}")
                val offlineFile = File(offlineDir, reciter.ayahFileName(ayah.surahNumber, ayah.ayahNumber))
                val targetFile = if (offlineFile.exists() && offlineFile.length() > 1024L) {
                    offlineFile
                } else {
                    val cacheDir = File(context.cacheDir, "shared_audio").apply { mkdirs() }
                    val cached = File(cacheDir, "${reciter.id}_${reciter.ayahFileName(ayah.surahNumber, ayah.ayahNumber)}")
                    if (!cached.exists() || cached.length() < 1024L) {
                        val sStr = ayah.surahNumber.toString().padStart(3, '0')
                        val aStr = ayah.ayahNumber.toString().padStart(3, '0')
                        val candidateUrls = listOfNotNull(
                            reciter.buildAyahUrl(ayah.surahNumber, ayah.ayahNumber),
                            "https://everyayah.com/data/Alafasy_128kbps/$sStr$aStr.mp3",
                            "https://everyayah.com/data/Husary_128kbps/$sStr$aStr.mp3",
                        ).distinct()
                        var downloaded = false
                        var lastErr: Throwable? = null
                        for (url in candidateUrls) {
                            try {
                                val req = Request.Builder().url(url).build()
                                okHttp.newCall(req).execute().use { resp ->
                                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                                    val body = resp.body ?: error("Empty audio")
                                    val tmp = File(cacheDir, "${cached.name}.tmp")
                                    FileOutputStream(tmp).use { fos -> body.byteStream().copyTo(fos) }
                                    if (tmp.length() > 512L) {
                                        tmp.renameTo(cached)
                                        downloaded = true
                                    } else {
                                        tmp.delete()
                                    }
                                }
                                if (downloaded) break
                            } catch (t: Throwable) {
                                lastErr = t
                            }
                        }
                        if (!downloaded) throw lastErr ?: IllegalStateException("تعذر تحميل صوت الآية")
                    }
                    cached
                }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", targetFile)
            }
        }

    private fun reciterSurahMp3File(reciterId: String, styleId: Int, surahNumber: Int): File {
        val dir = File(context.filesDir, "recitations/full_${reciterId}_s$styleId").apply { mkdirs() }
        val sStr = surahNumber.toString().padStart(3, '0')
        return File(dir, "$sStr.mp3")
    }

    fun findAnyOfflineSurahMp3(reciterId: String, surahNumber: Int): File? {
        val base = File(context.filesDir, "recitations")
        if (!base.exists()) return null
        val sStr = surahNumber.toString().padStart(3, '0')
        val dirs = base.listFiles { f -> f.isDirectory && f.name.startsWith("full_${reciterId}_s") }
            ?.toList().orEmpty()
        for (d in dirs) {
            val f = File(d, "$sStr.mp3")
            if (f.exists() && f.length() > 1024L) return f
        }
        return null
    }

    fun isReciterSurahMp3Downloaded(reciterId: String, styleId: Int, surahNumber: Int): Boolean {
        val f = reciterSurahMp3File(reciterId, styleId, surahNumber)
        return f.exists() && f.length() > 1024L
    }

    fun countDownloadedReciterSurahMp3s(reciterId: String, styleId: Int? = null): Int {
        val base = File(context.filesDir, "recitations")
        if (!base.exists()) return 0
        val dirs = if (styleId != null) {
            listOf(File(base, "full_${reciterId}_s$styleId"))
        } else {
            base.listFiles { f -> f.isDirectory && f.name.startsWith("full_${reciterId}_s") }?.toList().orEmpty()
        }
        return dirs.sumOf { d ->
            d.listFiles { f -> f.isFile && f.name.endsWith(".mp3") && f.length() > 1024L }?.size ?: 0
        }
    }

    fun playReciterSurahMp3(
        reciter: ReciterInfo,
        style: ReciterStyle,
        surahNumber: Int,
        surahName: String,
        startPositionMs: Long = 0L,
    ) {
        val cur = _reciterSurahState.value
        if (cur.isActive &&
            cur.reciterId == reciter.id &&
            cur.styleId == style.id &&
            cur.surahNumber == surahNumber &&
            startPositionMs <= 0L
        ) {
            toggleReciterSurahPlayPause()
            return
        }
        loadQueueJob?.cancel()
        currentQueue = emptyList()
        currentReciter = reciter
        currentReciterStyle = style
        reciterSurahRetriedFallback = false
        pendingReciterSeekMs = startPositionMs.coerceAtLeast(0L)
        _playbackState.update { it.copy(isActive = false, currentAyah = null) }

        val localFile = reciterSurahMp3File(reciter.id, style.id, surahNumber)
        val isOffline = localFile.exists() && localFile.length() > 1024L
        val serverToUse = style.server.ifBlank { reciter.defaultServer }
        val uri = if (isOffline) {
            Uri.fromFile(localFile)
        } else {
            Uri.parse(reciter.buildSurahUrl(surahNumber, serverToUse))
        }
        val mediaItem = MediaItem.Builder()
            .setUri(uri)
            .setMediaId("full_${reciter.id}_${style.id}_$surahNumber")
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(surahName)
                    .setArtist("${reciter.arabicName} • ${style.displayName}")
                    .setAlbumTitle("صوت القرءان")
                    .build()
            )
            .build()

        val speed = cur.playbackSpeed
        val repeat = cur.repeatSurah
        val autoNext = cur.autoPlayNext
        val player = ensurePlayer()
        player.setMediaItem(mediaItem)
        player.repeatMode = if (repeat) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        player.playbackParameters = PlaybackParameters(speed)
        player.prepare()
        if (startPositionMs > 0L) {
            player.seekTo(startPositionMs)
        }
        player.play()

        val availableList = style.availableSurahs.ifEmpty { (1..114).toList() }.distinct().sorted()
        _reciterSurahState.value = ReciterSurahPlayerState(
            isActive = true,
            isPlaying = true,
            isBuffering = !isOffline,
            reciterId = reciter.id,
            reciterName = reciter.arabicName,
            styleId = style.id,
            styleName = style.displayName,
            serverUrl = serverToUse,
            surahNumber = surahNumber,
            surahName = surahName,
            isOffline = isOffline,
            positionMs = startPositionMs.coerceAtLeast(0L),
            durationMs = 0L,
            playbackSpeed = speed,
            repeatSurah = repeat,
            autoPlayNext = autoNext,
            availableSurahs = availableList,
            errorMessage = null,
        )
        persistCurrentReciterProgress(startPositionMs.coerceAtLeast(0L), 0L)
        startReciterPositionTicker()
    }

    private fun startReciterPositionTicker() {
        reciterPositionJob?.cancel()
        reciterPositionJob = scope.launch {
            var ticksSinceSave = 0
            while (isActive && _reciterSurahState.value.isActive) {
                val player = activePlayer
                if (player != null) {
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val dur = player.duration.takeIf { it > 0L } ?: _reciterSurahState.value.durationMs
                    _reciterSurahState.update { st ->
                        if (st.isActive) st.copy(positionMs = pos, durationMs = dur) else st
                    }
                    ticksSinceSave++
                    if (ticksSinceSave >= 8 && player.isPlaying) { // ~4 seconds
                        ticksSinceSave = 0
                        persistCurrentReciterProgress(pos, dur)
                    }
                }
                delay(500L)
            }
        }
    }

    private fun persistCurrentReciterProgress(posMs: Long, durMs: Long) {
        val st = _reciterSurahState.value
        val recId = st.reciterId ?: return
        if (!st.isActive || st.surahNumber !in 1..114) return
        onLastReciterPlaybackUpdated?.invoke(
            LastReciterPlayback(
                reciterId = recId,
                reciterName = st.reciterName,
                styleId = st.styleId,
                styleName = st.styleName,
                serverUrl = st.serverUrl,
                surahNumber = st.surahNumber,
                surahName = st.surahName,
                positionMs = posMs.coerceAtLeast(0L),
                durationMs = durMs.coerceAtLeast(0L),
                updatedAtMs = System.currentTimeMillis(),
            )
        )
    }

    private fun handleReciterSurahEnded() {
        val st = _reciterSurahState.value
        if (!st.isActive) return
        if (st.repeatSurah) {
            scope.launch {
                activePlayer?.seekTo(0L)
                activePlayer?.play()
            }
            return
        }
        if (st.autoPlayNext) {
            val list = st.availableSurahs.ifEmpty { (1..114).toList() }.distinct().sorted()
            val idx = list.indexOf(st.surahNumber)
            val hasNext = (idx in 0 until list.lastIndex) || list.any { it > st.surahNumber }
            if (hasNext) {
                scope.launch {
                    playNextReciterSurah()
                }
                return
            }
        }
        _reciterSurahState.update { it.copy(isPlaying = false, isBuffering = false) }
        persistCurrentReciterProgress(st.durationMs, st.durationMs)
    }

    fun toggleReciterSurahPlayPause() {
        val st = _reciterSurahState.value
        if (!st.isActive) return
        val player = activePlayer ?: return
        if (player.isPlaying) {
            player.pause()
            persistCurrentReciterProgress(player.currentPosition.coerceAtLeast(0L), st.durationMs)
        } else {
            if (player.playbackState == Player.STATE_ENDED || player.playbackState == Player.STATE_IDLE) {
                val rec = currentReciter ?: st.reciterId?.let { quranRepository.getReciter(it) } ?: return
                val style = currentReciterStyle ?: ReciterStyle(
                    id = st.styleId,
                    name = st.styleName,
                    server = st.serverUrl.ifBlank { rec.defaultServer },
                    availableSurahs = st.availableSurahs,
                )
                playReciterSurahMp3(rec, style, st.surahNumber, st.surahName, startPositionMs = 0L)
            } else {
                player.play()
            }
        }
    }

    fun seekReciterSurahTo(positionMs: Long) {
        val st = _reciterSurahState.value
        if (!st.isActive) return
        val clamped = positionMs.coerceIn(0L, st.durationMs.coerceAtLeast(positionMs.coerceAtLeast(0L)))
        activePlayer?.seekTo(clamped)
        _reciterSurahState.update { it.copy(positionMs = clamped) }
        persistCurrentReciterProgress(clamped, st.durationMs)
    }

    fun skipReciterSurahBy(deltaMs: Long) {
        val st = _reciterSurahState.value
        if (!st.isActive) return
        val curPos = activePlayer?.currentPosition?.coerceAtLeast(0L) ?: st.positionMs
        val maxDur = activePlayer?.duration?.takeIf { it > 0L } ?: st.durationMs
        val target = if (maxDur > 0L) (curPos + deltaMs).coerceIn(0L, maxDur) else (curPos + deltaMs).coerceAtLeast(0L)
        seekReciterSurahTo(target)
    }

    fun playNextReciterSurah() {
        val st = _reciterSurahState.value
        if (!st.isActive) return
        val rec = currentReciter ?: st.reciterId?.let { quranRepository.getReciter(it) } ?: return
        val list = st.availableSurahs.ifEmpty { (1..114).toList() }.distinct().sorted()
        val idx = list.indexOf(st.surahNumber)
        val nextNum = when {
            idx >= 0 && idx < list.lastIndex -> list[idx + 1]
            idx == -1 -> list.firstOrNull { it > st.surahNumber } ?: return
            else -> return
        }
        val nextName = quranRepository.getSurah(nextNum)?.name ?: "سورة $nextNum"
        val style = currentReciterStyle ?: ReciterStyle(
            id = st.styleId,
            name = st.styleName,
            server = st.serverUrl.ifBlank { rec.defaultServer },
            availableSurahs = list,
        )
        playReciterSurahMp3(rec, style, nextNum, nextName, startPositionMs = 0L)
    }

    fun playPreviousReciterSurah() {
        val st = _reciterSurahState.value
        if (!st.isActive) return
        val rec = currentReciter ?: st.reciterId?.let { quranRepository.getReciter(it) } ?: return
        val list = st.availableSurahs.ifEmpty { (1..114).toList() }
        val idx = list.indexOf(st.surahNumber)
        val prevNum = if (idx > 0) list[idx - 1] else return
        val prevName = quranRepository.getSurah(prevNum)?.name ?: "سورة $prevNum"
        val style = currentReciterStyle ?: ReciterStyle(
            id = st.styleId,
            name = st.styleName,
            server = st.serverUrl.ifBlank { rec.defaultServer },
            availableSurahs = list,
        )
        playReciterSurahMp3(rec, style, prevNum, prevName, startPositionMs = 0L)
    }

    fun cycleReciterSurahSpeed() {
        val st = _reciterSurahState.value
        if (!st.isActive) return
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
        val idx = speeds.indexOfFirst { it == st.playbackSpeed }
        val nextSpeed = speeds[(idx + 1) % speeds.size]
        activePlayer?.playbackParameters = PlaybackParameters(nextSpeed)
        _reciterSurahState.update { it.copy(playbackSpeed = nextSpeed) }
    }

    fun toggleReciterSurahRepeat() {
        val st = _reciterSurahState.value
        if (!st.isActive) return
        val next = !st.repeatSurah
        activePlayer?.repeatMode = if (next) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        _reciterSurahState.update { it.copy(repeatSurah = next) }
    }

    fun toggleReciterSurahAutoPlayNext() {
        val st = _reciterSurahState.value
        if (!st.isActive) return
        _reciterSurahState.update { it.copy(autoPlayNext = !it.autoPlayNext) }
    }

    fun stopReciterSurahMp3() {
        val st = _reciterSurahState.value
        if (st.isActive) {
            val pos = activePlayer?.currentPosition?.coerceAtLeast(0L) ?: st.positionMs
            val dur = activePlayer?.duration?.takeIf { it > 0L } ?: st.durationMs
            persistCurrentReciterProgress(pos, dur)
        }
        reciterPositionJob?.cancel()
        pendingReciterSeekMs = 0L
        activePlayer?.stop()
        activePlayer?.clearMediaItems()
        _reciterSurahState.value = ReciterSurahPlayerState()
    }

    fun singleDownloadKey(reciterId: String, styleId: Int, surahNumber: Int): String =
        "${reciterId}_${styleId}_$surahNumber"

    fun startSingleReciterSurahDownload(
        reciter: ReciterInfo,
        style: ReciterStyle,
        surahNumber: Int,
        onComplete: (Boolean, Boolean) -> Unit = { _, _ -> },
    ) {
        val key = singleDownloadKey(reciter.id, style.id, surahNumber)
        if (activeSingleDownloadJobs[key]?.isActive == true) return
        cancelledSingleDownloadKeys.remove(key)
        val job = scope.launch {
            val ok = downloadSingleReciterSurahMp3(reciter, style, surahNumber)
            val wasCancelled = cancelledSingleDownloadKeys.remove(key)
            activeSingleDownloadJobs.remove(key)
            onComplete(ok, wasCancelled)
        }
        activeSingleDownloadJobs[key] = job
    }

    fun cancelSingleReciterSurahDownload(reciterId: String, styleId: Int, surahNumber: Int) {
        val key = singleDownloadKey(reciterId, styleId, surahNumber)
        cancelledSingleDownloadKeys.add(key)
        activeSingleDownloadCalls.remove(key)?.cancel()
        activeSingleDownloadJobs.remove(key)?.cancel()
        _singleSurahDownloadProgress.update { it - key }
        runCatching {
            val outFile = reciterSurahMp3File(reciterId, styleId, surahNumber)
            File(outFile.parentFile, "${outFile.name}.tmp").delete()
        }
    }

    suspend fun downloadSingleReciterSurahMp3(
        reciter: ReciterInfo,
        style: ReciterStyle,
        surahNumber: Int,
    ): Boolean = withContext(Dispatchers.IO) {
        val outFile = reciterSurahMp3File(reciter.id, style.id, surahNumber)
        if (outFile.exists() && outFile.length() > 1024L) return@withContext true

        val key = singleDownloadKey(reciter.id, style.id, surahNumber)
        _singleSurahDownloadProgress.update { it + (key to -1f) }
        val tmp = File(outFile.parentFile, "${outFile.name}.tmp")

        val candidateUrls = listOfNotNull(
            style.server.takeIf { it.isNotBlank() }?.let { reciter.buildSurahUrl(surahNumber, it) },
            reciter.defaultServer.takeIf { it.isNotBlank() }?.let { reciter.buildSurahUrl(surahNumber, it) },
        ).distinct()

        var ok = false
        try {
            for (url in candidateUrls) {
                if (cancelledSingleDownloadKeys.contains(key)) break
                val attemptOk = runCatching {
                    val req = Request.Builder().url(url).build()
                    val call = okHttp.newCall(req)
                    activeSingleDownloadCalls[key] = call
                    call.execute().use { resp ->
                        if (!resp.isSuccessful) error("HTTP ${resp.code}")
                        val body = resp.body ?: error("Empty body")
                        val totalBytes = body.contentLength()
                        val buffer = ByteArray(8192)
                        var downloadedBytes = 0L
                        var lastEmitMs = 0L

                        FileOutputStream(tmp).use { fos ->
                            body.byteStream().use { input ->
                                while (true) {
                                    if (cancelledSingleDownloadKeys.contains(key)) {
                                        throw java.io.InterruptedIOException("Cancelled")
                                    }
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    fos.write(buffer, 0, read)
                                    downloadedBytes += read
                                    val now = System.currentTimeMillis()
                                    if (totalBytes > 0L && (now - lastEmitMs >= 90L || downloadedBytes >= totalBytes)) {
                                        lastEmitMs = now
                                        val frac = (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0.01f, 0.99f)
                                        _singleSurahDownloadProgress.update { it + (key to frac) }
                                    }
                                }
                            }
                        }
                        if (tmp.length() > 1024L) {
                            if (outFile.exists()) outFile.delete()
                            tmp.renameTo(outFile)
                            true
                        } else {
                            tmp.delete()
                            false
                        }
                    }
                }.getOrDefault(false)
                activeSingleDownloadCalls.remove(key)
                if (attemptOk) {
                    ok = true
                    break
                } else {
                    runCatching { tmp.delete() }
                }
            }
        } finally {
            activeSingleDownloadCalls.remove(key)
            _singleSurahDownloadProgress.update { it - key }
            if (!ok) runCatching { tmp.delete() }
        }

        if (ok) {
            _reciterDownloadRevision.update { it + 1 }
            _reciterSurahState.update { st ->
                if (st.isActive && st.reciterId == reciter.id && st.styleId == style.id && st.surahNumber == surahNumber) {
                    st.copy(isOffline = true)
                } else st
            }
        }
        ok
    }

    fun downloadFullMushafForReciter(reciter: ReciterInfo, style: ReciterStyle) {
        fullReciterDownloadJob?.cancel()
        fullReciterDownloadJob = scope.launch {
            val surahs = style.availableSurahs.ifEmpty { (1..114).toList() }
            var done = 0
            _fullReciterDownloadProgress.value = FullReciterDownloadProgress(
                reciterId = reciter.id,
                styleId = style.id,
                currentSurahNumber = surahs.firstOrNull() ?: 1,
                downloadedCount = 0,
                totalSurahs = surahs.size,
                inProgress = true,
            )
            var errorText: String? = null
            for (sNum in surahs) {
                _fullReciterDownloadProgress.value = FullReciterDownloadProgress(
                    reciterId = reciter.id,
                    styleId = style.id,
                    currentSurahNumber = sNum,
                    downloadedCount = done,
                    totalSurahs = surahs.size,
                    inProgress = true,
                )
                val ok = downloadSingleReciterSurahMp3(reciter, style, sNum)
                if (!ok) {
                    errorText = "توقف التحميل عند سورة $sNum. تم حفظ $done من ${surahs.size} سورة."
                    break
                }
                done++
            }
            _fullReciterDownloadProgress.value = FullReciterDownloadProgress(
                reciterId = reciter.id,
                styleId = style.id,
                currentSurahNumber = surahs.lastOrNull() ?: 114,
                downloadedCount = done,
                totalSurahs = surahs.size,
                inProgress = false,
                error = errorText,
            )
        }
    }

    fun cancelFullReciterDownload() {
        val active = _fullReciterDownloadProgress.value
        fullReciterDownloadJob?.cancel()
        if (active != null) {
            cancelSingleReciterSurahDownload(active.reciterId, active.styleId, active.currentSurahNumber)
        }
        _fullReciterDownloadProgress.value = null
    }

    suspend fun deleteReciterSurahMp3(reciterId: String, styleId: Int, surahNumber: Int) =
        withContext(Dispatchers.IO) {
            runCatching { reciterSurahMp3File(reciterId, styleId, surahNumber).delete() }
            _reciterDownloadRevision.update { it + 1 }
            _reciterSurahState.update { st ->
                if (st.isActive && st.reciterId == reciterId && st.styleId == styleId && st.surahNumber == surahNumber) {
                    st.copy(isOffline = false)
                } else st
            }
        }

    suspend fun prepareSurahAudioShareUri(
        reciter: ReciterInfo,
        style: ReciterStyle,
        surahNumber: Int,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val localFile = reciterSurahMp3File(reciter.id, style.id, surahNumber)
            val target = if (localFile.exists() && localFile.length() > 1024L) {
                localFile
            } else {
                val ok = downloadSingleReciterSurahMp3(reciter, style, surahNumber)
                if (!ok) error("تعذر تحميل ملف السورة الصوتي")
                localFile
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
        }
    }

    suspend fun prepareDownloadedSurahShareUri(
        reciter: ReciterInfo,
        surahNumber: Int,
    ): Result<Uri> {
        val defaultStyle = ReciterStyle(
            id = 1,
            name = reciter.style,
            server = reciter.defaultServer,
            availableSurahs = (1..114).toList(),
        )
        return prepareSurahAudioShareUri(reciter, defaultStyle, surahNumber)
    }

    fun release() {
        loadQueueJob?.cancel()
        downloadJob?.cancel()
        fullReciterDownloadJob?.cancel()
        fullAyahQuranJob?.cancel()
        activeSingleDownloadCalls.values.forEach { runCatching { it.cancel() } }
        activeSingleDownloadCalls.clear()
        activeSingleDownloadJobs.values.forEach { it.cancel() }
        activeSingleDownloadJobs.clear()
        reciterPositionJob?.cancel()
        activePlayer?.removeListener(playerListener)
        localFallbackPlayer?.release()
        localFallbackPlayer = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
    }
}
