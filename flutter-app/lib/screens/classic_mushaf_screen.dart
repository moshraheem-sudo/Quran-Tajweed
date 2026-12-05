import 'dart:async';
import 'package:flutter/material.dart';
import '../audio/quran_audio_manager.dart';
import '../data/quran_repository.dart';
import '../engine/tajweed_engine.dart';
import '../fonts/qcf_font_manager.dart';
import '../models/quran_models.dart';
import '../theme/mushaf_theme.dart';
import '../widgets/ayah_action_bottom_sheet.dart';
import '../widgets/ayah_uthmani_text.dart';
import '../widgets/mushaf_audio_controls.dart';
import '../widgets/sky_sanctuary_chrome.dart' show applyOptionalColorFilter;
import '../widgets/verse_share_studio_sheet.dart';

/// Second Mushaf Edition — المصحف الكلاسيكي (Full 100% Parity with MushafReaderScreen & Android ClassicMushafScreen.kt):
/// - Same 2-row Mushaf toolbar: Surah picker, Play continuous recitation, Tajweed colors toggle/learn, Search,
///   inline Font Size +/- pill, Index, Theme cycle, and Settings.
/// - Same floating theme-matched CollapsibleMushafAudioPlayer + ReciterPickerBottomSheet with speed, repeat,
///   skip next/prev ayah, collapse/expand, and automatic Surah/Ayah scrolling synchronized with recitation.
/// - Unified emerald Bookmarks ("علامة مرجعية") with zero redundant Hifz clutter.
class ClassicMushafScreen extends StatefulWidget {
  const ClassicMushafScreen({
    super.key,
    required this.initialSurahNumber,
    required this.repository,
    required this.audioManager,
    this.qcfFontManager,
    required this.onOpenSearch,
    required this.onOpenIndex,
    required this.onOpenSettings,
    required this.onOpenLearnTajweed,
  });

  final int initialSurahNumber;
  final QuranRepository repository;
  final QuranAudioManager audioManager;
  final QcfFontManager? qcfFontManager;
  final VoidCallback onOpenSearch;
  final VoidCallback onOpenIndex;
  final VoidCallback onOpenSettings;
  final VoidCallback onOpenLearnTajweed;

  @override
  State<ClassicMushafScreen> createState() => _ClassicMushafScreenState();
}

class _ClassicMushafScreenState extends State<ClassicMushafScreen> {
  late int _surahNumber;
  double _fontSize = 24.0;
  bool _isAudioPlayerCollapsed = false;
  bool _hasAutoCollapsedSession = false;
  Timer? _autoCollapseTimer;
  final ScrollController _scrollController = ScrollController();
  int? _lastSyncedAyahId;
  bool _wasActivelyPlaying = false;
  String? _focusedAyahKey;
  bool _suppressScrollSave = false;
  double _lastScrollSavedOffset = 0.0;

  @override
  void initState() {
    super.initState();
    _surahNumber = widget.initialSurahNumber.clamp(1, 114);
    final saved = widget.repository.settings;
    if (_surahNumber == saved.lastReadSurah &&
        (saved.lastReadSurah > 1 || saved.lastReadAyah > 1)) {
      _focusedAyahKey = '${saved.lastReadSurah}:${saved.lastReadAyah}';
    }
    widget.audioManager.addListener(_onAudioChanged);
    _scrollController.addListener(_onClassicScroll);
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!mounted || !_scrollController.hasClients) return;
      if (_surahNumber == saved.lastReadSurah && saved.lastReadAyah > 1) {
        final ayahs = widget.repository.getAyahsOfSurah(_surahNumber);
        final idx = ayahs.indexWhere((a) => a.ayahNumber == saved.lastReadAyah);
        if (idx > 0) {
          _suppressScrollSave = true;
          final target = (idx * 130.0).clamp(0.0, _scrollController.position.maxScrollExtent);
          _scrollController.jumpTo(target);
          _lastScrollSavedOffset = target;
          Future.microtask(() => _suppressScrollSave = false);
        }
      }
    });
  }

  @override
  void dispose() {
    _autoCollapseTimer?.cancel();
    _scrollController.removeListener(_onClassicScroll);
    widget.audioManager.removeListener(_onAudioChanged);
    _scrollController.dispose();
    super.dispose();
  }

  void _onClassicScroll() {
    if (_suppressScrollSave || !_scrollController.hasClients || widget.audioManager.isActive) {
      return;
    }
    final offset = _scrollController.offset;
    if ((offset - _lastScrollSavedOffset).abs() < 60.0) return;
    _lastScrollSavedOffset = offset;
    final ayahs = widget.repository.getAyahsOfSurah(_surahNumber);
    if (ayahs.isEmpty) return;
    final approxIdx = (offset / 130.0).floor().clamp(0, ayahs.length - 1);
    widget.repository.saveLastReadAyah(ayahs[approxIdx]);
  }

  void _syncAudioAutoCollapse() {
    if (!widget.audioManager.isActive) {
      _autoCollapseTimer?.cancel();
      _autoCollapseTimer = null;
      _hasAutoCollapsedSession = false;
      if (_isAudioPlayerCollapsed && mounted) {
        setState(() => _isAudioPlayerCollapsed = false);
      }
      return;
    }
    if (widget.audioManager.isPlaying && !_isAudioPlayerCollapsed && !_hasAutoCollapsedSession) {
      if (_autoCollapseTimer == null || !_autoCollapseTimer!.isActive) {
        _autoCollapseTimer = Timer(const Duration(seconds: 3), () {
          if (!mounted) return;
          if (widget.audioManager.isActive &&
              widget.audioManager.isPlaying &&
              !_isAudioPlayerCollapsed &&
              !_hasAutoCollapsedSession) {
            setState(() {
              _isAudioPlayerCollapsed = true;
              _hasAutoCollapsedSession = true;
            });
          }
        });
      }
    } else if (!widget.audioManager.isPlaying) {
      _autoCollapseTimer?.cancel();
      _autoCollapseTimer = null;
    }
  }

  void _onAudioChanged() {
    _syncAudioAutoCollapse();
    final activeNow = widget.audioManager.isActive &&
        (widget.audioManager.isPlaying || widget.audioManager.isBuffering);
    if (!activeNow) {
      _wasActivelyPlaying = false;
      if (!widget.audioManager.isActive) {
        _lastSyncedAyahId = null;
      }
      return;
    }
    final active = widget.audioManager.currentAyah;
    if (active == null) return;
    final justStarted = !_wasActivelyPlaying;
    final ayahChanged = active.globalId != _lastSyncedAyahId;
    if (!justStarted && !ayahChanged) return;

    _wasActivelyPlaying = true;
    _lastSyncedAyahId = active.globalId;
    widget.repository.saveLastReadAyah(active);

    if (active.surahNumber != _surahNumber && mounted) {
      setState(() => _surahNumber = active.surahNumber);
    }
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!_scrollController.hasClients) return;
      final ayahs = widget.repository.getAyahsOfSurah(_surahNumber);
      final idx = ayahs.indexWhere((a) => a.globalId == active.globalId);
      if (idx >= 0) {
        _suppressScrollSave = true;
        final target = (idx * 130.0).clamp(0.0, _scrollController.position.maxScrollExtent);
        _lastScrollSavedOffset = target;
        _scrollController.animateTo(
          target,
          duration: const Duration(milliseconds: 380),
          curve: Curves.easeOutCubic,
        ).whenComplete(() => _suppressScrollSave = false);
      }
    });
  }

  /// Persists general last-read Surah position starting from its first Ayah.
  void _saveLastReadSurah() {
    final ayahs = widget.repository.getAyahsOfSurah(_surahNumber);
    if (ayahs.isNotEmpty) {
      widget.repository.saveLastReadAyah(ayahs.first);
    } else {
      final surah = widget.repository.getSurah(_surahNumber);
      if (surah != null) {
        widget.repository.saveLastRead(surah.startPage);
      }
    }
  }

  void _selectSurah(int number) {
    setState(() {
      _surahNumber = number.clamp(1, 114);
      _focusedAyahKey = null;
      _lastScrollSavedOffset = 0.0;
    });
    if (_scrollController.hasClients) {
      _suppressScrollSave = true;
      _scrollController.jumpTo(0);
      Future.microtask(() => _suppressScrollSave = false);
    }
    _saveLastReadSurah();
  }

  void _openReciterPicker() {
    showReciterPickerBottomSheet(
      context: context,
      repository: widget.repository,
      audioManager: widget.audioManager,
    );
  }

  void _openSurahPicker() {
    showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.transparent,
      builder: (ctx) {
        final theme = Theme.of(ctx);
        return Directionality(
          textDirection: TextDirection.rtl,
          child: Container(
            constraints: BoxConstraints(maxHeight: MediaQuery.of(ctx).size.height * 0.72),
            decoration: BoxDecoration(
              color: theme.colorScheme.surface,
              borderRadius: const BorderRadius.vertical(top: Radius.circular(24)),
            ),
            padding: const EdgeInsets.fromLTRB(16, 12, 16, 20),
            child: Column(
              children: [
                Container(
                  width: 42,
                  height: 4,
                  margin: const EdgeInsets.only(bottom: 12),
                  decoration: BoxDecoration(
                    color: kGoldAccent.withValues(alpha: 0.65),
                    borderRadius: BorderRadius.circular(2),
                  ),
                ),
                const Text(
                  'اختيار السورة — المصحف الكلاسيكي',
                  style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold),
                ),
                const SizedBox(height: 10),
                Expanded(
                  child: ListView.separated(
                    itemCount: widget.repository.surahs.length,
                    separatorBuilder: (_, __) => const SizedBox(height: 6),
                    itemBuilder: (_, idx) {
                      final s = widget.repository.surahs[idx];
                      final sel = s.number == _surahNumber;
                      return ListTile(
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(12),
                          side: BorderSide(
                            color: sel ? theme.colorScheme.primary : theme.colorScheme.outlineVariant,
                          ),
                        ),
                        tileColor: sel
                            ? theme.colorScheme.primaryContainer.withValues(alpha: 0.55)
                            : theme.colorScheme.surface,
                        onTap: () {
                          Navigator.pop(ctx);
                          _selectSurah(s.number);
                        },
                        leading: CircleAvatar(
                          backgroundColor: theme.colorScheme.primaryContainer,
                          child: Text(
                            TajweedEngine.toArabicDigits(s.number),
                            style: TextStyle(
                              fontWeight: FontWeight.bold,
                              color: theme.colorScheme.primary,
                              fontSize: 12,
                            ),
                          ),
                        ),
                        title: Text(
                          s.name,
                          style: const TextStyle(
                            fontFamily: 'Amiri',
                            fontSize: 20,
                            fontWeight: FontWeight.bold,
                          ),
                        ),
                        subtitle: Text(
                          '${s.arabicRevelationType} • ${TajweedEngine.toArabicDigits(s.ayahCount)} آية',
                          style: const TextStyle(fontSize: 11.5),
                        ),
                      );
                    },
                  ),
                ),
              ],
            ),
          ),
        );
      },
    );
  }

  void _openAyahSheet(Ayah ayah, Surah surah, TajweedRenderConfig renderConfig) {
    setState(() {
      _focusedAyahKey = '${ayah.surahNumber}:${ayah.ayahNumber}';
    });
    widget.repository.saveLastReadAyah(ayah);
    final reciter = widget.repository.getReciter(widget.repository.settings.selectedReciterId);
    showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.transparent,
      builder: (_) => AyahActionBottomSheet(
        ayah: ayah,
        surah: surah,
        isFavorite: widget.repository.favoriteIds.contains(ayah.globalId),
        isBookmarked: widget.repository.isAyahBookmarked(ayah.surahNumber, ayah.ayahNumber),
        tajweedEngine: widget.repository.tajweedEngine,
        renderConfig: renderConfig,
        onPlayAyah: () {
          _autoCollapseTimer?.cancel();
          _autoCollapseTimer = null;
          setState(() {
            _focusedAyahKey = '${ayah.surahNumber}:${ayah.ayahNumber}';
            _isAudioPlayerCollapsed = false;
            _hasAutoCollapsedSession = false;
          });
          widget.repository.saveLastReadAyah(ayah);
          widget.audioManager.playAyah(ayah, reciter, repeatOnly: false);
        },
        onRepeatAyah: () {
          _autoCollapseTimer?.cancel();
          _autoCollapseTimer = null;
          setState(() {
            _focusedAyahKey = '${ayah.surahNumber}:${ayah.ayahNumber}';
            _isAudioPlayerCollapsed = false;
            _hasAutoCollapsedSession = false;
          });
          widget.repository.saveLastReadAyah(ayah);
          widget.audioManager.playAyah(ayah, reciter, repeatOnly: true);
        },
        onShareImageStudio: () {
          showModalBottomSheet<void>(
            context: context,
            isScrollControlled: true,
            backgroundColor: Colors.transparent,
            builder: (_) => VerseShareStudioSheet(
              ayah: ayah,
              surah: surah,
              tajweedEngine: widget.repository.tajweedEngine,
              baseRenderConfig: renderConfig,
              repository: widget.repository,
              qcfFontManager: widget.qcfFontManager,
              onShareAudio: () async {
                final err = await widget.audioManager.shareAyahAudio(ayah, surah, reciter);
                if (err != null && mounted) {
                  ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(err)));
                }
              },
            ),
          );
        },
        onShareAudio: () async {
          ScaffoldMessenger.of(context).showSnackBar(
            const SnackBar(content: Text('جاري تجهيز ملف صوت الآية للمشاركة...')),
          );
          final err = await widget.audioManager.shareAyahAudio(ayah, surah, reciter);
          if (err != null && mounted) {
            ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(err)));
          }
        },
        onToggleFavorite: () => widget.repository.toggleFavoriteAyah(ayah),
        onSaveBookmark: () async {
          final added = await widget.repository.saveAyahBookmark(ayah);
          if (mounted) {
            ScaffoldMessenger.of(context).showSnackBar(
              SnackBar(
                content: Text(
                  added
                      ? 'تم تمييز الآية وحفظها كعلامة مرجعية'
                      : 'تمت إزالة العلامة المرجعية عن الآية',
                ),
              ),
            );
          }
        },
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: Listenable.merge([widget.repository, widget.audioManager]),
      builder: (context, _) {
        final settings = widget.repository.settings;
        final palette = mushafPaletteFor(settings.themeMode);
        final surah = widget.repository.getSurah(_surahNumber) ?? widget.repository.surahs.first;
        final ayahs = widget.repository.getAyahsOfSurah(surah.number);
        final bookmarkedKeys = widget.repository.bookmarkedAyahKeys;
        final favoriteIds = widget.repository.favoriteIds;
        final activeAyah = widget.audioManager.isActive ? widget.audioManager.currentAyah : null;

        final renderConfig = TajweedRenderConfig(
          enabled: settings.tajweedEnabled,
          baseTextColor: palette.textPrimary,
          ayahNumberColor: palette.ayahNumberAccent,
          customRuleColors: settings.customRuleColors,
          disabledFamilies: settings.disabledFamilies,
          isDarkSurface: palette.isDark,
        );

        return Directionality(
          textDirection: TextDirection.rtl,
          child: Scaffold(
            backgroundColor: palette.pageOuterBackground,
            body: Column(
              children: [
                Expanded(
                  child: Stack(
                    children: [
                      Column(
                        children: [
                          // Full 2-Row Mushaf Toolbar matching MushafReaderScreen 1:1
                          _buildTwoRowToolbar(palette, surah, ayahs, settings),
                          Expanded(
                            child: Center(
                              child: ConstrainedBox(
                                constraints: const BoxConstraints(maxWidth: 680),
                                child: ListView.builder(
                                  controller: _scrollController,
                                  padding: EdgeInsets.fromLTRB(
                                    14,
                                    14,
                                    14,
                                    widget.audioManager.isActive ? 156 : 36,
                                  ),
                            itemCount: ayahs.length + 2,
                            itemBuilder: (_, idx) {
                              if (idx == 0) {
                                return Container(
                                  margin: const EdgeInsets.only(bottom: 14),
                                  padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 16),
                                  decoration: BoxDecoration(
                                    color: palette.pageBackground,
                                    borderRadius: BorderRadius.circular(18),
                                    border: Border.all(
                                      color: palette.ornamentGold.withValues(alpha: 0.7),
                                      width: 1.5,
                                    ),
                                  ),
                                  child: Column(
                                    children: [
                                      Row(
                                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                                        children: [
                                          Container(
                                            padding: const EdgeInsets.symmetric(
                                              horizontal: 10,
                                              vertical: 4,
                                            ),
                                            decoration: BoxDecoration(
                                              color: palette.surahWingBg,
                                              borderRadius: BorderRadius.circular(10),
                                              border: Border.all(
                                                color: palette.ornamentGold.withValues(alpha: 0.68),
                                                width: 0.9,
                                              ),
                                            ),
                                            child: Text(
                                              surah.arabicRevelationType,
                                              style: TextStyle(
                                                fontSize: 12,
                                                fontWeight: FontWeight.bold,
                                                color: palette.surahWingText,
                                              ),
                                            ),
                                          ),
                                          Text(
                                            surah.name,
                                            style: TextStyle(
                                              fontFamily: 'Amiri',
                                              fontSize: 28,
                                              fontWeight: FontWeight.bold,
                                              color: palette.surahBannerText,
                                            ),
                                          ),
                                          Container(
                                            padding: const EdgeInsets.symmetric(
                                              horizontal: 10,
                                              vertical: 4,
                                            ),
                                            decoration: BoxDecoration(
                                              color: palette.surahWingBg,
                                              borderRadius: BorderRadius.circular(10),
                                              border: Border.all(
                                                color: palette.ornamentGold.withValues(alpha: 0.68),
                                                width: 0.9,
                                              ),
                                            ),
                                            child: Text(
                                              'آياتها ${TajweedEngine.toArabicDigits(surah.ayahCount)}',
                                              style: TextStyle(
                                                fontSize: 12,
                                                fontWeight: FontWeight.bold,
                                                color: palette.surahWingText,
                                              ),
                                            ),
                                          ),
                                        ],
                                      ),
                                      if (surah.hasBasmalah &&
                                          surah.number != 1 &&
                                          surah.number != 9) ...[
                                        const SizedBox(height: 10),
                                        Text(
                                          'بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ',
                                          textAlign: TextAlign.center,
                                          style: TextStyle(
                                            fontFamily: 'KFGQPCUthmanicHafs',
                                            fontSize: 22,
                                            color: palette.textPrimary,
                                          ),
                                        ),
                                      ],
                                    ],
                                  ),
                                );
                              }

                              if (idx == ayahs.length + 1) {
                                return Padding(
                                  padding: const EdgeInsets.symmetric(vertical: 12),
                                  child: Row(
                                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                                    children: [
                                      if (surah.number > 1)
                                        OutlinedButton.icon(
                                          onPressed: () => _selectSurah(surah.number - 1),
                                          icon: const Icon(Icons.chevron_right_rounded),
                                          label: const Text('السورة السابقة'),
                                        )
                                      else
                                        const SizedBox.shrink(),
                                      if (surah.number < 114)
                                        ElevatedButton.icon(
                                          onPressed: () => _selectSurah(surah.number + 1),
                                          icon: const Icon(Icons.chevron_left_rounded),
                                          label: const Text('السورة التالية'),
                                        ),
                                    ],
                                  ),
                                );
                              }

                              final ayah = ayahs[idx - 1];
                              final ayahKey = '${ayah.surahNumber}:${ayah.ayahNumber}';
                              final isHighlighted = activeAyah != null &&
                                  activeAyah.surahNumber == ayah.surahNumber &&
                                  activeAyah.ayahNumber == ayah.ayahNumber;
                              final isFocused = _focusedAyahKey == ayahKey && !isHighlighted;
                              final isBookmarked = bookmarkedKeys.contains(ayahKey);
                              final isFavorite = favoriteIds.contains(ayah.globalId);
                              const bookmarkTint = Color(0xFF16876B);
                              const favoriteTint = Color(0xFFB88412);
                              const focusTint = Color(0xFFF59E0B);

                              return Container(
                                margin: const EdgeInsets.only(bottom: 10),
                                decoration: BoxDecoration(
                                  color: isHighlighted
                                      ? palette.ayahHighlightBg
                                      : isFocused
                                          ? focusTint.withValues(
                                              alpha: palette.isDark ? 0.24 : 0.16,
                                            )
                                          : isBookmarked
                                              ? bookmarkTint.withValues(
                                                  alpha: palette.isDark ? 0.24 : 0.13,
                                                )
                                              : isFavorite
                                                  ? favoriteTint.withValues(
                                                      alpha: palette.isDark ? 0.24 : 0.13,
                                                    )
                                                  : palette.pageBackground,
                                  borderRadius: BorderRadius.circular(16),
                                  border: Border.all(
                                    color: isHighlighted
                                        ? palette.ornamentPrimary
                                        : isFocused
                                            ? focusTint
                                            : isBookmarked
                                                ? bookmarkTint
                                                : isFavorite
                                                    ? favoriteTint
                                                    : palette.ornamentGold.withValues(alpha: 0.28),
                                    width: isHighlighted || isFocused || isBookmarked || isFavorite ? 1.5 : 1,
                                  ),
                                ),
                                child: InkWell(
                                  onTap: () => _openAyahSheet(ayah, surah, renderConfig),
                                  borderRadius: BorderRadius.circular(16),
                                  child: Padding(
                                    padding: const EdgeInsets.symmetric(
                                      horizontal: 14,
                                      vertical: 14,
                                    ),
                                    child: Column(
                                      crossAxisAlignment: CrossAxisAlignment.stretch,
                                      children: [
                                        Row(
                                          mainAxisAlignment: MainAxisAlignment.spaceBetween,
                                          children: [
                                            Container(
                                              padding: const EdgeInsets.symmetric(
                                                horizontal: 10,
                                                vertical: 3,
                                              ),
                                              decoration: BoxDecoration(
                                                color:
                                                    palette.ornamentPrimary.withValues(alpha: 0.12),
                                                borderRadius: BorderRadius.circular(10),
                                              ),
                                              child: Text(
                                                'الآية ${TajweedEngine.toArabicDigits(ayah.ayahNumber)} • ص ${TajweedEngine.toArabicDigits(ayah.page)}',
                                                style: TextStyle(
                                                  fontSize: 11,
                                                  fontWeight: FontWeight.bold,
                                                  color: palette.ornamentPrimary,
                                                ),
                                              ),
                                            ),
                                            Row(
                                              children: [
                                                if (isFavorite)
                                                  Container(
                                                    margin: const EdgeInsetsDirectional.only(end: 6),
                                                    padding: const EdgeInsets.symmetric(
                                                      horizontal: 8,
                                                      vertical: 2,
                                                    ),
                                                    decoration: BoxDecoration(
                                                      color: favoriteTint.withValues(alpha: 0.18),
                                                      borderRadius: BorderRadius.circular(8),
                                                    ),
                                                    child: const Row(
                                                      mainAxisSize: MainAxisSize.min,
                                                      children: [
                                                        Icon(
                                                          Icons.favorite_rounded,
                                                          size: 13,
                                                          color: favoriteTint,
                                                        ),
                                                        SizedBox(width: 3),
                                                        Text(
                                                          'مفضلة',
                                                          style: TextStyle(
                                                            fontSize: 10.5,
                                                            fontWeight: FontWeight.bold,
                                                            color: favoriteTint,
                                                          ),
                                                        ),
                                                      ],
                                                    ),
                                                  ),
                                                if (isBookmarked)
                                                  Container(
                                                    margin: const EdgeInsetsDirectional.only(end: 6),
                                                    padding: const EdgeInsets.symmetric(
                                                      horizontal: 8,
                                                      vertical: 2,
                                                    ),
                                                    decoration: BoxDecoration(
                                                      color: bookmarkTint.withValues(alpha: 0.18),
                                                      borderRadius: BorderRadius.circular(8),
                                                    ),
                                                    child: const Row(
                                                      mainAxisSize: MainAxisSize.min,
                                                      children: [
                                                        Icon(
                                                          Icons.bookmark_rounded,
                                                          size: 13,
                                                          color: bookmarkTint,
                                                        ),
                                                        SizedBox(width: 3),
                                                        Text(
                                                          'علامة مرجعية',
                                                          style: TextStyle(
                                                            fontSize: 10.5,
                                                            fontWeight: FontWeight.bold,
                                                            color: bookmarkTint,
                                                          ),
                                                        ),
                                                      ],
                                                    ),
                                                  ),
                                                Icon(
                                                  Icons.more_horiz_rounded,
                                                  size: 18,
                                                  color: palette.textSecondary,
                                                ),
                                              ],
                                            ),
                                          ],
                                        ),
                                        const SizedBox(height: 10),
                                        UthmaniAyahWithMedallion(
                                          ayahText: ayah.uthmaniText,
                                          ayahNumber: ayah.ayahNumber,
                                          ayah: ayah,
                                          tajweedEngine: widget.repository.tajweedEngine,
                                          renderConfig: renderConfig,
                                          hasSajda: ayah.hasSajda,
                                          fontSize: _fontSize,
                                          lineHeight: 1.9,
                                          textColor: palette.textPrimary,
                                          medallionTint: isBookmarked
                                              ? bookmarkTint
                                              : isFavorite
                                                  ? favoriteTint
                                                  : palette.ayahNumberAccent,
                                        ),
                                      ],
                                    ),
                                  ),
                                ),
                              );
                            },
                          ),
                        ),
                      ),
                    ),
                  ],
                ),

                      // Floating Theme-Matched Collapsible Reciter Audio Player
                      if (widget.audioManager.isActive)
                        Positioned(
                          bottom: 0,
                          left: 0,
                          right: 0,
                          child: SafeArea(
                            top: false,
                            bottom: _focusedAyahKey == null,
                            child: CollapsibleMushafAudioPlayer(
                              audioManager: widget.audioManager,
                              palette: palette,
                              isCollapsed: _isAudioPlayerCollapsed,
                              onSetCollapsed: (v) {
                                _autoCollapseTimer?.cancel();
                                _autoCollapseTimer = null;
                                setState(() {
                                  _isAudioPlayerCollapsed = v;
                                  if (v) _hasAutoCollapsedSession = true;
                                });
                              },
                              onOpenReciterPicker: _openReciterPicker,
                            ),
                          ),
                        ),
                    ],
                  ),
                ),
                // Dedicated Outer Bar outside the Surah & Ayahs list
                if (_focusedAyahKey != null)
                  SafeArea(
                    top: false,
                    child: _buildClassicFocusedAyahPill(settings, palette),
                  ),
              ],
            ),
          ),
        );
      },
    );
  }

  Widget _buildClassicFocusedAyahPill(ReadingSettings settings, MushafPalette palette) {
    final parts = _focusedAyahKey!.split(':');
    final fSurah = int.tryParse(parts[0]) ?? 1;
    final fAyah = parts.length > 1 ? (int.tryParse(parts[1]) ?? 1) : 1;
    final surahName = widget.repository.getSurah(fSurah)?.name ?? '';
    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
      child: Container(
        width: double.infinity,
        padding: const EdgeInsets.only(right: 12, left: 8, top: 6, bottom: 6),
        decoration: BoxDecoration(
          color: palette.audioCardContainer.withValues(alpha: 0.96),
          borderRadius: BorderRadius.circular(18),
          border: Border.all(color: palette.audioCardBorder, width: 1.2),
          boxShadow: const [BoxShadow(color: Colors.black26, blurRadius: 6)],
        ),
        child: Row(
          children: [
            Expanded(
              child: Text(
                'الآية المحددة: $surahName • آية ${TajweedEngine.toArabicDigits(fAyah)}',
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: TextStyle(
                  fontSize: 12,
                  fontWeight: FontWeight.bold,
                  color: palette.audioCardContent,
                ),
              ),
            ),
            const SizedBox(width: 8),
            InkWell(
              onTap: () {
                final targetAyah = widget.repository.getAyah(fSurah, fAyah);
                if (targetAyah != null) {
                  _autoCollapseTimer?.cancel();
                  _autoCollapseTimer = null;
                  setState(() {
                    _isAudioPlayerCollapsed = false;
                    _hasAutoCollapsedSession = false;
                  });
                  widget.repository.saveLastReadAyah(targetAyah);
                  final rec = widget.repository.getReciter(settings.selectedReciterId);
                  widget.audioManager.playAyah(targetAyah, rec);
                }
              },
              borderRadius: BorderRadius.circular(20),
              child: Container(
                width: 30,
                height: 30,
                decoration: BoxDecoration(
                  color: palette.audioCardPlayBg,
                  shape: BoxShape.circle,
                ),
                alignment: Alignment.center,
                child: Icon(
                  Icons.play_arrow_rounded,
                  size: 18,
                  color: palette.audioCardPlayIcon,
                ),
              ),
            ),
            const SizedBox(width: 6),
            InkWell(
              onTap: () => setState(() => _focusedAyahKey = null),
              borderRadius: BorderRadius.circular(14),
              child: Padding(
                padding: const EdgeInsets.all(4),
                child: Icon(
                  Icons.close_rounded,
                  size: 17,
                  color: palette.audioCardSecondary,
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildTwoRowToolbar(
    MushafPalette palette,
    Surah surah,
    List<Ayah> ayahs,
    ReadingSettings settings,
  ) {
    final isDark = GlobalThemeManager.isDark(settings.themeMode);
    final tb = GlobalThemeManager.toolbarPalette(settings.themeMode);
    final skyTop = tb.skyTop;
    final skyBottom = tb.skyBottom;
    final borderColor = tb.borderColor;
    final secondaryStripBg = tb.secondaryStripBg;
    final iconChipBg = tb.iconChipBg;
    final pillBg = tb.pillBg;
    final pillBorder = tb.pillBorder;
    final accentColor = tb.accentColor;
    final goldHighlight = tb.goldHighlight;
    final contentColor = tb.contentColor;

    return Container(
      decoration: BoxDecoration(
        borderRadius: const BorderRadius.vertical(bottom: Radius.circular(20)),
        border: Border.all(color: borderColor),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withValues(alpha: isDark ? 0.28 : 0.14),
            blurRadius: 12,
            offset: const Offset(0, 4),
          ),
        ],
      ),
      child: ClipRRect(
        borderRadius: const BorderRadius.vertical(bottom: Radius.circular(19)),
        child: Material(
          color: skyBottom,
          child: Stack(
            children: [
              Positioned.fill(
                child: DecoratedBox(
                  decoration: BoxDecoration(
                    gradient: LinearGradient(
                      begin: Alignment.topCenter,
                      end: Alignment.bottomCenter,
                      colors: [skyTop, skyBottom],
                    ),
                  ),
                ),
              ),
              Positioned.fill(
                child: Opacity(
                  opacity: tb.headerImageAlpha,
                  child: applyOptionalColorFilter(
                    tb.headerColorFilter,
                    Image.asset(
                      'assets/images/downloads_header.png',
                      fit: BoxFit.cover,
                      alignment: Alignment.topCenter,
                    ),
                  ),
                ),
              ),
              SafeArea(
                bottom: false,
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Padding(
                      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 6),
                      child: Row(
                        children: [
                          _ClassicToolbarCircleChip(
                            icon: Icons.arrow_back_rounded,
                            tooltip: 'رجوع',
                            tint: contentColor,
                            bgColor: iconChipBg,
                            borderColor: pillBorder,
                            size: 38,
                            iconSize: 20,
                            onTap: () => Navigator.pop(context),
                          ),
                          const SizedBox(width: 6),
                          Expanded(
                            child: InkWell(
                              borderRadius: BorderRadius.circular(10),
                              onTap: _openSurahPicker,
                              child: Padding(
                                padding: const EdgeInsets.symmetric(horizontal: 4, vertical: 2),
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Row(
                                      mainAxisSize: MainAxisSize.min,
                                      children: [
                                        Flexible(
                                          child: Text(
                                            surah.name,
                                            maxLines: 1,
                                            overflow: TextOverflow.ellipsis,
                                            style: TextStyle(
                                              fontFamily: 'Amiri',
                                              fontSize: 19,
                                              fontWeight: FontWeight.bold,
                                              color: contentColor,
                                            ),
                                          ),
                                        ),
                                        Icon(
                                          Icons.keyboard_arrow_down_rounded,
                                          size: 18,
                                          color: contentColor,
                                        ),
                                      ],
                                    ),
                                    Text(
                                      '${surah.arabicRevelationType} • ${TajweedEngine.toArabicDigits(surah.ayahCount)} آية • ص ${TajweedEngine.toArabicDigits(surah.startPage)}',
                                      maxLines: 1,
                                      overflow: TextOverflow.ellipsis,
                                      style: TextStyle(
                                        fontSize: 10.5,
                                        fontWeight: FontWeight.w600,
                                        color: accentColor,
                                      ),
                                    ),
                                  ],
                                ),
                              ),
                            ),
                          ),
                          const SizedBox(width: 4),
                          Row(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              _ClassicToolbarCircleChip(
                                icon: Icons.volume_up_rounded,
                                tooltip: 'تشغيل التلاوة المتواصلة',
                                tint: accentColor,
                                bgColor: pillBg,
                                borderColor: accentColor.withValues(alpha: 0.45),
                                onTap: () {
                                  if (ayahs.isNotEmpty) {
                                    _autoCollapseTimer?.cancel();
                                    _autoCollapseTimer = null;
                                    setState(() {
                                      _isAudioPlayerCollapsed = false;
                                      _hasAutoCollapsedSession = false;
                                    });
                                    Ayah? targetAyah;
                                    if (_focusedAyahKey != null) {
                                      for (final a in ayahs) {
                                        if ('${a.surahNumber}:${a.ayahNumber}' == _focusedAyahKey) {
                                          targetAyah = a;
                                          break;
                                        }
                                      }
                                    }
                                    if (targetAyah == null) {
                                      final active = widget.audioManager.currentAyah;
                                      if (active != null && active.surahNumber == surah.number) {
                                        targetAyah = active;
                                      }
                                    }
                                    if (targetAyah == null && settings.lastReadSurah == surah.number) {
                                      for (final a in ayahs) {
                                        if (a.ayahNumber == settings.lastReadAyah) {
                                          targetAyah = a;
                                          break;
                                        }
                                      }
                                    }
                                    targetAyah ??= ayahs.first;
                                    widget.repository.saveLastReadAyah(targetAyah);
                                    final rec = widget.repository.getReciter(settings.selectedReciterId);
                                    widget.audioManager.playAyah(targetAyah, rec);
                                  }
                                },
                              ),
                              const SizedBox(width: 5),
                              _ClassicToolbarCircleChip(
                                icon: Icons.palette_rounded,
                                tooltip: 'ألوان أحكام التجويد',
                                tint: settings.tajweedEnabled
                                    ? goldHighlight
                                    : contentColor.withValues(alpha: 0.45),
                                bgColor: iconChipBg,
                                borderColor: settings.tajweedEnabled
                                    ? goldHighlight.withValues(alpha: 0.55)
                                    : pillBorder,
                                onTap: widget.onOpenLearnTajweed,
                              ),
                              const SizedBox(width: 5),
                              _ClassicToolbarCircleChip(
                                icon: Icons.search_rounded,
                                tooltip: 'بحث',
                                tint: contentColor,
                                bgColor: iconChipBg,
                                borderColor: pillBorder,
                                onTap: widget.onOpenSearch,
                              ),
                            ],
                          ),
                        ],
                      ),
                    ),
                    Divider(height: 1, thickness: 1, color: borderColor.withValues(alpha: 0.75)),
                    Container(
                      width: double.infinity,
                      color: secondaryStripBg,
                      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
                      child: Wrap(
                        alignment: WrapAlignment.spaceBetween,
                        crossAxisAlignment: WrapCrossAlignment.center,
                        spacing: 6,
                        runSpacing: 6,
                        children: [
                          Container(
                            padding: const EdgeInsets.symmetric(horizontal: 2, vertical: 1),
                            decoration: BoxDecoration(
                              color: pillBg,
                              borderRadius: BorderRadius.circular(12),
                              border: Border.all(color: pillBorder, width: 0.9),
                            ),
                            child: Row(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                IconButton(
                                  constraints: const BoxConstraints(minWidth: 30, minHeight: 30),
                                  padding: EdgeInsets.zero,
                                  tooltip: 'تكبير الخط',
                                  onPressed: () =>
                                      setState(() => _fontSize = (_fontSize + 2).clamp(18.0, 38.0)),
                                  icon: Icon(Icons.zoom_in_rounded, size: 16, color: contentColor),
                                ),
                                InkWell(
                                  onTap: () => setState(() => _fontSize = 24.0),
                                  borderRadius: BorderRadius.circular(6),
                                  child: Padding(
                                    padding: const EdgeInsets.symmetric(horizontal: 4, vertical: 2),
                                    child: Text(
                                      TajweedEngine.toArabicDigits(_fontSize.round()),
                                      style: TextStyle(
                                        fontSize: 11.5,
                                        fontWeight: FontWeight.bold,
                                        color: accentColor,
                                      ),
                                    ),
                                  ),
                                ),
                                IconButton(
                                  constraints: const BoxConstraints(minWidth: 30, minHeight: 30),
                                  padding: EdgeInsets.zero,
                                  tooltip: 'تصغير الخط',
                                  onPressed: () =>
                                      setState(() => _fontSize = (_fontSize - 2).clamp(18.0, 38.0)),
                                  icon: Icon(Icons.zoom_out_rounded, size: 16, color: contentColor),
                                ),
                              ],
                            ),
                          ),
                          _ClassicMiniAction(
                            icon: Icons.list_rounded,
                            label: 'الفهرس',
                            iconColor: accentColor,
                            textColor: contentColor,
                            chipBg: pillBg.withValues(alpha: 0.75),
                            chipBorder: pillBorder,
                            onTap: widget.onOpenIndex,
                          ),
                          _ClassicMiniAction(
                            icon: Icons.contrast_rounded,
                            label: 'الثيم',
                            iconColor: accentColor,
                            textColor: contentColor,
                            chipBg: pillBg.withValues(alpha: 0.75),
                            chipBorder: pillBorder,
                            onTap: () => widget.repository.cycleThemeMode(),
                          ),
                          _ClassicMiniAction(
                            icon: Icons.settings_rounded,
                            label: 'الإعدادات',
                            iconColor: accentColor,
                            textColor: contentColor,
                            chipBg: pillBg.withValues(alpha: 0.75),
                            chipBorder: pillBorder,
                            onTap: widget.onOpenSettings,
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _ClassicToolbarCircleChip extends StatelessWidget {
  const _ClassicToolbarCircleChip({
    required this.icon,
    required this.tooltip,
    required this.tint,
    required this.bgColor,
    required this.borderColor,
    required this.onTap,
    this.size = 36,
    this.iconSize = 18,
  });

  final IconData icon;
  final String tooltip;
  final Color tint;
  final Color bgColor;
  final Color borderColor;
  final VoidCallback onTap;
  final double size;
  final double iconSize;

  @override
  Widget build(BuildContext context) {
    return Tooltip(
      message: tooltip,
      child: Material(
        color: bgColor,
        shape: CircleBorder(side: BorderSide(color: borderColor, width: 0.9)),
        child: InkWell(
          customBorder: const CircleBorder(),
          onTap: onTap,
          child: SizedBox(
            width: size,
            height: size,
            child: Icon(icon, size: iconSize, color: tint),
          ),
        ),
      ),
    );
  }
}

class _ClassicMiniAction extends StatelessWidget {
  const _ClassicMiniAction({
    required this.icon,
    required this.label,
    required this.iconColor,
    required this.textColor,
    required this.chipBg,
    required this.chipBorder,
    required this.onTap,
  });

  final IconData icon;
  final String label;
  final Color iconColor;
  final Color textColor;
  final Color chipBg;
  final Color chipBorder;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Material(
      color: chipBg,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(12),
        side: BorderSide(color: chipBorder, width: 0.8),
      ),
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(12),
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 6),
          child: Row(
            children: [
              Icon(icon, size: 15, color: iconColor),
              const SizedBox(width: 4),
              Text(
                label,
                style: TextStyle(
                  color: textColor,
                  fontSize: 11.5,
                  fontWeight: FontWeight.bold,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
