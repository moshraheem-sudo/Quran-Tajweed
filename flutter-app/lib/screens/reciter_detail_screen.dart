import 'package:flutter/material.dart';
import '../audio/quran_audio_manager.dart';
import '../data/quran_repository.dart';
import '../engine/tajweed_engine.dart';
import '../models/quran_models.dart';
import '../theme/mushaf_theme.dart';
import '../widgets/noor_quran_audio_player.dart';
import '../widgets/sky_sanctuary_chrome.dart';

/// Sky-Sanctuary Reciter Detail Screen (1:1 mirror of Android ReciterDetailScreen.kt):
/// - Mosque Dome Sky Header + dynamic Riwayah & Style tabs from mp3quran.net v3 API
/// - Royal Sapphire Full Mushaf Download Hero Card (X / 114 سورة) with live progress & stop
/// - Frosted Pearl quick Surah search & per-surah cards with Play/Pause, Bookmark, Share MP3,
///   and Download / Cancel / Delete.
class ReciterDetailScreen extends StatefulWidget {
  const ReciterDetailScreen({
    super.key,
    required this.reciter,
    required this.repository,
    required this.audioManager,
  });

  final ReciterInfo reciter;
  final QuranRepository repository;
  final QuranAudioManager audioManager;

  @override
  State<ReciterDetailScreen> createState() => _ReciterDetailScreenState();
}

class _ReciterDetailScreenState extends State<ReciterDetailScreen> {
  List<ReciterStyle> _styles = const [];
  int _selectedStyleIdx = 0;
  bool _loadingStyles = true;
  String _surahQuery = '';
  Set<int> _downloadedSurahNums = const {};
  final TextEditingController _searchCtrl = TextEditingController();

  @override
  void initState() {
    super.initState();
    widget.audioManager.addListener(_onAudioOrDownloadChanged);
    _loadStyles();
  }

  @override
  void dispose() {
    widget.audioManager.removeListener(_onAudioOrDownloadChanged);
    _searchCtrl.dispose();
    super.dispose();
  }

  void _onAudioOrDownloadChanged() {
    _refreshDownloadedForSelectedStyle();
  }

  Future<void> _loadStyles() async {
    final fetched = await widget.repository.fetchReciterStyles(widget.reciter);
    if (!mounted) return;
    setState(() {
      _styles = fetched;
      _selectedStyleIdx = 0;
      _loadingStyles = false;
    });
    await _refreshDownloadedForSelectedStyle();
  }

  Future<void> _refreshDownloadedForSelectedStyle() async {
    if (_styles.isEmpty) return;
    final style = _styles[_selectedStyleIdx];
    final downloaded = <int>{};
    for (final s in style.availableSurahs) {
      if (await widget.audioManager.isReciterSurahMp3Downloaded(
        widget.reciter.id,
        style.id,
        s,
      )) {
        downloaded.add(s);
      }
    }
    if (mounted) setState(() => _downloadedSurahNums = downloaded);
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: Listenable.merge([widget.repository, widget.audioManager]),
      builder: (context, _) {
        final activeStyle = _styles.isNotEmpty ? _styles[_selectedStyleIdx] : null;
        final playerState = widget.audioManager.reciterSurahState;
        final fullProg = widget.audioManager.fullReciterDownloadProgress;
        final isDownloadingThis = fullProg != null &&
            activeStyle != null &&
            fullProg.reciterId == widget.reciter.id &&
            fullProg.styleId == activeStyle.id &&
            fullProg.inProgress;
        final isFavorite = widget.repository.favoriteReciterIds.contains(widget.reciter.id);

        final q = _surahQuery.trim();
        final availableSet = activeStyle?.availableSurahs.toSet() ??
            Set<int>.from(List<int>.generate(114, (i) => i + 1));
        final qNorm = ArabicNormalizer.normalizeForSearch(q);
        final qWest = ArabicNormalizer.toWesternDigits(q);
        final surahs = widget.repository.surahs.where((s) {
          if (!availableSet.contains(s.number)) return false;
          if (q.isEmpty) return true;
          return s.name.contains(q) ||
              ArabicNormalizer.normalizeForSearch(s.name).contains(qNorm) ||
              s.number.toString() == qWest;
        }).toList();

        final p = SkySanctuaryPalette.of(context);
        return Directionality(
          textDirection: TextDirection.rtl,
          child: Scaffold(
            backgroundColor: p.pageContainerBg,
            body: SkySanctuaryPageScaffoldBox(
              child: CustomScrollView(
                slivers: [
                  SliverToBoxAdapter(
                    child: SkySanctuarySectionHeader(
                      title: widget.reciter.arabicName,
                      subtitle: activeStyle?.displayName ?? widget.reciter.tagsSubtitle,
                      onBack: () => Navigator.of(context).pop(),
                      trailingActionIcon: isFavorite
                          ? Icons.bookmark_rounded
                          : Icons.bookmark_border_rounded,
                      trailingActionTooltip:
                          isFavorite ? 'إزالة من المفضلة' : 'إضافة للمفضلة',
                      onTrailingAction: () =>
                          widget.repository.toggleFavoriteReciter(widget.reciter.id),
                    ),
                  ),

                  if (_styles.isNotEmpty)
                    SliverToBoxAdapter(
                      child: Padding(
                        padding: const EdgeInsets.only(top: 12),
                        child: _ReciterStylesSelectorBar(
                          styles: _styles,
                          selectedIndex: _selectedStyleIdx,
                          onSelect: (idx) {
                            setState(() => _selectedStyleIdx = idx);
                            _refreshDownloadedForSelectedStyle();
                          },
                        ),
                      ),
                    ),

                  if (activeStyle != null)
                    SliverToBoxAdapter(
                      child: Padding(
                        padding: const EdgeInsets.only(top: 12),
                        child: _ReciterFullDownloadHeroCard(
                          style: activeStyle,
                          downloadedCount: _downloadedSurahNums.length,
                          isDownloadingThis: isDownloadingThis,
                          progress: fullProg,
                          onDownloadAll: () => widget.audioManager
                              .downloadFullMushafForReciter(widget.reciter, activeStyle),
                          onCancel: widget.audioManager.cancelFullReciterDownload,
                        ),
                      ),
                    ),

                  SliverToBoxAdapter(
                    child: Padding(
                      padding: const EdgeInsets.only(top: 12),
                      child: SkyPearlSearchField(
                        controller: _searchCtrl,
                        hintText: 'ابحث عن سورة بالاسم أو الرقم...',
                        onChanged: (v) => setState(() => _surahQuery = v),
                      ),
                    ),
                  ),

                  if (_loadingStyles)
                    SliverToBoxAdapter(
                      child: Center(
                        child: ConstrainedBox(
                          constraints: const BoxConstraints(
                            maxWidth: SkySanctuaryTokens.maxContentWidth,
                          ),
                          child: Padding(
                            padding: const EdgeInsets.fromLTRB(16, 12, 16, 0),
                            child: Container(
                              width: double.infinity,
                              padding: const EdgeInsets.symmetric(vertical: 36),
                              decoration: BoxDecoration(
                                color: p.pearlCardBg,
                                borderRadius: BorderRadius.circular(20),
                                border: Border.all(
                                  color: p.pearlCardBorder,
                                ),
                              ),
                              child: Center(
                                child: CircularProgressIndicator(
                                  color: p.sapphireDeepAccent,
                                ),
                              ),
                            ),
                          ),
                        ),
                      ),
                    )
                  else if (activeStyle != null) ...[
                    SliverToBoxAdapter(
                      child: Padding(
                        padding: const EdgeInsets.only(top: 12, bottom: 8),
                        child: SkySectionLabelRow(
                          title: 'سور التلاوة',
                          badgeText: '${TajweedEngine.toArabicDigits(surahs.length)} سورة',
                        ),
                      ),
                    ),
                    SliverList.separated(
                      itemCount: surahs.length,
                      separatorBuilder: (_, __) => const SizedBox(height: 10),
                      itemBuilder: (context, idx) {
                        final surah = surahs[idx];
                        final isDownloaded = _downloadedSurahNums.contains(surah.number);
                        final isPlayingThis = playerState.isActive &&
                            playerState.isPlaying &&
                            playerState.reciter?.id == widget.reciter.id &&
                            playerState.style?.id == activeStyle.id &&
                            playerState.surahNumber == surah.number;
                        final isBufferingThis = playerState.isActive &&
                            playerState.isBuffering &&
                            playerState.reciter?.id == widget.reciter.id &&
                            playerState.style?.id == activeStyle.id &&
                            playerState.surahNumber == surah.number;
                        final isBookmarked = widget.repository.isReciterSurahBookmarked(
                          widget.reciter.id,
                          activeStyle.id,
                          surah.number,
                        );
                        final dlKey = QuranAudioManager.singleDownloadKey(
                          widget.reciter.id,
                          activeStyle.id,
                          surah.number,
                        );
                        final singleProgress =
                            widget.audioManager.singleSurahDownloadProgress[dlKey];

                        return _ReciterSurahPearlCard(
                          surah: surah,
                          isPlayingThis: isPlayingThis,
                          isBufferingThis: isBufferingThis,
                          isDownloaded: isDownloaded,
                          isBookmarked: isBookmarked,
                          singleDownloadProgress: singleProgress,
                          onCardTap: () {
                            widget.audioManager.playReciterSurahMp3(
                              reciter: widget.reciter,
                              style: activeStyle,
                              surahNumber: surah.number,
                              surahName: surah.name,
                            );
                            showNoorQuranFullAudioPlayerSheet(
                              context: context,
                              repository: widget.repository,
                              audioManager: widget.audioManager,
                            );
                          },
                          onPlayTap: () {
                            widget.audioManager.playReciterSurahMp3(
                              reciter: widget.reciter,
                              style: activeStyle,
                              surahNumber: surah.number,
                              surahName: surah.name,
                            );
                          },
                          onBookmarkTap: () async {
                            final added = await widget.repository
                                .toggleReciterSurahBookmark(
                              widget.reciter,
                              activeStyle,
                              surah,
                            );
                            if (context.mounted) {
                              ScaffoldMessenger.of(context).showSnackBar(
                                SnackBar(
                                  content: Text(
                                    added
                                        ? 'تم حفظ السورة في علامات القراء'
                                        : 'تمت إزالة العلامة',
                                  ),
                                ),
                              );
                            }
                          },
                          onShareTap: () async {
                            ScaffoldMessenger.of(context).showSnackBar(
                              const SnackBar(
                                content: Text('جاري تجهيز ملف السورة للمشاركة...'),
                              ),
                            );
                            final err = await widget.audioManager.shareReciterSurahMp3(
                              widget.reciter,
                              activeStyle,
                              surah,
                            );
                            if (err != null && context.mounted) {
                              ScaffoldMessenger.of(context)
                                  .showSnackBar(SnackBar(content: Text(err)));
                            }
                          },
                          onCancelDownload: () {
                            widget.audioManager.cancelSingleReciterSurahDownload(
                              widget.reciter.id,
                              activeStyle.id,
                              surah.number,
                            );
                          },
                          onDownloadOrDelete: () async {
                            if (isDownloaded) {
                              await widget.audioManager.deleteReciterSurahMp3(
                                widget.reciter.id,
                                activeStyle.id,
                                surah.number,
                              );
                            } else {
                              final err = await widget.audioManager
                                  .downloadSingleReciterSurahMp3(
                                widget.reciter,
                                activeStyle,
                                surah.number,
                              );
                              if (context.mounted && err != null) {
                                ScaffoldMessenger.of(context)
                                    .showSnackBar(SnackBar(content: Text(err)));
                              }
                            }
                          },
                        );
                      },
                    ),
                  ],

                  SliverToBoxAdapter(
                    child: SizedBox(
                      height: 112 + MediaQuery.of(context).padding.bottom,
                    ),
                  ),
                ],
              ),
            ),
          ),
        );
      },
    );
  }
}

class _ReciterStylesSelectorBar extends StatelessWidget {
  const _ReciterStylesSelectorBar({
    required this.styles,
    required this.selectedIndex,
    required this.onSelect,
  });

  final List<ReciterStyle> styles;
  final int selectedIndex;
  final ValueChanged<int> onSelect;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    if (styles.length <= 3) {
      return Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: SkySanctuaryTokens.maxContentWidth),
          child: Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
            child: Container(
              padding: const EdgeInsets.all(5),
              decoration: BoxDecoration(
                color: p.pearlCardBg,
                borderRadius: BorderRadius.circular(20),
                border: Border.all(color: p.pearlCardStrongBorder),
                boxShadow: const [
                  BoxShadow(
                    color: Color(0x140E3B63),
                    blurRadius: 8,
                    offset: Offset(0, 3),
                  ),
                ],
              ),
              child: Row(
                children: List.generate(styles.length, (idx) {
                  final st = styles[idx];
                  final isSelected = idx == selectedIndex;
                  return Expanded(
                    child: Padding(
                      padding: EdgeInsetsDirectional.only(
                        end: idx == styles.length - 1 ? 0 : 5,
                      ),
                      child: Material(
                        color: Colors.transparent,
                        borderRadius: BorderRadius.circular(15),
                        child: InkWell(
                          onTap: () => onSelect(idx),
                          borderRadius: BorderRadius.circular(15),
                          child: Container(
                            constraints: const BoxConstraints(minHeight: 42),
                            padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 10),
                            decoration: BoxDecoration(
                              borderRadius: BorderRadius.circular(15),
                              gradient: isSelected
                                  ? LinearGradient(
                                      colors: p.sapphireButtonGradient,
                                    )
                                  : null,
                            ),
                            alignment: Alignment.center,
                            child: Text(
                              st.displayName,
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: TextStyle(
                                fontFamily: 'Cairo',
                                fontSize: 12,
                                fontWeight: isSelected ? FontWeight.bold : FontWeight.w600,
                                color: isSelected ? Colors.white : p.inkPrimary,
                              ),
                            ),
                          ),
                        ),
                      ),
                    ),
                  );
                }),
              ),
            ),
          ),
        ),
      );
    }

    return Center(
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: SkySanctuaryTokens.maxContentWidth),
        child: SizedBox(
          height: 44,
          child: ListView.separated(
            scrollDirection: Axis.horizontal,
            padding: const EdgeInsets.symmetric(horizontal: 16),
            itemCount: styles.length,
            separatorBuilder: (_, __) => const SizedBox(width: 8),
            itemBuilder: (_, idx) {
              final st = styles[idx];
              final isSelected = idx == selectedIndex;
              return Material(
                color: isSelected ? Colors.transparent : p.pearlCardBg,
                borderRadius: BorderRadius.circular(16),
                child: InkWell(
                  onTap: () => onSelect(idx),
                  borderRadius: BorderRadius.circular(16),
                  child: Container(
                    padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
                    decoration: BoxDecoration(
                      borderRadius: BorderRadius.circular(16),
                      gradient: isSelected
                          ? LinearGradient(colors: p.sapphireButtonGradient)
                          : null,
                      border: Border.all(
                        color: isSelected
                            ? p.sapphireHeroBorder
                            : p.pearlCardStrongBorder,
                      ),
                    ),
                    alignment: Alignment.center,
                    child: Text(
                      st.displayName,
                      maxLines: 1,
                      style: TextStyle(
                        fontFamily: 'Cairo',
                        fontSize: 12,
                        fontWeight: isSelected ? FontWeight.bold : FontWeight.w600,
                        color: isSelected ? Colors.white : p.inkPrimary,
                      ),
                    ),
                  ),
                ),
              );
            },
          ),
        ),
      ),
    );
  }
}

class _ReciterFullDownloadHeroCard extends StatelessWidget {
  const _ReciterFullDownloadHeroCard({
    required this.style,
    required this.downloadedCount,
    required this.isDownloadingThis,
    required this.progress,
    required this.onDownloadAll,
    required this.onCancel,
  });

  final ReciterStyle style;
  final int downloadedCount;
  final bool isDownloadingThis;
  final FullReciterDownloadProgress? progress;
  final VoidCallback onDownloadAll;
  final VoidCallback onCancel;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    final totalCount = style.availableSurahs.length;
    final isComplete = totalCount > 0 && downloadedCount >= totalCount;

    return SkySapphireHeroCard(
      borderRadius: 22,
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          children: [
            Row(
              children: [
                Expanded(
                  child: Row(
                    children: [
                      Container(
                        width: 42,
                        height: 42,
                        decoration: BoxDecoration(
                          color: Colors.white.withValues(alpha: 0.18),
                          shape: BoxShape.circle,
                          border: Border.all(
                            color: Colors.white.withValues(alpha: 0.28),
                          ),
                        ),
                        child: Icon(
                          isComplete
                              ? Icons.check_circle_rounded
                              : Icons.cloud_download_rounded,
                          color: p.goldHighlight,
                          size: 22,
                        ),
                      ),
                      const SizedBox(width: 10),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(
                              isDownloadingThis && progress != null
                                  ? 'جاري التنزيل (${TajweedEngine.toArabicDigits(progress!.completedSurahs)} / ${TajweedEngine.toArabicDigits(progress!.totalSurahs)})'
                                  : 'تنزيل المصحف بالكامل (${TajweedEngine.toArabicDigits(downloadedCount)} / ${TajweedEngine.toArabicDigits(totalCount)} سورة)',
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: const TextStyle(
                                fontFamily: 'Cairo',
                                fontSize: 13.5,
                                fontWeight: FontWeight.w800,
                                color: Colors.white,
                              ),
                            ),
                            Text(
                              isComplete
                                  ? 'المصحف محمّل بالكامل وجاهز للاستماع دون إنترنت'
                                  : 'للاستماع للتلاوة دون الحاجة للاتصال بالإنترنت',
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: TextStyle(
                                fontFamily: 'Cairo',
                                fontSize: 11.5,
                                color: Colors.white.withValues(alpha: 0.86),
                              ),
                            ),
                          ],
                        ),
                      ),
                    ],
                  ),
                ),
                const SizedBox(width: 8),
                if (isDownloadingThis)
                  Material(
                    color: Colors.white.withValues(alpha: 0.22),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(14),
                      side: BorderSide(color: Colors.white.withValues(alpha: 0.35)),
                    ),
                    child: InkWell(
                      onTap: onCancel,
                      borderRadius: BorderRadius.circular(14),
                      child: const Padding(
                        padding: EdgeInsets.symmetric(horizontal: 10, vertical: 8),
                        child: Row(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            Icon(Icons.close_rounded, color: Colors.white, size: 16),
                            SizedBox(width: 4),
                            Text(
                              'إيقاف',
                              style: TextStyle(
                                fontFamily: 'Cairo',
                                fontSize: 12,
                                fontWeight: FontWeight.bold,
                                color: Colors.white,
                              ),
                            ),
                          ],
                        ),
                      ),
                    ),
                  )
                else if (!isComplete)
                  Material(
                    color: p.heroPillBg,
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(16),
                      side: BorderSide(color: p.heroPillBorder),
                    ),
                    elevation: 2,
                    child: InkWell(
                      onTap: onDownloadAll,
                      borderRadius: BorderRadius.circular(16),
                      child: Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 9),
                        child: Row(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            Icon(
                              Icons.download_rounded,
                              color: p.heroPillIconTint,
                              size: 16,
                            ),
                            const SizedBox(width: 4),
                            Text(
                              'تنزيل الكل',
                              style: TextStyle(
                                fontFamily: 'Cairo',
                                fontSize: 12,
                                fontWeight: FontWeight.w800,
                                color: p.heroPillText,
                              ),
                            ),
                          ],
                        ),
                      ),
                    ),
                  )
                else
                  Container(
                    padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
                    decoration: BoxDecoration(
                      color: p.heroPillBg,
                      borderRadius: BorderRadius.circular(14),
                      border: Border.all(color: p.heroPillBorder),
                    ),
                    child: Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Icon(
                          Icons.check_circle_rounded,
                          color: p.emeraldSuccess,
                          size: 16,
                        ),
                        const SizedBox(width: 4),
                        Text(
                          'مكتمل',
                          style: TextStyle(
                            fontFamily: 'Cairo',
                            fontSize: 11.5,
                            fontWeight: FontWeight.bold,
                            color: p.emeraldSuccess,
                          ),
                        ),
                      ],
                    ),
                  ),
              ],
            ),
            if (isDownloadingThis && progress != null) ...[
              const SizedBox(height: 10),
              ClipRRect(
                borderRadius: BorderRadius.circular(4),
                child: LinearProgressIndicator(
                  value: progress!.totalSurahs > 0
                      ? (progress!.completedSurahs / progress!.totalSurahs)
                          .clamp(0.0, 1.0)
                      : 0.0,
                  minHeight: 5,
                  backgroundColor: Colors.white.withValues(alpha: 0.24),
                  valueColor: AlwaysStoppedAnimation<Color>(p.goldHighlight),
                ),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

class _ReciterSurahPearlCard extends StatelessWidget {
  const _ReciterSurahPearlCard({
    required this.surah,
    required this.isPlayingThis,
    required this.isBufferingThis,
    required this.isDownloaded,
    required this.isBookmarked,
    required this.singleDownloadProgress,
    required this.onCardTap,
    required this.onPlayTap,
    required this.onBookmarkTap,
    required this.onShareTap,
    required this.onCancelDownload,
    required this.onDownloadOrDelete,
  });

  final Surah surah;
  final bool isPlayingThis;
  final bool isBufferingThis;
  final bool isDownloaded;
  final bool isBookmarked;
  final double? singleDownloadProgress;
  final VoidCallback onCardTap;
  final VoidCallback onPlayTap;
  final VoidCallback onBookmarkTap;
  final VoidCallback onShareTap;
  final VoidCallback onCancelDownload;
  final VoidCallback onDownloadOrDelete;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    final activeHighlight = isPlayingThis || isBufferingThis;
    return Center(
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: SkySanctuaryTokens.maxContentWidth),
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16),
          child: Material(
            color: p.pearlCardBg,
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(18),
              side: BorderSide(
                color: activeHighlight ? p.sapphireAccent : p.pearlCardBorder,
                width: activeHighlight ? 1.6 : 1,
              ),
            ),
            elevation: activeHighlight ? 3 : 1.5,
            shadowColor: const Color(0x160E3B63),
            child: InkWell(
              onTap: onCardTap,
              borderRadius: BorderRadius.circular(18),
              child: Padding(
                padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
                child: Row(
                  children: [
                    InkWell(
                      onTap: onPlayTap,
                      customBorder: const CircleBorder(),
                      child: Container(
                        width: 44,
                        height: 44,
                        decoration: BoxDecoration(
                          shape: BoxShape.circle,
                          gradient: activeHighlight
                              ? LinearGradient(colors: p.sapphireButtonGradient)
                              : null,
                          color: activeHighlight ? null : p.icyBadgeBg,
                        ),
                        child: isBufferingThis
                            ? const Center(
                                child: SizedBox(
                                  width: 18,
                                  height: 18,
                                  child: CircularProgressIndicator(
                                    strokeWidth: 2,
                                    color: Colors.white,
                                  ),
                                ),
                              )
                            : Icon(
                                isPlayingThis
                                    ? Icons.pause_rounded
                                    : Icons.play_arrow_rounded,
                                color: activeHighlight
                                    ? Colors.white
                                    : p.sapphireDeepAccent,
                                size: 22,
                              ),
                      ),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            '${TajweedEngine.toArabicDigits(surah.number)}. ${surah.name}',
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(
                              fontFamily: 'Amiri',
                              fontSize: 19,
                              fontWeight: FontWeight.bold,
                              color: p.inkPrimary,
                            ),
                          ),
                          Text(
                            '${surah.arabicRevelationType} • ${TajweedEngine.toArabicDigits(surah.ayahCount)} آية${isDownloaded ? " • محملة" : ""}',
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(
                              fontFamily: 'Cairo',
                              fontSize: 11.5,
                              fontWeight:
                                  isDownloaded ? FontWeight.w600 : FontWeight.normal,
                              color: isDownloaded
                                  ? p.emeraldSuccess
                                  : p.inkSubtitle,
                            ),
                          ),
                        ],
                      ),
                    ),
                    IconButton(
                      tooltip: isBookmarked
                          ? 'إزالة من علامات القراء'
                          : 'حفظ كعلامة للقارئ',
                      onPressed: onBookmarkTap,
                      icon: Icon(
                        isBookmarked
                            ? Icons.bookmark_rounded
                            : Icons.bookmark_border_rounded,
                        size: 20,
                        color: isBookmarked ? p.goldOrnament : p.inkMuted,
                      ),
                    ),
                    IconButton(
                      tooltip: 'مشاركة السورة كصوت MP3',
                      onPressed: onShareTap,
                      icon: Icon(
                        Icons.share_rounded,
                        size: 19,
                        color: p.sapphireDeepAccent,
                      ),
                    ),
                    if (singleDownloadProgress != null)
                      Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 4),
                        child: CircularDownloadCancelButton(
                          progress: singleDownloadProgress!,
                          size: 38,
                          activeColor: p.sapphireAccent,
                          cancelColor: p.dangerRed,
                          onCancel: onCancelDownload,
                        ),
                      )
                    else
                      IconButton(
                        tooltip: isDownloaded ? 'حذف التنزيل' : 'تنزيل السورة',
                        onPressed: onDownloadOrDelete,
                        icon: Icon(
                          isDownloaded
                              ? Icons.delete_outline_rounded
                              : Icons.download_rounded,
                          size: 20,
                          color: isDownloaded
                              ? p.dangerRed
                              : p.sapphireDeepAccent,
                        ),
                      ),
                  ],
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}
