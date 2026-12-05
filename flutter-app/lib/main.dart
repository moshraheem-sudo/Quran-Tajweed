import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'audio/quran_audio_manager.dart';
import 'data/quran_repository.dart';
import 'fonts/qcf_font_manager.dart';
import 'screens/classic_mushaf_screen.dart';
import 'screens/downloads_screen.dart';
import 'screens/home_screen.dart';
import 'screens/index_screen.dart';
import 'screens/khatma_screen.dart';
import 'screens/mushaf_reader_screen.dart';
import 'screens/reciters_screen.dart';
import 'screens/saved_ayahs_screen.dart';
import 'screens/search_screen.dart';
import 'screens/settings_screen.dart';
import 'screens/tajweed_learn_screen.dart';
import 'services/app_update_manager.dart';
import 'theme/mushaf_theme.dart';
import 'widgets/app_update_dialog.dart';
import 'widgets/noor_quran_audio_player.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const TajweedQuranApp());
}

class TajweedQuranApp extends StatefulWidget {
  const TajweedQuranApp({super.key});

  @override
  State<TajweedQuranApp> createState() => _TajweedQuranAppState();
}

class _TajweedQuranAppState extends State<TajweedQuranApp> {
  final QuranRepository _repository = QuranRepository();
  late final QuranAudioManager _audioManager;
  final QcfFontManager _qcfFontManager = QcfFontManager();
  final GlobalKey<NavigatorState> _navKey = GlobalKey<NavigatorState>();

  @override
  void initState() {
    super.initState();
    _audioManager = QuranAudioManager(_repository);
    _audioManager.onLastReciterPlaybackUpdated = (playback) {
      _repository.saveLastReciterPlayback(playback);
    };
    _repository.initialize();
    _checkAppUpdateOnLaunch();
  }

  Future<void> _checkAppUpdateOnLaunch() async {
    try {
      final info = await AppUpdateManager.checkForUpdate();
      if (!info.isNewerAvailable) return;
      final postponed = await AppUpdateManager.isVersionPostponed(info.tagName);
      if (postponed || !mounted) return;
      final navCtx = _navKey.currentContext;
      if (navCtx == null) return;
      showDialog<void>(
        context: navCtx,
        builder: (dialogCtx) => AppUpdateDialog(
          releaseInfo: info,
          onDismiss: () => Navigator.of(dialogCtx).pop(),
          onPostpone: () {
            AppUpdateManager.postponeVersion(info.tagName);
            Navigator.of(dialogCtx).pop();
          },
        ),
      );
    } catch (_) {
      // Non-blocking background update check
    }
  }

  @override
  void dispose() {
    _audioManager.dispose();
    _qcfFontManager.dispose();
    _repository.dispose();
    super.dispose();
  }

  Future<void> _openReader(
    int page, {
    bool isKhatmaMode = false,
    String? highlightAyahKey,
  }) async {
    await _repository.initialize();
    _navKey.currentState?.push(
      MaterialPageRoute<void>(
        builder: (_) => MushafReaderScreen(
          initialPage: page,
          repository: _repository,
          audioManager: _audioManager,
          qcfFontManager: _qcfFontManager,
          onOpenSearch: _openSearch,
          onOpenIndex: () => _openIndex(0),
          onOpenSettings: _openSettings,
          onOpenLearnTajweed: _openLearnTajweed,
          isKhatmaMode: isKhatmaMode,
          initialHighlightAyahKey: highlightAyahKey,
        ),
      ),
    );
  }

  Future<void> _openIndex(int tab) async {
    await _repository.initialize();
    _navKey.currentState?.push(
      MaterialPageRoute<void>(
        builder: (_) => IndexScreen(
          initialTab: tab,
          repository: _repository,
          onNavigateToPage: (page) {
            _navKey.currentState?.popUntil((route) => route.isFirst);
            _openReader(page);
          },
          onNavigateToAyah: (page, surah, ayah) {
            _navKey.currentState?.popUntil((route) => route.isFirst);
            _openReader(page, highlightAyahKey: '$surah:$ayah');
          },
        ),
      ),
    );
  }

  Future<void> _openSavedAyahs(int tab) async {
    await _repository.initialize();
    _navKey.currentState?.push(
      MaterialPageRoute<void>(
        builder: (_) => SavedAyahsScreen(
          initialTab: tab,
          repository: _repository,
          qcfFontManager: _qcfFontManager,
          onNavigateToAyah: (page, surah, ayah) {
            _navKey.currentState?.popUntil((route) => route.isFirst);
            _openReader(page, highlightAyahKey: '$surah:$ayah');
          },
        ),
      ),
    );
  }

  Future<void> _openSearch() async {
    await _repository.initialize();
    _navKey.currentState?.push(
      MaterialPageRoute<void>(
        builder: (_) => SearchScreen(
          repository: _repository,
          qcfFontManager: _qcfFontManager,
          onNavigateToPage: (page) {
            _navKey.currentState?.popUntil((route) => route.isFirst);
            _openReader(page);
          },
          onNavigateToAyah: (page, surah, ayah) {
            _navKey.currentState?.popUntil((route) => route.isFirst);
            _openReader(page, highlightAyahKey: '$surah:$ayah');
          },
        ),
      ),
    );
  }

  Future<void> _openLearnTajweed() async {
    await _repository.initialize();
    _navKey.currentState?.push(
      MaterialPageRoute<void>(
        builder: (_) => TajweedLearnScreen(repository: _repository),
      ),
    );
  }

  Future<void> _openDownloads() async {
    await _repository.initialize();
    _navKey.currentState?.push(
      MaterialPageRoute<void>(
        builder: (_) => DownloadsScreen(
          repository: _repository,
          audioManager: _audioManager,
          qcfFontManager: _qcfFontManager,
          onPlaySurah: (surahNumber, reciterId) {
            _repository.updateSettings(
              _repository.settings.copyWith(selectedReciterId: reciterId),
            );
            final ayahs = _repository.getAyahsOfSurah(surahNumber);
            if (ayahs.isNotEmpty) {
              final reciter = _repository.getReciter(reciterId);
              _audioManager.playAyah(ayahs.first, reciter);
              _openReader(ayahs.first.page);
            }
          },
          onOpenMushafPage: (pageNumber) => _openReader(pageNumber),
        ),
      ),
    );
  }

  Future<void> _openSettings() async {
    await _repository.initialize();
    _navKey.currentState?.push(
      MaterialPageRoute<void>(
        builder: (_) => SettingsScreen(repository: _repository),
      ),
    );
  }

  Future<void> _openClassicMushaf() async {
    await _repository.initialize();
    _navKey.currentState?.push(
      MaterialPageRoute<void>(
        builder: (_) => ClassicMushafScreen(
          initialSurahNumber: _repository.settings.lastReadSurah,
          repository: _repository,
          audioManager: _audioManager,
          qcfFontManager: _qcfFontManager,
          onOpenSearch: _openSearch,
          onOpenIndex: () => _openIndex(0),
          onOpenSettings: _openSettings,
          onOpenLearnTajweed: _openLearnTajweed,
        ),
      ),
    );
  }

  Future<void> _openReciters() async {
    await _repository.initialize();
    _navKey.currentState?.push(
      MaterialPageRoute<void>(
        builder: (_) => RecitersScreen(
          repository: _repository,
          audioManager: _audioManager,
        ),
      ),
    );
  }

  Future<void> _openKhatma() async {
    await _repository.initialize();
    _navKey.currentState?.push(
      MaterialPageRoute<void>(
        builder: (_) => KhatmaScreen(
          repository: _repository,
          onOpenPage: (page) {
            // Keep KhatmaScreen on the stack so returning shows live updated progress immediately.
            _openReader(page, isKhatmaMode: true);
          },
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: _repository,
      builder: (context, _) {
        final mode = _repository.settings.themeMode;
        final isDark = GlobalThemeManager.isDark(mode);
        final theme = buildMaterialTheme(mode);
        return AnnotatedRegion<SystemUiOverlayStyle>(
          value: SystemUiOverlayStyle(
            statusBarColor: Colors.transparent,
            statusBarIconBrightness:
                isDark ? Brightness.light : Brightness.dark,
            statusBarBrightness: isDark ? Brightness.dark : Brightness.light,
            systemNavigationBarColor: Colors.transparent,
            systemNavigationBarIconBrightness:
                isDark ? Brightness.light : Brightness.dark,
          ),
          child: MaterialApp(
          navigatorKey: _navKey,
          title: 'صوت القرآن',
          debugShowCheckedModeBanner: false,
          locale: const Locale('ar'),
          supportedLocales: const [Locale('ar')],
          localizationsDelegates: const [
            GlobalMaterialLocalizations.delegate,
            GlobalWidgetsLocalizations.delegate,
            GlobalCupertinoLocalizations.delegate,
          ],
          theme: theme,
          builder: (context, child) {
            return ListenableBuilder(
              listenable: _audioManager,
              builder: (context, _) {
                final reciterPlayerState = _audioManager.reciterSurahState;
                final content = child ?? const SizedBox.shrink();
                if (!reciterPlayerState.isActive) return content;
                return Column(
                  children: [
                    Expanded(
                      child: MediaQuery.removePadding(
                        context: context,
                        removeBottom: true,
                        child: content,
                      ),
                    ),
                    NoorQuranMiniAudioPlayer(
                      state: reciterPlayerState,
                      onExpand: () {
                        final navCtx = _navKey.currentContext;
                        if (navCtx != null) {
                          showNoorQuranFullAudioPlayerSheet(
                            context: navCtx,
                            repository: _repository,
                            audioManager: _audioManager,
                          );
                        }
                      },
                      onTogglePlayPause: _audioManager.toggleReciterSurahPlayPause,
                      onStop: _audioManager.stopReciterSurahMp3,
                    ),
                  ],
                );
              },
            );
          },
          home: HomeScreen(
            repository: _repository,
            onContinueReading: (page) {
              final s = _repository.settings;
              final target = _repository.getAyah(s.lastReadSurah, s.lastReadAyah);
              final targetPage = target?.page ?? page;
              if (_audioManager.isActive && !_audioManager.isPlaying) {
                final cur = _audioManager.currentAyah;
                if (cur == null || cur.surahNumber != s.lastReadSurah || cur.ayahNumber != s.lastReadAyah) {
                  _audioManager.stopAndDismiss();
                }
              }
              _openReader(
                targetPage,
                highlightAyahKey: '${s.lastReadSurah}:${s.lastReadAyah}',
              );
            },
            onListenFromLastRead: () async {
              await _repository.initialize();
              final s = _repository.settings;
              final target = _repository.getAyah(s.lastReadSurah, s.lastReadAyah);
              final reciter = _repository.getReciter(s.selectedReciterId);
              if (target != null) {
                _audioManager.playAyah(target, reciter);
                _openReader(
                  target.page,
                  highlightAyahKey: '${target.surahNumber}:${target.ayahNumber}',
                );
              } else {
                _openReader(
                  s.lastReadPage,
                  highlightAyahKey: '${s.lastReadSurah}:${s.lastReadAyah}',
                );
              }
            },
            onOpenTajweedMushaf: () {
              final s = _repository.settings;
              _repository.updateSettings(s.copyWith(tajweedEnabled: true));
              final target = _repository.getAyah(s.lastReadSurah, s.lastReadAyah);
              final targetPage = target?.page ?? s.lastReadPage;
              if (_audioManager.isActive && !_audioManager.isPlaying) {
                final cur = _audioManager.currentAyah;
                if (cur == null || cur.surahNumber != s.lastReadSurah || cur.ayahNumber != s.lastReadAyah) {
                  _audioManager.stopAndDismiss();
                }
              }
              _openReader(
                targetPage,
                highlightAyahKey: '${s.lastReadSurah}:${s.lastReadAyah}',
              );
            },
            onOpenFullMushaf: () {
              final s = _repository.settings;
              _repository.updateSettings(s.copyWith(tajweedEnabled: false));
              final target = _repository.getAyah(s.lastReadSurah, s.lastReadAyah);
              final targetPage = target?.page ?? s.lastReadPage;
              if (_audioManager.isActive && !_audioManager.isPlaying) {
                final cur = _audioManager.currentAyah;
                if (cur == null || cur.surahNumber != s.lastReadSurah || cur.ayahNumber != s.lastReadAyah) {
                  _audioManager.stopAndDismiss();
                }
              }
              _openReader(
                targetPage,
                highlightAyahKey: '${s.lastReadSurah}:${s.lastReadAyah}',
              );
            },
            onOpenClassicMushaf: _openClassicMushaf,
            onOpenReciters: _openReciters,
            onOpenKhatma: _openKhatma,
            onOpenIndexTab: _openIndex,
            onOpenSavedTab: _openSavedAyahs,
            onOpenSearch: _openSearch,
            onOpenLearnTajweed: _openLearnTajweed,
            onOpenDownloads: _openDownloads,
            onOpenSettings: _openSettings,
          ),
        ),
        );
      },
    );
  }
}
