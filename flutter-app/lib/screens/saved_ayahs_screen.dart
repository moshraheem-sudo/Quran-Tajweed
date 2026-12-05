import 'package:flutter/material.dart';
import '../data/quran_repository.dart';
import '../engine/tajweed_engine.dart';
import '../fonts/qcf_font_manager.dart';
import '../theme/mushaf_theme.dart';
import '../widgets/mushaf_exact_ayah_view.dart';
import '../widgets/sky_sanctuary_chrome.dart';

class SavedAyahsScreen extends StatefulWidget {
  const SavedAyahsScreen({
    super.key,
    required this.initialTab,
    required this.repository,
    required this.onNavigateToAyah,
    this.qcfFontManager,
  });

  final int initialTab;
  final QuranRepository repository;
  final void Function(int page, int surah, int ayah) onNavigateToAyah;
  final QcfFontManager? qcfFontManager;

  @override
  State<SavedAyahsScreen> createState() => _SavedAyahsScreenState();
}

class _SavedAyahsScreenState extends State<SavedAyahsScreen> {
  late int _selectedTab;

  static const _tabs = [
    SkySegmentedTabSpec(
        title: 'العلامات المرجعية', icon: Icons.bookmark_rounded),
    SkySegmentedTabSpec(title: 'الآيات المفضلة', icon: Icons.favorite_rounded),
    SkySegmentedTabSpec(title: 'آخر قراءة', icon: Icons.history_rounded),
  ];

  @override
  void initState() {
    super.initState();
    _selectedTab = widget.initialTab.clamp(0, _tabs.length - 1);
  }

  @override
  Widget build(BuildContext context) {
    final bottomPad = MediaQuery.of(context).padding.bottom;
    return ListenableBuilder(
      listenable: widget.repository,
      builder: (context, _) {
        final p = SkySanctuaryPalette.of(context);
        final s = widget.repository.settings;
        final headerTitle = switch (_selectedTab) {
          0 => 'العلامات المرجعية',
          1 => 'الآيات المفضلة',
          _ => 'آخر موضع للقراءة',
        };

        return Directionality(
          textDirection: TextDirection.rtl,
          child: Scaffold(
            backgroundColor: p.pageContainerBg,
            body: SkySanctuaryPageScaffoldBox(
              child: Column(
                children: [
                  SkySanctuarySectionHeader(
                    title: headerTitle,
                    subtitle: 'العلامات المرجعية • الآيات المفضلة • آخر قراءة',
                    onBack: () => Navigator.of(context).maybePop(),
                  ),
                  const SizedBox(height: 10),

                  // Overview Strip
                  SkySapphireHeroCard(
                    borderRadius: 22,
                    child: Padding(
                      padding: const EdgeInsets.all(12),
                      child: SizedBox(
                        width: double.infinity,
                        child: Wrap(
                          alignment: WrapAlignment.center,
                          runAlignment: WrapAlignment.center,
                          spacing: 8,
                          runSpacing: 8,
                          children: [
                            SkyHeroStatPill(
                              text:
                                  '${TajweedEngine.toArabicDigits(widget.repository.bookmarks.length)} علامة',
                              icon: Icons.bookmark_rounded,
                            ),
                            SkyHeroStatPill(
                              text:
                                  '${TajweedEngine.toArabicDigits(widget.repository.favorites.length)} مفضلة',
                              icon: Icons.favorite_rounded,
                            ),
                            SkyHeroStatPill(
                              text:
                                  'ص ${TajweedEngine.toArabicDigits(s.lastReadPage)}',
                              icon: Icons.history_rounded,
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(height: 10),

                  SkySegmentedTabBar(
                    tabs: _tabs,
                    selectedIndex: _selectedTab,
                    onSelect: (index) => setState(() => _selectedTab = index),
                  ),
                  const SizedBox(height: 10),

                  Expanded(
                    child: switch (_selectedTab) {
                      0 => _buildBookmarksList(context, p, bottomPad),
                      1 => _buildFavoritesList(context, p, bottomPad),
                      _ => _buildLastReadTab(context, p, bottomPad),
                    },
                  ),
                ],
              ),
            ),
          ),
        );
      },
    );
  }

  Widget _buildBookmarksList(
      BuildContext context, SkySanctuaryPalette p, double bottomPad) {
    final bms = widget.repository.bookmarks;
    if (bms.isEmpty) {
      return _buildEmptyPlaceholder(
        p: p,
        icon: Icons.bookmark_rounded,
        accentColor: p.emeraldSuccess,
        title: 'لا توجد علامات مرجعية محفوظة',
        subtitle:
            'اضغط على أي آية أثناء القراءة واختر «علامة مرجعية» لتمييز موضع الحفظ والرجوع إليه بسهولة.',
      );
    }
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
    final bookmarkAccent = p.emeraldSuccess;

    return ListView.builder(
      padding: EdgeInsets.only(top: 2, bottom: bottomPad + 22),
      itemCount: bms.length + 1,
      itemBuilder: (context, index) {
        if (index == 0) {
          return Padding(
            padding: const EdgeInsets.only(bottom: 10),
            child: SkySectionLabelRow(
              title: 'العلامات المرجعية المحفوظة',
              badgeText: '${TajweedEngine.toArabicDigits(bms.length)} علامة',
            ),
          );
        }
        final bm = bms[index - 1];
        final ayah = widget.repository.getAyah(bm.surah, bm.ayah);
        return Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(
                maxWidth: SkySanctuaryTokens.maxContentWidth),
            child: Padding(
              padding: const EdgeInsets.fromLTRB(16, 0, 16, 12),
              child: Material(
                color: p.pearlCardBg,
                borderRadius: BorderRadius.circular(20),
                elevation: 2,
                shadowColor: const Color(0x1A0E3B63),
                child: InkWell(
                  onTap: () =>
                      widget.onNavigateToAyah(bm.page, bm.surah, bm.ayah),
                  borderRadius: BorderRadius.circular(20),
                  child: Container(
                    padding: const EdgeInsets.all(14),
                    decoration: BoxDecoration(
                      borderRadius: BorderRadius.circular(20),
                      border: Border.all(
                        color: bookmarkAccent.withValues(alpha: 0.50),
                        width: 1.2,
                      ),
                    ),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: [
                        Row(
                          children: [
                            Container(
                              width: 40,
                              height: 40,
                              decoration: BoxDecoration(
                                color: bookmarkAccent.withValues(alpha: 0.16),
                                borderRadius: BorderRadius.circular(12),
                              ),
                              alignment: Alignment.center,
                              child: Icon(
                                Icons.bookmark_rounded,
                                color: bookmarkAccent,
                                size: 20,
                              ),
                            ),
                            const SizedBox(width: 12),
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(
                                    bm.label,
                                    style: TextStyle(
                                      fontFamily: 'Cairo',
                                      fontWeight: FontWeight.bold,
                                      fontSize: 14,
                                      color: p.inkPrimary,
                                    ),
                                  ),
                                  Text(
                                    'صفحة ${TajweedEngine.toArabicDigits(bm.page)} • آية ${TajweedEngine.toArabicDigits(bm.ayah)} • مميزة باللون الزمردي',
                                    style: TextStyle(
                                      fontFamily: 'Cairo',
                                      color: bookmarkAccent,
                                      fontSize: 11.5,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                            IconButton(
                              onPressed: () =>
                                  widget.repository.deleteBookmark(bm.id),
                              icon: Icon(
                                Icons.delete_outline_rounded,
                                size: 20,
                                color: p.dangerRed,
                              ),
                            ),
                          ],
                        ),
                        const SizedBox(height: 10),
                        MushafExactAyahView(
                          surahNumber: bm.surah,
                          ayahNumber: bm.ayah,
                          startPage: bm.page,
                          fallbackText: ayah?.uthmaniText ?? bm.label,
                          repository: widget.repository,
                          qcfFontManager: widget.qcfFontManager,
                          renderConfig: renderConfig,
                          palette: palette,
                          fallbackMedallionTint: bookmarkAccent,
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
    );
  }

  Widget _buildFavoritesList(
      BuildContext context, SkySanctuaryPalette p, double bottomPad) {
    final favs = widget.repository.favorites;
    final favAccent = p.goldTextAccent;
    if (favs.isEmpty) {
      return _buildEmptyPlaceholder(
        p: p,
        icon: Icons.favorite_rounded,
        accentColor: favAccent,
        title: 'لا توجد آيات مفضلة بعد',
        subtitle: 'اضغط على أي آية أثناء القراءة واختر «المفضلة» لإضافتها هنا.',
      );
    }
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

    return ListView.builder(
      padding: EdgeInsets.only(top: 2, bottom: bottomPad + 22),
      itemCount: favs.length + 1,
      itemBuilder: (context, index) {
        if (index == 0) {
          return Padding(
            padding: const EdgeInsets.only(bottom: 10),
            child: SkySectionLabelRow(
              title: 'الآيات المفضلة المحفوظة',
              badgeText: '${TajweedEngine.toArabicDigits(favs.length)} آية',
            ),
          );
        }
        final fav = favs[index - 1];
        final liveAyah = widget.repository.getAyah(fav.surah, fav.ayah);
        final fullText = (liveAyah?.uthmaniText.isNotEmpty == true)
            ? liveAyah!.uthmaniText
            : fav.excerpt;

        return Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(
                maxWidth: SkySanctuaryTokens.maxContentWidth),
            child: Padding(
              padding: const EdgeInsets.fromLTRB(16, 0, 16, 12),
              child: Material(
                color: p.pearlCardBg,
                borderRadius: BorderRadius.circular(20),
                elevation: 2,
                shadowColor: const Color(0x1A0E3B63),
                child: InkWell(
                  onTap: () =>
                      widget.onNavigateToAyah(fav.page, fav.surah, fav.ayah),
                  borderRadius: BorderRadius.circular(20),
                  child: Container(
                    padding: const EdgeInsets.all(14),
                    decoration: BoxDecoration(
                      borderRadius: BorderRadius.circular(20),
                      border: Border.all(
                        color: p.goldOrnament.withValues(alpha: 0.65),
                        width: 1.2,
                      ),
                    ),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: [
                        Row(
                          children: [
                            Container(
                              width: 40,
                              height: 40,
                              decoration: BoxDecoration(
                                color: p.goldOrnament.withValues(alpha: 0.18),
                                borderRadius: BorderRadius.circular(12),
                              ),
                              alignment: Alignment.center,
                              child: Icon(
                                Icons.favorite_rounded,
                                color: favAccent,
                                size: 20,
                              ),
                            ),
                            const SizedBox(width: 12),
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(
                                    '${fav.surahName} • آية ${TajweedEngine.toArabicDigits(fav.ayah)}',
                                    style: TextStyle(
                                      fontFamily: 'Cairo',
                                      fontWeight: FontWeight.bold,
                                      fontSize: 14,
                                      color: p.inkPrimary,
                                    ),
                                  ),
                                  Text(
                                    'صفحة ${TajweedEngine.toArabicDigits(fav.page)} • آية ${TajweedEngine.toArabicDigits(fav.ayah)} • مميزة باللون الذهبي',
                                    style: TextStyle(
                                      fontFamily: 'Cairo',
                                      color: favAccent,
                                      fontSize: 11.5,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                            IconButton(
                              onPressed: () {
                                final a = widget.repository
                                    .getAyah(fav.surah, fav.ayah);
                                if (a != null) {
                                  widget.repository.toggleFavoriteAyah(a);
                                }
                              },
                              icon: Icon(
                                Icons.delete_outline_rounded,
                                size: 20,
                                color: p.dangerRed,
                              ),
                            ),
                          ],
                        ),
                        const SizedBox(height: 10),
                        MushafExactAyahView(
                          surahNumber: fav.surah,
                          ayahNumber: fav.ayah,
                          startPage: fav.page,
                          fallbackText: fullText,
                          repository: widget.repository,
                          qcfFontManager: widget.qcfFontManager,
                          renderConfig: renderConfig,
                          palette: palette,
                          fallbackMedallionTint: favAccent,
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
    );
  }

  Widget _buildLastReadTab(
      BuildContext context, SkySanctuaryPalette p, double bottomPad) {
    final s = widget.repository.settings;
    final surah = widget.repository.getSurah(s.lastReadSurah);
    return ListView(
      padding: EdgeInsets.only(top: 8, bottom: bottomPad + 24),
      children: [
        SkySapphireHeroCard(
          child: Padding(
            padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 20),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            'آخر موضع للتلاوة',
                            style: TextStyle(
                              fontFamily: 'Cairo',
                              fontWeight: FontWeight.bold,
                              fontSize: 12.5,
                              color: p.goldHighlight,
                            ),
                          ),
                          const SizedBox(height: 4),
                          Text(
                            surah?.name ?? 'سُورَةُ ٱلْفَاتِحَةِ',
                            style: const TextStyle(
                              fontFamily: 'Amiri',
                              fontSize: 28,
                              fontWeight: FontWeight.bold,
                              color: Colors.white,
                            ),
                          ),
                          const SizedBox(height: 4),
                          Text(
                            'صفحة ${TajweedEngine.toArabicDigits(s.lastReadPage)} • آية ${TajweedEngine.toArabicDigits(s.lastReadAyah)}',
                            style: TextStyle(
                              fontFamily: 'Cairo',
                              fontSize: 13.5,
                              fontWeight: FontWeight.w600,
                              color: Colors.white.withValues(alpha: 0.92),
                            ),
                          ),
                        ],
                      ),
                    ),
                    const SizedBox(width: 8),
                    Image.asset(
                      'assets/images/quran_rehal.png',
                      width: 108,
                      height: 92,
                      fit: BoxFit.contain,
                    ),
                  ],
                ),
                const SizedBox(height: 14),
                Material(
                  color: Colors.transparent,
                  borderRadius: BorderRadius.circular(22),
                  child: InkWell(
                    onTap: () => widget.onNavigateToAyah(
                      s.lastReadPage,
                      s.lastReadSurah,
                      s.lastReadAyah,
                    ),
                    borderRadius: BorderRadius.circular(22),
                    child: Container(
                      width: double.infinity,
                      constraints: const BoxConstraints(minHeight: 48),
                      padding: const EdgeInsets.symmetric(
                          horizontal: 18, vertical: 12),
                      decoration: BoxDecoration(
                        gradient: LinearGradient(
                          colors: p.heroCtaGradient,
                        ),
                        borderRadius: BorderRadius.circular(22),
                        border: Border.all(color: p.heroCtaBorder),
                      ),
                      child: Row(
                        mainAxisAlignment: MainAxisAlignment.center,
                        children: [
                          Icon(
                            Icons.play_arrow_rounded,
                            color: p.heroPillIconTint,
                            size: 20,
                          ),
                          const SizedBox(width: 6),
                          Text(
                            'متابعة القراءة الآن',
                            style: TextStyle(
                              fontFamily: 'Cairo',
                              fontWeight: FontWeight.bold,
                              fontSize: 14.5,
                              color: p.heroPillText,
                            ),
                          ),
                          const SizedBox(width: 6),
                          Icon(
                            Icons.chevron_left_rounded,
                            color: p.heroPillIconTint,
                            size: 19,
                          ),
                        ],
                      ),
                    ),
                  ),
                ),
              ],
            ),
          ),
        ),
      ],
    );
  }

  Widget _buildEmptyPlaceholder({
    required SkySanctuaryPalette p,
    required IconData icon,
    required Color accentColor,
    required String title,
    required String subtitle,
  }) {
    return Align(
      alignment: Alignment.topCenter,
      child: ConstrainedBox(
        constraints:
            const BoxConstraints(maxWidth: SkySanctuaryTokens.maxContentWidth),
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: Container(
            width: double.infinity,
            padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 34),
            decoration: BoxDecoration(
              color: p.pearlCardBg,
              borderRadius: BorderRadius.circular(22),
              border: Border.all(color: p.pearlCardBorder),
              boxShadow: const [
                BoxShadow(
                  color: Color(0x160E3B63),
                  blurRadius: 8,
                  offset: Offset(0, 3),
                ),
              ],
            ),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                Container(
                  width: 62,
                  height: 62,
                  decoration: BoxDecoration(
                    color: accentColor.withValues(alpha: 0.14),
                    shape: BoxShape.circle,
                  ),
                  alignment: Alignment.center,
                  child: Icon(icon, color: accentColor, size: 32),
                ),
                const SizedBox(height: 12),
                Text(
                  title,
                  textAlign: TextAlign.center,
                  style: TextStyle(
                    fontFamily: 'Cairo',
                    fontSize: 16,
                    fontWeight: FontWeight.bold,
                    color: p.inkPrimary,
                  ),
                ),
                const SizedBox(height: 6),
                Text(
                  subtitle,
                  textAlign: TextAlign.center,
                  style: TextStyle(
                    fontFamily: 'Cairo',
                    fontSize: 12.5,
                    height: 1.55,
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
