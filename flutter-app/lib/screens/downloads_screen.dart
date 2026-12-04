import 'package:flutter/material.dart';
import '../audio/quran_audio_manager.dart';
import '../data/quran_repository.dart';
import '../engine/tajweed_engine.dart';
import '../fonts/qcf_font_manager.dart';
import '../models/quran_models.dart';
import '../theme/mushaf_theme.dart';
import '../widgets/downloads_hub_artwork.dart';
import '../widgets/noor_quran_audio_player.dart';
import '../widgets/sky_sanctuary_chrome.dart' show applyOptionalColorFilter;

class DownloadsScreen extends StatefulWidget {
  const DownloadsScreen({
    super.key,
    required this.repository,
    required this.audioManager,
    required this.qcfFontManager,
    required this.onPlaySurah,
    required this.onOpenMushafPage,
  });

  final QuranRepository repository;
  final QuranAudioManager audioManager;
  final QcfFontManager qcfFontManager;
  final void Function(int surahNumber, String reciterId) onPlaySurah;
  final void Function(int pageNumber) onOpenMushafPage;

  @override
  State<DownloadsScreen> createState() => _DownloadsScreenState();
}

class _DownloadsScreenState extends State<DownloadsScreen> {
  // null = Balanced 2-Card Full-Width Hub, 0 = Full Mushaf (no audio), 1 = Per-Reciter Audio
  int? _activeSection;
  late String _activeReciterId;
  String _mushafSearch = '';
  String _audioSearch = '';
  final TextEditingController _mushafSearchCtrl = TextEditingController();
  final TextEditingController _audioSearchCtrl = TextEditingController();

  @override
  void initState() {
    super.initState();
    _activeReciterId = widget.repository.settings.selectedReciterId;
    widget.qcfFontManager.refreshLocalCount();
  }

  @override
  void dispose() {
    _mushafSearchCtrl.dispose();
    _audioSearchCtrl.dispose();
    super.dispose();
  }

  List<Surah> _filterSurahs(String rawQuery) {
    final q = rawQuery.trim();
    if (q.isEmpty) return widget.repository.surahs;
    final normQ = ArabicNormalizer.normalizeForSearch(q);
    final numQ = int.tryParse(ArabicNormalizer.toWesternDigits(q));
    return widget.repository.surahs.where((s) {
      if (numQ != null && s.number == numQ) return true;
      return ArabicNormalizer.normalizeForSearch(s.name).contains(normQ) ||
          s.englishName.toLowerCase().contains(q.toLowerCase());
    }).toList();
  }

  String _formatBytes(int bytes) {
    if (bytes >= 1024 * 1024) {
      return '${(bytes / (1024 * 1024)).toStringAsFixed(1)} MB';
    }
    if (bytes >= 1024) {
      return '${(bytes / 1024).toStringAsFixed(1)} KB';
    }
    return '$bytes B';
  }

  void _openReciterPickerForDownloads(
    BuildContext context,
    Map<String, int> countsMap,
  ) {
    showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.transparent,
      builder: (ctx) {
        final theme = Theme.of(ctx);
        return Directionality(
          textDirection: TextDirection.rtl,
          child: Container(
            constraints: BoxConstraints(
              maxHeight: MediaQuery.of(ctx).size.height * 0.68,
            ),
            decoration: BoxDecoration(
              color: theme.colorScheme.surface,
              borderRadius: const BorderRadius.vertical(top: Radius.circular(24)),
            ),
            padding: const EdgeInsets.fromLTRB(16, 12, 16, 20),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                Container(
                  width: 44,
                  height: 4,
                  margin: const EdgeInsets.only(bottom: 12),
                  decoration: BoxDecoration(
                    color: kGoldAccent.withValues(alpha: 0.65),
                    borderRadius: BorderRadius.circular(2),
                  ),
                ),
                Row(
                  children: [
                    Container(
                      width: 40,
                      height: 40,
                      decoration: BoxDecoration(
                        color: theme.colorScheme.primaryContainer,
                        borderRadius: BorderRadius.circular(12),
                      ),
                      child: Icon(
                        Icons.record_voice_over_rounded,
                        color: theme.colorScheme.primary,
                      ),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          const Text(
                            'اختيار القارئ للتحميل دون إنترنت',
                            style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold),
                          ),
                          Text(
                            'اختر القارئ لتحميل السور أو المصحف الصوتي كاملاً له',
                            style: TextStyle(
                              fontSize: 12,
                              color: theme.colorScheme.onSurfaceVariant,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 10),
                Divider(color: theme.colorScheme.outlineVariant),
                const SizedBox(height: 8),
                Flexible(
                  child: ListView.separated(
                    shrinkWrap: true,
                    itemCount: widget.repository.reciters.length,
                    separatorBuilder: (_, __) => const SizedBox(height: 8),
                    itemBuilder: (_, index) {
                      final rec = widget.repository.reciters[index];
                      final isSelected = rec.id == _activeReciterId;
                      final recCount = countsMap[rec.id] ?? 0;
                      return InkWell(
                        onTap: () {
                          Navigator.pop(ctx);
                          setState(() => _activeReciterId = rec.id);
                        },
                        borderRadius: BorderRadius.circular(14),
                        child: Container(
                          padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
                          decoration: BoxDecoration(
                            color: isSelected
                                ? theme.colorScheme.primaryContainer.withValues(alpha: 0.55)
                                : theme.colorScheme.surfaceContainerLow,
                            borderRadius: BorderRadius.circular(14),
                            border: Border.all(
                              color: isSelected
                                  ? theme.colorScheme.primary
                                  : theme.colorScheme.outlineVariant,
                              width: isSelected ? 1.4 : 1,
                            ),
                          ),
                          child: Row(
                            children: [
                              Expanded(
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Text(
                                      rec.arabicName,
                                      style: const TextStyle(
                                        fontWeight: FontWeight.bold,
                                        fontSize: 14.5,
                                      ),
                                    ),
                                    const SizedBox(height: 2),
                                    Text(
                                      '${rec.style} • المحمل: ${TajweedEngine.toArabicDigits(recCount)} / ١١٤ سورة',
                                      style: TextStyle(
                                        fontSize: 12,
                                        color: theme.colorScheme.onSurfaceVariant,
                                      ),
                                    ),
                                  ],
                                ),
                              ),
                              if (isSelected)
                                Icon(Icons.check_circle_rounded, color: theme.colorScheme.primary),
                            ],
                          ),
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

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: Listenable.merge([widget.audioManager, widget.qcfFontManager]),
      builder: (context, _) {
        final qcfCount = widget.qcfFontManager.cachedPageCount;
        final qcfProgress = widget.qcfFontManager.packProgress;
        final liveQcfCount = qcfProgress != null && qcfProgress.downloadedCount > qcfCount
            ? qcfProgress.downloadedCount
            : qcfCount;
        final audioProgress = widget.audioManager.downloadProgress;
        final fullAyahProgress = widget.audioManager.fullAyahQuranProgress;

        final p = SkySanctuaryPalette.of(context);
        return PopScope(
          canPop: _activeSection == null,
          onPopInvoked: (didPop) {
            if (!didPop && _activeSection != null) {
              setState(() => _activeSection = null);
            }
          },
          child: Directionality(
            textDirection: TextDirection.rtl,
            child: Scaffold(
              backgroundColor: p.pageContainerBg,
              body: switch (_activeSection) {
                0 => _buildMushafOfflineTab(context, liveQcfCount, qcfProgress),
                1 => _buildAudioDownloadsTab(
                    context,
                    audioProgress,
                    fullAyahProgress,
                  ),
                _ => _buildHubView(
                    context: context,
                    liveQcfCount: liveQcfCount,
                    qcfProgress: qcfProgress,
                    audioProgress: audioProgress,
                    fullAyahProgress: fullAyahProgress,
                  ),
              },
            ),
          ),
        );
      },
    );
  }

  Widget _buildHubView({
    required BuildContext context,
    required int liveQcfCount,
    required QcfFontPackProgress? qcfProgress,
    required SurahDownloadProgress? audioProgress,
    required FullAyahQuranDownloadProgress? fullAyahProgress,
  }) {
    final mushafStatusLabel =
        qcfProgress?.inProgress == true ? 'جارٍ التنزيل' : 'جاهز دون نت';

    final topPadding = MediaQuery.of(context).padding.top;
    final bottomPadding = MediaQuery.of(context).padding.bottom;

    return FutureBuilder<OfflineReciterStats>(
      future: widget.audioManager.getOfflineStats(_activeReciterId),
      builder: (context, statsSnap) {
        final stats = statsSnap.data;
        final totalBytes = stats?.totalAppAudioBytes ?? 0;
        final totalFiles = stats?.totalAppAyahFiles ?? 0;
        final countsMap = stats?.reciterSurahCounts ?? const {};
        final reciterCompletedSurahs = countsMap[_activeReciterId] ?? 0;
        final isAudioDownloading =
            (fullAyahProgress?.inProgress == true) || (audioProgress?.inProgress == true);
        final recitersCount =
            widget.repository.reciters.isEmpty ? 15 : widget.repository.reciters.length;

        final audioCountText = '${TajweedEngine.toArabicDigits(totalFiles)} آية';
        final reciterProgressText = '${TajweedEngine.toArabicDigits(reciterCompletedSurahs)} / ١١٤';
        final audioSpaceText = isAudioDownloading ? 'جارٍ التنزيل' : _formatBytes(totalBytes);
        final totalBytesText = _formatBytes(totalBytes);

        final p = SkySanctuaryPalette.of(context);
        final mode = readingThemeModeOf(context);
        return Container(
          width: double.infinity,
          height: double.infinity,
          decoration: BoxDecoration(
            gradient: LinearGradient(
              begin: Alignment.topCenter,
              end: Alignment.bottomCenter,
              colors: p.pageGradientColors,
            ),
          ),
          child: Stack(
            children: [
              // Feathered + theme-harmonized geometric lattice corners
              Positioned(
                bottom: 0,
                left: 0,
                right: 0,
                child: IgnorePointer(
                  child: ShaderMask(
                    blendMode: BlendMode.dstIn,
                    shaderCallback: (bounds) => const LinearGradient(
                      begin: Alignment.topCenter,
                      end: Alignment.bottomCenter,
                      stops: [0.0, 0.34, 0.68, 1.0],
                      colors: [
                        Colors.transparent,
                        Color(0x73000000),
                        Colors.black,
                        Colors.black,
                      ],
                    ).createShader(bounds),
                    child: Opacity(
                      opacity: p.bottomLatticeAlpha,
                      child: applyOptionalColorFilter(
                        GlobalThemeManager.bottomLatticeColorFilter(mode),
                        Image.asset(
                          'assets/images/downloads_page_background.png',
                          fit: BoxFit.fitWidth,
                          alignment: Alignment.bottomCenter,
                        ),
                      ),
                    ),
                  ),
                ),
              ),

              LayoutBuilder(
                builder: (context, constraints) {
                  return SingleChildScrollView(
                    child: ConstrainedBox(
                      constraints: BoxConstraints(minHeight: constraints.maxHeight),
                      child: Column(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          // 1. Feathered Mosque Sky Header Image + Title + Overlapping Library Summary Strip
                          Stack(
                            children: [
                              Positioned(
                                top: 0,
                                left: 0,
                                right: 0,
                                height: 252,
                                child: IgnorePointer(
                                  child: Stack(
                                    fit: StackFit.expand,
                                    children: [
                                      ShaderMask(
                                        blendMode: BlendMode.dstIn,
                                        shaderCallback: (bounds) => const LinearGradient(
                                          begin: Alignment.topCenter,
                                          end: Alignment.bottomCenter,
                                          stops: [0.0, 0.65, 1.0],
                                          colors: [Colors.black, Colors.black, Colors.transparent],
                                        ).createShader(bounds),
                                        child: Opacity(
                                          opacity: p.headerImageAlpha,
                                          child: applyOptionalColorFilter(
                                            GlobalThemeManager.headerColorFilter(mode),
                                            Image.asset(
                                              'assets/images/downloads_header.png',
                                              fit: BoxFit.cover,
                                              alignment: Alignment.topCenter,
                                            ),
                                          ),
                                        ),
                                      ),
                                      if (p.headerScrimColor.a > 0)
                                        ColoredBox(color: p.headerScrimColor),
                                      DecoratedBox(
                                        decoration: BoxDecoration(
                                          gradient: LinearGradient(
                                            begin: Alignment.topCenter,
                                            end: Alignment.bottomCenter,
                                            stops: const [0.65, 1.0],
                                            colors: [
                                              Colors.transparent,
                                              p.headerBottomFade,
                                            ],
                                          ),
                                        ),
                                      ),
                                    ],
                                  ),
                                ),
                              ),
                              Padding(
                                padding: EdgeInsets.fromLTRB(16, topPadding + 6, 16, 0),
                                child: Column(
                                  children: [
                                    SizedBox(
                                      width: double.infinity,
                                      child: Stack(
                                        children: [
                                          Align(
                                            alignment: AlignmentDirectional.topStart,
                                            child: Material(
                                              color: p.frostedButtonBg,
                                              shape: CircleBorder(
                                                side: BorderSide(color: p.frostedButtonBorder),
                                              ),
                                              elevation: 2,
                                              child: InkWell(
                                                customBorder: const CircleBorder(),
                                                onTap: () => Navigator.of(context).pop(),
                                                child: SizedBox(
                                                  width: 48,
                                                  height: 48,
                                                  child: Icon(
                                                    Icons.arrow_back_rounded,
                                                    color: p.inkPrimary,
                                                  ),
                                                ),
                                              ),
                                            ),
                                          ),
                                          Center(
                                            child: Padding(
                                              padding: const EdgeInsets.only(
                                                top: 44,
                                                left: 16,
                                                right: 16,
                                              ),
                                              child: Column(
                                                crossAxisAlignment: CrossAxisAlignment.center,
                                                children: [
                                                  Text(
                                                    'مركز التحميلات',
                                                    textAlign: TextAlign.center,
                                                    style: TextStyle(
                                                      fontWeight: FontWeight.w800,
                                                      fontSize: 24,
                                                      height: 1.25,
                                                      color: p.inkPrimary,
                                                    ),
                                                  ),
                                                  Text(
                                                    'دون إنترنت',
                                                    textAlign: TextAlign.center,
                                                    style: TextStyle(
                                                      fontWeight: FontWeight.w600,
                                                      fontSize: 15,
                                                      color: p.inkSubtitle,
                                                    ),
                                                  ),
                                                  const SizedBox(height: 4),
                                                  GoldRosetteOrnamentDivider(
                                                    width: 148,
                                                    goldColor: p.goldOrnament,
                                                  ),
                                                ],
                                              ),
                                            ),
                                          ),
                                        ],
                                      ),
                                    ),
                                    const SizedBox(height: 14),
                                    ConstrainedBox(
                                      constraints: const BoxConstraints(maxWidth: 680),
                                      child: _DownloadsHubHeaderStrip(
                                        liveQcfCount: liveQcfCount,
                                        totalBytesText: totalBytesText,
                                      ),
                                    ),
                                  ],
                                ),
                              ),
                            ],
                          ),

                          // 2. Main Two Hub Showcase Cards
                          ConstrainedBox(
                            constraints: const BoxConstraints(maxWidth: 680),
                            child: Padding(
                              padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
                              child: Column(
                                children: [
                                  _FeaturedMushafHubCard(
                                    liveQcfCount: liveQcfCount,
                                    statusLabel: mushafStatusLabel,
                                    onOpenClick: () => setState(() => _activeSection = 0),
                                  ),
                                  const SizedBox(height: 14),
                                  _AudioRecitersHubCard(
                                    recitersCount: recitersCount,
                                    downloadedAyahsText: audioCountText,
                                    reciterSurahsText: reciterProgressText,
                                    storageText: audioSpaceText,
                                    onOpenClick: () => setState(() => _activeSection = 1),
                                  ),
                                ],
                              ),
                            ),
                          ),

                          // 3. Bottom Hint Pill cleanly above system nav bar over bottom geometric corners
                          Padding(
                            padding: EdgeInsets.fromLTRB(16, 4, 16, bottomPadding + 16),
                            child: Container(
                              padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 10),
                              decoration: BoxDecoration(
                                color: p.icyChipBg,
                                borderRadius: BorderRadius.circular(24),
                                border: Border.all(color: p.icyChipBorder),
                                boxShadow: const [
                                  BoxShadow(
                                    color: Color(0x100B4A78),
                                    blurRadius: 4,
                                    offset: Offset(0, 1),
                                  ),
                                ],
                              ),
                              child: Row(
                                mainAxisSize: MainAxisSize.min,
                                children: [
                                  Icon(
                                    Icons.check_circle_rounded,
                                    size: 20,
                                    color: p.sapphireAccent,
                                  ),
                                  const SizedBox(width: 8),
                                  Flexible(
                                    child: Text(
                                      'اضغط على زر فتح في أي بطاقة لإدارة تحميلاتها',
                                      style: TextStyle(
                                        fontSize: 12,
                                        fontWeight: FontWeight.w600,
                                        color: p.inkPrimary,
                                      ),
                                    ),
                                  ),
                                ],
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                  );
                },
              ),
            ],
          ),
        );
      },
    );
  }

  Widget _buildMushafOfflineTab(
    BuildContext context,
    int liveQcfCount,
    QcfFontPackProgress? qcfProgress,
  ) {
    final p = SkySanctuaryPalette.of(context);
    final mode = readingThemeModeOf(context);
    final filtered = _filterSurahs(_mushafSearch);
    final bottomPadding = MediaQuery.of(context).padding.bottom;

    return Container(
      width: double.infinity,
      height: double.infinity,
      decoration: BoxDecoration(
        gradient: LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: p.pageGradientColors,
        ),
      ),
      child: Stack(
        children: [
          Positioned(
            bottom: 0,
            left: 0,
            right: 0,
            child: IgnorePointer(
              child: ShaderMask(
                blendMode: BlendMode.dstIn,
                shaderCallback: (bounds) => const LinearGradient(
                  begin: Alignment.topCenter,
                  end: Alignment.bottomCenter,
                  stops: [0.0, 0.34, 0.68, 1.0],
                  colors: [
                    Colors.transparent,
                    Color(0x73000000),
                    Colors.black,
                    Colors.black,
                  ],
                ).createShader(bounds),
                child: Opacity(
                  opacity: p.bottomLatticeAlpha,
                  child: applyOptionalColorFilter(
                    GlobalThemeManager.bottomLatticeColorFilter(mode),
                    Image.asset(
                      'assets/images/downloads_page_background.png',
                      fit: BoxFit.fitWidth,
                      alignment: Alignment.bottomCenter,
                    ),
                  ),
                ),
              ),
            ),
          ),
          ListView(
            padding: EdgeInsets.only(bottom: bottomPadding + 20),
            children: [
              _DownloadsSectionSkyHeader(
                title: 'المصحف كاملاً',
                subtitle: 'بدون صوت • قراءة دون إنترنت',
                onBack: () => setState(() => _activeSection = null),
              ),
              const SizedBox(height: 12),

              // Hero Card with theme-harmonized lattice background & Quran on Rehal PNG
              Center(
                child: ConstrainedBox(
                  constraints: const BoxConstraints(maxWidth: 680),
                  child: Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 16),
                    child: Container(
                      width: double.infinity,
                      decoration: BoxDecoration(
                        color: p.sapphireHeroBase,
                        borderRadius: BorderRadius.circular(24),
                        border: Border.all(color: p.sapphireHeroBorder, width: 1),
                        boxShadow: const [
                          BoxShadow(color: Color(0x280B4A78), blurRadius: 14, offset: Offset(0, 6)),
                        ],
                      ),
                      child: ClipRRect(
                        borderRadius: BorderRadius.circular(23),
                        child: Stack(
                          children: [
                            Positioned.fill(
                              child: IgnorePointer(
                                child: applyOptionalColorFilter(
                                  GlobalThemeManager.heroCardColorFilter(mode),
                                  Image.asset(
                                    'assets/images/quran_card_background.png',
                                    fit: BoxFit.cover,
                                  ),
                                ),
                              ),
                            ),
                            if (p.heroCardScrimColor.a > 0)
                              Positioned.fill(
                                child: IgnorePointer(
                                  child: ColoredBox(color: p.heroCardScrimColor),
                                ),
                              ),
                            Padding(
                              padding: const EdgeInsets.all(16),
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.stretch,
                                children: [
                                  Row(
                                    crossAxisAlignment: CrossAxisAlignment.center,
                                    children: [
                                      Expanded(
                                        child: Column(
                                          crossAxisAlignment: CrossAxisAlignment.start,
                                          children: [
                                            Row(
                                              children: [
                                                Container(
                                                  width: 40,
                                                  height: 40,
                                                  decoration: BoxDecoration(
                                                    color: Colors.white.withValues(alpha: 0.20),
                                                    shape: BoxShape.circle,
                                                  ),
                                                  child: Icon(
                                                    Icons.check_circle_rounded,
                                                    color: p.goldHighlight,
                                                    size: 22,
                                                  ),
                                                ),
                                                const SizedBox(width: 10),
                                                const Expanded(
                                                  child: Text(
                                                    'المصحف الشريف كاملاً (بدون صوت)',
                                                    style: TextStyle(
                                                      fontWeight: FontWeight.bold,
                                                      fontSize: 16.5,
                                                      height: 1.3,
                                                      color: Colors.white,
                                                    ),
                                                  ),
                                                ),
                                              ],
                                            ),
                                            const SizedBox(height: 6),
                                            Text(
                                              'الرسم العثماني  •  ألوان التجويد',
                                              style: TextStyle(
                                                fontWeight: FontWeight.bold,
                                                fontSize: 12.5,
                                                color: p.goldHighlight,
                                              ),
                                            ),
                                            const SizedBox(height: 3),
                                            Text(
                                              '٦٬٢٣٦ آية • ١١٤ سورة • ٦٠٤ صفحة جاهزة بالكامل للقراءة دون إنترنت',
                                              style: TextStyle(
                                                fontSize: 11.5,
                                                height: 1.45,
                                                color: Colors.white.withValues(alpha: 0.94),
                                              ),
                                            ),
                                          ],
                                        ),
                                      ),
                                      const SizedBox(width: 6),
                                      Image.asset(
                                        'assets/images/quran_rehal.png',
                                        width: 104,
                                        height: 88,
                                        fit: BoxFit.contain,
                                      ),
                                    ],
                                  ),
                                  const SizedBox(height: 12),
                                  ClipRRect(
                                    borderRadius: BorderRadius.circular(22),
                                    child: Material(
                                      color: Colors.transparent,
                                      elevation: 4,
                                      borderRadius: BorderRadius.circular(22),
                                      child: Ink(
                                        decoration: BoxDecoration(
                                          gradient: LinearGradient(
                                            colors: p.sapphireButtonGradient,
                                          ),
                                          borderRadius: BorderRadius.circular(22),
                                          border: Border.all(
                                            color: Colors.white.withValues(alpha: 0.32),
                                          ),
                                        ),
                                        child: InkWell(
                                          onTap: () => widget.onOpenMushafPage(
                                            widget.repository.settings.lastReadPage,
                                          ),
                                          borderRadius: BorderRadius.circular(22),
                                          child: Container(
                                            constraints: const BoxConstraints(minHeight: 48),
                                            padding: const EdgeInsets.symmetric(
                                              horizontal: 18,
                                              vertical: 12,
                                            ),
                                            child: Row(
                                              mainAxisAlignment: MainAxisAlignment.center,
                                              children: [
                                                Icon(
                                                  Icons.menu_book_rounded,
                                                  size: 19,
                                                  color: p.goldHighlight,
                                                ),
                                                const SizedBox(width: 8),
                                                const Flexible(
                                                  child: Text(
                                                    'فتح المصحف المستمر (تمرير الصفحات)',
                                                    style: TextStyle(
                                                      fontWeight: FontWeight.bold,
                                                      fontSize: 13.5,
                                                      color: Colors.white,
                                                    ),
                                                  ),
                                                ),
                                              ],
                                            ),
                                          ),
                                        ),
                                      ),
                                    ),
                                  ),
                                ],
                              ),
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),
                ),
              ),
              const SizedBox(height: 12),

              // QCF V4 Offline Pages Card
              Center(
                child: ConstrainedBox(
                  constraints: const BoxConstraints(maxWidth: 680),
                  child: Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 16),
                    child: Container(
                      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 15),
                      decoration: BoxDecoration(
                        color: p.pearlCardBg,
                        borderRadius: BorderRadius.circular(22),
                        border: Border.all(color: p.pearlCardBorder),
                        boxShadow: const [
                          BoxShadow(color: Color(0x160B4A78), blurRadius: 10, offset: Offset(0, 4)),
                        ],
                      ),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          Row(
                            children: [
                              Container(
                                width: 44,
                                height: 44,
                                decoration: BoxDecoration(
                                  color: p.icyBadgeBg,
                                  borderRadius: BorderRadius.circular(14),
                                ),
                                child: Icon(
                                  Icons.layers_rounded,
                                  color: p.sapphireDeepAccent,
                                  size: 23,
                                ),
                              ),
                              const SizedBox(width: 12),
                              Expanded(
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Text(
                                      'صفحات مصحف التجويد الملونة (QCF V4)',
                                      style: TextStyle(
                                        fontWeight: FontWeight.bold,
                                        fontSize: 14.5,
                                        color: p.inkPrimary,
                                      ),
                                    ),
                                    const SizedBox(height: 2),
                                    Text(
                                      'محفوظ محلياً: ${TajweedEngine.toArabicDigits(liveQcfCount)} / ٦٠٤ صفحة (مع خط KFGQPC المدمج لكامل المصحف)',
                                      style: TextStyle(
                                        fontSize: 11.5,
                                        height: 1.4,
                                        color: p.inkSubtitle,
                                      ),
                                    ),
                                  ],
                                ),
                              ),
                              const SizedBox(width: 8),
                              Container(
                                padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 5),
                                decoration: BoxDecoration(
                                  color: p.icyChipBg,
                                  borderRadius: BorderRadius.circular(12),
                                  border: Border.all(color: p.icyChipBorder),
                                ),
                                child: Row(
                                  mainAxisSize: MainAxisSize.min,
                                  children: [
                                    if (liveQcfCount >= 604) ...[
                                      Icon(
                                        Icons.check_circle_rounded,
                                        color: p.sapphireAccent,
                                        size: 15,
                                      ),
                                      const SizedBox(width: 4),
                                    ],
                                    Text(
                                      '${TajweedEngine.toArabicDigits(liveQcfCount)} / ٦٠٤',
                                      maxLines: 1,
                                      softWrap: false,
                                      style: TextStyle(
                                        fontWeight: FontWeight.bold,
                                        fontSize: 11,
                                        color: p.inkPrimary,
                                      ),
                                    ),
                                  ],
                                ),
                              ),
                            ],
                          ),
                          if (qcfProgress?.inProgress == true) ...[
                            const SizedBox(height: 12),
                            ClipRRect(
                              borderRadius: BorderRadius.circular(8),
                              child: LinearProgressIndicator(
                                value: (qcfProgress!.downloadedCount / 604).clamp(0.0, 1.0),
                                minHeight: 8,
                                color: p.sapphireAccent,
                                backgroundColor: p.icyBadgeBg,
                              ),
                            ),
                            const SizedBox(height: 10),
                            OutlinedButton.icon(
                              onPressed: widget.qcfFontManager.cancelQcfFontDownload,
                              style: OutlinedButton.styleFrom(
                                minimumSize: const Size(double.infinity, 48),
                                side: BorderSide(color: p.skyPillBorder),
                                shape: RoundedRectangleBorder(
                                  borderRadius: BorderRadius.circular(20),
                                ),
                              ),
                              icon: Icon(
                                Icons.cancel_rounded,
                                size: 18,
                                color: p.inkPrimary,
                              ),
                              label: Text(
                                'إلغاء تحميل الصفحات',
                                style: TextStyle(
                                  fontWeight: FontWeight.bold,
                                  fontSize: 13,
                                  color: p.inkPrimary,
                                ),
                              ),
                            ),
                          ] else if (liveQcfCount < 604) ...[
                            const SizedBox(height: 12),
                            ClipRRect(
                              borderRadius: BorderRadius.circular(22),
                              child: Material(
                                color: Colors.transparent,
                                elevation: 2,
                                borderRadius: BorderRadius.circular(22),
                                child: Ink(
                                  decoration: BoxDecoration(
                                    gradient: LinearGradient(
                                      colors: p.sapphireButtonGradient,
                                    ),
                                    borderRadius: BorderRadius.circular(22),
                                    border: Border.all(color: p.skyPillBorder),
                                  ),
                                  child: InkWell(
                                    onTap: widget.qcfFontManager.downloadAllQcfFonts,
                                    borderRadius: BorderRadius.circular(22),
                                    child: Container(
                                      constraints: const BoxConstraints(minHeight: 48),
                                      padding: const EdgeInsets.symmetric(
                                        horizontal: 18,
                                        vertical: 11,
                                      ),
                                      child: const Row(
                                        mainAxisAlignment: MainAxisAlignment.center,
                                        children: [
                                          Icon(
                                            Icons.download_rounded,
                                            size: 18,
                                            color: Colors.white,
                                          ),
                                          SizedBox(width: 8),
                                          Flexible(
                                            child: Text(
                                              'تحميل باقي صفحات المصحف (٦٠٤ صفحة)',
                                              style: TextStyle(
                                                fontWeight: FontWeight.bold,
                                                fontSize: 13,
                                                color: Colors.white,
                                              ),
                                            ),
                                          ),
                                        ],
                                      ),
                                    ),
                                  ),
                                ),
                              ),
                            ),
                          ],
                          if (qcfProgress?.error != null) ...[
                            const SizedBox(height: 6),
                            Text(
                              qcfProgress!.error!,
                              style: TextStyle(fontSize: 12, color: p.dangerRed),
                            ),
                          ],
                        ],
                      ),
                    ),
                  ),
                ),
              ),
              const SizedBox(height: 12),

              // Frosted Search Bar
              Center(
                child: ConstrainedBox(
                  constraints: const BoxConstraints(maxWidth: 680),
                  child: Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 16),
                    child: Container(
                      decoration: BoxDecoration(
                        color: p.pearlCardBg,
                        borderRadius: BorderRadius.circular(20),
                        border: Border.all(color: p.pearlCardStrongBorder),
                        boxShadow: const [
                          BoxShadow(color: Color(0x120B4A78), blurRadius: 8, offset: Offset(0, 2)),
                        ],
                      ),
                      child: TextField(
                        controller: _mushafSearchCtrl,
                        onChanged: (v) => setState(() => _mushafSearch = v),
                        style: TextStyle(color: p.inkPrimary),
                        decoration: InputDecoration(
                          hintText: 'ابحث عن سورة لقراءتها بدون صوت...',
                          hintStyle: TextStyle(fontSize: 13, color: p.inkMuted),
                          prefixIcon: Icon(Icons.search_rounded, color: p.sapphireDeepAccent),
                          suffixIcon: _mushafSearch.isNotEmpty
                              ? IconButton(
                                  icon: Icon(Icons.clear_rounded, color: p.inkSubtitle),
                                  onPressed: () {
                                    _mushafSearchCtrl.clear();
                                    setState(() => _mushafSearch = '');
                                  },
                                )
                              : null,
                          border: InputBorder.none,
                          contentPadding: const EdgeInsets.symmetric(horizontal: 14, vertical: 14),
                        ),
                      ),
                    ),
                  ),
                ),
              ),
              const SizedBox(height: 12),

              // Section Header Strip
              Center(
                child: ConstrainedBox(
                  constraints: const BoxConstraints(maxWidth: 680),
                  child: Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 20),
                    child: Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Text(
                          'فهرس السور دون إنترنت',
                          style: TextStyle(
                            fontWeight: FontWeight.bold,
                            fontSize: 14,
                            color: p.inkPrimary,
                          ),
                        ),
                        Container(
                          padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                          decoration: BoxDecoration(
                            color: p.icyChipBg,
                            borderRadius: BorderRadius.circular(14),
                            border: Border.all(color: p.icyChipBorder),
                          ),
                          child: Text(
                            '${TajweedEngine.toArabicDigits(filtered.length)} سورة',
                            style: TextStyle(
                              fontWeight: FontWeight.bold,
                              fontSize: 11.5,
                              color: p.inkPrimary,
                            ),
                          ),
                        ),
                      ],
                    ),
                  ),
                ),
              ),
              const SizedBox(height: 10),

              // Surah Cards
              ...filtered.map((surah) {
                return Center(
                  child: ConstrainedBox(
                    constraints: const BoxConstraints(maxWidth: 680),
                    child: Padding(
                      padding: const EdgeInsets.fromLTRB(16, 0, 16, 10),
                      child: Material(
                        color: p.pearlCardBg,
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(18),
                          side: BorderSide(color: p.pearlCardBorder),
                        ),
                        elevation: 2,
                        shadowColor: const Color(0x1A0B4A78),
                        child: InkWell(
                          onTap: () => widget.onOpenMushafPage(surah.startPage),
                          borderRadius: BorderRadius.circular(18),
                          child: Padding(
                            padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
                            child: Row(
                              children: [
                                Container(
                                  width: 40,
                                  height: 40,
                                  decoration: BoxDecoration(
                                    color: p.icyBadgeBg,
                                    borderRadius: BorderRadius.circular(12),
                                  ),
                                  alignment: Alignment.center,
                                  child: Text(
                                    TajweedEngine.toArabicDigits(surah.number),
                                    style: TextStyle(
                                      fontWeight: FontWeight.bold,
                                      fontSize: 13.5,
                                      color: p.inkPrimary,
                                    ),
                                  ),
                                ),
                                const SizedBox(width: 12),
                                Expanded(
                                  child: Column(
                                    crossAxisAlignment: CrossAxisAlignment.start,
                                    children: [
                                      Text(
                                        surah.name,
                                        style: TextStyle(
                                          fontFamily: 'Amiri',
                                          fontSize: 20,
                                          fontWeight: FontWeight.bold,
                                          color: p.inkPrimary,
                                        ),
                                      ),
                                      Text(
                                        '${surah.arabicRevelationType} • ${TajweedEngine.toArabicDigits(surah.ayahCount)} آية • ص ${TajweedEngine.toArabicDigits(surah.startPage)} - ${TajweedEngine.toArabicDigits(surah.endPage)} • متاح دون إنترنت',
                                        style: TextStyle(
                                          fontSize: 11.5,
                                          color: p.sapphireAccent,
                                        ),
                                      ),
                                    ],
                                  ),
                                ),
                                const SizedBox(width: 8),
                                Container(
                                  padding: const EdgeInsets.symmetric(horizontal: 13, vertical: 8),
                                  decoration: BoxDecoration(
                                    gradient: LinearGradient(
                                      colors: p.skyPillGradient,
                                    ),
                                    borderRadius: BorderRadius.circular(18),
                                    border: Border.all(color: p.skyPillBorder),
                                  ),
                                  child: Row(
                                    mainAxisSize: MainAxisSize.min,
                                    children: [
                                      Icon(
                                        Icons.menu_book_rounded,
                                        size: 16,
                                        color: p.inkPrimary,
                                      ),
                                      const SizedBox(width: 5),
                                      Text(
                                        'قراءة',
                                        style: TextStyle(
                                          fontWeight: FontWeight.bold,
                                          fontSize: 12.5,
                                          color: p.inkPrimary,
                                        ),
                                      ),
                                    ],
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
              }),
            ],
          ),
        ],
      ),
    );
  }

  Widget _buildAudioDownloadsTab(
    BuildContext context,
    SurahDownloadProgress? audioProgress,
    FullAyahQuranDownloadProgress? fullAyahProgress,
  ) {
    final filtered = _filterSurahs(_audioSearch);
    final activeReciter = widget.repository.getReciter(_activeReciterId);
    final bottomPadding = MediaQuery.of(context).padding.bottom;

    return FutureBuilder<OfflineReciterStats>(
      future: widget.audioManager.getOfflineStats(_activeReciterId),
      builder: (context, statsSnap) {
        final stats = statsSnap.data;
        final totalBytes = stats?.totalAppAudioBytes ?? 0;
        final totalFiles = stats?.totalAppAyahFiles ?? 0;
        final reciterBytes = stats?.reciterAudioBytes ?? 0;
        final countsMap = stats?.reciterSurahCounts ?? const {};
        final reciterCompletedSurahs = countsMap[_activeReciterId] ?? 0;
        final isFullDownloadingThis = fullAyahProgress != null &&
            fullAyahProgress.inProgress &&
            fullAyahProgress.reciterId == _activeReciterId;

        final p = SkySanctuaryPalette.of(context);
        final mode = readingThemeModeOf(context);
        return Container(
          width: double.infinity,
          height: double.infinity,
          decoration: BoxDecoration(
            gradient: LinearGradient(
              begin: Alignment.topCenter,
              end: Alignment.bottomCenter,
              colors: p.pageGradientColors,
            ),
          ),
          child: Stack(
            children: [
              Positioned(
                bottom: 0,
                left: 0,
                right: 0,
                child: IgnorePointer(
                  child: ShaderMask(
                    blendMode: BlendMode.dstIn,
                    shaderCallback: (bounds) => const LinearGradient(
                      begin: Alignment.topCenter,
                      end: Alignment.bottomCenter,
                      stops: [0.0, 0.34, 0.68, 1.0],
                      colors: [
                        Colors.transparent,
                        Color(0x73000000),
                        Colors.black,
                        Colors.black,
                      ],
                    ).createShader(bounds),
                    child: Opacity(
                      opacity: p.bottomLatticeAlpha,
                      child: applyOptionalColorFilter(
                        GlobalThemeManager.bottomLatticeColorFilter(mode),
                        Image.asset(
                          'assets/images/downloads_page_background.png',
                          fit: BoxFit.fitWidth,
                          alignment: Alignment.bottomCenter,
                        ),
                      ),
                    ),
                  ),
                ),
              ),
              ListView(
                padding: EdgeInsets.only(bottom: bottomPadding + 20),
                children: [
                  _DownloadsSectionSkyHeader(
                    title: 'التلاوات الصوتية',
                    subtitle: 'لكل قارئ • تحميل ومشاركة',
                    onBack: () => setState(() => _activeSection = null),
                  ),
                  const SizedBox(height: 12),

                  // Theme-harmonized Storage Banner
                  Center(
                    child: ConstrainedBox(
                      constraints: const BoxConstraints(maxWidth: 680),
                      child: Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 16),
                        child: Container(
                          decoration: BoxDecoration(
                            color: p.sapphireHeroBase,
                            borderRadius: BorderRadius.circular(22),
                            border: Border.all(color: p.sapphireHeroBorder),
                            boxShadow: const [
                              BoxShadow(
                                color: Color(0x240B4A78),
                                blurRadius: 12,
                                offset: Offset(0, 5),
                              ),
                            ],
                          ),
                          child: ClipRRect(
                            borderRadius: BorderRadius.circular(21),
                            child: Stack(
                              children: [
                                Positioned.fill(
                                  child: IgnorePointer(
                                    child: applyOptionalColorFilter(
                                      GlobalThemeManager.heroCardColorFilter(mode),
                                      Image.asset(
                                        'assets/images/quran_card_background.png',
                                        fit: BoxFit.cover,
                                      ),
                                    ),
                                  ),
                                ),
                                if (p.heroCardScrimColor.a > 0)
                                  Positioned.fill(
                                    child: IgnorePointer(
                                      child: ColoredBox(color: p.heroCardScrimColor),
                                    ),
                                  ),
                                Padding(
                                  padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
                                  child: Row(
                                    children: [
                                      Container(
                                        width: 42,
                                        height: 42,
                                        decoration: BoxDecoration(
                                          color: Colors.white.withValues(alpha: 0.20),
                                          shape: BoxShape.circle,
                                        ),
                                        child: Icon(
                                          Icons.storage_rounded,
                                          color: p.goldHighlight,
                                          size: 22,
                                        ),
                                      ),
                                      const SizedBox(width: 12),
                                      Expanded(
                                        child: Column(
                                          crossAxisAlignment: CrossAxisAlignment.start,
                                          children: [
                                            const Text(
                                              'التلاوات المحفوظة محلياً (جميع القراء)',
                                              style: TextStyle(
                                                fontWeight: FontWeight.bold,
                                                fontSize: 14,
                                                color: Colors.white,
                                              ),
                                            ),
                                            Text(
                                              '${TajweedEngine.toArabicDigits(totalFiles)} ملف آية جاهز للاستماع دون إنترنت',
                                              style: TextStyle(
                                                fontSize: 11.5,
                                                color: Colors.white.withValues(alpha: 0.90),
                                              ),
                                            ),
                                          ],
                                        ),
                                      ),
                                      const SizedBox(width: 8),
                                      Container(
                                        padding: const EdgeInsets.symmetric(
                                          horizontal: 11,
                                          vertical: 6,
                                        ),
                                        decoration: BoxDecoration(
                                          color: p.heroPillBg,
                                          borderRadius: BorderRadius.circular(14),
                                          border: Border.all(color: p.heroPillBorder),
                                        ),
                                        child: Text(
                                          _formatBytes(totalBytes),
                                          maxLines: 1,
                                          softWrap: false,
                                          style: TextStyle(
                                            fontWeight: FontWeight.bold,
                                            fontSize: 12,
                                            color: p.heroPillText,
                                          ),
                                        ),
                                      ),
                                    ],
                                  ),
                                ),
                              ],
                            ),
                          ),
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(height: 12),

                  // Active Reciter Picker Card
                  Center(
                    child: ConstrainedBox(
                      constraints: const BoxConstraints(maxWidth: 680),
                      child: Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 16),
                        child: Material(
                          color: p.pearlCardBg,
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(20),
                            side: BorderSide(color: p.pearlCardStrongBorder),
                          ),
                          elevation: 3,
                          shadowColor: const Color(0x180B4A78),
                          child: InkWell(
                            onTap: () => _openReciterPickerForDownloads(context, countsMap),
                            borderRadius: BorderRadius.circular(20),
                            child: Padding(
                              padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 13),
                              child: Row(
                                children: [
                                  Container(
                                    width: 44,
                                    height: 44,
                                    decoration: BoxDecoration(
                                      color: p.icyBadgeBg,
                                      borderRadius: BorderRadius.circular(13),
                                    ),
                                    child: Icon(
                                      Icons.record_voice_over_rounded,
                                      color: p.sapphireDeepAccent,
                                    ),
                                  ),
                                  const SizedBox(width: 12),
                                  Expanded(
                                    child: Column(
                                      crossAxisAlignment: CrossAxisAlignment.start,
                                      children: [
                                        Text(
                                          activeReciter.arabicName,
                                          style: TextStyle(
                                            fontWeight: FontWeight.bold,
                                            fontSize: 15,
                                            color: p.inkPrimary,
                                          ),
                                        ),
                                        Text(
                                          '${activeReciter.style} • المحمل: ${TajweedEngine.toArabicDigits(reciterCompletedSurahs)} / ١١٤ سورة • ${_formatBytes(reciterBytes)}',
                                          style: TextStyle(
                                            fontSize: 11.5,
                                            color: p.sapphireAccent,
                                          ),
                                        ),
                                      ],
                                    ),
                                  ),
                                  const SizedBox(width: 8),
                                  Container(
                                    padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 7),
                                    decoration: BoxDecoration(
                                      gradient: LinearGradient(
                                        colors: p.skyPillGradient,
                                      ),
                                      borderRadius: BorderRadius.circular(16),
                                      border: Border.all(color: p.skyPillBorder),
                                    ),
                                    child: Text(
                                      'تغيير القارئ',
                                      maxLines: 1,
                                      softWrap: false,
                                      style: TextStyle(
                                        fontWeight: FontWeight.bold,
                                        fontSize: 12,
                                        color: p.inkPrimary,
                                      ),
                                    ),
                                  ),
                                ],
                              ),
                            ),
                          ),
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(height: 10),

                  // Horizontal Reciter Filter Chips
                  Center(
                    child: ConstrainedBox(
                      constraints: const BoxConstraints(maxWidth: 680),
                      child: SingleChildScrollView(
                        scrollDirection: Axis.horizontal,
                        padding: const EdgeInsets.symmetric(horizontal: 16),
                        child: Row(
                          children: widget.repository.reciters.map((rec) {
                            final recCount = countsMap[rec.id] ?? 0;
                            final isSelected = _activeReciterId == rec.id;
                            return Padding(
                              padding: const EdgeInsetsDirectional.only(end: 8),
                              child: FilterChip(
                                selected: isSelected,
                                showCheckmark: false,
                                backgroundColor: p.pearlCardBg,
                                selectedColor: p.sapphireButtonGradient.first,
                                shape: RoundedRectangleBorder(
                                  borderRadius: BorderRadius.circular(16),
                                  side: BorderSide(
                                    color: isSelected
                                        ? p.sapphireHeroBorder
                                        : p.pearlCardStrongBorder,
                                  ),
                                ),
                                label: Text(
                                  recCount > 0
                                      ? '${rec.arabicName} (${TajweedEngine.toArabicDigits(recCount)}/١١٤)'
                                      : rec.arabicName,
                                  style: TextStyle(
                                    fontWeight: isSelected ? FontWeight.bold : FontWeight.w500,
                                    color: isSelected ? Colors.white : p.inkPrimary,
                                  ),
                                ),
                                onSelected: (_) => setState(() => _activeReciterId = rec.id),
                              ),
                            );
                          }).toList(),
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(height: 12),

                  // Full Quran Audio Download Card
                  Center(
                    child: ConstrainedBox(
                      constraints: const BoxConstraints(maxWidth: 680),
                      child: Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 16),
                        child: Container(
                          padding: const EdgeInsets.all(16),
                          decoration: BoxDecoration(
                            color: p.pearlCardBg,
                            borderRadius: BorderRadius.circular(22),
                            border: Border.all(color: p.pearlCardBorder),
                            boxShadow: const [
                              BoxShadow(
                                color: Color(0x160B4A78),
                                blurRadius: 10,
                                offset: Offset(0, 4),
                              ),
                            ],
                          ),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.stretch,
                            children: [
                              Text(
                                'تحميل القرآن كاملاً صوتياً (١١٤ سورة)',
                                style: TextStyle(
                                  fontWeight: FontWeight.bold,
                                  fontSize: 15,
                                  color: p.inkPrimary,
                                ),
                              ),
                              const SizedBox(height: 3),
                              Text(
                                'بصوت القارئ: ${activeReciter.arabicName} — ${TajweedEngine.toArabicDigits(reciterCompletedSurahs)} من ١١٤ سورة جاهزة دون إنترنت',
                                style: TextStyle(fontSize: 12, color: p.inkSubtitle),
                              ),
                              const SizedBox(height: 12),
                              if (isFullDownloadingThis) ...[
                                Text(
                                  'جارٍ التحميل (${TajweedEngine.toArabicDigits(fullAyahProgress.completedSurahs)}/${TajweedEngine.toArabicDigits(fullAyahProgress.totalSurahs)} سورة • آية ${TajweedEngine.toArabicDigits(fullAyahProgress.currentAyahDownloaded)}/${TajweedEngine.toArabicDigits(fullAyahProgress.currentSurahTotalAyahs)})',
                                  style: TextStyle(
                                    fontSize: 12,
                                    fontWeight: FontWeight.bold,
                                    color: p.sapphireAccent,
                                  ),
                                ),
                                const SizedBox(height: 6),
                                ClipRRect(
                                  borderRadius: BorderRadius.circular(8),
                                  child: LinearProgressIndicator(
                                    value: (fullAyahProgress.completedSurahs /
                                            fullAyahProgress.totalSurahs.clamp(1, 114))
                                        .clamp(0.02, 1.0),
                                    minHeight: 8,
                                    color: p.sapphireAccent,
                                    backgroundColor: p.icyBadgeBg,
                                  ),
                                ),
                                const SizedBox(height: 10),
                                OutlinedButton.icon(
                                  onPressed: widget.audioManager.cancelFullQuranAyahDownload,
                                  style: OutlinedButton.styleFrom(
                                    minimumSize: const Size(double.infinity, 48),
                                    side: BorderSide(color: p.skyPillBorder),
                                    shape: RoundedRectangleBorder(
                                      borderRadius: BorderRadius.circular(20),
                                    ),
                                  ),
                                  icon: Icon(
                                    Icons.cancel_rounded,
                                    size: 18,
                                    color: p.inkPrimary,
                                  ),
                                  label: Text(
                                    'إلغاء تحميل المصحف الصوتي',
                                    style: TextStyle(
                                      fontWeight: FontWeight.bold,
                                      color: p.inkPrimary,
                                    ),
                                  ),
                                ),
                              ] else ...[
                                ClipRRect(
                                  borderRadius: BorderRadius.circular(22),
                                  child: Material(
                                    color: Colors.transparent,
                                    elevation: 2,
                                    borderRadius: BorderRadius.circular(22),
                                    child: Ink(
                                      decoration: BoxDecoration(
                                        gradient: LinearGradient(
                                          colors: p.sapphireButtonGradient,
                                        ),
                                        borderRadius: BorderRadius.circular(22),
                                        border: Border.all(color: p.skyPillBorder),
                                      ),
                                      child: InkWell(
                                        onTap: () {
                                          if (reciterCompletedSurahs >= 114) {
                                            widget.onPlaySurah(1, _activeReciterId);
                                          } else {
                                            widget.audioManager
                                                .downloadFullQuranAyahs(_activeReciterId);
                                          }
                                        },
                                        borderRadius: BorderRadius.circular(22),
                                        child: Container(
                                          constraints: const BoxConstraints(minHeight: 48),
                                          padding: const EdgeInsets.symmetric(
                                            horizontal: 18,
                                            vertical: 11,
                                          ),
                                          child: Row(
                                            mainAxisAlignment: MainAxisAlignment.center,
                                            children: [
                                              Icon(
                                                reciterCompletedSurahs >= 114
                                                    ? Icons.play_arrow_rounded
                                                    : Icons.download_rounded,
                                                size: 18,
                                                color: Colors.white,
                                              ),
                                              const SizedBox(width: 8),
                                              Flexible(
                                                child: Text(
                                                  reciterCompletedSurahs >= 114
                                                      ? 'تشغيل القرآن كاملاً في المصحف المستمر'
                                                      : 'تحميل القرآن كاملاً (١١٤ سورة) لهذا القارئ',
                                                  style: const TextStyle(
                                                    fontWeight: FontWeight.bold,
                                                    fontSize: 13,
                                                    color: Colors.white,
                                                  ),
                                                ),
                                              ),
                                            ],
                                          ),
                                        ),
                                      ),
                                    ),
                                  ),
                                ),
                                if (reciterCompletedSurahs > 0 || reciterBytes > 0) ...[
                                  const SizedBox(height: 8),
                                  OutlinedButton.icon(
                                    onPressed: () =>
                                        widget.audioManager.deleteAllAudioForReciter(_activeReciterId),
                                    style: OutlinedButton.styleFrom(
                                      minimumSize: const Size(double.infinity, 46),
                                      side: BorderSide(
                                        color: p.dangerRed.withValues(alpha: 0.45),
                                      ),
                                      shape: RoundedRectangleBorder(
                                        borderRadius: BorderRadius.circular(20),
                                      ),
                                    ),
                                    icon: Icon(
                                      Icons.delete_outline_rounded,
                                      color: p.dangerRed,
                                      size: 18,
                                    ),
                                    label: Text(
                                      'حذف جميع تلاوات القارئ المحملة (${_formatBytes(reciterBytes)})',
                                      style: TextStyle(
                                        color: p.dangerRed,
                                        fontWeight: FontWeight.w600,
                                        fontSize: 12.5,
                                      ),
                                    ),
                                  ),
                                ],
                              ],
                              if (fullAyahProgress?.error != null &&
                                  fullAyahProgress!.reciterId == _activeReciterId) ...[
                                const SizedBox(height: 6),
                                Text(
                                  fullAyahProgress.error!,
                                  style: TextStyle(fontSize: 12, color: p.dangerRed),
                                ),
                              ],
                            ],
                          ),
                        ),
                      ),
                    ),
                  ),

                  if (audioProgress != null && audioProgress.inProgress) ...[
                    const SizedBox(height: 12),
                    Center(
                      child: ConstrainedBox(
                        constraints: const BoxConstraints(maxWidth: 680),
                        child: Padding(
                          padding: const EdgeInsets.symmetric(horizontal: 16),
                          child: Container(
                            padding: const EdgeInsets.all(14),
                            decoration: BoxDecoration(
                              color: p.icyChipBg,
                              borderRadius: BorderRadius.circular(18),
                              border: Border.all(color: p.icyChipBorder),
                            ),
                            child: Column(
                              children: [
                                Row(
                                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                                  children: [
                                    Expanded(
                                      child: Text(
                                        'جارٍ تنزيل السورة (${audioProgress.downloadedAyahs}/${audioProgress.totalAyahs})',
                                        style: TextStyle(
                                          fontWeight: FontWeight.bold,
                                          fontSize: 13,
                                          color: p.inkPrimary,
                                        ),
                                      ),
                                    ),
                                    IconButton(
                                      onPressed: widget.audioManager.cancelDownload,
                                      icon: Icon(
                                        Icons.cancel_rounded,
                                        color: p.inkPrimary,
                                      ),
                                    ),
                                  ],
                                ),
                                ClipRRect(
                                  borderRadius: BorderRadius.circular(7),
                                  child: LinearProgressIndicator(
                                    value: audioProgress.downloadedAyahs /
                                        audioProgress.totalAyahs.clamp(1, 999),
                                    minHeight: 7,
                                    color: p.sapphireAccent,
                                    backgroundColor: p.pearlCardBg,
                                  ),
                                ),
                              ],
                            ),
                          ),
                        ),
                      ),
                    ),
                  ],
                  const SizedBox(height: 12),

                  // Frosted Search Bar
                  Center(
                    child: ConstrainedBox(
                      constraints: const BoxConstraints(maxWidth: 680),
                      child: Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 16),
                        child: Container(
                          decoration: BoxDecoration(
                            color: p.pearlCardBg,
                            borderRadius: BorderRadius.circular(20),
                            border: Border.all(color: p.pearlCardStrongBorder),
                            boxShadow: const [
                              BoxShadow(
                                color: Color(0x120B4A78),
                                blurRadius: 8,
                                offset: Offset(0, 2),
                              ),
                            ],
                          ),
                          child: TextField(
                            controller: _audioSearchCtrl,
                            onChanged: (v) => setState(() => _audioSearch = v),
                            style: TextStyle(color: p.inkPrimary),
                            decoration: InputDecoration(
                              hintText: 'ابحث عن سورة لتحميلها أو تشغيلها صوتياً...',
                              hintStyle: TextStyle(fontSize: 13, color: p.inkMuted),
                              prefixIcon: Icon(Icons.search_rounded, color: p.sapphireDeepAccent),
                              suffixIcon: _audioSearch.isNotEmpty
                                  ? IconButton(
                                      icon: Icon(Icons.clear_rounded, color: p.inkSubtitle),
                                      onPressed: () {
                                        _audioSearchCtrl.clear();
                                        setState(() => _audioSearch = '');
                                      },
                                    )
                                  : null,
                              border: InputBorder.none,
                              contentPadding: const EdgeInsets.symmetric(
                                horizontal: 14,
                                vertical: 14,
                              ),
                            ),
                          ),
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(height: 12),

                  // Audio Surah Cards
                  ...filtered.map((surah) {
                    return Center(
                      child: ConstrainedBox(
                        constraints: const BoxConstraints(maxWidth: 680),
                        child: Padding(
                          padding: const EdgeInsets.fromLTRB(16, 0, 16, 10),
                          child: FutureBuilder<List<dynamic>>(
                            future: Future.wait<dynamic>([
                              widget.audioManager
                                  .countDownloadedAyahsForSurah(_activeReciterId, surah.number),
                              widget.audioManager
                                  .findAnyOfflineSurahMp3(_activeReciterId, surah.number),
                            ]),
                            builder: (context, snap) {
                              final downloaded = (snap.data?[0] as int?) ?? 0;
                              final fullMp3Offline = snap.data?[1] != null;
                              final complete = downloaded >= surah.ayahCount || fullMp3Offline;
                              return Container(
                                padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
                                decoration: BoxDecoration(
                                  color: p.pearlCardBg,
                                  borderRadius: BorderRadius.circular(18),
                                  border: Border.all(
                                    color: complete
                                        ? p.sapphireAccent.withValues(alpha: 0.65)
                                        : p.pearlCardBorder,
                                  ),
                                  boxShadow: const [
                                    BoxShadow(
                                      color: Color(0x140B4A78),
                                      blurRadius: 6,
                                      offset: Offset(0, 2),
                                    ),
                                  ],
                                ),
                                child: Row(
                                  children: [
                                    Container(
                                      width: 38,
                                      height: 38,
                                      decoration: BoxDecoration(
                                        color: complete ? p.icyChipBg : p.icyBadgeBg,
                                        borderRadius: BorderRadius.circular(11),
                                      ),
                                      alignment: Alignment.center,
                                      child: Text(
                                        TajweedEngine.toArabicDigits(surah.number),
                                        style: TextStyle(
                                          fontWeight: FontWeight.bold,
                                          fontSize: 13,
                                          color: p.inkPrimary,
                                        ),
                                      ),
                                    ),
                                    const SizedBox(width: 10),
                                    Expanded(
                                      child: Column(
                                        crossAxisAlignment: CrossAxisAlignment.start,
                                        children: [
                                          Text(
                                            surah.name,
                                            style: TextStyle(
                                              fontFamily: 'Amiri',
                                              fontSize: 19,
                                              fontWeight: FontWeight.bold,
                                              color: p.inkPrimary,
                                            ),
                                          ),
                                          Text(
                                            downloaded >= surah.ayahCount
                                                ? '${surah.arabicRevelationType} • ${TajweedEngine.toArabicDigits(downloaded)}/${TajweedEngine.toArabicDigits(surah.ayahCount)} آية'
                                                : fullMp3Offline
                                                    ? '${surah.arabicRevelationType} • تلاوة السورة كاملة محملة دون إنترنت'
                                                    : '${surah.arabicRevelationType} • ${TajweedEngine.toArabicDigits(downloaded)}/${TajweedEngine.toArabicDigits(surah.ayahCount)} آية',
                                            style: TextStyle(
                                              fontSize: 11.5,
                                              color: complete ? p.sapphireAccent : p.inkSubtitle,
                                            ),
                                          ),
                                        ],
                                      ),
                                    ),
                                    Row(
                                      mainAxisSize: MainAxisSize.min,
                                      children: [
                                        IconButton(
                                          tooltip: 'تشغيل السورة في المصحف',
                                          onPressed: () =>
                                              widget.onPlaySurah(surah.number, _activeReciterId),
                                          icon: Icon(
                                            Icons.play_arrow_rounded,
                                            color: p.sapphireDeepAccent,
                                          ),
                                        ),
                                        IconButton(
                                          tooltip: 'مشاركة السورة كصوت MP3',
                                          onPressed: () async {
                                            ScaffoldMessenger.of(context).showSnackBar(
                                              const SnackBar(
                                                content: Text(
                                                  'جاري تجهيز ملف السورة الصوتي للمشاركة...',
                                                ),
                                              ),
                                            );
                                            final err = await widget.audioManager
                                                .shareDownloadedSurahAudio(_activeReciterId, surah);
                                            if (context.mounted && err != null) {
                                              ScaffoldMessenger.of(context)
                                                  .showSnackBar(SnackBar(content: Text(err)));
                                            }
                                          },
                                          icon: Icon(
                                            Icons.share_rounded,
                                            size: 20,
                                            color: p.sapphireDeepAccent,
                                          ),
                                        ),
                                        if (audioProgress != null &&
                                            audioProgress.inProgress &&
                                            audioProgress.surahNumber == surah.number)
                                          Padding(
                                            padding: const EdgeInsets.symmetric(horizontal: 4),
                                            child: CircularDownloadCancelButton(
                                              progress: (audioProgress.downloadedAyahs /
                                                      audioProgress.totalAyahs.clamp(1, 999))
                                                  .clamp(0.03, 1.0),
                                              size: 38,
                                              activeColor: p.sapphireAccent,
                                              cancelColor: p.dangerRed,
                                              onCancel: widget.audioManager.cancelDownload,
                                            ),
                                          )
                                        else if (complete) ...[
                                          Icon(
                                            Icons.check_circle_rounded,
                                            color: p.sapphireAccent,
                                            size: 19,
                                          ),
                                          IconButton(
                                            tooltip: 'حذف السورة المحملة',
                                            onPressed: () => widget.audioManager
                                                .deleteSurahDownloads(_activeReciterId, surah.number),
                                            icon: Icon(
                                              Icons.delete_outline_rounded,
                                              color: p.dangerRed,
                                            ),
                                          ),
                                        ] else
                                          IconButton(
                                            tooltip: 'تنزيل السورة',
                                            onPressed: () => widget.audioManager
                                                .downloadSurah(_activeReciterId, surah.number),
                                            icon: Icon(
                                              Icons.download_rounded,
                                              color: p.sapphireDeepAccent,
                                            ),
                                          ),
                                      ],
                                    ),
                                  ],
                                ),
                              );
                            },
                          ),
                        ),
                      ),
                    );
                  }),
                ],
              ),
            ],
          ),
        );
      },
    );
  }
}

class _DownloadsSectionSkyHeader extends StatelessWidget {
  const _DownloadsSectionSkyHeader({
    required this.title,
    required this.subtitle,
    required this.onBack,
  });

  final String title;
  final String subtitle;
  final VoidCallback onBack;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    final mode = readingThemeModeOf(context);
    final topPadding = MediaQuery.of(context).padding.top;
    return ConstrainedBox(
      constraints: const BoxConstraints(minWidth: double.infinity, minHeight: 176),
      child: Stack(
        children: [
          Positioned.fill(
            child: IgnorePointer(
              child: Stack(
                fit: StackFit.expand,
                children: [
                  ShaderMask(
                    blendMode: BlendMode.dstIn,
                    shaderCallback: (bounds) => const LinearGradient(
                      begin: Alignment.topCenter,
                      end: Alignment.bottomCenter,
                      stops: [0.0, 0.65, 1.0],
                      colors: [Colors.black, Colors.black, Colors.transparent],
                    ).createShader(bounds),
                    child: Opacity(
                      opacity: p.headerImageAlpha,
                      child: applyOptionalColorFilter(
                        GlobalThemeManager.headerColorFilter(mode),
                        Image.asset(
                          'assets/images/downloads_header.png',
                          fit: BoxFit.cover,
                          alignment: Alignment.topCenter,
                        ),
                      ),
                    ),
                  ),
                  if (p.headerScrimColor.a > 0)
                    ColoredBox(color: p.headerScrimColor),
                  DecoratedBox(
                    decoration: BoxDecoration(
                      gradient: LinearGradient(
                        begin: Alignment.topCenter,
                        end: Alignment.bottomCenter,
                        stops: const [0.65, 1.0],
                        colors: [Colors.transparent, p.headerBottomFade],
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ),
          Padding(
            padding: EdgeInsets.fromLTRB(16, topPadding + 6, 16, 10),
            child: Stack(
              children: [
                Align(
                  alignment: AlignmentDirectional.topStart,
                  child: Material(
                    color: p.frostedButtonBg,
                    shape: CircleBorder(
                      side: BorderSide(color: p.frostedButtonBorder),
                    ),
                    elevation: 2,
                    child: InkWell(
                      customBorder: const CircleBorder(),
                      onTap: onBack,
                      child: SizedBox(
                        width: 48,
                        height: 48,
                        child: Icon(
                          Icons.arrow_back_rounded,
                          color: p.inkPrimary,
                        ),
                      ),
                    ),
                  ),
                ),
                Center(
                  child: Padding(
                    padding: const EdgeInsets.only(
                      top: 40,
                      left: 16,
                      right: 16,
                    ),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.center,
                      children: [
                        Text(
                          title,
                          textAlign: TextAlign.center,
                          style: TextStyle(
                            fontWeight: FontWeight.w800,
                            fontSize: 22,
                            height: 1.25,
                            color: p.inkPrimary,
                          ),
                        ),
                        Text(
                          subtitle,
                          textAlign: TextAlign.center,
                          style: TextStyle(
                            fontWeight: FontWeight.w600,
                            fontSize: 13.5,
                            color: p.inkSubtitle,
                          ),
                        ),
                        const SizedBox(height: 4),
                        GoldRosetteOrnamentDivider(
                          width: 136,
                          goldColor: p.goldOrnament,
                        ),
                      ],
                    ),
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _DownloadsHubHeaderStrip extends StatelessWidget {
  const _DownloadsHubHeaderStrip({
    required this.liveQcfCount,
    required this.totalBytesText,
  });

  final int liveQcfCount;
  final String totalBytesText;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);

    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
      decoration: BoxDecoration(
        color: p.pearlCardBg,
        borderRadius: BorderRadius.circular(22),
        border: Border.all(color: p.pearlCardBorder, width: 1),
        boxShadow: const [
          BoxShadow(color: Color(0x180B4A78), blurRadius: 12, offset: Offset(0, 4)),
        ],
      ),
      child: Row(
        children: [
          Container(
            width: 36,
            height: 36,
            decoration: BoxDecoration(
              color: p.icyBadgeBg,
              shape: BoxShape.circle,
            ),
            child: Icon(
              Icons.chevron_right_rounded,
              color: p.inkPrimary,
              size: 20,
            ),
          ),
          const SizedBox(width: 10),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'مكتبة العمل دون اتصال',
                  style: TextStyle(
                    fontWeight: FontWeight.bold,
                    fontSize: 15.5,
                    color: p.inkPrimary,
                  ),
                ),
                Text(
                  'تصفح المصحف الشريف أو إدارة تحميلات القراء الصوتية',
                  style: TextStyle(
                    fontSize: 11.5,
                    height: 1.4,
                    color: p.inkSubtitle,
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(width: 10),
          Container(width: 1, height: 54, color: p.pearlCardStrongBorder),
          const SizedBox(width: 10),
          Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Container(
                width: 50,
                height: 44,
                decoration: BoxDecoration(
                  color: p.icyBadgeBg,
                  borderRadius: BorderRadius.circular(14),
                ),
                child: Stack(
                  alignment: Alignment.center,
                  children: [
                    Icon(
                      Icons.folder_rounded,
                      color: p.sapphireAccent,
                      size: 32,
                    ),
                    const Padding(
                      padding: EdgeInsets.only(top: 4),
                      child: Icon(
                        Icons.arrow_downward_rounded,
                        color: Colors.white,
                        size: 14,
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 6),
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                decoration: BoxDecoration(
                  color: p.icyChipBg,
                  borderRadius: BorderRadius.circular(12),
                ),
                child: Text(
                  '${TajweedEngine.toArabicDigits(liveQcfCount)} ص  |  $totalBytesText',
                  maxLines: 1,
                  softWrap: false,
                  style: TextStyle(
                    fontWeight: FontWeight.bold,
                    fontSize: 10,
                    color: p.inkPrimary,
                  ),
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _FeaturedMushafHubCard extends StatelessWidget {
  const _FeaturedMushafHubCard({
    required this.liveQcfCount,
    required this.statusLabel,
    required this.onOpenClick,
  });

  final int liveQcfCount;
  final String statusLabel;
  final VoidCallback onOpenClick;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    final mode = readingThemeModeOf(context);

    return Container(
      width: double.infinity,
      decoration: BoxDecoration(
        color: p.sapphireHeroBase,
        borderRadius: BorderRadius.circular(24),
        border: Border.all(color: p.sapphireHeroBorder, width: 1),
        boxShadow: const [
          BoxShadow(color: Color(0x280B4A78), blurRadius: 14, offset: Offset(0, 6)),
        ],
      ),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(23),
        child: Stack(
          children: [
            Positioned.fill(
              child: IgnorePointer(
                child: applyOptionalColorFilter(
                  GlobalThemeManager.heroCardColorFilter(mode),
                  Image.asset(
                    'assets/images/quran_card_background.png',
                    fit: BoxFit.cover,
                  ),
                ),
              ),
            ),
            if (p.heroCardScrimColor.a > 0)
              Positioned.fill(
                child: IgnorePointer(
                  child: ColoredBox(color: p.heroCardScrimColor),
                ),
              ),
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  Row(
                    crossAxisAlignment: CrossAxisAlignment.center,
                    children: [
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Row(
                              crossAxisAlignment: CrossAxisAlignment.center,
                              children: [
                                Container(
                                  width: 44,
                                  height: 44,
                                  decoration: BoxDecoration(
                                    color: Colors.white.withValues(alpha: 0.20),
                                    shape: BoxShape.circle,
                                  ),
                                  child: const Icon(
                                    Icons.menu_book_rounded,
                                    color: Colors.white,
                                    size: 22,
                                  ),
                                ),
                                const SizedBox(width: 10),
                                Expanded(
                                  child: Column(
                                    crossAxisAlignment: CrossAxisAlignment.start,
                                    children: [
                                      const Text(
                                        'المصحف كاملاً',
                                        style: TextStyle(
                                          fontWeight: FontWeight.bold,
                                          fontSize: 19,
                                          height: 1.26,
                                          color: Colors.white,
                                        ),
                                      ),
                                      Text(
                                        '(بدون صوت)',
                                        style: TextStyle(
                                          fontWeight: FontWeight.bold,
                                          fontSize: 15,
                                          height: 1.3,
                                          color: Colors.white.withValues(alpha: 0.94),
                                        ),
                                      ),
                                    ],
                                  ),
                                ),
                              ],
                            ),
                            const SizedBox(height: 6),
                            Text(
                              'الرسم العثماني  •  ألوان التجويد',
                              style: TextStyle(
                                fontWeight: FontWeight.bold,
                                fontSize: 12.5,
                                color: p.goldHighlight,
                              ),
                            ),
                            const SizedBox(height: 4),
                            Text(
                              'اقرأ السور الـ ١١٤ والـ ٦٠٤ صفحة كاملة مع تحميل صفحات مصحف التجويد الملونة (QCF V4) للعمل دون اتصال بالإنترنت.',
                              style: TextStyle(
                                fontSize: 11.5,
                                height: 1.5,
                                color: Colors.white.withValues(alpha: 0.94),
                              ),
                            ),
                          ],
                        ),
                      ),
                      const SizedBox(width: 6),
                      Image.asset(
                        'assets/images/quran_rehal.png',
                        width: 126,
                        height: 106,
                        fit: BoxFit.contain,
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  Wrap(
                    spacing: 8,
                    runSpacing: 8,
                    children: [
                      _HubInlineStatPill(
                        text: '${TajweedEngine.toArabicDigits(liveQcfCount)} / ٦٠٤',
                        icon: Icons.description_rounded,
                        bgColor: p.heroPillBg,
                        borderColor: p.heroPillBorder,
                        textColor: p.heroPillText,
                        iconTint: p.heroPillIconTint,
                        hasShadow: true,
                      ),
                      _HubInlineStatPill(
                        text: '١١٤ سورة',
                        icon: Icons.menu_book_rounded,
                        bgColor: p.heroPillBg,
                        borderColor: p.heroPillBorder,
                        textColor: p.heroPillText,
                        iconTint: p.heroPillIconTint,
                        hasShadow: true,
                      ),
                      _HubInlineStatPill(
                        text: statusLabel,
                        icon: Icons.layers_rounded,
                        bgColor: p.heroPillBg,
                        borderColor: p.heroPillBorder,
                        textColor: p.heroPillText,
                        iconTint: p.heroPillIconTint,
                        hasShadow: true,
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  Align(
                    alignment: AlignmentDirectional.centerEnd,
                    child: ClipRRect(
                      borderRadius: BorderRadius.circular(24),
                      child: Material(
                        color: Colors.transparent,
                        elevation: 4,
                        borderRadius: BorderRadius.circular(24),
                        child: Ink(
                          decoration: BoxDecoration(
                            gradient: LinearGradient(
                              colors: p.sapphireButtonGradient,
                            ),
                            borderRadius: BorderRadius.circular(24),
                            border: Border.all(color: Colors.white.withValues(alpha: 0.28)),
                          ),
                          child: InkWell(
                            onTap: onOpenClick,
                            borderRadius: BorderRadius.circular(24),
                            child: Container(
                              constraints: const BoxConstraints(minWidth: 148, minHeight: 48),
                              padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 11),
                              child: const Row(
                                mainAxisSize: MainAxisSize.min,
                                mainAxisAlignment: MainAxisAlignment.center,
                                children: [
                                  Text(
                                    'فتح',
                                    style: TextStyle(
                                      fontWeight: FontWeight.bold,
                                      fontSize: 15,
                                      color: Colors.white,
                                    ),
                                  ),
                                  SizedBox(width: 6),
                                  Icon(
                                    Icons.chevron_left_rounded,
                                    size: 19,
                                    color: Colors.white,
                                  ),
                                ],
                              ),
                            ),
                          ),
                        ),
                      ),
                    ),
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

class _AudioRecitersHubCard extends StatelessWidget {
  const _AudioRecitersHubCard({
    required this.recitersCount,
    required this.downloadedAyahsText,
    required this.reciterSurahsText,
    required this.storageText,
    required this.onOpenClick,
  });

  final int recitersCount;
  final String downloadedAyahsText;
  final String reciterSurahsText;
  final String storageText;
  final VoidCallback onOpenClick;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);

    return Container(
      width: double.infinity,
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 16),
      decoration: BoxDecoration(
        color: p.pearlCardBg,
        borderRadius: BorderRadius.circular(24),
        border: Border.all(color: p.pearlCardBorder, width: 1),
        boxShadow: const [
          BoxShadow(color: Color(0x180B4A78), blurRadius: 12, offset: Offset(0, 4)),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Row(
            children: [
              Container(
                width: 48,
                height: 48,
                decoration: BoxDecoration(color: p.icyBadgeBg, shape: BoxShape.circle),
                child: Icon(Icons.graphic_eq_rounded, color: p.sapphireDeepAccent, size: 25),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'التلاوات الصوتية',
                      style: TextStyle(
                        fontWeight: FontWeight.bold,
                        fontSize: 18,
                        height: 1.28,
                        color: p.inkPrimary,
                      ),
                    ),
                    Text(
                      '(لكل قارئ)',
                      style: TextStyle(
                        fontWeight: FontWeight.bold,
                        fontSize: 15,
                        height: 1.3,
                        color: p.inkPrimary,
                      ),
                    ),
                    const SizedBox(height: 2),
                    Text(
                      '${TajweedEngine.toArabicDigits(recitersCount)} قارئاً  •  تحميل ومشاركة',
                      style: TextStyle(
                        fontWeight: FontWeight.w600,
                        fontSize: 12.5,
                        color: p.sapphireAccent,
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(width: 8),
              Container(width: 1, height: 44, color: p.pearlCardStrongBorder),
              const SizedBox(width: 10),
              Container(
                width: 50,
                height: 50,
                decoration: BoxDecoration(
                  color: p.icyBadgeBg,
                  borderRadius: BorderRadius.circular(14),
                ),
                child: Icon(Icons.headphones_rounded, color: p.sapphireDeepAccent, size: 26),
              ),
            ],
          ),
          const SizedBox(height: 12),
          Text(
            'اختر قارئك المفضل وحمّل السور منفردة أو المصحف الصوتي كاملاً للاستماع والمشاركة في أي وقت دون إنترنت.',
            style: TextStyle(
              fontSize: 12.5,
              height: 1.5,
              color: p.inkBody,
            ),
          ),
          const SizedBox(height: 12),
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: [
              _HubInlineStatPill(
                text: downloadedAyahsText,
                icon: Icons.person_outline_rounded,
                bgColor: p.icyInsetBg,
                borderColor: p.pearlCardStrongBorder,
                textColor: p.inkPrimary,
                iconTint: p.sapphireDeepAccent,
                hasShadow: false,
              ),
              _HubInlineStatPill(
                text: reciterSurahsText,
                icon: Icons.menu_book_rounded,
                bgColor: p.icyInsetBg,
                borderColor: p.pearlCardStrongBorder,
                textColor: p.inkPrimary,
                iconTint: p.sapphireDeepAccent,
                hasShadow: false,
              ),
              _HubInlineStatPill(
                text: storageText,
                icon: Icons.download_rounded,
                bgColor: p.icyInsetBg,
                borderColor: p.pearlCardStrongBorder,
                textColor: p.inkPrimary,
                iconTint: p.sapphireDeepAccent,
                hasShadow: false,
              ),
            ],
          ),
          const SizedBox(height: 12),
          Align(
            alignment: AlignmentDirectional.centerEnd,
            child: ClipRRect(
              borderRadius: BorderRadius.circular(24),
              child: Material(
                color: Colors.transparent,
                elevation: 2,
                borderRadius: BorderRadius.circular(24),
                child: Ink(
                  decoration: BoxDecoration(
                    gradient: LinearGradient(
                      colors: p.skyPillGradient,
                    ),
                    borderRadius: BorderRadius.circular(24),
                    border: Border.all(color: p.skyPillBorder),
                  ),
                  child: InkWell(
                    onTap: onOpenClick,
                    borderRadius: BorderRadius.circular(24),
                    child: Container(
                      constraints: const BoxConstraints(minWidth: 148, minHeight: 48),
                      padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 11),
                      child: Row(
                        mainAxisSize: MainAxisSize.min,
                        mainAxisAlignment: MainAxisAlignment.center,
                        children: [
                          Text(
                            'فتح',
                            style: TextStyle(
                              fontWeight: FontWeight.bold,
                              fontSize: 15,
                              color: p.inkPrimary,
                            ),
                          ),
                          const SizedBox(width: 6),
                          Icon(Icons.chevron_left_rounded, size: 19, color: p.inkPrimary),
                        ],
                      ),
                    ),
                  ),
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _HubInlineStatPill extends StatelessWidget {
  const _HubInlineStatPill({
    required this.text,
    required this.icon,
    required this.bgColor,
    required this.borderColor,
    required this.textColor,
    required this.iconTint,
    required this.hasShadow,
  });

  final String text;
  final IconData icon;
  final Color bgColor;
  final Color borderColor;
  final Color textColor;
  final Color iconTint;
  final bool hasShadow;

  @override
  Widget build(BuildContext context) {
    return Container(
      constraints: const BoxConstraints(minHeight: 42),
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 9),
      decoration: BoxDecoration(
        color: bgColor,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: borderColor, width: 1),
        boxShadow: hasShadow
            ? const [
                BoxShadow(color: Color(0x140B4A78), blurRadius: 4, offset: Offset(0, 2)),
              ]
            : null,
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Icon(icon, size: 16, color: iconTint),
          const SizedBox(width: 6),
          Flexible(
            child: Text(
              text,
              softWrap: true,
              textAlign: TextAlign.center,
              style: TextStyle(
                fontWeight: FontWeight.bold,
                fontSize: 12,
                height: 1.25,
                color: textColor,
              ),
            ),
          ),
        ],
      ),
    );
  }
}
