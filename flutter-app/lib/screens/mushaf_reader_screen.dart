import 'dart:async';
import 'package:flutter/material.dart';
import '../audio/quran_audio_manager.dart';
import '../data/quran_repository.dart';
import '../engine/tajweed_engine.dart';
import '../fonts/qcf_font_manager.dart';
import '../models/quran_models.dart';
import '../theme/mushaf_theme.dart';
import '../widgets/ayah_action_bottom_sheet.dart';
import '../widgets/mushaf_audio_controls.dart';
import '../widgets/mushaf_ornaments.dart';
import '../widgets/mushaf_page_renderer.dart';
import '../widgets/sky_sanctuary_chrome.dart' show applyOptionalColorFilter;
import '../widgets/verse_share_studio_sheet.dart';

/// Continuous Vertical Scrolling Madinah Mushaf Reader Screen (1:1 mirror of Android MushafReaderScreen.kt).
/// Features:
/// - Smooth continuous vertical scrolling across all 604 fixed 15-line pages.
/// - Real-time audio-synchronized auto-scroll following every recited Ayah line-by-line & page-by-page.
/// - Collapsible / side-dockable reciter audio card (button + swipe-to-fold pull tab).
/// - Tap Ayah medallion or long-press any word to open AyahActionBottomSheet.
class MushafReaderScreen extends StatefulWidget {
  const MushafReaderScreen({
    super.key,
    required this.initialPage,
    required this.repository,
    required this.audioManager,
    required this.qcfFontManager,
    required this.onOpenSearch,
    required this.onOpenIndex,
    required this.onOpenSettings,
    required this.onOpenLearnTajweed,
    this.isKhatmaMode = false,
    this.initialHighlightAyahKey,
  });

  final int initialPage;
  final QuranRepository repository;
  final QuranAudioManager audioManager;
  final QcfFontManager qcfFontManager;
  final VoidCallback onOpenSearch;
  final VoidCallback onOpenIndex;
  final VoidCallback onOpenSettings;
  final VoidCallback onOpenLearnTajweed;
  final bool isKhatmaMode;
  final String? initialHighlightAyahKey;

  @override
  State<MushafReaderScreen> createState() => _MushafReaderScreenState();
}

class _MushafReaderScreenState extends State<MushafReaderScreen> {
  late ScrollController _scrollController;
  late int _currentPage;
  bool _toolbarVisible = true;
  bool _isAudioPlayerCollapsed = false;
  bool _hasAutoCollapsedSession = false;
  Timer? _autoHideTimer;
  Timer? _autoCollapseTimer;
  double _pageExtent = 680.0;
  int? _lastSyncedAyahGlobalId;
  bool _wasActivelyPlaying = false;
  bool _suppressScrollSave = true;
  String? _focusedAyahKey;

  int _resolveCanonicalPage() {
    int page = widget.initialPage;
    final parts = widget.initialHighlightAyahKey?.split(':');
    if (parts != null && parts.length == 2) {
      final s = int.tryParse(parts[0]);
      final a = int.tryParse(parts[1]);
      if (s != null && a != null && s > 0 && a > 0) {
        page = widget.repository.getAyah(s, a)?.page ?? page;
      }
    }
    return page.clamp(1, QuranRepository.totalPages);
  }

  double _computeTargetScrollOffset(int pageNumber, int firstLineIdx, MushafFixedPage fixedPage) {
    final pageScale = widget.repository.settings.pageScale.clamp(0.85, 1.6);
    final effectiveExtent = pageScale > 1.03
        ? _pageExtent * (1.0 + (pageScale - 1.0) * 0.72)
        : _pageExtent;
    final targetIdx = (pageNumber - 1).clamp(0, QuranRepository.totalPages - 1);
    final itemExtent = effectiveExtent + 6.0;
    if (fixedPage.isOpeningSpread) {
      return targetIdx * itemExtent;
    }
    if (firstLineIdx <= 4 && targetIdx > 0) {
      return (targetIdx * itemExtent - effectiveExtent * 0.17).clamp(0.0, double.infinity);
    }
    final lineCenterFrac = 0.10 + ((firstLineIdx + 0.5) / 15.0) * 0.80;
    final offset = ((lineCenterFrac - 0.34) * effectiveExtent).clamp(0.0, effectiveExtent * 0.44);
    return targetIdx * itemExtent + offset;
  }

  @override
  void initState() {
    super.initState();
    _currentPage = _resolveCanonicalPage();
    _focusedAyahKey = widget.initialHighlightAyahKey;
    _lastSyncedAyahGlobalId = null;
    _scrollController = ScrollController();
    _scrollController.addListener(_onScroll);
    widget.audioManager.addListener(_onAudioStateChanged);

    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (_scrollController.hasClients) {
        final fixedPage = widget.repository.getFixedPage(_currentPage);
        int lineIdx = 0;
        if (_focusedAyahKey != null) {
          final parts = _focusedAyahKey!.split(':');
          final fSurah = int.tryParse(parts[0]);
          final fAyah = parts.length > 1 ? int.tryParse(parts[1]) : null;
          if (fSurah != null && fAyah != null) {
            final exact = fixedPage.lines.indexWhere(
              (ln) => ln.words.any((w) => w.surahNumber == fSurah && w.ayahNumber == fAyah),
            );
            lineIdx = exact >= 0
                ? exact
                : fixedPage.lines.indexWhere(
                    (ln) => ln.type == MushafLineType.surahName && ln.surahNumber == fSurah,
                  );
            if (lineIdx < 0) lineIdx = 0;
          }
        }
        final targetOffset = _computeTargetScrollOffset(_currentPage, lineIdx, fixedPage);
        if (targetOffset > 0) {
          _scrollController.jumpTo(targetOffset);
        }
      }
      _suppressScrollSave = false;
      if (widget.isKhatmaMode) {
        widget.repository.syncKhatmaFromPage(_currentPage);
      } else if (_focusedAyahKey != null) {
        final parts = _focusedAyahKey!.split(':');
        final fSurah = int.tryParse(parts[0]);
        final fAyah = parts.length > 1 ? int.tryParse(parts[1]) : null;
        if (fSurah != null && fAyah != null) {
          final targetAyah = widget.repository.getAyah(fSurah, fAyah);
          if (targetAyah != null) {
            widget.repository.saveLastReadAyah(targetAyah);
          }
        }
      }
      _scheduleAutoHide();
    });
  }

  @override
  void dispose() {
    _autoHideTimer?.cancel();
    _autoCollapseTimer?.cancel();
    _scrollController.removeListener(_onScroll);
    _scrollController.dispose();
    widget.audioManager.removeListener(_onAudioStateChanged);
    super.dispose();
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

  void _scheduleAutoHide() {
    _autoHideTimer?.cancel();
    if (_toolbarVisible && widget.repository.settings.autoHideToolbar) {
      _autoHideTimer = Timer(const Duration(seconds: 5), () {
        if (mounted) setState(() => _toolbarVisible = false);
      });
    }
  }

  void _onScroll() {
    if (_suppressScrollSave || !_scrollController.hasClients || _pageExtent <= 0) return;
    final itemExtent = _pageExtent + 6;
    final approxPage =
        ((_scrollController.offset + _pageExtent * 0.45) / itemExtent).floor() + 1;
    final clamped = approxPage.clamp(1, QuranRepository.totalPages);
    if (clamped != _currentPage) {
      setState(() => _currentPage = clamped);
      if (widget.isKhatmaMode) {
        widget.repository.syncKhatmaFromPage(clamped);
      } else {
        widget.repository.saveLastRead(clamped);
      }
    }
  }

  void _onAudioStateChanged() {
    _syncAudioAutoCollapse();
    final activeNow = widget.audioManager.isActive &&
        (widget.audioManager.isPlaying || widget.audioManager.isBuffering);
    if (!activeNow) {
      _wasActivelyPlaying = false;
      if (!widget.audioManager.isActive) {
        _lastSyncedAyahGlobalId = null;
      }
      return;
    }
    final active = widget.audioManager.currentAyah;
    if (active == null) return;
    final justStartedOrResumed = !_wasActivelyPlaying;
    final ayahChanged = active.globalId != _lastSyncedAyahGlobalId;
    if (!justStartedOrResumed && !ayahChanged) return;

    _wasActivelyPlaying = true;
    _lastSyncedAyahGlobalId = active.globalId;
    if (!widget.isKhatmaMode) {
      widget.repository.saveLastReadAyah(active);
    }
    if (!_scrollController.hasClients) return;

    final fixedPage = widget.repository.getFixedPage(active.page);
    int firstLineIdx = fixedPage.lines.indexWhere(
      (ln) => ln.words.any(
        (w) => w.surahNumber == active.surahNumber && w.ayahNumber == active.ayahNumber,
      ),
    );
    if (firstLineIdx < 0) firstLineIdx = 0;

    final targetOffset = _computeTargetScrollOffset(active.page, firstLineIdx, fixedPage);

    if ((active.page - _currentPage).abs() > 3) {
      _scrollController.jumpTo(targetOffset);
    } else {
      _scrollController.animateTo(
        targetOffset,
        duration: const Duration(milliseconds: 420),
        curve: Curves.easeOutCubic,
      );
    }
  }

  void _jumpToPage(int page) {
    final clamped = page.clamp(1, QuranRepository.totalPages);
    setState(() => _currentPage = clamped);
    if (_scrollController.hasClients) {
      _scrollController.jumpTo((clamped - 1) * (_pageExtent + 6));
    }
    if (widget.isKhatmaMode) {
      widget.repository.syncKhatmaFromPage(clamped);
    } else {
      widget.repository.saveLastRead(clamped);
    }
  }

  void _openAyahSheet(Ayah ayah, MushafPalette palette, TajweedRenderConfig renderConfig) {
    final surah = widget.repository.getSurah(ayah.surahNumber);
    if (surah == null) return;
    setState(() {
      _focusedAyahKey = '${ayah.surahNumber}:${ayah.ayahNumber}';
    });
    if (!widget.isKhatmaMode) {
      widget.repository.saveLastReadAyah(ayah);
    }
    final reciter = widget.repository.getReciter(
      widget.repository.settings.selectedReciterId,
    );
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
          if (!widget.isKhatmaMode) {
            widget.repository.saveLastReadAyah(ayah);
          }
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
          if (!widget.isKhatmaMode) {
            widget.repository.saveLastReadAyah(ayah);
          }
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
            const SnackBar(content: Text('جاري تجهيز صوت الآية للمشاركة...')),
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

  void _openReciterPickerSheet() {
    showReciterPickerBottomSheet(
      context: context,
      repository: widget.repository,
      audioManager: widget.audioManager,
    );
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: Listenable.merge([widget.repository, widget.audioManager]),
      builder: (context, _) {
        final settings = widget.repository.settings;
        final palette = mushafPaletteFor(settings.themeMode);
        final renderConfig = TajweedRenderConfig(
          enabled: settings.tajweedEnabled,
          baseTextColor: palette.textPrimary,
          ayahNumberColor: palette.ayahNumberAccent,
          customRuleColors: settings.customRuleColors,
          disabledFamilies: settings.disabledFamilies,
          isDarkSurface: palette.isDark,
        );
        final currentPageData = widget.repository.getPage(_currentPage);
        final activeAyah = widget.audioManager.isActive ? widget.audioManager.currentAyah : null;
        final highlightedKey =
            activeAyah != null ? '${activeAyah.surahNumber}:${activeAyah.ayahNumber}' : null;

        return Directionality(
          textDirection: TextDirection.rtl,
          child: Scaffold(
            backgroundColor: palette.pageOuterBackground,
            body: Column(
              children: [
                Expanded(
                  child: Stack(
                    children: [
                      // Continuous Vertical Scrolling Mushaf Viewport (604 Fixed 15-Line Pages)
                      SafeArea(
                        bottom: _focusedAyahKey == null,
                        child: LayoutBuilder(
                          builder: (context, constraints) {
                            _pageExtent = constraints.maxHeight.clamp(520.0, 1200.0);
                            final pageScale = settings.pageScale.clamp(0.85, 1.6);
                            final isZoomedReflow = pageScale > 1.03;
                            return ListView.separated(
                              controller: _scrollController,
                              itemCount: QuranRepository.totalPages,
                              separatorBuilder: (_, __) => const SizedBox(height: 6),
                              itemBuilder: (context, index) {
                                final pageNum = index + 1;
                                final pageData = widget.repository.getPage(pageNum);
                                final fixedPage = widget.repository.getFixedPage(pageNum);

                                return Center(
                                  child: ConstrainedBox(
                                    constraints: isZoomedReflow
                                        ? BoxConstraints(
                                            maxWidth: 660,
                                            minHeight: _pageExtent,
                                          )
                                        : BoxConstraints(
                                            maxWidth: 660,
                                            minHeight: _pageExtent,
                                            maxHeight: _pageExtent,
                                          ),
                                    child: GestureDetector(
                                      onTap: () {
                                        setState(() => _toolbarVisible = !_toolbarVisible);
                                        _scheduleAutoHide();
                                      },
                                      child: MushafReferencePageScaffold(
                                        surah: pageData.primarySurah,
                                        pageNumber: pageData.pageNumber,
                                        juzNumber: pageData.juzNumber,
                                        hizbQuarter: pageData.hizbQuarter,
                                        showOrnaments: settings.ornamentsEnabled,
                                        palette: palette,
                                        expandToContent: isZoomedReflow,
                                        body: MushafPageRenderer(
                                          fixedPage: fixedPage,
                                          surahsByNumber: widget.repository.surahsByNumber,
                                          ayahsByKey: widget.repository.ayahsByKey,
                                          qcfFontManager: widget.qcfFontManager,
                                          tajweedEngine: widget.repository.tajweedEngine,
                                          renderConfig: renderConfig,
                                          palette: palette,
                                          showOrnaments: settings.ornamentsEnabled,
                                          highlightedAyahKey: highlightedKey,
                                          focusedAyahKey: _focusedAyahKey,
                                          bookmarkedAyahKeys: widget.repository.bookmarkedAyahKeys,
                                          favoriteAyahKeys: widget.repository.favoriteAyahKeys,
                                          hifzMarkedAyahKeys: const {},
                                          textScale: pageScale,
                                          referencePageHeight: _pageExtent,
                                          onWordTapped: (word) {
                                            if (word.isAyahEnd) {
                                              final ayah = widget.repository.getAyah(
                                                word.surahNumber,
                                                word.ayahNumber,
                                              );
                                              if (ayah != null) {
                                                _openAyahSheet(ayah, palette, renderConfig);
                                              }
                                            } else {
                                              setState(() => _toolbarVisible = !_toolbarVisible);
                                              _scheduleAutoHide();
                                            }
                                          },
                                          onWordLongPressed: (word) {
                                            final ayah = widget.repository.getAyah(
                                              word.surahNumber,
                                              word.ayahNumber,
                                            );
                                            if (ayah != null) {
                                              _openAyahSheet(ayah, palette, renderConfig);
                                            }
                                          },
                                        ),
                                      ),
                                    ),
                                  ),
                                );
                              },
                            );
                          },
                        ),
                      ),

                      // Top Auto-Hiding Toolbar
                      AnimatedPositioned(
                        duration: const Duration(milliseconds: 240),
                        top: _toolbarVisible ? 0 : (widget.isKhatmaMode ? -190 : -140),
                        left: 0,
                        right: 0,
                        child: _buildTopToolbar(palette, currentPageData, settings),
                      ),

                      // Collapsible Side-Dockable Audio Player inside Mushaf bottom corner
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
                              onOpenReciterPicker: _openReciterPickerSheet,
                            ),
                          ),
                        ),
                    ],
                  ),
                ),
                // Dedicated Outer Bar completely outside the Mushaf pages & Ayahs
                if (_focusedAyahKey != null)
                  SafeArea(
                    top: false,
                    child: _buildFocusedAyahPill(palette),
                  ),
              ],
            ),
          ),
        );
      },
    );
  }

  Widget _buildFocusedAyahPill(MushafPalette palette) {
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
                  if (!widget.isKhatmaMode) {
                    widget.repository.saveLastReadAyah(targetAyah);
                  }
                  final reciter = widget.repository.getReciter(
                    widget.repository.settings.selectedReciterId,
                  );
                  widget.audioManager.playAyah(targetAyah, reciter);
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

  Widget _buildTopToolbar(
    MushafPalette palette,
    MushafPage pageData,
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
                    if (widget.isKhatmaMode)
                      Container(
                        width: double.infinity,
                        color: isDark
                            ? kGoldDomeBright.withValues(alpha: 0.22)
                            : const Color(0xFFFEF5DF).withValues(alpha: 0.94),
                        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                        child: Row(
                          children: [
                            Icon(
                              Icons.auto_stories_rounded,
                              size: 16,
                              color: isDark ? kGoldDomeBright : goldHighlight,
                            ),
                            const SizedBox(width: 6),
                            Expanded(
                              child: Text(
                                'وضع الختمة المستقل • الجزء ${TajweedEngine.toArabicDigits(pageData.juzNumber)} • ص ${TajweedEngine.toArabicDigits(_currentPage)}',
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: TextStyle(
                                  fontSize: 11.5,
                                  fontWeight: FontWeight.bold,
                                  color: isDark ? kGoldDomeBright : contentColor,
                                ),
                              ),
                            ),
                            const SizedBox(width: 8),
                            InkWell(
                              onTap: () => Navigator.pop(context),
                              borderRadius: BorderRadius.circular(10),
                              child: Container(
                                padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 3),
                                decoration: BoxDecoration(
                                  color: isDark
                                      ? kGoldDomeBright.withValues(alpha: 0.20)
                                      : Colors.white,
                                  borderRadius: BorderRadius.circular(10),
                                  border: Border.all(
                                    color: goldHighlight.withValues(alpha: 0.7),
                                    width: 0.8,
                                  ),
                                ),
                                child: Text(
                                  'العودة للختمة',
                                  style: TextStyle(
                                    fontSize: 10.5,
                                    fontWeight: FontWeight.bold,
                                    color: contentColor,
                                  ),
                                ),
                              ),
                            ),
                          ],
                        ),
                      ),
                    Padding(
                      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 6),
                      child: Row(
                        children: [
                          _ToolbarCircleChip(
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
                              onTap: _showPageJumpDialog,
                              child: Padding(
                                padding: const EdgeInsets.symmetric(horizontal: 4, vertical: 2),
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Text(
                                      pageData.primarySurah.name,
                                      maxLines: 1,
                                      overflow: TextOverflow.ellipsis,
                                      style: TextStyle(
                                        fontFamily: 'Amiri',
                                        fontSize: 19,
                                        fontWeight: FontWeight.bold,
                                        color: contentColor,
                                      ),
                                    ),
                                    Text(
                                      'صفحة ${TajweedEngine.toArabicDigits(_currentPage)} • الجزء ${TajweedEngine.toArabicDigits(pageData.juzNumber)} (للانتقال)',
                                      maxLines: 1,
                                      overflow: TextOverflow.ellipsis,
                                      style: TextStyle(
                                        fontSize: 10,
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
                              _ToolbarCircleChip(
                                icon: Icons.record_voice_over_rounded,
                                tooltip: 'اختيار القارئ',
                                tint: contentColor,
                                bgColor: iconChipBg,
                                borderColor: pillBorder,
                                onTap: () => showReciterPickerBottomSheet(
                                  context: context,
                                  repository: widget.repository,
                                  audioManager: widget.audioManager,
                                ),
                              ),
                              const SizedBox(width: 5),
                              _ToolbarCircleChip(
                                icon: Icons.volume_up_rounded,
                                tooltip: 'تشغيل التلاوة المتواصلة',
                                tint: accentColor,
                                bgColor: pillBg,
                                borderColor: accentColor.withValues(alpha: 0.45),
                                onTap: () {
                                  _autoCollapseTimer?.cancel();
                                  _autoCollapseTimer = null;
                                  setState(() {
                                    _isAudioPlayerCollapsed = false;
                                    _hasAutoCollapsedSession = false;
                                  });
                                  Ayah? targetAyah;
                                  if (_focusedAyahKey != null) {
                                    final parts = _focusedAyahKey!.split(':');
                                    final fs = int.tryParse(parts[0]);
                                    final fa = parts.length > 1 ? int.tryParse(parts[1]) : null;
                                    if (fs != null && fa != null) {
                                      targetAyah = widget.repository.getAyah(fs, fa);
                                    }
                                  }
                                  if (targetAyah == null && !widget.isKhatmaMode && settings.lastReadPage == _currentPage) {
                                    targetAyah = widget.repository.getAyah(
                                      settings.lastReadSurah,
                                      settings.lastReadAyah,
                                    );
                                  }
                                  if (targetAyah == null) {
                                    final active = widget.audioManager.currentAyah;
                                    if (active != null && active.page == _currentPage) {
                                      targetAyah = active;
                                    }
                                  }
                                  targetAyah ??= pageData.allAyahs.isNotEmpty ? pageData.allAyahs.first : null;
                                  if (targetAyah != null) {
                                    setState(() {
                                      _focusedAyahKey = '${targetAyah!.surahNumber}:${targetAyah.ayahNumber}';
                                    });
                                    if (!widget.isKhatmaMode) {
                                      widget.repository.saveLastReadAyah(targetAyah);
                                    }
                                    final reciter = widget.repository.getReciter(settings.selectedReciterId);
                                    widget.audioManager.playAyah(targetAyah, reciter);
                                  }
                                },
                              ),
                              const SizedBox(width: 5),
                              _ToolbarCircleChip(
                                icon: Icons.palette_rounded,
                                tooltip: 'تعلم التجويد',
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
                              _ToolbarCircleChip(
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
                                  tooltip: 'تكبير',
                                  onPressed: () => widget.repository.updateSettings(
                                    settings.copyWith(
                                      pageScale: (settings.pageScale + 0.1).clamp(0.85, 1.6),
                                    ),
                                  ),
                                  icon: Icon(Icons.zoom_in_rounded, size: 16, color: contentColor),
                                ),
                                InkWell(
                                  onTap: () => widget.repository.updateSettings(
                                    settings.copyWith(pageScale: 1.0),
                                  ),
                                  borderRadius: BorderRadius.circular(6),
                                  child: Padding(
                                    padding: const EdgeInsets.symmetric(horizontal: 4, vertical: 2),
                                    child: Text(
                                      '${(settings.pageScale * 100).round()}%',
                                      style: TextStyle(
                                        fontSize: 11,
                                        fontWeight: FontWeight.bold,
                                        color: accentColor,
                                      ),
                                    ),
                                  ),
                                ),
                                IconButton(
                                  constraints: const BoxConstraints(minWidth: 30, minHeight: 30),
                                  padding: EdgeInsets.zero,
                                  tooltip: 'تصغير',
                                  onPressed: () => widget.repository.updateSettings(
                                    settings.copyWith(
                                      pageScale: (settings.pageScale - 0.1).clamp(0.85, 1.6),
                                    ),
                                  ),
                                  icon: Icon(Icons.zoom_out_rounded, size: 16, color: contentColor),
                                ),
                              ],
                            ),
                          ),
                          _MiniAction(
                            icon: Icons.list_rounded,
                            label: 'الفهرس',
                            iconColor: accentColor,
                            textColor: contentColor,
                            chipBg: pillBg.withValues(alpha: 0.75),
                            chipBorder: pillBorder,
                            onTap: widget.onOpenIndex,
                          ),
                          _MiniAction(
                            icon: Icons.contrast_rounded,
                            label: 'الثيم',
                            iconColor: accentColor,
                            textColor: contentColor,
                            chipBg: pillBg.withValues(alpha: 0.75),
                            chipBorder: pillBorder,
                            onTap: () => widget.repository.cycleThemeMode(),
                          ),
                          _MiniAction(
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

  void _showPageJumpDialog() {
    final ctrl = TextEditingController(text: _currentPage.toString());
    showDialog<void>(
      context: context,
      builder: (ctx) => Directionality(
        textDirection: TextDirection.rtl,
        child: AlertDialog(
          title: const Text('الانتقال المباشر إلى صفحة'),
          content: TextField(
            controller: ctrl,
            keyboardType: TextInputType.number,
            decoration: const InputDecoration(
              labelText: 'رقم الصفحة (١ - ٦٠٤)',
              border: OutlineInputBorder(),
            ),
          ),
          actions: [
            TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('إلغاء')),
            TextButton(
              onPressed: () {
                final p = int.tryParse(ArabicNormalizer.toWesternDigits(ctrl.text.trim()));
                if (p != null && p >= 1 && p <= QuranRepository.totalPages) {
                  Navigator.pop(ctx);
                  _jumpToPage(p);
                }
              },
              child: const Text('انتقال'),
            ),
          ],
        ),
      ),
    );
  }
}

class _ToolbarCircleChip extends StatelessWidget {
  const _ToolbarCircleChip({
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

class _MiniAction extends StatelessWidget {
  const _MiniAction({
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

