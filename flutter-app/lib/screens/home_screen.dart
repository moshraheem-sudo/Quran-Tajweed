import 'package:flutter/material.dart';
import '../data/quran_repository.dart';
import '../engine/tajweed_engine.dart';
import '../theme/mushaf_theme.dart';
import '../widgets/downloads_hub_artwork.dart';
import '../widgets/sky_sanctuary_chrome.dart' show applyOptionalColorFilter;

/// Theme-reactive Home Screen (1:1 visual & functional mirror of Android HomeScreen.kt)
/// supporting all 5 themes: Traditional Mushaf, Day Light, Emerald Dark, Night Dark, and Sepia Paper.
class HomeScreen extends StatelessWidget {
  const HomeScreen({
    super.key,
    required this.repository,
    required this.onContinueReading,
    this.onListenFromLastRead,
    required this.onOpenTajweedMushaf,
    required this.onOpenFullMushaf,
    required this.onOpenClassicMushaf,
    required this.onOpenReciters,
    required this.onOpenKhatma,
    required this.onOpenIndexTab,
    required this.onOpenSavedTab,
    required this.onOpenSearch,
    required this.onOpenLearnTajweed,
    required this.onOpenDownloads,
    required this.onOpenSettings,
  });

  final QuranRepository repository;
  final ValueChanged<int> onContinueReading;
  final VoidCallback? onListenFromLastRead;
  final VoidCallback onOpenTajweedMushaf;
  final VoidCallback onOpenFullMushaf;
  final VoidCallback onOpenClassicMushaf;
  final VoidCallback onOpenReciters;
  final VoidCallback onOpenKhatma;
  final ValueChanged<int> onOpenIndexTab;
  final ValueChanged<int> onOpenSavedTab;
  final VoidCallback onOpenSearch;
  final VoidCallback onOpenLearnTajweed;
  final VoidCallback onOpenDownloads;
  final VoidCallback onOpenSettings;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: repository,
      builder: (context, _) {
        final settings = repository.settings;
        final mode = settings.themeMode;
        final p = SkySanctuaryPalette.of(context);
        final lastSurah = repository.getSurah(settings.lastReadSurah);
        final lastTargetAyah = repository.getAyah(
          settings.lastReadSurah,
          settings.lastReadAyah,
        );
        final displayLastPage = lastTargetAyah?.page ?? settings.lastReadPage;
        final recitersCount =
            repository.reciters.isEmpty ? 15 : repository.reciters.length;
        final completedKhatmaCount = repository.completedKhatmaJuzCount;
        final mediaPadding = MediaQuery.of(context).padding;

        return Directionality(
          textDirection: TextDirection.rtl,
          child: Scaffold(
            backgroundColor: p.pageContainerBg,
            body: Container(
              decoration: BoxDecoration(
                gradient: LinearGradient(
                  begin: Alignment.topCenter,
                  end: Alignment.bottomCenter,
                  colors: p.pageGradientColors,
                ),
              ),
              child: Stack(
                children: [
                  // 1) Top Mosque Dome & Sky Header local asset (color-harmonized + feathered)
                  Positioned(
                    top: 0,
                    left: 0,
                    right: 0,
                    height: 246 + mediaPadding.top * 0.4,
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
                        Align(
                          alignment: Alignment.bottomCenter,
                          child: Container(
                            height: 52,
                            decoration: BoxDecoration(
                              gradient: LinearGradient(
                                begin: Alignment.topCenter,
                                end: Alignment.bottomCenter,
                                colors: [
                                  Colors.transparent,
                                  p.headerBottomFade,
                                ],
                              ),
                            ),
                          ),
                        ),
                      ],
                    ),
                  ),

                  // 2) Bottom Geometric Corner Lattice local asset (feathered + color-harmonized)
                  Positioned(
                    left: 0,
                    right: 0,
                    bottom: 0,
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

                  // Status bar scrim pinned on top
                  Positioned(
                    top: 0,
                    left: 0,
                    right: 0,
                    height: mediaPadding.top + 14,
                    child: IgnorePointer(
                      child: DecoratedBox(
                        decoration: BoxDecoration(
                          gradient: LinearGradient(
                            begin: Alignment.topCenter,
                            end: Alignment.bottomCenter,
                            stops: const [0.0, 0.68, 1.0],
                            colors: [
                              p.pageGradientColors.first.withValues(alpha: 0.90),
                              p.pageGradientColors.first.withValues(alpha: 0.72),
                              Colors.transparent,
                            ],
                          ),
                        ),
                      ),
                    ),
                  ),

                  // 3) Interactive Scrollable Home Content
                  Center(
                    child: ConstrainedBox(
                      constraints: const BoxConstraints(maxWidth: 680),
                      child: ListView(
                        padding: EdgeInsets.fromLTRB(
                          16,
                          mediaPadding.top + 12,
                          16,
                          mediaPadding.bottom + 22,
                        ),
                        children: [
                          // Top Brand Header over Sky & Mosque Dome
                          _HomeTopBrandHeader(
                            palette: p,
                            onOpenSearch: onOpenSearch,
                            onOpenSettings: onOpenSettings,
                          ),
                          const SizedBox(height: 56),

                          // Continue Reading Hero Card
                          _ContinueReadingHeroCard(
                            lastPage: displayLastPage,
                            lastAyah: settings.lastReadAyah,
                            surahName:
                                lastSurah?.name ?? 'سُورَةُ ٱلْفَاتِحَةِ',
                            palette: p,
                            onContinue: () =>
                                onContinueReading(displayLastPage),
                            onListen: onListenFromLastRead,
                          ),
                          const SizedBox(height: 12),

                          // Primary 2-Card Row: Tajweed Mushaf & Full Mushaf
                          IntrinsicHeight(
                            child: Row(
                              crossAxisAlignment: CrossAxisAlignment.stretch,
                              children: [
                                Expanded(
                                  child: _HomePrimaryModeCard(
                                    title: 'مصحف التجويد',
                                    subtitle: 'بألوان أحكام التجويد',
                                    icon: Icons.layers_rounded,
                                    isFeaturedPhotoCard: true,
                                    palette: p,
                                    onTap: onOpenTajweedMushaf,
                                  ),
                                ),
                                const SizedBox(width: 12),
                                Expanded(
                                  child: _HomePrimaryModeCard(
                                    title: 'المصحف الكامل',
                                    subtitle: 'الرسم العثماني النقي',
                                    icon: Icons.auto_stories_rounded,
                                    isFeaturedPhotoCard: false,
                                    palette: p,
                                    onTap: onOpenFullMushaf,
                                  ),
                                ),
                              ],
                            ),
                          ),
                          const SizedBox(height: 14),

                          // Section Header 1
                          _HomeOrnamentalSectionHeader(
                            title: 'نوافذ القرآن والتلاوة',
                            caption: 'تلاوة • ختمة • بحث',
                            palette: p,
                          ),
                          const SizedBox(height: 10),

                          // 2x2 Frosted Grid: Reciters, Khatma, Classic Mushaf, Search
                          IntrinsicHeight(
                            child: Row(
                              crossAxisAlignment: CrossAxisAlignment.stretch,
                              children: [
                                Expanded(
                                  child: _HomeFrostedFeatureCard(
                                    title: 'القُرّاء',
                                    subtitle:
                                        '${TajweedEngine.toArabicDigits(recitersCount)} قارئاً • روايات وتنزيل',
                                    icon: Icons.groups_rounded,
                                    palette: p,
                                    onTap: onOpenReciters,
                                  ),
                                ),
                                const SizedBox(width: 12),
                                Expanded(
                                  child: _HomeFrostedFeatureCard(
                                    title: 'الختمة القرآنية',
                                    subtitle:
                                        'مكتمل ${TajweedEngine.toArabicDigits(completedKhatmaCount)} من ٣٠ جزءاً',
                                    icon: Icons.task_alt_rounded,
                                    palette: p,
                                    onTap: onOpenKhatma,
                                  ),
                                ),
                              ],
                            ),
                          ),
                          const SizedBox(height: 12),
                          IntrinsicHeight(
                            child: Row(
                              crossAxisAlignment: CrossAxisAlignment.stretch,
                              children: [
                                Expanded(
                                  child: _HomeFrostedFeatureCard(
                                    title: 'المصحف الكلاسيكي',
                                    subtitle: 'النسخة الثانية • مرتبة بالسور',
                                    icon: Icons.menu_book_rounded,
                                    palette: p,
                                    onTap: onOpenClassicMushaf,
                                  ),
                                ),
                                const SizedBox(width: 12),
                                Expanded(
                                  child: _HomeFrostedFeatureCard(
                                    title: 'البحث القرآني',
                                    subtitle: 'فوري بالكلمات والآيات',
                                    icon: Icons.search_rounded,
                                    palette: p,
                                    onTap: onOpenSearch,
                                  ),
                                ),
                              ],
                            ),
                          ),
                          const SizedBox(height: 14),

                          // Section Header 2
                          _HomeOrnamentalSectionHeader(
                            title: 'الوصول السريع',
                            caption: '٦٠٤ صفحة • ١١٤ سورة',
                            palette: p,
                          ),
                          const SizedBox(height: 10),

                          // Unified Mushaf Index Wide Hero Card + 4 Direct Chips
                          _HomeUnifiedMushafIndexCard(
                            palette: p,
                            onOpenIndexTab: onOpenIndexTab,
                          ),
                          const SizedBox(height: 12),

                          // Remaining 2x2 Quick-Access Cards
                          IntrinsicHeight(
                            child: Row(
                              crossAxisAlignment: CrossAxisAlignment.stretch,
                              children: [
                                Expanded(
                                  child: _HomeFrostedFeatureCard(
                                    title: 'العلامات المرجعية',
                                    subtitle:
                                        '${TajweedEngine.toArabicDigits(repository.bookmarks.length)} موضع محفوظ',
                                    icon: Icons.bookmarks_rounded,
                                    palette: p,
                                    onTap: () => onOpenSavedTab(0),
                                  ),
                                ),
                                const SizedBox(width: 12),
                                Expanded(
                                  child: _HomeFrostedFeatureCard(
                                    title: 'الآيات المفضلة',
                                    subtitle:
                                        '${TajweedEngine.toArabicDigits(repository.favorites.length)} آية مفضلة',
                                    icon: Icons.favorite_rounded,
                                    palette: p,
                                    onTap: () => onOpenSavedTab(1),
                                  ),
                                ),
                              ],
                            ),
                          ),
                          const SizedBox(height: 12),
                          IntrinsicHeight(
                            child: Row(
                              crossAxisAlignment: CrossAxisAlignment.stretch,
                              children: [
                                Expanded(
                                  child: _HomeFrostedFeatureCard(
                                    title: 'تعلم أحكام التجويد',
                                    subtitle: '١٨ حكماً بأمثلة قرآنية',
                                    icon: Icons.school_rounded,
                                    palette: p,
                                    onTap: onOpenLearnTajweed,
                                  ),
                                ),
                                const SizedBox(width: 12),
                                Expanded(
                                  child: _HomeFrostedFeatureCard(
                                    title: 'التلاوات المحملة',
                                    subtitle: 'استماع دون إنترنت',
                                    icon: Icons.download_rounded,
                                    palette: p,
                                    onTap: onOpenDownloads,
                                  ),
                                ),
                              ],
                            ),
                          ),
                          const SizedBox(height: 14),

                          // Offline Integrity Footer Pill
                          _HomeOfflineIntegrityPill(palette: p),
                        ],
                      ),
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

class _HomeTopBrandHeader extends StatelessWidget {
  const _HomeTopBrandHeader({
    required this.palette,
    required this.onOpenSearch,
    required this.onOpenSettings,
  });

  final SkySanctuaryPalette palette;
  final VoidCallback onOpenSearch;
  final VoidCallback onOpenSettings;

  @override
  Widget build(BuildContext context) {
    final subtitleColor =
        palette.isDark ? palette.goldOrnament : palette.inkSubtitle;

    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceBetween,
      children: [
        Expanded(
          child: Row(
            children: [
              Container(
                width: 48,
                height: 48,
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  color: palette.sapphireHeroBase,
                  border: Border.all(color: palette.goldOrnament, width: 1.8),
                  boxShadow: [
                    BoxShadow(
                      color: Colors.black.withValues(alpha: 0.16),
                      blurRadius: 7,
                      offset: const Offset(0, 2),
                    ),
                  ],
                ),
                child: ClipOval(
                  child: Image.asset('assets/icon.png', fit: BoxFit.cover),
                ),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'صوت القرآن',
                      maxLines: 2,
                      softWrap: true,
                      style: TextStyle(
                        fontFamily: 'Amiri',
                        fontSize: 27,
                        fontWeight: FontWeight.bold,
                        height: 1.15,
                        color: palette.inkPrimary,
                      ),
                    ),
                    Text(
                      'الإصدار ٣.٦٠.٠ • مصحف المدينة المنورة',
                      maxLines: 2,
                      softWrap: true,
                      style: TextStyle(
                        fontFamily: 'Cairo',
                        fontSize: 11.5,
                        fontWeight: FontWeight.w600,
                        color: subtitleColor,
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
        const SizedBox(width: 8),
        Row(
          children: [
            _FrostedCircleButton(
              icon: Icons.search_rounded,
              tooltip: 'البحث في القرآن',
              palette: palette,
              onTap: onOpenSearch,
            ),
            const SizedBox(width: 8),
            _FrostedCircleButton(
              icon: Icons.settings_rounded,
              tooltip: 'إعدادات القراءة',
              palette: palette,
              onTap: onOpenSettings,
            ),
          ],
        ),
      ],
    );
  }
}

class _FrostedCircleButton extends StatelessWidget {
  const _FrostedCircleButton({
    required this.icon,
    required this.tooltip,
    required this.palette,
    required this.onTap,
  });

  final IconData icon;
  final String tooltip;
  final SkySanctuaryPalette palette;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Tooltip(
      message: tooltip,
      child: Material(
        color: Colors.transparent,
        shape: const CircleBorder(),
        child: InkWell(
          customBorder: const CircleBorder(),
          onTap: onTap,
          child: SizedBox(
            width: 48,
            height: 48,
            child: Center(
              child: Container(
                width: 44,
                height: 44,
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  color: palette.frostedButtonBg,
                  border: Border.all(color: palette.frostedButtonBorder),
                  boxShadow: [
                    BoxShadow(
                      color: const Color(0xFF0E3B63).withValues(alpha: 0.10),
                      blurRadius: 6,
                      offset: const Offset(0, 2),
                    ),
                  ],
                ),
                child: Icon(icon, size: 21, color: palette.inkPrimary),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _ContinueReadingHeroCard extends StatelessWidget {
  const _ContinueReadingHeroCard({
    required this.lastPage,
    required this.lastAyah,
    required this.surahName,
    required this.palette,
    required this.onContinue,
    this.onListen,
  });

  final int lastPage;
  final int lastAyah;
  final String surahName;
  final SkySanctuaryPalette palette;
  final VoidCallback onContinue;
  final VoidCallback? onListen;

  @override
  Widget build(BuildContext context) {
    return Container(
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(24),
        border: Border.all(color: palette.sapphireHeroBorder),
        boxShadow: [
          BoxShadow(
            color: palette.sapphireHeroBase.withValues(alpha: 0.25),
            blurRadius: 14,
            offset: const Offset(0, 6),
          ),
        ],
      ),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(23),
        child: Material(
          color: palette.sapphireHeroBase,
          child: InkWell(
            onTap: onContinue,
            child: Stack(
              children: [
                Positioned.fill(
                  child: Opacity(
                    opacity: palette.isDark ? 0.56 : 0.88,
                    child: applyOptionalColorFilter(
                      GlobalThemeManager.heroCardColorFilter(
                          readingThemeModeOf(context)),
                      Image.asset(
                        'assets/images/quran_card_background.png',
                        fit: BoxFit.cover,
                      ),
                    ),
                  ),
                ),
                if (palette.heroCardScrimColor.a > 0)
                  Positioned.fill(
                    child: ColoredBox(color: palette.heroCardScrimColor),
                  ),
                Padding(
                  padding:
                      const EdgeInsets.symmetric(horizontal: 14, vertical: 16),
                  child: Row(
                    crossAxisAlignment: CrossAxisAlignment.center,
                    children: [
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(
                              surahName,
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: const TextStyle(
                                fontFamily: 'Amiri',
                                fontSize: 30,
                                fontWeight: FontWeight.bold,
                                height: 1.15,
                                color: Colors.white,
                              ),
                            ),
                            Text(
                              'استئناف التلاوة من حيث توقفت',
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: TextStyle(
                                fontFamily: 'Cairo',
                                fontSize: 12,
                                fontWeight: FontWeight.w500,
                                color: Colors.white.withValues(alpha: 0.90),
                              ),
                            ),
                            const SizedBox(height: 10),
                            Container(
                              padding: const EdgeInsets.symmetric(
                                horizontal: 11,
                                vertical: 5,
                              ),
                              decoration: BoxDecoration(
                                color: Colors.white.withValues(alpha: 0.14),
                                borderRadius: BorderRadius.circular(20),
                                border: Border.all(
                                  color: Colors.white.withValues(alpha: 0.56),
                                ),
                              ),
                              child: Row(
                                mainAxisSize: MainAxisSize.min,
                                children: [
                                  const Icon(
                                    Icons.menu_book_rounded,
                                    size: 15,
                                    color: Colors.white,
                                  ),
                                  const SizedBox(width: 6),
                                  Flexible(
                                    child: Text(
                                      'صفحة ${TajweedEngine.toArabicDigits(lastPage)} من ٦٠٤ • آية ${TajweedEngine.toArabicDigits(lastAyah)}',
                                      maxLines: 1,
                                      overflow: TextOverflow.ellipsis,
                                      style: const TextStyle(
                                        fontFamily: 'Cairo',
                                        fontSize: 11.5,
                                        fontWeight: FontWeight.w600,
                                        color: Colors.white,
                                      ),
                                    ),
                                  ),
                                ],
                              ),
                            ),
                            const SizedBox(height: 12),
                            // Theme-reactive Hero CTA Button + Listen from Last Place
                            Row(
                              children: [
                                Expanded(
                                  child: Material(
                                    color: Colors.transparent,
                                    borderRadius: BorderRadius.circular(22),
                                    child: Ink(
                                      decoration: BoxDecoration(
                                        gradient: LinearGradient(
                                          begin: Alignment.topCenter,
                                          end: Alignment.bottomCenter,
                                          colors: palette.heroCtaGradient,
                                        ),
                                        borderRadius: BorderRadius.circular(22),
                                        border: Border.all(
                                            color: palette.heroCtaBorder),
                                        boxShadow: [
                                          BoxShadow(
                                            color: Colors.black
                                                .withValues(alpha: 0.14),
                                            blurRadius: 6,
                                            offset: const Offset(0, 2),
                                          ),
                                        ],
                                      ),
                                      child: InkWell(
                                        borderRadius: BorderRadius.circular(22),
                                        onTap: onContinue,
                                        child: Container(
                                          constraints:
                                              const BoxConstraints(minHeight: 46),
                                          padding: const EdgeInsets.symmetric(
                                            horizontal: 12,
                                            vertical: 9,
                                          ),
                                          child: Row(
                                            mainAxisAlignment:
                                                MainAxisAlignment.center,
                                            children: [
                                              Icon(
                                                Icons.play_arrow_rounded,
                                                size: 20,
                                                color: palette.heroPillIconTint,
                                              ),
                                              const SizedBox(width: 6),
                                              Flexible(
                                                child: Text(
                                                  'متابعة القراءة',
                                                  maxLines: 1,
                                                  overflow: TextOverflow.ellipsis,
                                                  style: TextStyle(
                                                    fontFamily: 'Cairo',
                                                    fontSize: 14.5,
                                                    fontWeight: FontWeight.bold,
                                                    color: palette.heroPillText,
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
                                if (onListen != null) ...[
                                  const SizedBox(width: 8),
                                  Tooltip(
                                    message: 'الاستماع من آخر موضع',
                                    child: Material(
                                      color: Colors.transparent,
                                      shape: const CircleBorder(),
                                      child: Ink(
                                        width: 46,
                                        height: 46,
                                        decoration: BoxDecoration(
                                          shape: BoxShape.circle,
                                          gradient: LinearGradient(
                                            begin: Alignment.topCenter,
                                            end: Alignment.bottomCenter,
                                            colors: palette.heroCtaGradient,
                                          ),
                                          border: Border.all(
                                              color: palette.heroCtaBorder),
                                          boxShadow: [
                                            BoxShadow(
                                              color: Colors.black
                                                  .withValues(alpha: 0.14),
                                              blurRadius: 6,
                                              offset: const Offset(0, 2),
                                            ),
                                          ],
                                        ),
                                        child: InkWell(
                                          customBorder: const CircleBorder(),
                                          onTap: onListen,
                                          child: Icon(
                                            Icons.volume_up_rounded,
                                            size: 21,
                                            color: palette.heroPillIconTint,
                                          ),
                                        ),
                                      ),
                                    ),
                                  ),
                                ],
                              ],
                            ),
                          ],
                        ),
                      ),
                      const SizedBox(width: 10),
                      SizedBox(
                        width: 122,
                        height: 112,
                        child: Image.asset(
                          'assets/images/quran_rehal.png',
                          fit: BoxFit.contain,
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
    );
  }
}

class _HomePrimaryModeCard extends StatelessWidget {
  const _HomePrimaryModeCard({
    required this.title,
    required this.subtitle,
    required this.icon,
    required this.isFeaturedPhotoCard,
    required this.palette,
    required this.onTap,
  });

  final String title;
  final String subtitle;
  final IconData icon;
  final bool isFeaturedPhotoCard;
  final SkySanctuaryPalette palette;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final cardBg =
        isFeaturedPhotoCard ? palette.sapphireHeroBase : palette.pearlCardBg;
    final borderColor = isFeaturedPhotoCard
        ? palette.sapphireHeroBorder
        : palette.pearlCardBorder;
    final titleColor = isFeaturedPhotoCard ? Colors.white : palette.inkPrimary;
    final subtitleColor = isFeaturedPhotoCard
        ? Colors.white.withValues(alpha: 0.90)
        : palette.inkSubtitle;
    final chevronBg = isFeaturedPhotoCard
        ? Colors.white.withValues(alpha: 0.24)
        : palette.icyBadgeBg;
    final chevronTint = isFeaturedPhotoCard ? Colors.white : palette.inkPrimary;

    return Container(
      constraints: const BoxConstraints(minHeight: 122),
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(22),
        border: Border.all(color: borderColor),
        boxShadow: [
          BoxShadow(
            color: const Color(0xFF0E3B63)
                .withValues(alpha: isFeaturedPhotoCard ? 0.18 : 0.10),
            blurRadius: isFeaturedPhotoCard ? 10 : 8,
            offset: const Offset(0, 4),
          ),
        ],
      ),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(21),
        child: Material(
          color: cardBg,
          child: InkWell(
            onTap: onTap,
            child: Stack(
              children: [
                if (isFeaturedPhotoCard) ...[
                  Positioned.fill(
                    child: Opacity(
                      opacity: palette.isDark ? 0.56 : 0.88,
                      child: applyOptionalColorFilter(
                        GlobalThemeManager.heroCardColorFilter(
                            readingThemeModeOf(context)),
                        Image.asset(
                          'assets/images/quran_card_background.png',
                          fit: BoxFit.cover,
                        ),
                      ),
                    ),
                  ),
                  if (palette.heroCardScrimColor.a > 0)
                    Positioned.fill(
                      child: ColoredBox(color: palette.heroCardScrimColor),
                    ),
                ] else
                  Positioned.fill(
                    child: CustomPaint(
                      painter: GeometricCornerLatticePainter(
                        strokeColor: palette.sapphireAccent
                            .withValues(alpha: palette.isDark ? 0.14 : 0.18),
                      ),
                    ),
                  ),
                Padding(
                  padding: const EdgeInsets.all(14),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Container(
                            width: 42,
                            height: 42,
                            decoration: BoxDecoration(
                              borderRadius: BorderRadius.circular(13),
                              color: isFeaturedPhotoCard
                                  ? Colors.white.withValues(alpha: 0.22)
                                  : null,
                              border: isFeaturedPhotoCard
                                  ? Border.all(
                                      color:
                                          Colors.white.withValues(alpha: 0.36),
                                      width: 0.9,
                                    )
                                  : null,
                              gradient: isFeaturedPhotoCard
                                  ? null
                                  : LinearGradient(
                                      begin: Alignment.topCenter,
                                      end: Alignment.bottomCenter,
                                      colors: palette.sapphireButtonGradient,
                                    ),
                            ),
                            child: Icon(icon, size: 22, color: Colors.white),
                          ),
                          Container(
                            width: 30,
                            height: 30,
                            decoration: BoxDecoration(
                              shape: BoxShape.circle,
                              color: chevronBg,
                            ),
                            child: Icon(
                              Icons.chevron_left_rounded,
                              size: 18,
                              color: chevronTint,
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 14),
                      Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            title,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(
                              fontFamily: 'Cairo',
                              fontSize: 15.5,
                              fontWeight: FontWeight.bold,
                              color: titleColor,
                            ),
                          ),
                          const SizedBox(height: 2),
                          Text(
                            subtitle,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(
                              fontFamily: 'Cairo',
                              fontSize: 11.5,
                              fontWeight: FontWeight.w500,
                              color: subtitleColor,
                            ),
                          ),
                        ],
                      ),
                    ],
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

class _HomeOrnamentalSectionHeader extends StatelessWidget {
  const _HomeOrnamentalSectionHeader({
    required this.title,
    required this.caption,
    required this.palette,
  });

  final String title;
  final String caption;
  final SkySanctuaryPalette palette;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(top: 2, bottom: 2),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.center,
        children: [
          Text(
            title,
            style: TextStyle(
              fontFamily: 'Cairo',
              fontSize: 15.5,
              fontWeight: FontWeight.bold,
              color: palette.inkPrimary,
            ),
          ),
          Expanded(
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 8),
              child: Center(
                child: GoldRosetteOrnamentDivider(
                  width: 92,
                  goldColor: palette.goldOrnament,
                ),
              ),
            ),
          ),
          Text(
            caption,
            style: TextStyle(
              fontFamily: 'Cairo',
              fontSize: 11.5,
              fontWeight: FontWeight.w600,
              color: palette.inkSubtitle,
            ),
          ),
        ],
      ),
    );
  }
}

class _HomeFrostedFeatureCard extends StatelessWidget {
  const _HomeFrostedFeatureCard({
    required this.title,
    required this.subtitle,
    required this.icon,
    required this.palette,
    required this.onTap,
  });

  final String title;
  final String subtitle;
  final IconData icon;
  final SkySanctuaryPalette palette;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Container(
      constraints: const BoxConstraints(minHeight: 108),
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(20),
        border: Border.all(color: palette.pearlCardBorder),
        boxShadow: [
          BoxShadow(
            color: const Color(0xFF0E3B63).withValues(alpha: 0.08),
            blurRadius: 7,
            offset: const Offset(0, 3),
          ),
        ],
      ),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(19),
        child: Material(
          color: palette.pearlCardBg,
          child: InkWell(
            onTap: onTap,
            child: Stack(
              children: [
                Positioned.fill(
                  child: CustomPaint(
                    painter: GeometricCornerLatticePainter(
                      strokeColor: palette.sapphireAccent
                          .withValues(alpha: palette.isDark ? 0.12 : 0.15),
                    ),
                  ),
                ),
                Padding(
                  padding:
                      const EdgeInsets.symmetric(horizontal: 13, vertical: 12),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Container(
                            width: 40,
                            height: 40,
                            decoration: BoxDecoration(
                              color: palette.icyBadgeBg,
                              borderRadius: BorderRadius.circular(12),
                            ),
                            child: Icon(icon,
                                size: 21, color: palette.sapphireIconTint),
                          ),
                          Container(
                            width: 28,
                            height: 28,
                            decoration: BoxDecoration(
                              shape: BoxShape.circle,
                              color: palette.icyBadgeBg,
                            ),
                            child: Icon(
                              Icons.chevron_left_rounded,
                              size: 17,
                              color: palette.inkPrimary,
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 10),
                      Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            title,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(
                              fontFamily: 'Cairo',
                              fontSize: 14.5,
                              fontWeight: FontWeight.bold,
                              color: palette.inkPrimary,
                            ),
                          ),
                          const SizedBox(height: 2),
                          Text(
                            subtitle,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(
                              fontFamily: 'Cairo',
                              fontSize: 11.5,
                              fontWeight: FontWeight.w500,
                              color: palette.inkSubtitle,
                            ),
                          ),
                        ],
                      ),
                    ],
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

class _HomeUnifiedMushafIndexCard extends StatelessWidget {
  const _HomeUnifiedMushafIndexCard({
    required this.palette,
    required this.onOpenIndexTab,
  });

  final SkySanctuaryPalette palette;
  final ValueChanged<int> onOpenIndexTab;

  @override
  Widget build(BuildContext context) {
    const indexChips = <(int, String)>[
      (0, 'السور ١١٤'),
      (1, 'الأجزاء ٣٠'),
      (2, 'الأحزاب ٦٠'),
      (3, 'الصفحات ٦٠٤'),
    ];

    return Container(
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(22),
        border: Border.all(color: palette.pearlCardBorder),
        boxShadow: [
          BoxShadow(
            color: const Color(0xFF0E3B63).withValues(alpha: 0.10),
            blurRadius: 8,
            offset: const Offset(0, 4),
          ),
        ],
      ),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(21),
        child: Material(
          color: palette.pearlCardBg,
          child: InkWell(
            onTap: () => onOpenIndexTab(0),
            child: Stack(
              children: [
                Positioned.fill(
                  child: CustomPaint(
                    painter: GeometricCornerLatticePainter(
                      strokeColor: palette.sapphireAccent
                          .withValues(alpha: palette.isDark ? 0.12 : 0.15),
                    ),
                  ),
                ),
                Padding(
                  padding: const EdgeInsets.all(14),
                  child: Column(
                    children: [
                      Row(
                        children: [
                          Container(
                            width: 48,
                            height: 48,
                            decoration: BoxDecoration(
                              color: palette.icyBadgeBg,
                              borderRadius: BorderRadius.circular(14),
                            ),
                            child: Icon(
                              Icons.format_list_numbered_rtl_rounded,
                              size: 24,
                              color: palette.inkPrimary,
                            ),
                          ),
                          const SizedBox(width: 12),
                          Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(
                                  'فهرس المصحف الشريف',
                                  maxLines: 1,
                                  overflow: TextOverflow.ellipsis,
                                  style: TextStyle(
                                    fontFamily: 'Cairo',
                                    fontSize: 16,
                                    fontWeight: FontWeight.bold,
                                    color: palette.inkPrimary,
                                  ),
                                ),
                                const SizedBox(height: 2),
                                Text(
                                  'السور والأجزاء والأحزاب والصفحات في نافذة واحدة',
                                  maxLines: 1,
                                  overflow: TextOverflow.ellipsis,
                                  style: TextStyle(
                                    fontFamily: 'Cairo',
                                    fontSize: 11.5,
                                    fontWeight: FontWeight.w500,
                                    color: palette.inkSubtitle,
                                  ),
                                ),
                              ],
                            ),
                          ),
                          const SizedBox(width: 8),
                          Container(
                            width: 32,
                            height: 32,
                            decoration: BoxDecoration(
                              shape: BoxShape.circle,
                              color: palette.icyBadgeBg,
                            ),
                            child: Icon(
                              Icons.chevron_left_rounded,
                              size: 18,
                              color: palette.inkPrimary,
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 12),
                      LayoutBuilder(
                        builder: (context, constraints) {
                          final textScale =
                              MediaQuery.textScalerOf(context).scale(14) / 14.0;
                          final useSingleRow =
                              constraints.maxWidth >= 250 && textScale <= 1.35;

                          Widget buildChip((int, String) chip,
                              {required bool singleLine}) {
                            return Material(
                              color: palette.icyInsetBg,
                              shape: RoundedRectangleBorder(
                                borderRadius: BorderRadius.circular(12),
                                side: BorderSide(color: palette.icyChipBorder),
                              ),
                              child: InkWell(
                                borderRadius: BorderRadius.circular(12),
                                onTap: () => onOpenIndexTab(chip.$1),
                                child: Container(
                                  constraints:
                                      const BoxConstraints(minHeight: 44),
                                  padding: EdgeInsets.symmetric(
                                    horizontal: singleLine ? 3 : 6,
                                    vertical: 8,
                                  ),
                                  alignment: Alignment.center,
                                  child: Text(
                                    chip.$2,
                                    maxLines: singleLine ? 1 : 2,
                                    softWrap: !singleLine,
                                    overflow: TextOverflow.ellipsis,
                                    textAlign: TextAlign.center,
                                    style: TextStyle(
                                      fontFamily: 'Cairo',
                                      fontSize: singleLine ? 10.5 : 11,
                                      fontWeight: FontWeight.bold,
                                      color: palette.inkPrimary,
                                    ),
                                  ),
                                ),
                              ),
                            );
                          }

                          if (useSingleRow) {
                            return Row(
                              children: [
                                for (int i = 0; i < indexChips.length; i++) ...[
                                  if (i > 0) const SizedBox(width: 5),
                                  Expanded(
                                    child: buildChip(
                                      indexChips[i],
                                      singleLine: true,
                                    ),
                                  ),
                                ],
                              ],
                            );
                          }

                          const spacing = 6.0;
                          final chipWidth =
                              ((constraints.maxWidth - spacing) / 2)
                                  .clamp(72.0, constraints.maxWidth);
                          return Wrap(
                            spacing: spacing,
                            runSpacing: spacing,
                            children: [
                              for (final chip in indexChips)
                                SizedBox(
                                  width: chipWidth,
                                  child: buildChip(chip, singleLine: false),
                                ),
                            ],
                          );
                        },
                      ),
                    ],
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

class _HomeOfflineIntegrityPill extends StatelessWidget {
  const _HomeOfflineIntegrityPill({required this.palette});

  final SkySanctuaryPalette palette;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 11),
      decoration: BoxDecoration(
        color: palette.icyChipBg,
        borderRadius: BorderRadius.circular(22),
        border: Border.all(color: palette.icyChipBorder),
      ),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Icon(Icons.cloud_done_rounded,
              size: 18, color: palette.sapphireIconTint),
          const SizedBox(width: 8),
          Flexible(
            child: Text(
              'يعمل بالكامل دون إنترنت • ٦٠٤ صفحات • ٦٬٢٣٦ آية • دون تتبع',
              textAlign: TextAlign.center,
              maxLines: 2,
              overflow: TextOverflow.ellipsis,
              style: TextStyle(
                fontFamily: 'Cairo',
                fontSize: 11.5,
                fontWeight: FontWeight.w600,
                color: palette.inkBody,
              ),
            ),
          ),
        ],
      ),
    );
  }
}
