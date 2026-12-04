import 'package:flutter/material.dart';
import '../data/quran_repository.dart';
import '../engine/tajweed_engine.dart';
import '../theme/mushaf_theme.dart';
import '../widgets/sky_sanctuary_chrome.dart';

class IndexScreen extends StatefulWidget {
  const IndexScreen({
    super.key,
    required this.initialTab,
    required this.repository,
    required this.onNavigateToPage,
    this.onNavigateToAyah,
  });

  final int initialTab;
  final QuranRepository repository;
  final ValueChanged<int> onNavigateToPage;
  final void Function(int page, int surah, int ayah)? onNavigateToAyah;

  @override
  State<IndexScreen> createState() => _IndexScreenState();
}

class _IndexScreenState extends State<IndexScreen> {
  late int _selectedTab;
  final _surahSearchController = TextEditingController();
  final _pageInputController = TextEditingController();
  String _surahQuery = '';

  static const _tabs = [
    SkySegmentedTabSpec(title: 'السور', icon: Icons.format_list_numbered_rounded),
    SkySegmentedTabSpec(title: 'الأجزاء', icon: Icons.view_module_rounded),
    SkySegmentedTabSpec(title: 'الأحزاب', icon: Icons.menu_book_rounded),
    SkySegmentedTabSpec(title: 'الصفحات', icon: Icons.grid_view_rounded),
  ];

  @override
  void initState() {
    super.initState();
    _selectedTab = widget.initialTab.clamp(0, _tabs.length - 1);
  }

  @override
  void dispose() {
    _surahSearchController.dispose();
    _pageInputController.dispose();
    super.dispose();
  }

  void _openAyah(int page, int surah, int ayah) {
    final handler = widget.onNavigateToAyah;
    if (handler != null) {
      handler(page, surah, ayah);
    } else {
      widget.onNavigateToPage(page);
    }
  }

  void _openPageHighlightingFirstAyah(int page) {
    final fixed = widget.repository.getFixedPage(page);
    int? targetSurah;
    int? targetAyah;
    for (final line in fixed.lines) {
      for (final word in line.words) {
        if (word.surahNumber > 0 && word.ayahNumber > 0) {
          targetSurah = word.surahNumber;
          targetAyah = word.ayahNumber;
          break;
        }
      }
      if (targetSurah != null) break;
    }
    if (targetSurah == null || targetAyah == null) {
      final pageData = widget.repository.getPage(page);
      if (pageData.allAyahs.isNotEmpty) {
        targetSurah = pageData.allAyahs.first.surahNumber;
        targetAyah = pageData.allAyahs.first.ayahNumber;
      }
    }
    if (targetSurah != null && targetAyah != null) {
      _openAyah(page, targetSurah, targetAyah);
    } else {
      widget.onNavigateToPage(page);
    }
  }

  Widget _buildHeaderAndTabsSliver() {
    return SliverToBoxAdapter(
      child: Column(
        children: [
          SkySanctuarySectionHeader(
            title: 'فهرس المصحف الشريف',
            subtitle: '١١٤ سورة • ٣٠ جزءاً • ٦٠ حزباً • ٦٠٤ صفحة',
            onBack: () => Navigator.of(context).maybePop(),
          ),
          const SizedBox(height: 10),
          SkySegmentedTabBar(
            tabs: _tabs,
            selectedIndex: _selectedTab,
            onSelect: (index) => setState(() => _selectedTab = index),
          ),
          const SizedBox(height: 10),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final bottomPad = MediaQuery.of(context).padding.bottom;
    return ListenableBuilder(
      listenable: widget.repository,
      builder: (context, _) {
        final p = SkySanctuaryPalette.of(context);
        return Directionality(
          textDirection: TextDirection.rtl,
          child: Scaffold(
            backgroundColor: p.pageContainerBg,
            body: SkySanctuaryPageScaffoldBox(
              child: switch (_selectedTab) {
                0 => _buildSurahList(p, bottomPad),
                1 => _buildJuzList(p, bottomPad),
                2 => _buildHizbList(p, bottomPad),
                _ => _buildPagesGrid(p, bottomPad),
              },
            ),
          ),
        );
      },
    );
  }

  Widget _buildSurahList(SkySanctuaryPalette p, double bottomPad) {
    final q = _surahQuery.trim();
    final surahs = q.isEmpty
        ? widget.repository.surahs
        : widget.repository.surahs.where((s) {
            final normQ = ArabicNormalizer.normalizeForSearch(q);
            final numQ = int.tryParse(ArabicNormalizer.toWesternDigits(q));
            return (numQ != null && s.number == numQ) ||
                ArabicNormalizer.normalizeForSearch(s.name).contains(normQ) ||
                s.englishName.toLowerCase().contains(q.toLowerCase());
          }).toList();

    return CustomScrollView(
      slivers: [
        _buildHeaderAndTabsSliver(),
        SliverToBoxAdapter(
          child: Padding(
            padding: const EdgeInsets.only(bottom: 10),
            child: SkyPearlSearchField(
              controller: _surahSearchController,
              hintText: 'ابحث باسم السورة أو رقمها...',
              onChanged: (val) => setState(() => _surahQuery = val),
            ),
          ),
        ),
        SliverToBoxAdapter(
          child: Padding(
            padding: const EdgeInsets.only(bottom: 10),
            child: SkySectionLabelRow(
              title: 'فهرس سور القرآن الكريم',
              badgeText: '${TajweedEngine.toArabicDigits(surahs.length)} سورة',
            ),
          ),
        ),
        SliverList.builder(
          itemCount: surahs.length,
          itemBuilder: (context, index) {
            final s = surahs[index];
            return Center(
              child: ConstrainedBox(
                constraints: const BoxConstraints(
                    maxWidth: SkySanctuaryTokens.maxContentWidth),
                child: Padding(
                  padding: const EdgeInsets.fromLTRB(16, 0, 16, 10),
                  child: Material(
                    color: p.pearlCardBg,
                    borderRadius: BorderRadius.circular(18),
                    elevation: 2,
                    shadowColor: const Color(0x1A0E3B63),
                    child: InkWell(
                      onTap: () => _openAyah(s.startPage, s.number, 1),
                      borderRadius: BorderRadius.circular(18),
                      child: Container(
                        padding: const EdgeInsets.symmetric(
                            horizontal: 14, vertical: 12),
                        decoration: BoxDecoration(
                          borderRadius: BorderRadius.circular(18),
                          border: Border.all(color: p.pearlCardBorder),
                        ),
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
                                TajweedEngine.toArabicDigits(s.number),
                                style: TextStyle(
                                  fontFamily: 'Cairo',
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
                                    s.name,
                                    style: TextStyle(
                                      fontFamily: 'Amiri',
                                      fontSize: 20,
                                      fontWeight: FontWeight.bold,
                                      color: p.inkPrimary,
                                    ),
                                  ),
                                  Text(
                                    '${s.arabicRevelationType} • ${TajweedEngine.toArabicDigits(s.ayahCount)} آية',
                                    style: TextStyle(
                                      fontFamily: 'Cairo',
                                      fontSize: 11.5,
                                      color: p.sapphireAccent,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                            SkyGradientBadgePill(
                              text:
                                  'ص ${TajweedEngine.toArabicDigits(s.startPage)}',
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),
                ),
              ),
            );
          },
        ),
        SliverToBoxAdapter(child: SizedBox(height: bottomPad + 22)),
      ],
    );
  }

  Widget _buildJuzList(SkySanctuaryPalette p, double bottomPad) {
    final list = widget.repository.juzList;
    return CustomScrollView(
      slivers: [
        _buildHeaderAndTabsSliver(),
        SliverToBoxAdapter(
          child: Padding(
            padding: const EdgeInsets.only(bottom: 10),
            child: SkySectionLabelRow(
              title: 'أجزاء المصحف الشريف',
              badgeText: '${TajweedEngine.toArabicDigits(list.length)} جزءاً',
            ),
          ),
        ),
        SliverList.builder(
          itemCount: list.length,
          itemBuilder: (context, index) {
            final j = list[index];
            return Center(
              child: ConstrainedBox(
                constraints: const BoxConstraints(
                    maxWidth: SkySanctuaryTokens.maxContentWidth),
                child: Padding(
                  padding: const EdgeInsets.fromLTRB(16, 0, 16, 10),
                  child: Material(
                    color: p.pearlCardBg,
                    borderRadius: BorderRadius.circular(18),
                    elevation: 2,
                    shadowColor: const Color(0x1A0E3B63),
                    child: InkWell(
                      onTap: () => _openAyah(j.page, j.surah, j.ayah),
                      borderRadius: BorderRadius.circular(18),
                      child: Container(
                        padding: const EdgeInsets.symmetric(
                            horizontal: 14, vertical: 12),
                        decoration: BoxDecoration(
                          borderRadius: BorderRadius.circular(18),
                          border: Border.all(color: p.pearlCardBorder),
                        ),
                        child: Row(
                          children: [
                            Container(
                              width: 42,
                              height: 42,
                              decoration: BoxDecoration(
                                gradient: LinearGradient(
                                  colors: p.sapphireButtonGradient,
                                ),
                                borderRadius: BorderRadius.circular(12),
                              ),
                              alignment: Alignment.center,
                              child: Text(
                                TajweedEngine.toArabicDigits(j.juz),
                                style: const TextStyle(
                                  fontFamily: 'Cairo',
                                  fontWeight: FontWeight.bold,
                                  fontSize: 14,
                                  color: Colors.white,
                                ),
                              ),
                            ),
                            const SizedBox(width: 12),
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(
                                    'الجزء ${TajweedEngine.toArabicDigits(j.juz)}',
                                    style: TextStyle(
                                      fontFamily: 'Cairo',
                                      fontSize: 15.5,
                                      fontWeight: FontWeight.bold,
                                      color: p.inkPrimary,
                                    ),
                                  ),
                                  Text(
                                    'يبدأ من ${j.surahName} — آية ${TajweedEngine.toArabicDigits(j.ayah)}',
                                    style: TextStyle(
                                      fontFamily: 'Cairo',
                                      fontSize: 11.5,
                                      color: p.sapphireAccent,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                            SkyGradientBadgePill(
                              text: 'ص ${TajweedEngine.toArabicDigits(j.page)}',
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),
                ),
              ),
            );
          },
        ),
        SliverToBoxAdapter(child: SizedBox(height: bottomPad + 22)),
      ],
    );
  }

  Widget _buildHizbList(SkySanctuaryPalette p, double bottomPad) {
    final list = widget.repository.hizbList;
    return CustomScrollView(
      slivers: [
        _buildHeaderAndTabsSliver(),
        SliverToBoxAdapter(
          child: Padding(
            padding: const EdgeInsets.only(bottom: 10),
            child: SkySectionLabelRow(
              title: 'أحزاب المصحف الشريف',
              badgeText: '${TajweedEngine.toArabicDigits(list.length)} حزباً',
            ),
          ),
        ),
        SliverList.builder(
          itemCount: list.length,
          itemBuilder: (context, index) {
            final h = list[index];
            return Center(
              child: ConstrainedBox(
                constraints: const BoxConstraints(
                    maxWidth: SkySanctuaryTokens.maxContentWidth),
                child: Padding(
                  padding: const EdgeInsets.fromLTRB(16, 0, 16, 10),
                  child: Material(
                    color: p.pearlCardBg,
                    borderRadius: BorderRadius.circular(18),
                    elevation: 2,
                    shadowColor: const Color(0x1A0E3B63),
                    child: InkWell(
                      onTap: () => _openAyah(h.page, h.surah, h.ayah),
                      borderRadius: BorderRadius.circular(18),
                      child: Container(
                        padding: const EdgeInsets.symmetric(
                            horizontal: 14, vertical: 12),
                        decoration: BoxDecoration(
                          borderRadius: BorderRadius.circular(18),
                          border: Border.all(color: p.pearlCardBorder),
                        ),
                        child: Row(
                          children: [
                            Container(
                              width: 42,
                              height: 42,
                              decoration: BoxDecoration(
                                color: p.icyBadgeBg,
                                borderRadius: BorderRadius.circular(12),
                              ),
                              alignment: Alignment.center,
                              child: Text(
                                TajweedEngine.toArabicDigits(h.hizb),
                                style: TextStyle(
                                  fontFamily: 'Cairo',
                                  fontWeight: FontWeight.bold,
                                  fontSize: 14,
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
                                    'الحزب ${TajweedEngine.toArabicDigits(h.hizb)} • الجزء ${TajweedEngine.toArabicDigits(h.juz)}',
                                    style: TextStyle(
                                      fontFamily: 'Cairo',
                                      fontSize: 14.5,
                                      fontWeight: FontWeight.bold,
                                      color: p.inkPrimary,
                                    ),
                                  ),
                                  Text(
                                    '${h.surahName} • آية ${TajweedEngine.toArabicDigits(h.ayah)}',
                                    style: TextStyle(
                                      fontFamily: 'Cairo',
                                      fontSize: 11.5,
                                      color: p.sapphireAccent,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                            SkyGradientBadgePill(
                              text: 'ص ${TajweedEngine.toArabicDigits(h.page)}',
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),
                ),
              ),
            );
          },
        ),
        SliverToBoxAdapter(child: SizedBox(height: bottomPad + 22)),
      ],
    );
  }

  Widget _buildPagesGrid(SkySanctuaryPalette p, double bottomPad) {
    final screenWidth = MediaQuery.sizeOf(context).width;
    final horizontalMargin =
        screenWidth > SkySanctuaryTokens.maxContentWidth
            ? ((screenWidth - SkySanctuaryTokens.maxContentWidth) / 2) + 16
            : 16.0;

    return CustomScrollView(
      slivers: [
        _buildHeaderAndTabsSliver(),
        SliverToBoxAdapter(
          child: Center(
            child: ConstrainedBox(
              constraints: const BoxConstraints(
                  maxWidth: SkySanctuaryTokens.maxContentWidth),
              child: Padding(
                padding: const EdgeInsets.symmetric(horizontal: 16),
                child: Column(
                  children: [
                    Container(
                      padding: const EdgeInsets.symmetric(
                          horizontal: 10, vertical: 8),
                      decoration: BoxDecoration(
                        color: p.pearlCardBg,
                        borderRadius: BorderRadius.circular(20),
                        border: Border.all(color: p.pearlCardStrongBorder),
                        boxShadow: const [
                          BoxShadow(
                            color: Color(0x160E3B63),
                            blurRadius: 8,
                            offset: Offset(0, 3),
                          ),
                        ],
                      ),
                      child: Row(
                        children: [
                          Expanded(
                            child: TextField(
                              controller: _pageInputController,
                              keyboardType: TextInputType.number,
                              style: TextStyle(
                                fontFamily: 'Cairo',
                                fontSize: 14,
                                color: p.inkPrimary,
                              ),
                              decoration: InputDecoration(
                                hintText:
                                    'انتقال مباشر لرقم الصفحة (١ - ٦٠٤)',
                                hintStyle: TextStyle(
                                  fontFamily: 'Cairo',
                                  fontSize: 12.5,
                                  color: p.inkMuted,
                                ),
                                filled: true,
                                fillColor: p.icyInsetBg,
                                isDense: true,
                                border: OutlineInputBorder(
                                  borderRadius: BorderRadius.circular(16),
                                  borderSide: BorderSide(
                                    color: p.pearlCardBorder,
                                  ),
                                ),
                                enabledBorder: OutlineInputBorder(
                                  borderRadius: BorderRadius.circular(16),
                                  borderSide: BorderSide(
                                    color: p.pearlCardBorder,
                                  ),
                                ),
                                focusedBorder: OutlineInputBorder(
                                  borderRadius: BorderRadius.circular(16),
                                  borderSide: BorderSide(
                                    color: p.sapphireAccent,
                                    width: 1.4,
                                  ),
                                ),
                              ),
                            ),
                          ),
                          const SizedBox(width: 8),
                          Material(
                            color: Colors.transparent,
                            borderRadius: BorderRadius.circular(16),
                            child: InkWell(
                              onTap: () {
                                final page = int.tryParse(
                                  ArabicNormalizer.toWesternDigits(
                                      _pageInputController.text.trim()),
                                );
                                if (page != null &&
                                    page >= 1 &&
                                    page <= QuranRepository.totalPages) {
                                  _openPageHighlightingFirstAyah(page);
                                }
                              },
                              borderRadius: BorderRadius.circular(16),
                              child: Container(
                                constraints:
                                    const BoxConstraints(minHeight: 48),
                                padding: const EdgeInsets.symmetric(
                                    horizontal: 18, vertical: 12),
                                decoration: BoxDecoration(
                                  gradient: LinearGradient(
                                    colors: p.sapphireButtonGradient,
                                  ),
                                  borderRadius: BorderRadius.circular(16),
                                ),
                                alignment: Alignment.center,
                                child: const Text(
                                  'انتقال',
                                  style: TextStyle(
                                    fontFamily: 'Cairo',
                                    fontWeight: FontWeight.bold,
                                    fontSize: 13.5,
                                    color: Colors.white,
                                  ),
                                ),
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                    const SizedBox(height: 10),
                    SkySectionLabelRow(
                      title: 'صفحات المصحف الشريف',
                      badgeText:
                          '${TajweedEngine.toArabicDigits(QuranRepository.totalPages)} صفحة',
                    ),
                    const SizedBox(height: 10),
                  ],
                ),
              ),
            ),
          ),
        ),
        SliverPadding(
          padding: EdgeInsets.fromLTRB(
            horizontalMargin,
            0,
            horizontalMargin,
            bottomPad + 22,
          ),
          sliver: SliverGrid.builder(
            gridDelegate: const SliverGridDelegateWithMaxCrossAxisExtent(
              maxCrossAxisExtent: 74,
              mainAxisSpacing: 8,
              crossAxisSpacing: 8,
              childAspectRatio: 1.38,
            ),
            itemCount: QuranRepository.totalPages,
            itemBuilder: (context, idx) {
              final page = idx + 1;
              return Material(
                color: p.pearlCardBg,
                borderRadius: BorderRadius.circular(14),
                elevation: 1.5,
                shadowColor: const Color(0x160E3B63),
                child: InkWell(
                  onTap: () => _openPageHighlightingFirstAyah(page),
                  borderRadius: BorderRadius.circular(14),
                  child: Container(
                    decoration: BoxDecoration(
                      borderRadius: BorderRadius.circular(14),
                      border: Border.all(color: p.pearlCardBorder),
                    ),
                    alignment: Alignment.center,
                    child: Text(
                      TajweedEngine.toArabicDigits(page),
                      style: TextStyle(
                        fontFamily: 'Cairo',
                        fontWeight: FontWeight.bold,
                        fontSize: 14,
                        color: p.inkPrimary,
                      ),
                    ),
                  ),
                ),
              );
            },
          ),
        ),
      ],
    );
  }
}
