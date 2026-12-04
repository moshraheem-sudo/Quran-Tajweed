import 'package:flutter/material.dart';
import '../data/quran_repository.dart';
import '../engine/tajweed_engine.dart';
import '../fonts/qcf_font_manager.dart';
import '../models/quran_models.dart';
import '../theme/mushaf_theme.dart';
import '../widgets/mushaf_exact_ayah_view.dart';
import '../widgets/sky_sanctuary_chrome.dart';

class SearchScreen extends StatefulWidget {
  const SearchScreen({
    super.key,
    required this.repository,
    required this.onNavigateToPage,
    this.onNavigateToAyah,
    this.qcfFontManager,
  });

  final QuranRepository repository;
  final ValueChanged<int> onNavigateToPage;
  final void Function(int page, int surah, int ayah)? onNavigateToAyah;
  final QcfFontManager? qcfFontManager;

  @override
  State<SearchScreen> createState() => _SearchScreenState();
}

class _SearchScreenState extends State<SearchScreen> {
  final _controller = TextEditingController();
  SearchResponse _response = const SearchResponse(query: '');

  static const _quickSamples = [
    'آل عمران',
    'الحمد لله',
    'الله لا اله الا هو',
    'الرحمن',
    '50',
    'يس',
  ];

  void _onSearchChanged(String q) {
    setState(() {
      _response = widget.repository.search(q);
    });
  }

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    final query = _controller.text.trim();
    final totalResults = (_response.directPageMatch != null ? 1 : 0) +
        _response.matchingSurahs.length +
        _response.matchingAyahs.length;
    final bottomPad = MediaQuery.of(context).padding.bottom;
    final s = widget.repository.settings;
    final palette = mushafPaletteFor(s.themeMode);
    final renderConfig = TajweedRenderConfig(
      enabled: s.tajweedEnabled,
      baseTextColor: palette.textPrimary,
      ayahNumberColor: palette.ayahNumberAccent,
      customRuleColors: s.customRuleColors,
      disabledFamilies: s.disabledFamilies,
      isDarkSurface: palette.isDark,
    );

    return Directionality(
      textDirection: TextDirection.rtl,
      child: Scaffold(
        backgroundColor: p.pageContainerBg,
        body: SkySanctuaryPageScaffoldBox(
          child: ListView(
            padding: EdgeInsets.only(bottom: bottomPad + 24),
            children: [
              SkySanctuarySectionHeader(
                title: 'البحث القرآني',
                subtitle: 'فوري دون إنترنت • بالكلمات والآيات',
                onBack: () => Navigator.of(context).maybePop(),
              ),
              const SizedBox(height: 12),

              // Search Hero Banner
              SkySapphireHeroCard(
                borderRadius: 22,
                child: Padding(
                  padding:
                      const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
                  child: Row(
                    children: [
                      Container(
                        width: 44,
                        height: 44,
                        decoration: BoxDecoration(
                          color: Colors.white.withValues(alpha: 0.20),
                          shape: BoxShape.circle,
                        ),
                        alignment: Alignment.center,
                        child: Icon(
                          Icons.search_rounded,
                          color: p.goldHighlight,
                          size: 23,
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            const Text(
                              'بحث محلي شامل في القرآن الكريم',
                              style: TextStyle(
                                fontFamily: 'Cairo',
                                fontWeight: FontWeight.bold,
                                fontSize: 14.5,
                                color: Colors.white,
                              ),
                            ),
                            Text(
                              'بالتشكيل أو بدونه • بالكلمة أو اسم السورة أو رقم الصفحة (١-٦٠٤)',
                              style: TextStyle(
                                fontFamily: 'Cairo',
                                fontSize: 11.5,
                                color: Colors.white.withValues(alpha: 0.90),
                              ),
                            ),
                          ],
                        ),
                      ),
                      if (query.isNotEmpty) ...[
                        const SizedBox(width: 8),
                        Container(
                          padding: const EdgeInsets.symmetric(
                              horizontal: 10, vertical: 6),
                          decoration: BoxDecoration(
                            color: p.heroPillBg,
                            borderRadius: BorderRadius.circular(14),
                            border: Border.all(color: p.heroPillBorder),
                          ),
                          child: Text(
                            '${TajweedEngine.toArabicDigits(totalResults)} نتيجة',
                            style: TextStyle(
                              fontFamily: 'Cairo',
                              fontWeight: FontWeight.bold,
                              fontSize: 11.5,
                              color: p.heroPillText,
                            ),
                          ),
                        ),
                      ],
                    ],
                  ),
                ),
              ),
              const SizedBox(height: 12),

              // Search Input
              SkyPearlSearchField(
                controller: _controller,
                hintText: 'ابحث بكلمة، آية، اسم سورة، أو رقم صفحة (١-٦٠٤)...',
                onChanged: _onSearchChanged,
              ),
              const SizedBox(height: 14),

              if (query.isEmpty)
                Center(
                  child: ConstrainedBox(
                    constraints: const BoxConstraints(
                      maxWidth: SkySanctuaryTokens.maxContentWidth,
                    ),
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
                              color: Color(0x180E3B63),
                              blurRadius: 10,
                              offset: Offset(0, 3),
                            ),
                          ],
                        ),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Row(
                              children: [
                                Container(
                                  width: 38,
                                  height: 38,
                                  decoration: BoxDecoration(
                                    color: p.icyBadgeBg,
                                    borderRadius: BorderRadius.circular(12),
                                  ),
                                  alignment: Alignment.center,
                                  child: Icon(
                                    Icons.auto_awesome_rounded,
                                    color: p.sapphireDeepAccent,
                                    size: 20,
                                  ),
                                ),
                                const SizedBox(width: 10),
                                Expanded(
                                  child: Column(
                                    crossAxisAlignment:
                                        CrossAxisAlignment.start,
                                    children: [
                                      Text(
                                        'اقتراحات بحث سريعة',
                                        style: TextStyle(
                                          fontFamily: 'Cairo',
                                          fontWeight: FontWeight.bold,
                                          fontSize: 15,
                                          color: p.inkPrimary,
                                        ),
                                      ),
                                      Text(
                                        'اضغط على أي عبارة للتجربة الفورية دون اتصال',
                                        style: TextStyle(
                                          fontFamily: 'Cairo',
                                          fontSize: 11.5,
                                          color: p.inkSubtitle,
                                        ),
                                      ),
                                    ],
                                  ),
                                ),
                              ],
                            ),
                            const SizedBox(height: 12),
                            Wrap(
                              spacing: 8,
                              runSpacing: 8,
                              children: _quickSamples
                                  .map(
                                    (sample) => Material(
                                      color: Colors.transparent,
                                      borderRadius: BorderRadius.circular(18),
                                      child: InkWell(
                                        onTap: () {
                                          _controller.text = sample;
                                          _onSearchChanged(sample);
                                        },
                                        borderRadius: BorderRadius.circular(18),
                                        child: Container(
                                          padding: const EdgeInsets.symmetric(
                                            horizontal: 14,
                                            vertical: 9,
                                          ),
                                          decoration: BoxDecoration(
                                            gradient: LinearGradient(
                                              colors: p.skyPillGradient,
                                            ),
                                            borderRadius:
                                                BorderRadius.circular(18),
                                            border: Border.all(
                                              color: p.skyPillBorder,
                                            ),
                                          ),
                                          child: Text(
                                            sample,
                                            style: TextStyle(
                                              fontFamily: 'Cairo',
                                              fontWeight: FontWeight.bold,
                                              fontSize: 12.5,
                                              color: p.inkPrimary,
                                            ),
                                          ),
                                        ),
                                      ),
                                    ),
                                  )
                                  .toList(),
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),
                )
              else ...[
                if (_response.directPageMatch != null) ...[
                  SkySapphireHeroCard(
                    borderRadius: 20,
                    child: Material(
                      color: Colors.transparent,
                      child: InkWell(
                        onTap: () =>
                            widget.onNavigateToPage(_response.directPageMatch!),
                        child: Padding(
                          padding: const EdgeInsets.symmetric(
                              horizontal: 16, vertical: 14),
                          child: Row(
                            children: [
                              Container(
                                width: 40,
                                height: 40,
                                decoration: BoxDecoration(
                                  color: Colors.white.withValues(alpha: 0.20),
                                  shape: BoxShape.circle,
                                ),
                                alignment: Alignment.center,
                                child: Icon(
                                  Icons.menu_book_rounded,
                                  color: p.goldHighlight,
                                  size: 21,
                                ),
                              ),
                              const SizedBox(width: 12),
                              Expanded(
                                child: Text(
                                  'الانتقال مباشرة إلى صفحة ${TajweedEngine.toArabicDigits(_response.directPageMatch!)}',
                                  style: const TextStyle(
                                    fontFamily: 'Cairo',
                                    fontWeight: FontWeight.bold,
                                    fontSize: 14.5,
                                    color: Colors.white,
                                  ),
                                ),
                              ),
                              const Icon(
                                Icons.chevron_left_rounded,
                                color: Colors.white,
                                size: 22,
                              ),
                            ],
                          ),
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(height: 12),
                ],
                if (_response.matchingSurahs.isNotEmpty) ...[
                  SkySectionLabelRow(
                    title: 'السور المطابقة',
                    badgeText:
                        '${TajweedEngine.toArabicDigits(_response.matchingSurahs.length)} سورة',
                  ),
                  const SizedBox(height: 8),
                  ..._response.matchingSurahs.map(
                    (surah) => Center(
                      child: ConstrainedBox(
                        constraints: const BoxConstraints(
                          maxWidth: SkySanctuaryTokens.maxContentWidth,
                        ),
                        child: Padding(
                          padding: const EdgeInsets.fromLTRB(16, 0, 16, 10),
                          child: Material(
                            color: p.pearlCardBg,
                            borderRadius: BorderRadius.circular(18),
                            elevation: 2,
                            shadowColor: const Color(0x1A0E3B63),
                            child: InkWell(
                              onTap: () =>
                                  widget.onNavigateToPage(surah.startPage),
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
                                        TajweedEngine.toArabicDigits(
                                            surah.number),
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
                                        crossAxisAlignment:
                                            CrossAxisAlignment.start,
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
                                            '${surah.arabicRevelationType} • ${TajweedEngine.toArabicDigits(surah.ayahCount)} آية',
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
                                          'ص ${TajweedEngine.toArabicDigits(surah.startPage)}',
                                    ),
                                  ],
                                ),
                              ),
                            ),
                          ),
                        ),
                      ),
                    ),
                  ),
                ],
                if (_response.matchingAyahs.isNotEmpty) ...[
                  SkySectionLabelRow(
                    title: 'الآيات المطابقة',
                    badgeText:
                        '${TajweedEngine.toArabicDigits(_response.matchingAyahs.length)} آية',
                  ),
                  const SizedBox(height: 8),
                  ..._response.matchingAyahs.map(
                    (res) => Center(
                      child: ConstrainedBox(
                        constraints: const BoxConstraints(
                          maxWidth: SkySanctuaryTokens.maxContentWidth,
                        ),
                        child: Padding(
                          padding: const EdgeInsets.fromLTRB(16, 0, 16, 10),
                          child: Material(
                            color: p.pearlCardBg,
                            borderRadius: BorderRadius.circular(18),
                            elevation: 2,
                            shadowColor: const Color(0x1A0E3B63),
                            child: InkWell(
                              onTap: () {
                                if (widget.onNavigateToAyah != null) {
                                  widget.onNavigateToAyah!(
                                    res.ayah.page,
                                    res.ayah.surahNumber,
                                    res.ayah.ayahNumber,
                                  );
                                } else {
                                  widget.onNavigateToPage(res.ayah.page);
                                }
                              },
                              borderRadius: BorderRadius.circular(18),
                              child: Container(
                                padding: const EdgeInsets.all(14),
                                decoration: BoxDecoration(
                                  borderRadius: BorderRadius.circular(18),
                                  border: Border.all(color: p.pearlCardBorder),
                                ),
                                child: Column(
                                  crossAxisAlignment:
                                      CrossAxisAlignment.stretch,
                                  children: [
                                    Row(
                                      mainAxisAlignment:
                                          MainAxisAlignment.spaceBetween,
                                      children: [
                                        Flexible(
                                          child: Text(
                                            '${res.surah.name} • آية ${TajweedEngine.toArabicDigits(res.ayah.ayahNumber)}',
                                            style: TextStyle(
                                              fontFamily: 'Cairo',
                                              fontSize: 12.5,
                                              fontWeight: FontWeight.bold,
                                              color: p.sapphireDeepAccent,
                                            ),
                                          ),
                                        ),
                                        SkyGradientBadgePill(
                                          text:
                                              'ص ${TajweedEngine.toArabicDigits(res.ayah.page)}',
                                        ),
                                      ],
                                    ),
                                    const SizedBox(height: 8),
                                    MushafExactAyahView(
                                      surahNumber: res.ayah.surahNumber,
                                      ayahNumber: res.ayah.ayahNumber,
                                      startPage: res.ayah.page,
                                      fallbackText: res.ayah.uthmaniText,
                                      repository: widget.repository,
                                      qcfFontManager: widget.qcfFontManager,
                                      renderConfig: renderConfig,
                                      palette: palette,
                                      fallbackMedallionTint: p.sapphireAccent,
                                    ),
                                  ],
                                ),
                              ),
                            ),
                          ),
                        ),
                      ),
                    ),
                  ),
                ],
                if (totalResults == 0)
                  Center(
                    child: ConstrainedBox(
                      constraints: const BoxConstraints(
                        maxWidth: SkySanctuaryTokens.maxContentWidth,
                      ),
                      child: Padding(
                        padding: const EdgeInsets.symmetric(
                            horizontal: 16, vertical: 8),
                        child: Container(
                          width: double.infinity,
                          padding: const EdgeInsets.symmetric(
                              horizontal: 24, vertical: 30),
                          decoration: BoxDecoration(
                            color: p.pearlCardBg,
                            borderRadius: BorderRadius.circular(22),
                            border: Border.all(color: p.pearlCardBorder),
                          ),
                          child: Column(
                            children: [
                              Container(
                                width: 56,
                                height: 56,
                                decoration: BoxDecoration(
                                  color: p.icyBadgeBg,
                                  shape: BoxShape.circle,
                                ),
                                alignment: Alignment.center,
                                child: Icon(
                                  Icons.search_rounded,
                                  color: p.goldOrnament,
                                  size: 30,
                                ),
                              ),
                              const SizedBox(height: 10),
                              Text(
                                'لم يتم العثور على نتائج مطابقة',
                                style: TextStyle(
                                  fontFamily: 'Cairo',
                                  fontWeight: FontWeight.bold,
                                  fontSize: 16,
                                  color: p.inkPrimary,
                                ),
                              ),
                              const SizedBox(height: 4),
                              Text(
                                'جرب البحث بكلمة قرآنية أخرى أو اسم سورة أو رقم صفحة.',
                                textAlign: TextAlign.center,
                                style: TextStyle(
                                  fontFamily: 'Cairo',
                                  fontSize: 12.5,
                                  color: p.inkSubtitle,
                                ),
                              ),
                            ],
                          ),
                        ),
                      ),
                    ),
                  ),
              ],
            ],
          ),
        ),
      ),
    );
  }
}
