import 'package:flutter/material.dart';
import '../audio/quran_audio_manager.dart';
import '../data/quran_repository.dart';
import '../engine/tajweed_engine.dart';
import '../models/noor_feature_models.dart';
import '../models/quran_models.dart';
import '../theme/mushaf_theme.dart';
import '../widgets/downloads_hub_artwork.dart';
import '../widgets/noor_quran_audio_player.dart';
import '../widgets/sky_sanctuary_chrome.dart';
import 'reciter_detail_screen.dart';

export 'reciter_detail_screen.dart' show ReciterDetailScreen;

/// Theme-reactive Reciters Hub Screen (1:1 mirror of Android RecitersScreen.kt)
/// supporting all 4 themes dynamically via SkySanctuaryPalette.of(context).
class RecitersScreen extends StatefulWidget {
  const RecitersScreen({
    super.key,
    required this.repository,
    required this.audioManager,
  });

  final QuranRepository repository;
  final QuranAudioManager audioManager;

  @override
  State<RecitersScreen> createState() => _RecitersScreenState();
}

class _RecitersScreenState extends State<RecitersScreen> {
  int _selectedFilter = 0; // 0 = الكل, 1 = المفضلة, 2 = المحملة
  String _searchQuery = '';
  Map<String, int> _downloadedCounts = const {};
  final TextEditingController _searchCtrl = TextEditingController();

  @override
  void initState() {
    super.initState();
    widget.audioManager.addListener(_refreshDownloadedCounts);
    _refreshDownloadedCounts();
  }

  @override
  void dispose() {
    widget.audioManager.removeListener(_refreshDownloadedCounts);
    _searchCtrl.dispose();
    super.dispose();
  }

  Future<void> _refreshDownloadedCounts() async {
    final map = <String, int>{};
    for (final rec in widget.repository.reciters) {
      map[rec.id] =
          await widget.audioManager.countDownloadedReciterSurahMp3s(rec.id);
    }
    if (mounted) setState(() => _downloadedCounts = map);
  }

  void _openReciterDetail(ReciterInfo reciter) {
    widget.repository.updateSettings(
      widget.repository.settings.copyWith(selectedReciterId: reciter.id),
    );
    Navigator.of(context).push(
      MaterialPageRoute<void>(
        builder: (_) => ReciterDetailScreen(
          reciter: reciter,
          repository: widget.repository,
          audioManager: widget.audioManager,
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: Listenable.merge([widget.repository, widget.audioManager]),
      builder: (context, _) {
        final p = SkySanctuaryPalette.of(context);
        final reciters = widget.repository.reciters;
        final favIds = widget.repository.favoriteReciterIds;
        final bookmarks = widget.repository.reciterSurahBookmarks;
        final downloadedRecitersCount =
            _downloadedCounts.values.where((c) => c > 0).length;

        final rawQ = _searchQuery.trim();
        final qNorm = ArabicNormalizer.normalizeForSearch(rawQ);
        final qLower = rawQ.toLowerCase();
        final filteredReciters = reciters.where((rec) {
          final matchesQuery = rawQ.isEmpty ||
              ArabicNormalizer.normalizeForSearch(rec.arabicName)
                  .contains(qNorm) ||
              rec.englishName.toLowerCase().contains(qLower) ||
              ArabicNormalizer.normalizeForSearch(rec.tagsSubtitle)
                  .contains(qNorm);
          if (!matchesQuery) return false;
          if (_selectedFilter == 1) return favIds.contains(rec.id);
          if (_selectedFilter == 2) return (_downloadedCounts[rec.id] ?? 0) > 0;
          return true;
        }).toList();

        final lastRec = widget.repository.lastReciterPlayback;
        final playerState = widget.audioManager.reciterSurahState;
        final showEmpty = _selectedFilter == 1
            ? filteredReciters.isEmpty && bookmarks.isEmpty
            : filteredReciters.isEmpty;

        const filterTabs = [
          SkySegmentedTabSpec(
            title: 'الكل',
            icon: Icons.record_voice_over_rounded,
          ),
          SkySegmentedTabSpec(
            title: 'المفضلة',
            icon: Icons.bookmark_rounded,
          ),
          SkySegmentedTabSpec(
            title: 'المحملة',
            icon: Icons.download_done_rounded,
          ),
        ];

        final sectionTitle = switch (_selectedFilter) {
          1 => 'القُرّاء المفضلون',
          2 => 'القُرّاء المحملون',
          _ => 'قائمة القُرّاء',
        };

        return Directionality(
          textDirection: TextDirection.rtl,
          child: Scaffold(
            backgroundColor: p.pageContainerBg,
            body: SkySanctuaryPageScaffoldBox(
              child: CustomScrollView(
                slivers: [
                  SliverToBoxAdapter(
                    child: SkySanctuarySectionHeader(
                      title: 'القُرّاء والتلاوات',
                      subtitle:
                          '${TajweedEngine.toArabicDigits(reciters.length)} قارئاً • روايات وتنزيل واستماع',
                      onBack: () => Navigator.of(context).pop(),
                    ),
                  ),

                  SliverToBoxAdapter(
                    child: Padding(
                      padding: const EdgeInsets.only(top: 12),
                      child: _RecitersOverviewHeroCard(
                        totalReciters: reciters.length,
                        favoritesCount: favIds.length + bookmarks.length,
                        downloadedRecitersCount: downloadedRecitersCount,
                      ),
                    ),
                  ),

                  SliverToBoxAdapter(
                    child: Padding(
                      padding: const EdgeInsets.only(top: 12),
                      child: SkyPearlSearchField(
                        controller: _searchCtrl,
                        hintText:
                            'ابحث عن قارئ أو رواية (حفص، مجود، مرتل)...',
                        onChanged: (v) => setState(() => _searchQuery = v),
                      ),
                    ),
                  ),

                  SliverToBoxAdapter(
                    child: Padding(
                      padding: const EdgeInsets.only(top: 12),
                      child: SkySegmentedTabBar(
                        tabs: filterTabs,
                        selectedIndex: _selectedFilter,
                        onSelect: (idx) =>
                            setState(() => _selectedFilter = idx),
                      ),
                    ),
                  ),

                  if (_selectedFilter == 0 && lastRec != null)
                    SliverToBoxAdapter(
                      child: Padding(
                        padding: const EdgeInsets.only(top: 12),
                        child: LastRecitationResumeCard(
                          last: lastRec,
                          isCurrentlyPlaying: playerState.isActive &&
                              playerState.isPlaying &&
                              playerState.reciter?.id == lastRec.reciterId &&
                              playerState.surahNumber == lastRec.surahNumber,
                          onResume: () {
                            final rec =
                                widget.repository.getReciter(lastRec.reciterId);
                            final style = ReciterStyle(
                              id: lastRec.styleId,
                              name: lastRec.styleName,
                              server: lastRec.serverUrl.isNotEmpty
                                  ? lastRec.serverUrl
                                  : rec.defaultServer,
                              availableSurahs:
                                  List<int>.generate(114, (i) => i + 1),
                            );
                            widget.audioManager.playReciterSurahMp3(
                              reciter: rec,
                              style: style,
                              surahNumber: lastRec.surahNumber,
                              surahName: lastRec.surahName,
                              startPositionMs: lastRec.positionMs,
                            );
                            showNoorQuranFullAudioPlayerSheet(
                              context: context,
                              repository: widget.repository,
                              audioManager: widget.audioManager,
                            );
                          },
                          onOpenReciter: () {
                            final rec =
                                widget.repository.getReciter(lastRec.reciterId);
                            _openReciterDetail(rec);
                          },
                        ),
                      ),
                    ),

                  if (_selectedFilter == 1 && bookmarks.isNotEmpty) ...[
                    SliverToBoxAdapter(
                      child: Padding(
                        padding: const EdgeInsets.only(top: 12, bottom: 8),
                        child: SkySectionLabelRow(
                          title: 'علامات الحفظ للقراء',
                          badgeText:
                              '${TajweedEngine.toArabicDigits(bookmarks.length)} علامة',
                        ),
                      ),
                    ),
                    SliverList.separated(
                      itemCount: bookmarks.length,
                      separatorBuilder: (_, __) => const SizedBox(height: 10),
                      itemBuilder: (context, idx) {
                        final bm = bookmarks[idx];
                        return _ReciterSurahBookmarkCard(
                          bookmark: bm,
                          onPlay: () {
                            final rec =
                                widget.repository.getReciter(bm.reciterId);
                            final style = ReciterStyle(
                              id: bm.styleId,
                              name: bm.styleName,
                              server: bm.serverUrl.isNotEmpty
                                  ? bm.serverUrl
                                  : rec.defaultServer,
                              availableSurahs:
                                  List<int>.generate(114, (i) => i + 1),
                            );
                            widget.audioManager.playReciterSurahMp3(
                              reciter: rec,
                              style: style,
                              surahNumber: bm.surahNumber,
                              surahName: bm.surahName,
                            );
                            showNoorQuranFullAudioPlayerSheet(
                              context: context,
                              repository: widget.repository,
                              audioManager: widget.audioManager,
                            );
                          },
                          onRemove: () => widget.repository
                              .removeReciterSurahBookmark(bm.key),
                        );
                      },
                    ),
                  ],

                  if (showEmpty)
                    SliverToBoxAdapter(
                      child: Padding(
                        padding: const EdgeInsets.only(top: 16),
                        child: _RecitersEmptyStateCard(
                          message: rawQ.isNotEmpty
                              ? 'لا توجد نتائج مطابقة للبحث «$rawQ»'
                              : _selectedFilter == 1
                                  ? 'لا توجد سور أو قراء في المفضلة وعلامات الحفظ حالياً'
                                  : 'لا توجد تلاوات محملة بعد — اختر قارئاً لتحميل سوره للاستماع دون إنترنت',
                        ),
                      ),
                    )
                  else ...[
                    SliverToBoxAdapter(
                      child: Padding(
                        padding: const EdgeInsets.only(top: 12, bottom: 8),
                        child: SkySectionLabelRow(
                          title: sectionTitle,
                          badgeText:
                              '${TajweedEngine.toArabicDigits(filteredReciters.length)} قارئ',
                        ),
                      ),
                    ),
                    SliverList.separated(
                      itemCount: filteredReciters.length,
                      separatorBuilder: (_, __) => const SizedBox(height: 10),
                      itemBuilder: (context, idx) {
                        final rec = filteredReciters[idx];
                        final isFav = favIds.contains(rec.id);
                        final isCurrent = rec.id ==
                            widget.repository.settings.selectedReciterId;
                        final dlCount = _downloadedCounts[rec.id] ?? 0;

                        return _ReciterPearlRowCard(
                          reciter: rec,
                          isCurrent: isCurrent,
                          isFavorite: isFav,
                          downloadedCount: dlCount,
                          onSelect: () => _openReciterDetail(rec),
                          onToggleFavorite: () =>
                              widget.repository.toggleFavoriteReciter(rec.id),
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

class _RecitersOverviewHeroCard extends StatelessWidget {
  const _RecitersOverviewHeroCard({
    required this.totalReciters,
    required this.favoritesCount,
    required this.downloadedRecitersCount,
  });

  final int totalReciters;
  final int favoritesCount;
  final int downloadedRecitersCount;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    return SkySapphireHeroCard(
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 16),
        child: Column(
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                Icon(
                  Icons.graphic_eq_rounded,
                  color: p.goldHighlight,
                  size: 20,
                ),
                const SizedBox(width: 6),
                const Text(
                  'مكتبة القُرّاء الصوتية',
                  style: TextStyle(
                    fontFamily: 'Cairo',
                    fontWeight: FontWeight.w800,
                    fontSize: 18,
                    color: Colors.white,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 3),
            Text(
              'استمع للقرآن الكريم بروايات متعددة وحمّل السور للعمل دون إنترنت',
              textAlign: TextAlign.center,
              style: TextStyle(
                fontFamily: 'Cairo',
                fontWeight: FontWeight.w500,
                fontSize: 12,
                color: Colors.white.withValues(alpha: 0.88),
              ),
            ),
            const SizedBox(height: 8),
            GoldRosetteOrnamentDivider(
              width: 160,
              goldColor: p.goldHighlight,
            ),
            const SizedBox(height: 12),
            SizedBox(
              width: double.infinity,
              child: Wrap(
                alignment: WrapAlignment.center,
                runAlignment: WrapAlignment.center,
                spacing: 8,
                runSpacing: 8,
                children: [
                  SkyHeroStatPill(
                    text: '${TajweedEngine.toArabicDigits(totalReciters)} قارئ',
                    icon: Icons.record_voice_over_rounded,
                  ),
                  SkyHeroStatPill(
                    text:
                        '${TajweedEngine.toArabicDigits(favoritesCount)} مفضلة',
                    icon: Icons.bookmark_rounded,
                  ),
                  SkyHeroStatPill(
                    text:
                        '${TajweedEngine.toArabicDigits(downloadedRecitersCount)} محمّل',
                    icon: Icons.download_done_rounded,
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _ReciterSurahBookmarkCard extends StatelessWidget {
  const _ReciterSurahBookmarkCard({
    required this.bookmark,
    required this.onPlay,
    required this.onRemove,
  });

  final ReciterSurahBookmark bookmark;
  final VoidCallback onPlay;
  final VoidCallback onRemove;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    return Center(
      child: ConstrainedBox(
        constraints:
            const BoxConstraints(maxWidth: SkySanctuaryTokens.maxContentWidth),
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16),
          child: Material(
            color: p.pearlCardBg,
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(18),
              side: BorderSide(
                color: p.goldOrnament.withValues(alpha: 0.55),
                width: 1.2,
              ),
            ),
            elevation: 1.5,
            shadowColor: const Color(0x160E3B63),
            child: InkWell(
              onTap: onPlay,
              borderRadius: BorderRadius.circular(18),
              child: Padding(
                padding:
                    const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
                child: Row(
                  children: [
                    Container(
                      width: 42,
                      height: 42,
                      decoration: BoxDecoration(
                        color: p.goldOrnament.withValues(alpha: 0.16),
                        shape: BoxShape.circle,
                      ),
                      child: Icon(
                        Icons.play_arrow_rounded,
                        color: p.goldOrnament,
                      ),
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            '${bookmark.surahName} — ${bookmark.reciterName}',
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(
                              fontFamily: 'Cairo',
                              fontSize: 14,
                              fontWeight: FontWeight.bold,
                              color: p.inkPrimary,
                            ),
                          ),
                          Row(
                            children: [
                              Icon(
                                Icons.bookmark_added_rounded,
                                size: 13,
                                color: p.goldOrnament,
                              ),
                              const SizedBox(width: 4),
                              Flexible(
                                child: Text(
                                  bookmark.styleName,
                                  maxLines: 1,
                                  overflow: TextOverflow.ellipsis,
                                  style: TextStyle(
                                    fontFamily: 'Cairo',
                                    fontSize: 11.5,
                                    color: p.sapphireAccent,
                                  ),
                                ),
                              ),
                            ],
                          ),
                        ],
                      ),
                    ),
                    IconButton(
                      tooltip: 'حذف العلامة',
                      onPressed: onRemove,
                      icon: Icon(
                        Icons.delete_outline_rounded,
                        color: p.dangerRed,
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

class _ReciterPearlRowCard extends StatelessWidget {
  const _ReciterPearlRowCard({
    required this.reciter,
    required this.isCurrent,
    required this.isFavorite,
    required this.downloadedCount,
    required this.onSelect,
    required this.onToggleFavorite,
  });

  final ReciterInfo reciter;
  final bool isCurrent;
  final bool isFavorite;
  final int downloadedCount;
  final VoidCallback onSelect;
  final VoidCallback onToggleFavorite;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    return Center(
      child: ConstrainedBox(
        constraints:
            const BoxConstraints(maxWidth: SkySanctuaryTokens.maxContentWidth),
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16),
          child: Material(
            color: p.pearlCardBg,
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(20),
              side: BorderSide(
                color: isCurrent ? p.sapphireAccent : p.pearlCardBorder,
                width: isCurrent ? 1.6 : 1,
              ),
            ),
            elevation: isCurrent ? 3 : 1.5,
            shadowColor: const Color(0x160E3B63),
            child: InkWell(
              onTap: onSelect,
              borderRadius: BorderRadius.circular(20),
              child: Padding(
                padding:
                    const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
                child: Row(
                  children: [
                    Container(
                      width: 48,
                      height: 48,
                      decoration: BoxDecoration(
                        shape: BoxShape.circle,
                        gradient: isCurrent
                            ? LinearGradient(
                                colors: p.sapphireButtonGradient,
                              )
                            : null,
                        color: isCurrent ? null : p.icyBadgeBg,
                      ),
                      child: Icon(
                        Icons.record_voice_over_rounded,
                        color: isCurrent ? Colors.white : p.sapphireDeepAccent,
                        size: 22,
                      ),
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            reciter.arabicName,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(
                              fontFamily: 'Cairo',
                              fontSize: 15,
                              fontWeight: FontWeight.bold,
                              color: p.inkPrimary,
                            ),
                          ),
                          Text(
                            reciter.tagsSubtitle,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(
                              fontFamily: 'Cairo',
                              fontSize: 12,
                              color: p.sapphireAccent,
                            ),
                          ),
                          if (downloadedCount > 0) ...[
                            const SizedBox(height: 3),
                            Text(
                              'محمّل ${TajweedEngine.toArabicDigits(downloadedCount)} سورة للاستماع دون إنترنت',
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: TextStyle(
                                fontFamily: 'Cairo',
                                fontSize: 11,
                                fontWeight: FontWeight.w600,
                                color: p.emeraldSuccess,
                              ),
                            ),
                          ],
                        ],
                      ),
                    ),
                    IconButton(
                      tooltip:
                          isFavorite ? 'إزالة من المفضلة' : 'إضافة للمفضلة',
                      onPressed: onToggleFavorite,
                      icon: Icon(
                        isFavorite
                            ? Icons.bookmark_rounded
                            : Icons.bookmark_border_rounded,
                        color: isFavorite ? p.goldOrnament : p.inkMuted,
                      ),
                    ),
                    Container(
                      width: 30,
                      height: 30,
                      decoration: BoxDecoration(
                        shape: BoxShape.circle,
                        color: p.icyBadgeBg,
                      ),
                      child: Icon(
                        Icons.chevron_left_rounded,
                        size: 18,
                        color: p.sapphireDeepAccent,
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

class _RecitersEmptyStateCard extends StatelessWidget {
  const _RecitersEmptyStateCard({required this.message});

  final String message;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    return Center(
      child: ConstrainedBox(
        constraints:
            const BoxConstraints(maxWidth: SkySanctuaryTokens.maxContentWidth),
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
          child: Container(
            width: double.infinity,
            padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 28),
            decoration: BoxDecoration(
              color: p.pearlCardBg,
              borderRadius: BorderRadius.circular(22),
              border: Border.all(color: p.pearlCardBorder),
              boxShadow: const [
                BoxShadow(
                  color: Color(0x140E3B63),
                  blurRadius: 8,
                  offset: Offset(0, 3),
                ),
              ],
            ),
            child: Column(
              children: [
                Container(
                  width: 56,
                  height: 56,
                  decoration: BoxDecoration(
                    shape: BoxShape.circle,
                    color: p.icyBadgeBg,
                  ),
                  child: Icon(
                    Icons.record_voice_over_rounded,
                    size: 28,
                    color: p.sapphireDeepAccent,
                  ),
                ),
                const SizedBox(height: 12),
                Text(
                  message,
                  textAlign: TextAlign.center,
                  style: TextStyle(
                    fontFamily: 'Cairo',
                    fontSize: 13.5,
                    fontWeight: FontWeight.w600,
                    color: p.inkSubtitle,
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
