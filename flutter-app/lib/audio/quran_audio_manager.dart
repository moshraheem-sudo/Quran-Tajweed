import 'dart:async';
import 'dart:io';
import 'package:audio_session/audio_session.dart';
import 'package:flutter/foundation.dart';
import 'package:http/http.dart' as http;
import 'package:just_audio/just_audio.dart';
import 'package:path_provider/path_provider.dart';
import 'package:share_plus/share_plus.dart';
import '../data/quran_repository.dart';
import '../engine/tajweed_engine.dart';
import '../models/noor_feature_models.dart';
import '../models/quran_models.dart';

enum RepeatModeState {
  off('إيقاف التكرار'),
  repeatAyah('تكرار الآية'),
  repeatSurah('تكرار السورة');

  const RepeatModeState(this.arabicLabel);
  final String arabicLabel;
}

class SurahDownloadProgress {
  const SurahDownloadProgress({
    required this.surahNumber,
    required this.downloadedAyahs,
    required this.totalAyahs,
    required this.inProgress,
    this.error,
  });

  final int surahNumber;
  final int downloadedAyahs;
  final int totalAyahs;
  final bool inProgress;
  final String? error;
}

class ReciterSurahPlayerState {
  const ReciterSurahPlayerState({
    this.isActive = false,
    this.isPlaying = false,
    this.isBuffering = false,
    this.isOffline = false,
    this.reciter,
    this.style,
    this.surahNumber = 0,
    this.surahName = '',
    this.positionMs = 0,
    this.durationMs = 0,
    this.playbackSpeed = 1.0,
    this.repeatSurah = false,
    this.autoPlayNext = true,
    this.errorMessage,
  });

  final bool isActive;
  final bool isPlaying;
  final bool isBuffering;
  final bool isOffline;
  final ReciterInfo? reciter;
  final ReciterStyle? style;
  final int surahNumber;
  final String surahName;
  final int positionMs;
  final int durationMs;
  final double playbackSpeed;
  final bool repeatSurah;
  final bool autoPlayNext;
  final String? errorMessage;

  ReciterSurahPlayerState copyWith({
    bool? isActive,
    bool? isPlaying,
    bool? isBuffering,
    bool? isOffline,
    ReciterInfo? reciter,
    ReciterStyle? style,
    int? surahNumber,
    String? surahName,
    int? positionMs,
    int? durationMs,
    double? playbackSpeed,
    bool? repeatSurah,
    bool? autoPlayNext,
    String? errorMessage,
    bool clearError = false,
  }) =>
      ReciterSurahPlayerState(
        isActive: isActive ?? this.isActive,
        isPlaying: isPlaying ?? this.isPlaying,
        isBuffering: isBuffering ?? this.isBuffering,
        isOffline: isOffline ?? this.isOffline,
        reciter: reciter ?? this.reciter,
        style: style ?? this.style,
        surahNumber: surahNumber ?? this.surahNumber,
        surahName: surahName ?? this.surahName,
        positionMs: positionMs ?? this.positionMs,
        durationMs: durationMs ?? this.durationMs,
        playbackSpeed: playbackSpeed ?? this.playbackSpeed,
        repeatSurah: repeatSurah ?? this.repeatSurah,
        autoPlayNext: autoPlayNext ?? this.autoPlayNext,
        errorMessage: clearError ? null : (errorMessage ?? this.errorMessage),
      );
}

class FullReciterDownloadProgress {
  const FullReciterDownloadProgress({
    required this.reciterId,
    required this.styleId,
    required this.completedSurahs,
    required this.totalSurahs,
    required this.currentSurahNumber,
    required this.inProgress,
    this.error,
  });

  final String reciterId;
  final int styleId;
  final int completedSurahs;
  final int totalSurahs;
  final int currentSurahNumber;
  final bool inProgress;
  final String? error;
}

class FullAyahQuranDownloadProgress {
  const FullAyahQuranDownloadProgress({
    required this.reciterId,
    required this.currentSurahNumber,
    required this.completedSurahs,
    required this.totalSurahs,
    required this.currentAyahDownloaded,
    required this.currentSurahTotalAyahs,
    required this.inProgress,
    this.error,
  });

  final String reciterId;
  final int currentSurahNumber;
  final int completedSurahs;
  final int totalSurahs;
  final int currentAyahDownloaded;
  final int currentSurahTotalAyahs;
  final bool inProgress;
  final String? error;
}

class OfflineReciterStats {
  const OfflineReciterStats({
    required this.totalAppAudioBytes,
    required this.totalAppAyahFiles,
    required this.reciterAudioBytes,
    required this.reciterSurahCounts,
  });

  final int totalAppAudioBytes;
  final int totalAppAyahFiles;
  final int reciterAudioBytes;
  final Map<String, int> reciterSurahCounts;
}

/// Real gapless synchronized audio recitation manager using just_audio ConcatenatingAudioSource.
/// Mirrors Android QuranAudioManager.kt 1:1:
/// - Full-Surah gapless playlist with native background pre-buffering.
/// - Real-time Ayah synchronization via currentIndexStream.
/// - Seamless cross-Surah continuation when RepeatModeState.off finishes a Surah.
/// - Offline per-Surah MP3 download, cache playback, and deletion.
class QuranAudioManager extends ChangeNotifier {
  QuranAudioManager(this._repository) {
    _initPlayer();
  }

  final QuranRepository _repository;
  final AudioPlayer _player = AudioPlayer();
  final AudioPlayer _surahPlayer = AudioPlayer();

  bool _isActive = false;
  bool _isPlaying = false;
  bool _isBuffering = false;
  bool _playingFromOfflineFile = false;
  double _playbackSpeed = 1.0;
  RepeatModeState _repeatMode = RepeatModeState.off;
  ReciterInfo? _reciter;
  Ayah? _currentAyah;
  String _currentSurahName = '';
  String? _errorMessage;

  List<Ayah> _playlistAyahs = const [];
  int _activeSurahNumber = 0;
  int _playGeneration = 0;
  bool _isLoadingPlaylist = false;
  double? _pendingAyahSeekFraction;

  SurahDownloadProgress? _downloadProgress;
  bool _cancelDownloadRequested = false;

  ReciterSurahPlayerState _reciterSurahState = const ReciterSurahPlayerState();
  FullReciterDownloadProgress? _fullReciterDownloadProgress;
  FullAyahQuranDownloadProgress? _fullAyahQuranProgress;
  bool _cancelFullAyahQuranRequested = false;
  bool _cancelFullReciterDownloadRequested = false;
  int _reciterDownloadRevision = 0;
  int _lastPersistedReciterAtMs = 0;
  bool _handlingReciterSurahCompletion = false;

  /// Real-time per-surah download progress map: key = '${reciterId}_${styleId}_$surahNumber' -> 0.0..1.0 (-1.0 indeterminate).
  final Map<String, double> _singleSurahDownloadProgress = {};
  final Map<String, http.Client> _activeDownloadClients = {};
  final Set<String> _cancelledSingleDownloads = {};

  ValueChanged<LastReciterPlayback>? onLastReciterPlaybackUpdated;

  bool get isActive => _isActive;
  bool get isPlaying => _isPlaying;
  bool get isBuffering => _isBuffering;
  bool get playingFromOfflineFile => _playingFromOfflineFile;
  double get playbackSpeed => _playbackSpeed;
  RepeatModeState get repeatMode => _repeatMode;
  ReciterInfo? get reciter => _reciter;
  Ayah? get currentAyah => _currentAyah;
  String get currentSurahName => _currentSurahName;
  String? get errorMessage => _errorMessage;
  SurahDownloadProgress? get downloadProgress => _downloadProgress;
  ReciterSurahPlayerState get reciterSurahState => _reciterSurahState;
  FullReciterDownloadProgress? get fullReciterDownloadProgress => _fullReciterDownloadProgress;
  FullAyahQuranDownloadProgress? get fullAyahQuranProgress => _fullAyahQuranProgress;
  int get reciterDownloadRevision => _reciterDownloadRevision;
  Map<String, double> get singleSurahDownloadProgress =>
      Map.unmodifiable(_singleSurahDownloadProgress);
  String singleDownloadKey(String reciterId, int styleId, int surahNumber) =>
      '${reciterId}_${styleId}_$surahNumber';

  Future<void> _initPlayer() async {
    final session = await AudioSession.instance;
    await session.configure(const AudioSessionConfiguration.speech());

    _player.playerStateStream.listen((state) {
      _isPlaying = state.playing;
      _isBuffering = state.processingState == ProcessingState.loading ||
          state.processingState == ProcessingState.buffering;

      if (state.processingState == ProcessingState.ready && _pendingAyahSeekFraction != null) {
        final dur = _player.duration;
        if (dur != null && dur > Duration.zero) {
          final frac = _pendingAyahSeekFraction!;
          _pendingAyahSeekFraction = null;
          final targetMs = (dur.inMilliseconds * frac)
              .round()
              .clamp(0, (dur.inMilliseconds - 1500).clamp(0, 1 << 30));
          if (targetMs > 0) {
            _player.seek(Duration(milliseconds: targetMs));
          }
        }
      }

      if (_isActive &&
          !_isLoadingPlaylist &&
          state.processingState == ProcessingState.completed &&
          _repeatMode == RepeatModeState.off &&
          _activeSurahNumber >= 1 &&
          _activeSurahNumber <= 113) {
        final nextSurahAyahs = _repository.getAyahsOfSurah(_activeSurahNumber + 1);
        final rec = _reciter;
        if (nextSurahAyahs.isNotEmpty && rec != null) {
          playAyah(nextSurahAyahs.first, rec, repeatOnly: false);
        }
      }
      notifyListeners();
    });

    _player.currentIndexStream.listen((index) async {
      if (_isLoadingPlaylist || _pendingAyahSeekFraction != null) return;
      if (index != null && index >= 0 && index < _playlistAyahs.length) {
        final ayah = _playlistAyahs[index];
        _currentAyah = ayah;
        _currentSurahName = _repository.getSurah(ayah.surahNumber)?.name ?? '';
        final rec = _reciter;
        if (rec != null) {
          final localFile = await _localAyahFile(rec.id, ayah.surahNumber, ayah.ayahNumber);
          _playingFromOfflineFile = await localFile.exists();
        }
        notifyListeners();
      }
    });

    _surahPlayer.playerStateStream.listen((state) {
      if (!_reciterSurahState.isActive) return;
      final wasPlaying = _reciterSurahState.isPlaying;
      _reciterSurahState = _reciterSurahState.copyWith(
        isPlaying: state.playing,
        isBuffering: state.processingState == ProcessingState.loading ||
            state.processingState == ProcessingState.buffering,
      );
      if (wasPlaying && !state.playing) {
        _persistCurrentReciterPlayback(force: true);
      }
      if (state.processingState == ProcessingState.completed) {
        _reciterSurahState = _reciterSurahState.copyWith(isPlaying: false);
        _handleReciterSurahCompleted();
      }
      notifyListeners();
    });

    _surahPlayer.durationStream.listen((dur) {
      if (!_reciterSurahState.isActive || dur == null) return;
      final durMs = dur.inMilliseconds.clamp(0, 1 << 30);
      if (durMs != _reciterSurahState.durationMs) {
        _reciterSurahState = _reciterSurahState.copyWith(durationMs: durMs);
        notifyListeners();
      }
    });

    _surahPlayer.positionStream.listen((pos) {
      if (!_reciterSurahState.isActive) return;
      final posMs = pos.inMilliseconds.clamp(0, 1 << 30);
      final durMs = (_surahPlayer.duration?.inMilliseconds ?? _reciterSurahState.durationMs)
          .clamp(0, 1 << 30);
      if ((posMs - _reciterSurahState.positionMs).abs() >= 250 ||
          durMs != _reciterSurahState.durationMs) {
        _reciterSurahState = _reciterSurahState.copyWith(
          positionMs: posMs,
          durationMs: durMs,
        );
        notifyListeners();
      }
      _persistCurrentReciterPlayback(force: false);
    });
  }

  void _persistCurrentReciterPlayback({bool force = false}) {
    final st = _reciterSurahState;
    final rec = st.reciter;
    final style = st.style;
    if (!st.isActive || rec == null || style == null || st.surahNumber <= 0) return;
    final now = DateTime.now().millisecondsSinceEpoch;
    if (!force && now - _lastPersistedReciterAtMs < 4000) return;
    _lastPersistedReciterAtMs = now;
    onLastReciterPlaybackUpdated?.call(
      LastReciterPlayback(
        reciterId: rec.id,
        reciterName: rec.arabicName,
        styleId: style.id,
        styleName: style.displayName,
        serverUrl: style.cleanServer,
        surahNumber: st.surahNumber,
        surahName: st.surahName,
        positionMs: st.positionMs,
        durationMs: st.durationMs,
        updatedAtMs: now,
      ),
    );
  }

  Future<void> _handleReciterSurahCompleted() async {
    if (_handlingReciterSurahCompletion) return;
    final st = _reciterSurahState;
    if (!st.isActive || st.repeatSurah || !st.autoPlayNext) return;
    _handlingReciterSurahCompletion = true;
    try {
      await playNextReciterSurah();
    } finally {
      _handlingReciterSurahCompletion = false;
    }
  }

  static final RegExp _arabicMarksRegex = RegExp(
    r'[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640\u200B-\u200F\uFEFF]',
  );

  double? _computeAyahSeekFraction(List<Ayah> ayahs, int startIdx) {
    if (ayahs.isEmpty || startIdx <= 0) return null;
    final clamped = startIdx.clamp(0, ayahs.length - 1);
    final surahNum = ayahs.first.surahNumber;
    final int openingWeight = (surahNum != 1 && surahNum != 9) ? 40 : 16;
    int prefixWeight = openingWeight;
    int totalWeight = openingWeight;
    for (int i = 0; i < ayahs.length; i++) {
      final stripped = ayahs[i].uthmaniText.replaceAll(_arabicMarksRegex, '');
      final spokenLetters = stripped.replaceAll(RegExp(r'\s+'), '').length;
      final weight = (spokenLetters < 4 ? 4 : spokenLetters) + 14;
      if (i < clamped) prefixWeight += weight;
      totalWeight += weight;
    }
    if (totalWeight <= 0) return null;
    return (prefixWeight / totalWeight).clamp(0.01, 0.97);
  }

  Future<void> playAyah(
    Ayah startAyah,
    ReciterInfo reciter, {
    bool repeatOnly = false,
  }) async {
    final gen = ++_playGeneration;
    _isLoadingPlaylist = true;
    _pendingAyahSeekFraction = null;

    if (_reciterSurahState.isActive) {
      await stopReciterSurahMp3();
      if (gen != _playGeneration) return;
    }
    await _player.stop();
    if (gen != _playGeneration) return;

    _errorMessage = null;
    _reciter = reciter;
    _activeSurahNumber = startAyah.surahNumber;
    _repeatMode = repeatOnly ? RepeatModeState.repeatAyah : RepeatModeState.off;
    _playlistAyahs = _repository.getAyahsOfSurah(startAyah.surahNumber);
    final startIdx = _playlistAyahs
        .indexWhere((a) => a.ayahNumber == startAyah.ayahNumber)
        .clamp(0, (_playlistAyahs.length - 1).clamp(0, 9999));

    _isActive = true;
    _currentAyah = startAyah;
    _currentSurahName = _repository.getSurah(startAyah.surahNumber)?.name ?? '';
    notifyListeners();

    try {
      final base = await getApplicationDocumentsDirectory();
      if (gen != _playGeneration) return;
      final existingLocal = <String, String>{};
      for (final dirPath in [
        '${base.path}/audio/${reciter.id}',
        '${base.path}/recitations/${reciter.id}',
      ]) {
        final recDir = Directory(dirPath);
        if (await recDir.exists()) {
          await for (final entity in recDir.list()) {
            if (entity is File) {
              final len = await entity.length();
              if (len > 1000) {
                final name = entity.path.split(Platform.pathSeparator).last;
                existingLocal.putIfAbsent(name, () => entity.path);
              }
            }
          }
        }
      }
      if (gen != _playGeneration) return;

      bool anyOfflineAyah = false;
      final children = <AudioSource>[];
      for (final ayah in _playlistAyahs) {
        final fName = reciter.ayahFileName(ayah.surahNumber, ayah.ayahNumber);
        final localPath = existingLocal[fName];
        if (localPath != null) {
          anyOfflineAyah = true;
          children.add(AudioSource.file(localPath));
        } else {
          children.add(AudioSource.uri(Uri.parse(reciter.buildAyahUrl(ayah.surahNumber, ayah.ayahNumber))));
        }
      }

      // Only shortcut directly to single full-surah MP3 when starting at Ayah 1 (startIdx == 0).
      // When startIdx > 0, always use the exact per-ayah playlist so playback starts on that Ayah.
      if (!anyOfflineAyah && startIdx == 0) {
        final offlineSurahFile = await findAnyOfflineSurahMp3(reciter.id, startAyah.surahNumber);
        if (gen != _playGeneration) return;
        if (offlineSurahFile != null) {
          _playingFromOfflineFile = true;
          _isLoadingPlaylist = false;
          await _player.setAudioSource(AudioSource.file(offlineSurahFile.path));
          await _player.setLoopMode(
            _repeatMode == RepeatModeState.repeatSurah ? LoopMode.one : LoopMode.off,
          );
          await _player.setSpeed(_playbackSpeed);
          await _player.play();
          notifyListeners();
          return;
        }
      }

      final startFileName = reciter.ayahFileName(startAyah.surahNumber, startAyah.ayahNumber);
      _playingFromOfflineFile = existingLocal.containsKey(startFileName);

      final playlist = ConcatenatingAudioSource(children: children);
      await _player.setAudioSource(playlist, initialIndex: startIdx, initialPosition: Duration.zero);
      if (gen != _playGeneration) return;
      _isLoadingPlaylist = false;
      _currentAyah = startAyah;
      await _applyLoopMode();
      await _player.setSpeed(_playbackSpeed);
      await _player.play();
      notifyListeners();
    } catch (_) {
      if (gen != _playGeneration) return;
      _isLoadingPlaylist = false;
      final offlineSurahFile = await findAnyOfflineSurahMp3(reciter.id, startAyah.surahNumber);
      if (gen != _playGeneration) return;
      if (offlineSurahFile != null) {
        try {
          _playingFromOfflineFile = true;
          _pendingAyahSeekFraction = _computeAyahSeekFraction(_playlistAyahs, startIdx);
          await _player.setAudioSource(AudioSource.file(offlineSurahFile.path));
          await _player.setLoopMode(LoopMode.off);
          await _player.setSpeed(_playbackSpeed);
          await _player.play();
          _errorMessage = null;
          notifyListeners();
          return;
        } catch (_) {
          _pendingAyahSeekFraction = null;
        }
      }
      if (reciter.defaultServer.isNotEmpty) {
        try {
          final fallbackUrl = reciter.buildSurahUrl(startAyah.surahNumber);
          _pendingAyahSeekFraction = _computeAyahSeekFraction(_playlistAyahs, startIdx);
          await _player.setAudioSource(AudioSource.uri(Uri.parse(fallbackUrl)));
          await _player.setLoopMode(LoopMode.off);
          await _player.setSpeed(_playbackSpeed);
          await _player.play();
          _errorMessage = null;
          notifyListeners();
          return;
        } catch (_) {
          _pendingAyahSeekFraction = null;
        }
      }
      _errorMessage = 'تعذر تشغيل التلاوة — تحقق من الاتصال أو اختر قارئاً آخر.';
      notifyListeners();
    }
  }

  Future<void> togglePlayPause() async {
    if (_player.playing) {
      await _player.pause();
    } else {
      await _player.play();
    }
  }

  Future<void> skipNextAyah() async {
    if (_player.hasNext) {
      await _player.seekToNext();
    } else if (_activeSurahNumber < 114 && _reciter != null) {
      final next = _repository.getAyahsOfSurah(_activeSurahNumber + 1);
      if (next.isNotEmpty) {
        await playAyah(next.first, _reciter!);
      }
    }
  }

  Future<void> skipPreviousAyah() async {
    if (_player.hasPrevious) {
      await _player.seekToPrevious();
    } else if (_activeSurahNumber > 1 && _reciter != null) {
      final prev = _repository.getAyahsOfSurah(_activeSurahNumber - 1);
      if (prev.isNotEmpty) {
        await playAyah(prev.last, _reciter!);
      }
    }
  }

  Future<void> cycleRepeatMode() async {
    final nextIdx = (_repeatMode.index + 1) % RepeatModeState.values.length;
    _repeatMode = RepeatModeState.values[nextIdx];
    await _applyLoopMode();
    notifyListeners();
  }

  Future<void> cyclePlaybackSpeed() async {
    const speeds = [0.75, 1.0, 1.25, 1.5];
    final nextIdx = (speeds.indexOf(_playbackSpeed) + 1) % speeds.length;
    _playbackSpeed = speeds[nextIdx];
    await _player.setSpeed(_playbackSpeed);
    notifyListeners();
  }

  Future<void> stopAndDismiss() async {
    await _player.stop();
    _isActive = false;
    _isPlaying = false;
    _currentAyah = null;
    _errorMessage = null;
    notifyListeners();
  }

  Future<void> _applyLoopMode() async {
    switch (_repeatMode) {
      case RepeatModeState.off:
        await _player.setLoopMode(LoopMode.off);
      case RepeatModeState.repeatAyah:
        await _player.setLoopMode(LoopMode.one);
      case RepeatModeState.repeatSurah:
        await _player.setLoopMode(LoopMode.all);
    }
  }

  // --- Offline Per-Surah Audio Downloads ---

  Future<File> _localAyahFile(String reciterId, int surah, int ayah) async {
    final base = await getApplicationDocumentsDirectory();
    final dir = Directory('${base.path}/audio/$reciterId');
    if (!await dir.exists()) await dir.create(recursive: true);
    final s = surah.toString().padLeft(3, '0');
    final a = ayah.toString().padLeft(3, '0');
    return File('${dir.path}/$s$a.mp3');
  }

  Future<int> countDownloadedAyahsForSurah(String reciterId, int surah) async {
    final ayahs = _repository.getAyahsOfSurah(surah);
    int count = 0;
    for (final a in ayahs) {
      final f = await _localAyahFile(reciterId, surah, a.ayahNumber);
      if (await f.exists() && await f.length() > 1000) count++;
    }
    return count;
  }

  Future<void> downloadSurah(String reciterId, int surahNumber) async {
    final reciter = _repository.getReciter(reciterId);
    final ayahs = _repository.getAyahsOfSurah(surahNumber);
    _cancelDownloadRequested = false;
    int done = 0;

    _downloadProgress = SurahDownloadProgress(
      surahNumber: surahNumber,
      downloadedAyahs: 0,
      totalAyahs: ayahs.length,
      inProgress: true,
    );
    notifyListeners();

    for (final ayah in ayahs) {
      if (_cancelDownloadRequested) {
        _downloadProgress = null;
        notifyListeners();
        return;
      }
      final file = await _localAyahFile(reciter.id, surahNumber, ayah.ayahNumber);
      if (!await file.exists() || await file.length() <= 1000) {
        try {
          final resp = await http
              .get(Uri.parse(reciter.buildAyahUrl(surahNumber, ayah.ayahNumber)))
              .timeout(const Duration(seconds: 25));
          if (resp.statusCode != 200) throw Exception('HTTP ${resp.statusCode}');
          await file.writeAsBytes(resp.bodyBytes, flush: true);
        } catch (_) {
          _downloadProgress = SurahDownloadProgress(
            surahNumber: surahNumber,
            downloadedAyahs: done,
            totalAyahs: ayahs.length,
            inProgress: false,
            error: 'تعذر إكمال تنزيل السورة — تحقق من اتصال الإنترنت.',
          );
          notifyListeners();
          return;
        }
      }
      done++;
      _downloadProgress = SurahDownloadProgress(
        surahNumber: surahNumber,
        downloadedAyahs: done,
        totalAyahs: ayahs.length,
        inProgress: true,
      );
      notifyListeners();
    }

    _downloadProgress = null;
    notifyListeners();
  }

  void cancelDownload() {
    _cancelDownloadRequested = true;
  }

  Future<void> downloadFullQuranAyahs(String reciterId) async {
    final reciter = _repository.getReciter(reciterId);
    final allSurahs = _repository.surahs;
    if (allSurahs.isEmpty) return;
    _cancelFullAyahQuranRequested = false;
    int completedSurahs = 0;

    _fullAyahQuranProgress = FullAyahQuranDownloadProgress(
      reciterId: reciterId,
      currentSurahNumber: allSurahs.first.number,
      completedSurahs: 0,
      totalSurahs: allSurahs.length,
      currentAyahDownloaded: 0,
      currentSurahTotalAyahs: allSurahs.first.ayahCount,
      inProgress: true,
    );
    notifyListeners();

    for (final surah in allSurahs) {
      final ayahs = _repository.getAyahsOfSurah(surah.number);
      int ayahsDone = 0;
      for (final ayah in ayahs) {
        if (_cancelFullAyahQuranRequested) {
          _fullAyahQuranProgress = null;
          notifyListeners();
          return;
        }
        final file = await _localAyahFile(reciter.id, surah.number, ayah.ayahNumber);
        if (!await file.exists() || await file.length() <= 512) {
          try {
            final resp = await http
                .get(Uri.parse(reciter.buildAyahUrl(surah.number, ayah.ayahNumber)))
                .timeout(const Duration(seconds: 25));
            if (resp.statusCode != 200 || resp.bodyBytes.length <= 512) {
              throw Exception('HTTP ${resp.statusCode}');
            }
            await file.writeAsBytes(resp.bodyBytes, flush: true);
          } catch (_) {
            _fullAyahQuranProgress = FullAyahQuranDownloadProgress(
              reciterId: reciterId,
              currentSurahNumber: surah.number,
              completedSurahs: completedSurahs,
              totalSurahs: allSurahs.length,
              currentAyahDownloaded: ayahsDone,
              currentSurahTotalAyahs: ayahs.length,
              inProgress: false,
              error: 'توقف التحميل عند ${surah.name}. تم حفظ $completedSurahs من ${allSurahs.length} سورة.',
            );
            notifyListeners();
            return;
          }
        }
        ayahsDone++;
        _fullAyahQuranProgress = FullAyahQuranDownloadProgress(
          reciterId: reciterId,
          currentSurahNumber: surah.number,
          completedSurahs: completedSurahs,
          totalSurahs: allSurahs.length,
          currentAyahDownloaded: ayahsDone,
          currentSurahTotalAyahs: ayahs.length,
          inProgress: true,
        );
        notifyListeners();
      }
      completedSurahs++;
      _reciterDownloadRevision++;
    }

    _fullAyahQuranProgress = FullAyahQuranDownloadProgress(
      reciterId: reciterId,
      currentSurahNumber: allSurahs.last.number,
      completedSurahs: completedSurahs,
      totalSurahs: allSurahs.length,
      currentAyahDownloaded: 0,
      currentSurahTotalAyahs: 0,
      inProgress: false,
    );
    _reciterDownloadRevision++;
    notifyListeners();
  }

  void cancelFullQuranAyahDownload() {
    _cancelFullAyahQuranRequested = true;
    _fullAyahQuranProgress = null;
    notifyListeners();
  }

  Future<void> deleteSurahDownloads(String reciterId, int surahNumber) async {
    final ayahs = _repository.getAyahsOfSurah(surahNumber);
    for (final a in ayahs) {
      final f = await _localAyahFile(reciterId, surahNumber, a.ayahNumber);
      if (await f.exists()) await f.delete();
    }
    final fullMp3 = await findAnyOfflineSurahMp3(reciterId, surahNumber);
    if (fullMp3 != null && await fullMp3.exists()) {
      await fullMp3.delete();
    }
    _reciterDownloadRevision++;
    notifyListeners();
  }

  Future<void> deleteAllAudioForReciter(String reciterId) async {
    final base = await getApplicationDocumentsDirectory();
    final ayahDir = Directory('${base.path}/audio/$reciterId');
    if (await ayahDir.exists()) {
      await ayahDir.delete(recursive: true);
    }
    final recRoot = Directory('${base.path}/recitations');
    if (await recRoot.exists()) {
      for (final entity in recRoot.listSync().whereType<Directory>()) {
        final name = entity.path.split(Platform.pathSeparator).last;
        if (name.startsWith('${reciterId}_')) {
          await entity.delete(recursive: true);
        }
      }
    }
    _reciterDownloadRevision++;
    notifyListeners();
  }

  Future<File?> findAnyOfflineSurahMp3(String reciterId, int surahNumber) async {
    final base = await getApplicationDocumentsDirectory();
    final recRoot = Directory('${base.path}/recitations');
    if (!await recRoot.exists()) return null;
    final s = surahNumber.toString().padLeft(3, '0');
    for (final entity in recRoot.listSync().whereType<Directory>()) {
      final name = entity.path.split(Platform.pathSeparator).last;
      if (name.startsWith('${reciterId}_')) {
        final f = File('${entity.path}/$s.mp3');
        if (await f.exists() && await f.length() > 2000) return f;
      }
    }
    return null;
  }

  Future<OfflineReciterStats> getOfflineStats(String activeReciterId) async {
    final base = await getApplicationDocumentsDirectory();
    int totalBytes = 0;
    int totalFiles = 0;
    int activeReciterBytes = 0;
    final Map<String, int> reciterCounts = {};

    final surahs = _repository.surahs;
    final ayahRoot = Directory('${base.path}/audio');
    final Map<String, Map<int, int>> ayahSurahFileCount = {};

    if (await ayahRoot.exists()) {
      for (final recDir in ayahRoot.listSync().whereType<Directory>()) {
        final recId = recDir.path.split(Platform.pathSeparator).last;
        final counts = <int, int>{};
        for (final f in recDir.listSync().whereType<File>()) {
          if (!f.path.endsWith('.mp3')) continue;
          final len = f.lengthSync();
          if (len <= 512) continue;
          totalBytes += len;
          totalFiles++;
          if (recId == activeReciterId) activeReciterBytes += len;
          final fname = f.path.split(Platform.pathSeparator).last;
          if (fname.length >= 6) {
            final sNum = int.tryParse(fname.substring(0, 3));
            if (sNum != null) counts[sNum] = (counts[sNum] ?? 0) + 1;
          }
        }
        ayahSurahFileCount[recId] = counts;
      }
    }

    final recRoot = Directory('${base.path}/recitations');
    final Map<String, Set<int>> fullSurahSets = {};
    if (await recRoot.exists()) {
      for (final dir in recRoot.listSync().whereType<Directory>()) {
        final dirName = dir.path.split(Platform.pathSeparator).last;
        final idx = dirName.lastIndexOf('_');
        final recId = idx > 0 ? dirName.substring(0, idx) : dirName;
        final set = fullSurahSets.putIfAbsent(recId, () => <int>{});
        for (final f in dir.listSync().whereType<File>()) {
          if (!f.path.endsWith('.mp3')) continue;
          final len = f.lengthSync();
          if (len <= 2000) continue;
          totalBytes += len;
          totalFiles++;
          if (recId == activeReciterId) activeReciterBytes += len;
          final fname = f.path.split(Platform.pathSeparator).last;
          final sNum = int.tryParse(fname.replaceAll('.mp3', ''));
          if (sNum != null) set.add(sNum);
        }
      }
    }

    for (final rec in _repository.reciters) {
      final ayahCounts = ayahSurahFileCount[rec.id] ?? const {};
      final fullSet = fullSurahSets[rec.id] ?? const {};
      int c = 0;
      for (final s in surahs) {
        if ((ayahCounts[s.number] ?? 0) >= s.ayahCount || fullSet.contains(s.number)) {
          c++;
        }
      }
      reciterCounts[rec.id] = c;
    }

    return OfflineReciterStats(
      totalAppAudioBytes: totalBytes,
      totalAppAyahFiles: totalFiles,
      reciterAudioBytes: activeReciterBytes,
      reciterSurahCounts: reciterCounts,
    );
  }

  // --- Share Single Ayah as Real MP3 Audio (Noor Al-Atra parity) ---

  Future<String?> shareAyahAudio(Ayah ayah, Surah surah, ReciterInfo reciter) async {
    try {
      File file = await _localAyahFile(reciter.id, ayah.surahNumber, ayah.ayahNumber);
      if (!await file.exists() || await file.length() <= 1000) {
        final tempDir = await getTemporaryDirectory();
        final shareDir = Directory('${tempDir.path}/shared_audio');
        if (!await shareDir.exists()) await shareDir.create(recursive: true);
        final s = ayah.surahNumber.toString().padLeft(3, '0');
        final a = ayah.ayahNumber.toString().padLeft(3, '0');
        file = File('${shareDir.path}/${reciter.id}_$s$a.mp3');
        if (!await file.exists() || await file.length() <= 1000) {
          final candidates = <String>[
            reciter.buildAyahUrl(ayah.surahNumber, ayah.ayahNumber),
            'https://everyayah.com/data/Alafasy_128kbps/$s$a.mp3',
            'https://everyayah.com/data/Husary_128kbps/$s$a.mp3',
          ];
          bool ok = false;
          for (final url in candidates) {
            try {
              final resp = await http.get(Uri.parse(url)).timeout(const Duration(seconds: 25));
              if (resp.statusCode == 200 && resp.bodyBytes.length > 512) {
                await file.writeAsBytes(resp.bodyBytes, flush: true);
                ok = true;
                break;
              }
            } catch (_) {}
          }
          if (!ok) return 'تعذر تحميل صوت الآية — تحقق من الاتصال بالإنترنت.';
        }
      }
      await Share.shareXFiles(
        [XFile(file.path, mimeType: 'audio/mpeg')],
        text:
            '${surah.name} — الآية ${TajweedEngine.toArabicDigits(ayah.ayahNumber)}\nبصوت القارئ: ${reciter.arabicName}\nصوت القرءان',
      );
      return null;
    } catch (_) {
      return 'تعذر مشاركة صوت الآية — تحقق من اتصال الإنترنت.';
    }
  }

  // --- Full-Surah Reciter MP3 Playback, Downloads & Sharing (mp3quran.net) ---

  Future<File> _localReciterSurahFile(String reciterId, int styleId, int surahNumber) async {
    final base = await getApplicationDocumentsDirectory();
    final dir = Directory('${base.path}/recitations/${reciterId}_$styleId');
    if (!await dir.exists()) await dir.create(recursive: true);
    final s = surahNumber.toString().padLeft(3, '0');
    return File('${dir.path}/$s.mp3');
  }

  Future<bool> isReciterSurahMp3Downloaded(
    String reciterId,
    int styleId,
    int surahNumber,
  ) async {
    final f = await _localReciterSurahFile(reciterId, styleId, surahNumber);
    return await f.exists() && await f.length() > 2000;
  }

  Future<int> countDownloadedReciterSurahMp3s(String reciterId, {int? styleId}) async {
    final base = await getApplicationDocumentsDirectory();
    final root = Directory('${base.path}/recitations');
    if (!await root.exists()) return 0;
    if (styleId != null) {
      final dir = Directory('${root.path}/${reciterId}_$styleId');
      if (!await dir.exists()) return 0;
      return dir
          .listSync()
          .whereType<File>()
          .where((f) => f.path.endsWith('.mp3') && f.lengthSync() > 2000)
          .length;
    }
    int count = 0;
    for (final entity in root.listSync().whereType<Directory>()) {
      final name = entity.path.split(Platform.pathSeparator).last;
      if (name.startsWith('${reciterId}_')) {
        count += entity
            .listSync()
            .whereType<File>()
            .where((f) => f.path.endsWith('.mp3') && f.lengthSync() > 2000)
            .length;
      }
    }
    return count;
  }

  Future<void> playReciterSurahMp3({
    required ReciterInfo reciter,
    required ReciterStyle style,
    required int surahNumber,
    required String surahName,
    int startPositionMs = 0,
  }) async {
    if (_isActive) {
      await stopAndDismiss();
    }
    // Toggle play/pause if same surah & reciter & style already active (unless explicit seek requested)
    if (startPositionMs <= 0 &&
        _reciterSurahState.isActive &&
        _reciterSurahState.reciter?.id == reciter.id &&
        _reciterSurahState.style?.id == style.id &&
        _reciterSurahState.surahNumber == surahNumber) {
      await toggleReciterSurahPlayPause();
      return;
    }

    final local = await _localReciterSurahFile(reciter.id, style.id, surahNumber);
    final isOffline = await local.exists() && await local.length() > 2000;
    final preservedSpeed = _reciterSurahState.playbackSpeed;
    final preservedRepeat = _reciterSurahState.repeatSurah;
    final preservedAutoPlayNext = _reciterSurahState.autoPlayNext;

    _reciterSurahState = ReciterSurahPlayerState(
      isActive: true,
      isPlaying: false,
      isBuffering: true,
      isOffline: isOffline,
      reciter: reciter,
      style: style,
      surahNumber: surahNumber,
      surahName: surahName,
      positionMs: startPositionMs.clamp(0, 1 << 30),
      durationMs: 0,
      playbackSpeed: preservedSpeed,
      repeatSurah: preservedRepeat,
      autoPlayNext: preservedAutoPlayNext,
      errorMessage: null,
    );
    notifyListeners();
    _persistCurrentReciterPlayback(force: true);

    try {
      final initialPos =
          startPositionMs > 0 ? Duration(milliseconds: startPositionMs) : null;
      if (isOffline) {
        await _surahPlayer.setAudioSource(
          AudioSource.file(local.path),
          initialPosition: initialPos,
        );
      } else {
        final primaryUrl = style.server.isNotEmpty
            ? style.buildSurahUrl(surahNumber)
            : reciter.buildSurahUrl(surahNumber);
        try {
          await _surahPlayer.setAudioSource(
            AudioSource.uri(Uri.parse(primaryUrl)),
            initialPosition: initialPos,
          );
        } catch (_) {
          final fallbackUrl = reciter.buildSurahUrl(surahNumber);
          if (fallbackUrl != primaryUrl && fallbackUrl.isNotEmpty) {
            await _surahPlayer.setAudioSource(
              AudioSource.uri(Uri.parse(fallbackUrl)),
              initialPosition: initialPos,
            );
          } else {
            rethrow;
          }
        }
      }
      await _surahPlayer.setLoopMode(preservedRepeat ? LoopMode.one : LoopMode.off);
      await _surahPlayer.setSpeed(preservedSpeed);
      await _surahPlayer.play();
    } catch (_) {
      _reciterSurahState = _reciterSurahState.copyWith(
        isBuffering: false,
        isPlaying: false,
        errorMessage: 'تعذر تشغيل السورة — تحقق من الاتصال أو حمّل السورة للاستماع دون إنترنت.',
      );
      notifyListeners();
    }
  }

  Future<void> toggleReciterSurahPlayPause() async {
    if (_surahPlayer.playing) {
      await _surahPlayer.pause();
      _persistCurrentReciterPlayback(force: true);
    } else {
      await _surahPlayer.play();
    }
  }

  Future<void> seekReciterSurahTo(int positionMs) async {
    if (!_reciterSurahState.isActive) return;
    final dur = _reciterSurahState.durationMs;
    final clamped = dur > 0 ? positionMs.clamp(0, dur) : positionMs.clamp(0, 1 << 30);
    await _surahPlayer.seek(Duration(milliseconds: clamped));
    _reciterSurahState = _reciterSurahState.copyWith(positionMs: clamped);
    notifyListeners();
    _persistCurrentReciterPlayback(force: true);
  }

  Future<void> skipReciterSurahBy(int deltaMs) async {
    if (!_reciterSurahState.isActive) return;
    final current = _surahPlayer.position.inMilliseconds;
    await seekReciterSurahTo(current + deltaMs);
  }

  Future<void> playNextReciterSurah() async {
    final st = _reciterSurahState;
    final rec = st.reciter;
    final style = st.style;
    if (!st.isActive || rec == null || style == null) return;
    final list = (style.availableSurahs.isNotEmpty
            ? style.availableSurahs.toSet().toList()
            : List<int>.generate(114, (i) => i + 1))
      ..sort();
    final idx = list.indexOf(st.surahNumber);
    int? nextSurahNum;
    if (idx >= 0 && idx + 1 < list.length) {
      nextSurahNum = list[idx + 1];
    } else if (idx == -1) {
      for (final n in list) {
        if (n > st.surahNumber) {
          nextSurahNum = n;
          break;
        }
      }
    }
    if (nextSurahNum == null) return;
    final surah = _repository.getSurah(nextSurahNum);
    await playReciterSurahMp3(
      reciter: rec,
      style: style,
      surahNumber: nextSurahNum,
      surahName: surah?.name ?? 'سورة $nextSurahNum',
    );
  }

  Future<void> playPreviousReciterSurah() async {
    final st = _reciterSurahState;
    final rec = st.reciter;
    final style = st.style;
    if (!st.isActive || rec == null || style == null) return;
    final list = style.availableSurahs.isNotEmpty
        ? style.availableSurahs
        : List<int>.generate(114, (i) => i + 1);
    final idx = list.indexOf(st.surahNumber);
    final prevSurahNum = (idx > 0) ? list[idx - 1] : null;
    if (prevSurahNum == null) return;
    final surah = _repository.getSurah(prevSurahNum);
    await playReciterSurahMp3(
      reciter: rec,
      style: style,
      surahNumber: prevSurahNum,
      surahName: surah?.name ?? 'سورة $prevSurahNum',
    );
  }

  Future<void> cycleReciterSurahSpeed() async {
    const speeds = [0.75, 1.0, 1.25, 1.5];
    final currentIdx = speeds.indexOf(_reciterSurahState.playbackSpeed);
    final nextSpeed = speeds[(currentIdx + 1) % speeds.length];
    _reciterSurahState = _reciterSurahState.copyWith(playbackSpeed: nextSpeed);
    await _surahPlayer.setSpeed(nextSpeed);
    notifyListeners();
  }

  Future<void> toggleReciterSurahRepeat() async {
    final next = !_reciterSurahState.repeatSurah;
    _reciterSurahState = _reciterSurahState.copyWith(repeatSurah: next);
    await _surahPlayer.setLoopMode(next ? LoopMode.one : LoopMode.off);
    notifyListeners();
  }

  void toggleReciterSurahAutoPlayNext() {
    if (!_reciterSurahState.isActive) return;
    _reciterSurahState = _reciterSurahState.copyWith(
      autoPlayNext: !_reciterSurahState.autoPlayNext,
    );
    notifyListeners();
  }

  Future<void> stopReciterSurahMp3() async {
    _persistCurrentReciterPlayback(force: true);
    await _surahPlayer.stop();
    _reciterSurahState = const ReciterSurahPlayerState();
    notifyListeners();
  }

  void cancelSingleReciterSurahDownload(String reciterId, int styleId, int surahNumber) {
    final key = singleDownloadKey(reciterId, styleId, surahNumber);
    _cancelledSingleDownloads.add(key);
    _activeDownloadClients.remove(key)?.close();
    _singleSurahDownloadProgress.remove(key);
    notifyListeners();
  }

  Future<String?> downloadSingleReciterSurahMp3(
    ReciterInfo reciter,
    ReciterStyle style,
    int surahNumber,
  ) async {
    final file = await _localReciterSurahFile(reciter.id, style.id, surahNumber);
    if (await file.exists() && await file.length() > 2000) return null;

    final key = singleDownloadKey(reciter.id, style.id, surahNumber);
    if (_singleSurahDownloadProgress.containsKey(key)) return null;

    _cancelledSingleDownloads.remove(key);
    _singleSurahDownloadProgress[key] = -1.0;
    notifyListeners();

    final tmpFile = File('${file.path}.tmp');
    final candidateUrls = <String>[
      if (style.server.isNotEmpty) style.buildSurahUrl(surahNumber),
      if (reciter.defaultServer.isNotEmpty) reciter.buildSurahUrl(surahNumber),
    ].toSet().toList();

    bool success = false;
    try {
      for (final url in candidateUrls) {
        if (_cancelledSingleDownloads.contains(key)) break;
        final client = http.Client();
        _activeDownloadClients[key] = client;
        IOSink? sink;
        try {
          final request = http.Request('GET', Uri.parse(url));
          final response = await client.send(request).timeout(const Duration(seconds: 30));
          if (response.statusCode != 200) {
            client.close();
            continue;
          }
          final totalBytes = response.contentLength ?? -1;
          int received = 0;
          int lastEmitMs = 0;
          sink = tmpFile.openWrite();
          await for (final chunk in response.stream) {
            if (_cancelledSingleDownloads.contains(key)) {
              throw Exception('cancelled');
            }
            sink.add(chunk);
            received += chunk.length;
            final now = DateTime.now().millisecondsSinceEpoch;
            if (totalBytes > 0 && (now - lastEmitMs >= 90 || received >= totalBytes)) {
              lastEmitMs = now;
              _singleSurahDownloadProgress[key] = (received / totalBytes).clamp(0.01, 0.99);
              notifyListeners();
            }
          }
          await sink.flush();
          await sink.close();
          sink = null;
          if (!_cancelledSingleDownloads.contains(key) &&
              await tmpFile.exists() &&
              await tmpFile.length() > 2000) {
            if (await file.exists()) await file.delete();
            await tmpFile.rename(file.path);
            success = true;
            break;
          }
        } catch (_) {
          try {
            await sink?.close();
          } catch (_) {}
          if (await tmpFile.exists()) {
            try {
              await tmpFile.delete();
            } catch (_) {}
          }
        } finally {
          _activeDownloadClients.remove(key);
          client.close();
        }
      }
    } finally {
      _activeDownloadClients.remove(key);
      _singleSurahDownloadProgress.remove(key);
      if (!success && await tmpFile.exists()) {
        try {
          await tmpFile.delete();
        } catch (_) {}
      }
    }

    final wasCancelled = _cancelledSingleDownloads.remove(key);
    if (success) {
      _reciterDownloadRevision++;
      if (_reciterSurahState.isActive &&
          _reciterSurahState.reciter?.id == reciter.id &&
          _reciterSurahState.style?.id == style.id &&
          _reciterSurahState.surahNumber == surahNumber) {
        _reciterSurahState = _reciterSurahState.copyWith(isOffline: true);
      }
      notifyListeners();
      return null;
    }
    notifyListeners();
    return wasCancelled ? 'تم إلغاء التنزيل' : 'تعذر تنزيل السورة — تحقق من اتصال الإنترنت.';
  }

  Future<void> deleteReciterSurahMp3(
    String reciterId,
    int styleId,
    int surahNumber,
  ) async {
    final file = await _localReciterSurahFile(reciterId, styleId, surahNumber);
    if (await file.exists()) await file.delete();
    _reciterDownloadRevision++;
    if (_reciterSurahState.isActive &&
        _reciterSurahState.reciter?.id == reciterId &&
        _reciterSurahState.style?.id == styleId &&
        _reciterSurahState.surahNumber == surahNumber) {
      _reciterSurahState = _reciterSurahState.copyWith(isOffline: false);
    }
    notifyListeners();
  }

  Future<void> downloadFullMushafForReciter(
    ReciterInfo reciter,
    ReciterStyle style,
  ) async {
    final surahs = style.availableSurahs.isNotEmpty
        ? style.availableSurahs
        : List<int>.generate(114, (i) => i + 1);
    _cancelFullReciterDownloadRequested = false;
    int done = 0;

    _fullReciterDownloadProgress = FullReciterDownloadProgress(
      reciterId: reciter.id,
      styleId: style.id,
      completedSurahs: 0,
      totalSurahs: surahs.length,
      currentSurahNumber: surahs.first,
      inProgress: true,
    );
    notifyListeners();

    for (final sNum in surahs) {
      if (_cancelFullReciterDownloadRequested) {
        _fullReciterDownloadProgress = null;
        notifyListeners();
        return;
      }
      _fullReciterDownloadProgress = FullReciterDownloadProgress(
        reciterId: reciter.id,
        styleId: style.id,
        completedSurahs: done,
        totalSurahs: surahs.length,
        currentSurahNumber: sNum,
        inProgress: true,
      );
      notifyListeners();

      final err = await downloadSingleReciterSurahMp3(reciter, style, sNum);
      if (err != null) {
        _fullReciterDownloadProgress = FullReciterDownloadProgress(
          reciterId: reciter.id,
          styleId: style.id,
          completedSurahs: done,
          totalSurahs: surahs.length,
          currentSurahNumber: sNum,
          inProgress: false,
          error: err,
        );
        notifyListeners();
        return;
      }
      done++;
    }

    _fullReciterDownloadProgress = null;
    _reciterDownloadRevision++;
    notifyListeners();
  }

  void cancelFullReciterDownload() {
    _cancelFullReciterDownloadRequested = true;
    final active = _fullReciterDownloadProgress;
    if (active != null) {
      cancelSingleReciterSurahDownload(
        active.reciterId,
        active.styleId,
        active.currentSurahNumber,
      );
    }
  }

  Future<String?> shareReciterSurahMp3(
    ReciterInfo reciter,
    ReciterStyle style,
    Surah surah,
  ) async {
    try {
      final err = await downloadSingleReciterSurahMp3(reciter, style, surah.number);
      if (err != null) return err;
      final file = await _localReciterSurahFile(reciter.id, style.id, surah.number);
      await Share.shareXFiles(
        [XFile(file.path, mimeType: 'audio/mpeg')],
        text: '${surah.name} — بصوت القارئ ${reciter.arabicName} (${style.displayName})\nصوت القرءان',
      );
      return null;
    } catch (_) {
      return 'تعذر مشاركة السورة — تحقق من اتصال الإنترنت.';
    }
  }

  Future<String?> shareDownloadedSurahAudio(String reciterId, Surah surah) async {
    final reciter = _repository.getReciter(reciterId);
    final style = ReciterStyle(
      id: 1,
      name: reciter.style,
      server: reciter.defaultServer,
      availableSurahs: List<int>.generate(114, (i) => i + 1),
    );
    return shareReciterSurahMp3(reciter, style, surah);
  }

  @override
  void dispose() {
    for (final client in _activeDownloadClients.values) {
      client.close();
    }
    _activeDownloadClients.clear();
    _player.dispose();
    _surahPlayer.dispose();
    super.dispose();
  }
}
