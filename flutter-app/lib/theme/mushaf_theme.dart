import 'package:flutter/material.dart';

// Official Noor Al-Atra Exact Theme Tokens — Icy Blue & Royal Dark (Obsidian)
const Color kNoorPrimaryNavy = Color(0xFF1B3A57);
const Color kNoorSkySecondary = Color(0xFF0284C7);
const Color kNoorIcyBg = Color(0xFFEAF4FB);
const Color kNoorIcySurfaceVariant = Color(0xFFF0F7FD);
const Color kNoorIcyOutline = Color(0xFFD0E6F7);

const Color kNoorGoldVibrant = Color(0xFFFBBF24);
const Color kNoorGoldDark = Color(0xFFD97706);

const Color kNoorRoyalPrimary = Color(0xFF38BDF8);
const Color kNoorRoyalSecondary = Color(0xFF60A5FA);
const Color kNoorRoyalBg = Color(0xFF0B1120);
const Color kNoorRoyalCard = Color(0xFF1E293B);
const Color kNoorRoyalSurfaceVariant = Color(0xFF162235);
const Color kNoorRoyalOutline = Color(0xFF334155);

// Unified App Visual Identity (aligned with Noor Al-Atra Icy Blue)
const Color kSapphireDeep = kNoorPrimaryNavy;
const Color kSapphirePrimary = kNoorSkySecondary;
const Color kSkyLuminous = Color(0xFF38BDF8);
const Color kSkyMistTop = Color(0xFFC8E6FB);
const Color kSkyMistMid = kNoorIcyBg;
const Color kSkyMistBottom = Color(0xFFF3F9FE);
const Color kSkySoftTint = kNoorIcySurfaceVariant;
const Color kSkyBorder = kNoorIcyOutline;
const Color kPearlCard = Color(0xFFFFFFFF);
const Color kSapphireInk = kNoorPrimaryNavy;
const Color kSapphireMuted = Color(0xFF4F6B85);

// Dome Gold Accents
const Color kGoldAccent = Color(0xFFC9A24B);
const Color kGoldDomeBright = kNoorGoldVibrant;
const Color kGoldSoft = Color(0xFFF6EEDB);

// Celestial Royal Dark Aliases (aligned with Noor Al-Atra Royal Dark)
const Color kNightBackground = kNoorRoyalBg;
const Color kNightSurface = kNoorRoyalCard;
const Color kNightCardSurface = kNoorRoyalSurfaceVariant;
const Color kNightText = Color(0xFFF1F5F9);
const Color kNightMuted = Color(0xFF94A3B8);

// Authentic Mushaf Paper Tokens
const Color kEmeraldDeep = Color(0xFF104C3B);
const Color kEmeraldPrimary = Color(0xFF176B50);
const Color kEmeraldSoft = Color(0xFFE3F2EC);
const Color kIvoryPaper = Color(0xFFFDF8E9);
const Color kIvoryCard = Color(0xFFFFFCF3);
const Color kInkDark = Color(0xFF171711);
const Color kInkMuted = Color(0xFF5A5649);
const Color kSepiaPaper = Color(0xFFF4ECD8);
const Color kSepiaInk = Color(0xFF2B2118);

enum ReadingThemeMode {
  traditionalMushaf(
    arabicName: 'التقليدي',
    subtitle: 'ورق عاجي وزخارف زمردية وذهبية',
  ),
  dayLight(
    arabicName: 'الجليدي',
    subtitle: 'سماوي فاتح بنقاء عالٍ ووضوح نهاري',
  ),
  emeraldDark(
    arabicName: 'الزمردي',
    subtitle: 'زمردي ليلي فاخر بلمسات ذهبية',
  ),
  nightDark(
    arabicName: 'الملكي',
    subtitle: 'ليلي داكن أوبسيديان بلمسة سماوية',
  ),
  sepiaPaper(
    arabicName: 'الورقي',
    subtitle: 'سيبيا هادئ يقلل إجهاد القراءة الطويلة',
  );

  const ReadingThemeMode({required this.arabicName, required this.subtitle});
  final String arabicName;
  final String subtitle;
}

class MushafPalette {
  const MushafPalette({
    required this.isDark,
    required this.pageBackground,
    required this.pageOuterBackground,
    required this.textPrimary,
    required this.textSecondary,
    required this.ornamentPrimary,
    required this.ornamentGold,
    required this.surahBannerBg,
    required this.surahBannerBorder,
    required this.surahBannerText,
    required this.surahWingBg,
    required this.surahWingText,
    required this.ayahNumberAccent,
    required this.ayahHighlightBg,
    required this.toolbarContainer,
    required this.toolbarContent,
    required this.appHeaderContainer,
    required this.appHeaderContent,
    required this.audioCardContainer,
    required this.audioCardContent,
    required this.audioCardSecondary,
    required this.audioCardBorder,
    required this.audioCardControlBg,
    required this.audioCardPlayBg,
    required this.audioCardPlayIcon,
  });

  final bool isDark;
  final Color pageBackground;
  final Color pageOuterBackground;
  final Color textPrimary;
  final Color textSecondary;
  final Color ornamentPrimary;
  final Color ornamentGold;
  final Color surahBannerBg;
  final Color surahBannerBorder;
  final Color surahBannerText;
  final Color surahWingBg;
  final Color surahWingText;
  final Color ayahNumberAccent;
  final Color ayahHighlightBg;
  final Color toolbarContainer;
  final Color toolbarContent;
  final Color appHeaderContainer;
  final Color appHeaderContent;
  final Color audioCardContainer;
  final Color audioCardContent;
  final Color audioCardSecondary;
  final Color audioCardBorder;
  final Color audioCardControlBg;
  final Color audioCardPlayBg;
  final Color audioCardPlayIcon;
}

MushafPalette mushafPaletteFor(ReadingThemeMode mode) {
  switch (mode) {
    case ReadingThemeMode.traditionalMushaf:
      return const MushafPalette(
        isDark: false,
        pageBackground: Color(0xFFFFFDF5),
        pageOuterBackground: Color(0xFFF6EFE0),
        textPrimary: Color(0xFF000000),
        textSecondary: Color(0xFF5B4320),
        ornamentPrimary: Color(0xFF1B5E3A),
        ornamentGold: kGoldAccent,
        surahBannerBg: Color(0xFFF4ECDA),
        surahBannerBorder: Color(0xFF1B5E3A),
        surahBannerText: Color(0xFF171711),
        surahWingBg: Color(0xFF1B5E3A),
        surahWingText: Color(0xFFFFFDF5),
        ayahNumberAccent: Color(0xFF56A977),
        ayahHighlightBg: Color(0x3DC6A45D),
        toolbarContainer: Color(0xFFF4ECDA),
        toolbarContent: Color(0xFF173A2C),
        appHeaderContainer: kEmeraldDeep,
        appHeaderContent: Colors.white,
        audioCardContainer: Color(0xFFFAF3DF),
        audioCardContent: Color(0xFF1D1A12),
        audioCardSecondary: Color(0xFF1B5E3A),
        audioCardBorder: Color(0xFFC49E48),
        audioCardControlBg: Color(0xFFEDE2C4),
        audioCardPlayBg: Color(0xFF1B5E3A),
        audioCardPlayIcon: Color(0xFFFFFDF5),
      );
    case ReadingThemeMode.dayLight:
      return const MushafPalette(
        isDark: false,
        pageBackground: Colors.white,
        pageOuterBackground: kNoorIcyBg,
        textPrimary: kNoorPrimaryNavy,
        textSecondary: kSapphireMuted,
        ornamentPrimary: kNoorSkySecondary,
        ornamentGold: kGoldAccent,
        surahBannerBg: kNoorIcySurfaceVariant,
        surahBannerBorder: kNoorSkySecondary,
        surahBannerText: kNoorPrimaryNavy,
        surahWingBg: Color(0xFFDDEEFB),
        surahWingText: kNoorPrimaryNavy,
        ayahNumberAccent: kNoorSkySecondary,
        ayahHighlightBg: Color(0x300284C7),
        toolbarContainer: Color(0xFFD6EEFD),
        toolbarContent: Color(0xFF0E3B63),
        appHeaderContainer: kNoorPrimaryNavy,
        appHeaderContent: Colors.white,
        audioCardContainer: kPearlCard,
        audioCardContent: kNoorPrimaryNavy,
        audioCardSecondary: kNoorSkySecondary,
        audioCardBorder: kNoorIcyOutline,
        audioCardControlBg: kNoorIcyBg,
        audioCardPlayBg: kNoorPrimaryNavy,
        audioCardPlayIcon: Colors.white,
      );
    case ReadingThemeMode.emeraldDark:
      return const MushafPalette(
        isDark: true,
        pageBackground: Color(0xFF061E18),
        pageOuterBackground: Color(0xFF041410),
        textPrimary: Color(0xFFECFDF5),
        textSecondary: Color(0xFFA7D7C5),
        ornamentPrimary: Color(0xFF34D399),
        ornamentGold: Color(0xFFEBC351),
        surahBannerBg: Color(0xFF0D3329),
        surahBannerBorder: Color(0xFF34D399),
        surahBannerText: Color(0xFFECFDF5),
        surahWingBg: Color(0xFF0E3429),
        surahWingText: Color(0xFFECFDF5),
        ayahNumberAccent: Color(0xFFEBC351),
        ayahHighlightBg: Color(0x3834D399),
        toolbarContainer: Color(0xFF0B2B22),
        toolbarContent: Color(0xFFECFDF5),
        appHeaderContainer: Color(0xFF092A21),
        appHeaderContent: Color(0xFFECFDF5),
        audioCardContainer: Color(0xFF0B2B22),
        audioCardContent: Color(0xFFECFDF5),
        audioCardSecondary: Color(0xFF34D399),
        audioCardBorder: Color(0xFF21604B),
        audioCardControlBg: Color(0xFF103D30),
        audioCardPlayBg: Color(0xFF34D399),
        audioCardPlayIcon: Color(0xFF041B14),
      );
    case ReadingThemeMode.nightDark:
      return const MushafPalette(
        isDark: true,
        pageBackground: kNoorRoyalBg,
        pageOuterBackground: Color(0xFF060A14),
        textPrimary: Color(0xFFF1F5F9),
        textSecondary: Color(0xFF94A3B8),
        ornamentPrimary: kNoorRoyalPrimary,
        ornamentGold: kNoorGoldVibrant,
        surahBannerBg: kNoorRoyalCard,
        surahBannerBorder: kNoorRoyalPrimary,
        surahBannerText: Color(0xFFE0F2FE),
        surahWingBg: Color(0xFF162235),
        surahWingText: Color(0xFFF1F5F9),
        ayahNumberAccent: kNoorRoyalPrimary,
        ayahHighlightBg: Color(0x3838BDF8),
        toolbarContainer: Color(0xFF0F2138),
        toolbarContent: Color(0xFFF1F5F9),
        appHeaderContainer: kNoorRoyalCard,
        appHeaderContent: Colors.white,
        audioCardContainer: kNoorRoyalCard,
        audioCardContent: Color(0xFFF1F5F9),
        audioCardSecondary: kNoorRoyalPrimary,
        audioCardBorder: kNoorRoyalOutline,
        audioCardControlBg: kNoorRoyalSurfaceVariant,
        audioCardPlayBg: kNoorRoyalPrimary,
        audioCardPlayIcon: kNoorRoyalBg,
      );
    case ReadingThemeMode.sepiaPaper:
      return const MushafPalette(
        isDark: false,
        pageBackground: kSepiaPaper,
        pageOuterBackground: Color(0xFFE6DAC0),
        textPrimary: kSepiaInk,
        textSecondary: Color(0xFF6B5946),
        ornamentPrimary: Color(0xFF6A4F33),
        ornamentGold: Color(0xFFB58E49),
        surahBannerBg: Color(0xFFE9DEC5),
        surahBannerBorder: Color(0xFF8C6B43),
        surahBannerText: Color(0xFF3E2D1C),
        surahWingBg: Color(0xFFDFCFAF),
        surahWingText: kSepiaInk,
        ayahNumberAccent: Color(0xFF7D5C34),
        ayahHighlightBg: Color(0x38B58E49),
        toolbarContainer: Color(0xFFE9DBBF),
        toolbarContent: Color(0xFF3E2D1C),
        appHeaderContainer: Color(0xFF4E3822),
        appHeaderContent: kSepiaPaper,
        audioCardContainer: Color(0xFFEDE1C7),
        audioCardContent: kSepiaInk,
        audioCardSecondary: Color(0xFF6A4F33),
        audioCardBorder: Color(0xFFB58E49),
        audioCardControlBg: Color(0xFFE0D0AE),
        audioCardPlayBg: Color(0xFF6A4F33),
        audioCardPlayIcon: kSepiaPaper,
      );
  }
}

/// Theme-reactive design palette powering all Sky-Sanctuary windows
/// (Home, Settings, Downloads, Khatma, Search, Index, Saved Ayahs, Reciters, Learn Tajweed).
/// Mirrors Android `SkySanctuaryPalette` 1:1 across all 4 themes.
@immutable
class SkySanctuaryPalette extends ThemeExtension<SkySanctuaryPalette> {
  const SkySanctuaryPalette({
    required this.isDark,
    required this.pageContainerBg,
    required this.pageGradientColors,
    required this.inkPrimary,
    required this.inkSubtitle,
    required this.inkBody,
    required this.inkMuted,
    required this.sapphireHeroBase,
    required this.sapphireHeroBorder,
    required this.sapphireAccent,
    required this.sapphireDeepAccent,
    required this.sapphireIconTint,
    required this.sapphireButtonGradient,
    required this.skyPillGradient,
    required this.skyPillBorder,
    required this.pearlCardBg,
    required this.pearlCardBorder,
    required this.pearlCardStrongBorder,
    required this.frostedButtonBg,
    required this.frostedButtonBorder,
    required this.icyBadgeBg,
    required this.icyChipBg,
    required this.icyChipBorder,
    required this.icyInsetBg,
    required this.goldOrnament,
    required this.goldHighlight,
    required this.goldTextAccent,
    required this.emeraldSuccess,
    required this.dangerRed,
    required this.heroPillBg,
    required this.heroPillBorder,
    required this.heroPillText,
    required this.heroPillIconTint,
    required this.heroCtaGradient,
    required this.heroCtaBorder,
    required this.headerImageAlpha,
    required this.headerScrimColor,
    required this.headerBottomFade,
    required this.bottomLatticeAlpha,
    required this.heroCardScrimColor,
  });

  final bool isDark;
  final Color pageContainerBg;
  final List<Color> pageGradientColors;
  final Color inkPrimary;
  final Color inkSubtitle;
  final Color inkBody;
  final Color inkMuted;
  final Color sapphireHeroBase;
  final Color sapphireHeroBorder;
  final Color sapphireAccent;
  final Color sapphireDeepAccent;
  final Color sapphireIconTint;
  final List<Color> sapphireButtonGradient;
  final List<Color> skyPillGradient;
  final Color skyPillBorder;
  final Color pearlCardBg;
  final Color pearlCardBorder;
  final Color pearlCardStrongBorder;
  final Color frostedButtonBg;
  final Color frostedButtonBorder;
  final Color icyBadgeBg;
  final Color icyChipBg;
  final Color icyChipBorder;
  final Color icyInsetBg;
  final Color goldOrnament;
  final Color goldHighlight;
  final Color goldTextAccent;
  final Color emeraldSuccess;
  final Color dangerRed;
  final Color heroPillBg;
  final Color heroPillBorder;
  final Color heroPillText;
  final Color heroPillIconTint;
  final List<Color> heroCtaGradient;
  final Color heroCtaBorder;
  final double headerImageAlpha;
  final Color headerScrimColor;
  final Color headerBottomFade;
  final double bottomLatticeAlpha;
  final Color heroCardScrimColor;

  static SkySanctuaryPalette of(BuildContext context) {
    return Theme.of(context).extension<SkySanctuaryPalette>() ??
        kDayLightSkyPalette;
  }

  @override
  SkySanctuaryPalette copyWith({
    bool? isDark,
    Color? pageContainerBg,
    List<Color>? pageGradientColors,
    Color? inkPrimary,
    Color? inkSubtitle,
    Color? inkBody,
    Color? inkMuted,
    Color? sapphireHeroBase,
    Color? sapphireHeroBorder,
    Color? sapphireAccent,
    Color? sapphireDeepAccent,
    Color? sapphireIconTint,
    List<Color>? sapphireButtonGradient,
    List<Color>? skyPillGradient,
    Color? skyPillBorder,
    Color? pearlCardBg,
    Color? pearlCardBorder,
    Color? pearlCardStrongBorder,
    Color? frostedButtonBg,
    Color? frostedButtonBorder,
    Color? icyBadgeBg,
    Color? icyChipBg,
    Color? icyChipBorder,
    Color? icyInsetBg,
    Color? goldOrnament,
    Color? goldHighlight,
    Color? goldTextAccent,
    Color? emeraldSuccess,
    Color? dangerRed,
    Color? heroPillBg,
    Color? heroPillBorder,
    Color? heroPillText,
    Color? heroPillIconTint,
    List<Color>? heroCtaGradient,
    Color? heroCtaBorder,
    double? headerImageAlpha,
    Color? headerScrimColor,
    Color? headerBottomFade,
    double? bottomLatticeAlpha,
    Color? heroCardScrimColor,
  }) {
    return SkySanctuaryPalette(
      isDark: isDark ?? this.isDark,
      pageContainerBg: pageContainerBg ?? this.pageContainerBg,
      pageGradientColors: pageGradientColors ?? this.pageGradientColors,
      inkPrimary: inkPrimary ?? this.inkPrimary,
      inkSubtitle: inkSubtitle ?? this.inkSubtitle,
      inkBody: inkBody ?? this.inkBody,
      inkMuted: inkMuted ?? this.inkMuted,
      sapphireHeroBase: sapphireHeroBase ?? this.sapphireHeroBase,
      sapphireHeroBorder: sapphireHeroBorder ?? this.sapphireHeroBorder,
      sapphireAccent: sapphireAccent ?? this.sapphireAccent,
      sapphireDeepAccent: sapphireDeepAccent ?? this.sapphireDeepAccent,
      sapphireIconTint: sapphireIconTint ?? this.sapphireIconTint,
      sapphireButtonGradient:
          sapphireButtonGradient ?? this.sapphireButtonGradient,
      skyPillGradient: skyPillGradient ?? this.skyPillGradient,
      skyPillBorder: skyPillBorder ?? this.skyPillBorder,
      pearlCardBg: pearlCardBg ?? this.pearlCardBg,
      pearlCardBorder: pearlCardBorder ?? this.pearlCardBorder,
      pearlCardStrongBorder:
          pearlCardStrongBorder ?? this.pearlCardStrongBorder,
      frostedButtonBg: frostedButtonBg ?? this.frostedButtonBg,
      frostedButtonBorder: frostedButtonBorder ?? this.frostedButtonBorder,
      icyBadgeBg: icyBadgeBg ?? this.icyBadgeBg,
      icyChipBg: icyChipBg ?? this.icyChipBg,
      icyChipBorder: icyChipBorder ?? this.icyChipBorder,
      icyInsetBg: icyInsetBg ?? this.icyInsetBg,
      goldOrnament: goldOrnament ?? this.goldOrnament,
      goldHighlight: goldHighlight ?? this.goldHighlight,
      goldTextAccent: goldTextAccent ?? this.goldTextAccent,
      emeraldSuccess: emeraldSuccess ?? this.emeraldSuccess,
      dangerRed: dangerRed ?? this.dangerRed,
      heroPillBg: heroPillBg ?? this.heroPillBg,
      heroPillBorder: heroPillBorder ?? this.heroPillBorder,
      heroPillText: heroPillText ?? this.heroPillText,
      heroPillIconTint: heroPillIconTint ?? this.heroPillIconTint,
      heroCtaGradient: heroCtaGradient ?? this.heroCtaGradient,
      heroCtaBorder: heroCtaBorder ?? this.heroCtaBorder,
      headerImageAlpha: headerImageAlpha ?? this.headerImageAlpha,
      headerScrimColor: headerScrimColor ?? this.headerScrimColor,
      headerBottomFade: headerBottomFade ?? this.headerBottomFade,
      bottomLatticeAlpha: bottomLatticeAlpha ?? this.bottomLatticeAlpha,
      heroCardScrimColor: heroCardScrimColor ?? this.heroCardScrimColor,
    );
  }

  @override
  SkySanctuaryPalette lerp(
      covariant ThemeExtension<SkySanctuaryPalette>? other, double t) {
    if (other is! SkySanctuaryPalette) return this;
    return t < 0.5 ? this : other;
  }
}

const SkySanctuaryPalette kTraditionalMushafSkyPalette = SkySanctuaryPalette(
  isDark: false,
  pageContainerBg: Color(0xFFF6F1E3),
  pageGradientColors: [
    Color(0xFFE6F1F8),
    Color(0xFFF5EFE0),
    Color(0xFFFCF8ED),
  ],
  inkPrimary: Color(0xFF173A2C),
  inkSubtitle: Color(0xFF5A5B4C),
  inkBody: Color(0xFF2C4237),
  inkMuted: Color(0xFF6B6A5A),
  sapphireHeroBase: Color(0xFF124D3C),
  sapphireHeroBorder: Color(0xFFD8C292),
  sapphireAccent: Color(0xFF176B50),
  sapphireDeepAccent: Color(0xFF104C3B),
  sapphireIconTint: Color(0xFF176B50),
  sapphireButtonGradient: [Color(0xFF197557), Color(0xFF0E4B39)],
  skyPillGradient: [Color(0xFFF6ECD1), Color(0xFFE7D3A3)],
  skyPillBorder: Color(0xFFD5BC84),
  pearlCardBg: Color(0xF7FFFDF7),
  pearlCardBorder: Color(0xFFE6D9BC),
  pearlCardStrongBorder: Color(0xFFD8C59B),
  frostedButtonBg: Color(0xE6FFFDF7),
  frostedButtonBorder: Color(0xFFDECBA0),
  icyBadgeBg: Color(0xFFEAF4EE),
  icyChipBg: Color(0xF0E7F3EC),
  icyChipBorder: Color(0xFFC4DFCF),
  icyInsetBg: Color(0xFFFBF6E9),
  goldOrnament: Color(0xFFC99B3B),
  goldHighlight: Color(0xFFF4CA64),
  goldTextAccent: Color(0xFF8C6419),
  emeraldSuccess: Color(0xFF16876B),
  dangerRed: Color(0xFFB71C1C),
  heroPillBg: Color(0xF0FFFDF6),
  heroPillBorder: Color(0xFFE9D8AE),
  heroPillText: Color(0xFF173A2C),
  heroPillIconTint: Color(0xFF176B50),
  heroCtaGradient: [Color(0xFFFFFDF7), Color(0xFFF3E9D0)],
  heroCtaBorder: Color(0xFFE9D8AE),
  headerImageAlpha: 0.90,
  headerScrimColor: Color(0x29F6EFDB),
  headerBottomFade: Color(0xFFF5EFE0),
  bottomLatticeAlpha: 0.50,
  heroCardScrimColor: Color(0x570F3D2F),
);

const SkySanctuaryPalette kDayLightSkyPalette = SkySanctuaryPalette(
  isDark: false,
  pageContainerBg: Color(0xFFEAF6FD),
  pageGradientColors: [
    Color(0xFFDCF0FC),
    Color(0xFFEDF7FE),
    Color(0xFFF6FBFF),
  ],
  inkPrimary: Color(0xFF0E3B63),
  inkSubtitle: Color(0xFF47637B),
  inkBody: Color(0xFF2B4964),
  inkMuted: Color(0xFF5A7691),
  sapphireHeroBase: Color(0xFF0D5A9A),
  sapphireHeroBorder: Color(0xFFB3DCF6),
  sapphireAccent: Color(0xFF1577BE),
  sapphireDeepAccent: Color(0xFF1267A8),
  sapphireIconTint: Color(0xFF1162A3),
  sapphireButtonGradient: [Color(0xFF1469AC), Color(0xFF0B4374)],
  skyPillGradient: [Color(0xFFCFE8FA), Color(0xFF9FD1F4)],
  skyPillBorder: Color(0xFFB3D8F3),
  pearlCardBg: Color(0xF5FFFFFF),
  pearlCardBorder: Color(0xFFD6E9F8),
  pearlCardStrongBorder: Color(0xFFC4DFF2),
  frostedButtonBg: Color(0xDBFFFFFF),
  frostedButtonBorder: Color(0xFFC5E3F6),
  icyBadgeBg: Color(0xFFE4F2FC),
  icyChipBg: Color(0xEBD6ECFB),
  icyChipBorder: Color(0xFFBAE0F7),
  icyInsetBg: Color(0xFFF6FBFF),
  goldOrnament: Color(0xFFD6A44C),
  goldHighlight: Color(0xFFF4CA64),
  goldTextAccent: Color(0xFF946610),
  emeraldSuccess: Color(0xFF16876B),
  dangerRed: Color(0xFFB71C1C),
  heroPillBg: Color(0xEBFFFFFF),
  heroPillBorder: Color(0xCCFFFFFF),
  heroPillText: Color(0xFF0E3B63),
  heroPillIconTint: Color(0xFF1162A3),
  heroCtaGradient: [Color(0xFFFFFFFF), Color(0xFFDFF1FD)],
  heroCtaBorder: Color(0xFFFFFFFF),
  headerImageAlpha: 1.0,
  headerScrimColor: Color(0x00000000),
  headerBottomFade: Color(0xFFEDF7FE),
  bottomLatticeAlpha: 0.92,
  heroCardScrimColor: Color(0x00000000),
);

const SkySanctuaryPalette kNightDarkSkyPalette = SkySanctuaryPalette(
  isDark: true,
  pageContainerBg: Color(0xFF0B1120),
  pageGradientColors: [
    Color(0xFF0E2138),
    Color(0xFF111C2E),
    Color(0xFF0B1120),
  ],
  inkPrimary: Color(0xFFF1F5F9),
  inkSubtitle: Color(0xFFA9C2D9),
  inkBody: Color(0xFFDCEBF8),
  inkMuted: Color(0xFF8CA5BE),
  sapphireHeroBase: Color(0xFF0E2A47),
  sapphireHeroBorder: Color(0xFF2D5580),
  sapphireAccent: Color(0xFF38BDF8),
  sapphireDeepAccent: Color(0xFF7CC8FA),
  sapphireIconTint: Color(0xFF7CC8FA),
  sapphireButtonGradient: [Color(0xFF1E77BA), Color(0xFF114B7F)],
  skyPillGradient: [Color(0xFF1E3A5C), Color(0xFF152C47)],
  skyPillBorder: Color(0xFF355982),
  pearlCardBg: Color(0xF515263B),
  pearlCardBorder: Color(0xFF27405E),
  pearlCardStrongBorder: Color(0xFF335276),
  frostedButtonBg: Color(0xE0172B44),
  frostedButtonBorder: Color(0xFF334E70),
  icyBadgeBg: Color(0xFF1E3755),
  icyChipBg: Color(0xF01A3350),
  icyChipBorder: Color(0xFF31537A),
  icyInsetBg: Color(0xFF101F33),
  goldOrnament: Color(0xFFFBBF24),
  goldHighlight: Color(0xFFFCD34D),
  goldTextAccent: Color(0xFFFBBF24),
  emeraldSuccess: Color(0xFF34D399),
  dangerRed: Color(0xFFF87171),
  heroPillBg: Color(0xEB13263E),
  heroPillBorder: Color(0x6B38BDF8),
  heroPillText: Color(0xFFF1F5F9),
  heroPillIconTint: Color(0xFF7CC8FA),
  heroCtaGradient: [Color(0xFF1E3E66), Color(0xFF142D4C)],
  heroCtaBorder: Color(0x8C4FB6F5),
  headerImageAlpha: 0.34,
  headerScrimColor: Color(0x940B1A2D),
  headerBottomFade: Color(0xFF111C2E),
  bottomLatticeAlpha: 0.16,
  heroCardScrimColor: Color(0x6B091D34),
);

const SkySanctuaryPalette kSepiaPaperSkyPalette = SkySanctuaryPalette(
  isDark: false,
  pageContainerBg: Color(0xFFF1E7D2),
  pageGradientColors: [
    Color(0xFFE6D6BA),
    Color(0xFFF1E7D2),
    Color(0xFFF7F0E1),
  ],
  inkPrimary: Color(0xFF3E2D1C),
  inkSubtitle: Color(0xFF6B5338),
  inkBody: Color(0xFF4D3924),
  inkMuted: Color(0xFF7C6449),
  sapphireHeroBase: Color(0xFF5D401E),
  sapphireHeroBorder: Color(0xFFCAAE7E),
  sapphireAccent: Color(0xFF8C6233),
  sapphireDeepAccent: Color(0xFF6F4D26),
  sapphireIconTint: Color(0xFF7D5D33),
  sapphireButtonGradient: [Color(0xFF8C6536), Color(0xFF634522)],
  skyPillGradient: [Color(0xFFEFE1C6), Color(0xFFDFC89F)],
  skyPillBorder: Color(0xFFCEB384),
  pearlCardBg: Color(0xF7FCF7EC),
  pearlCardBorder: Color(0xFFDCCCAE),
  pearlCardStrongBorder: Color(0xFFCBB68E),
  frostedButtonBg: Color(0xE6FAF4E6),
  frostedButtonBorder: Color(0xFFD6C4A3),
  icyBadgeBg: Color(0xFFEDE0C7),
  icyChipBg: Color(0xF0EADBC0),
  icyChipBorder: Color(0xFFD4BE96),
  icyInsetBg: Color(0xFFF4EBD8),
  goldOrnament: Color(0xFFA87D38),
  goldHighlight: Color(0xFFF4CA64),
  goldTextAccent: Color(0xFF805B1E),
  emeraldSuccess: Color(0xFF2B6F56),
  dangerRed: Color(0xFFA32626),
  heroPillBg: Color(0xF0FCF7EC),
  heroPillBorder: Color(0xFFD9C39B),
  heroPillText: Color(0xFF3E2D1C),
  heroPillIconTint: Color(0xFF7D5D33),
  heroCtaGradient: [Color(0xFFFFFAF0), Color(0xFFEDE0C7)],
  heroCtaBorder: Color(0xFFE2CCA4),
  headerImageAlpha: 0.54,
  headerScrimColor: Color(0x70EBDCC2),
  headerBottomFade: Color(0xFFF1E7D2),
  bottomLatticeAlpha: 0.32,
  heroCardScrimColor: Color(0x755D401E),
);

const SkySanctuaryPalette kEmeraldDarkSkyPalette = SkySanctuaryPalette(
  isDark: true,
  pageContainerBg: Color(0xFF061B16),
  pageGradientColors: [
    Color(0xFF06231C),
    Color(0xFF08271E),
    Color(0xFF041410),
  ],
  inkPrimary: Color(0xFFECFDF5),
  inkSubtitle: Color(0xFFA7D7C5),
  inkBody: Color(0xFFD1FAE5),
  inkMuted: Color(0xFF7CBBA5),
  sapphireHeroBase: Color(0xFF0A3D2E),
  sapphireHeroBorder: Color(0xFF28725A),
  sapphireAccent: Color(0xFF4BE0A8),
  sapphireDeepAccent: Color(0xFF34D399),
  sapphireIconTint: Color(0xFF6EE7B7),
  sapphireButtonGradient: [Color(0xFF177E5B), Color(0xFF0D523B)],
  skyPillGradient: [Color(0xFF144B3A), Color(0xFF0C3428)],
  skyPillBorder: Color(0xFF28735A),
  pearlCardBg: Color(0xF50B2B22),
  pearlCardBorder: Color(0xFF1D5443),
  pearlCardStrongBorder: Color(0xFF2B6F5A),
  frostedButtonBg: Color(0xE60E352A),
  frostedButtonBorder: Color(0xFF286C56),
  icyBadgeBg: Color(0xFF123F32),
  icyChipBg: Color(0xF210382C),
  icyChipBorder: Color(0xFF256550),
  icyInsetBg: Color(0xFF08221B),
  goldOrnament: Color(0xFFEBC351),
  goldHighlight: Color(0xFFF6D878),
  goldTextAccent: Color(0xFFEBC351),
  emeraldSuccess: Color(0xFF34D399),
  dangerRed: Color(0xFFF87171),
  heroPillBg: Color(0xED0A2E24),
  heroPillBorder: Color(0x73EBC351),
  heroPillText: Color(0xFFECFDF5),
  heroPillIconTint: Color(0xFFEBC351),
  heroCtaGradient: [Color(0xFF155743), Color(0xFF0E3B2E)],
  heroCtaBorder: Color(0x804BE0A8),
  headerImageAlpha: 0.36,
  headerScrimColor: Color(0x99061E18),
  headerBottomFade: Color(0xFF08271E),
  bottomLatticeAlpha: 0.18,
  heroCardScrimColor: Color(0x7006271E),
);

SkySanctuaryPalette skySanctuaryPaletteFor(ReadingThemeMode mode) {
  switch (mode) {
    case ReadingThemeMode.traditionalMushaf:
      return kTraditionalMushafSkyPalette;
    case ReadingThemeMode.dayLight:
      return kDayLightSkyPalette;
    case ReadingThemeMode.emeraldDark:
      return kEmeraldDarkSkyPalette;
    case ReadingThemeMode.nightDark:
      return kNightDarkSkyPalette;
    case ReadingThemeMode.sepiaPaper:
      return kSepiaPaperSkyPalette;
  }
}

ReadingThemeMode readingThemeModeOf(BuildContext context) {
  final ext = Theme.of(context).extension<SkySanctuaryPalette>();
  if (ext == null) return ReadingThemeMode.traditionalMushaf;
  if (ext.pageContainerBg == kEmeraldDarkSkyPalette.pageContainerBg) {
    return ReadingThemeMode.emeraldDark;
  }
  if (ext.pageContainerBg == kNightDarkSkyPalette.pageContainerBg) {
    return ReadingThemeMode.nightDark;
  }
  if (ext.pageContainerBg == kDayLightSkyPalette.pageContainerBg) {
    return ReadingThemeMode.dayLight;
  }
  if (ext.pageContainerBg == kSepiaPaperSkyPalette.pageContainerBg) {
    return ReadingThemeMode.sepiaPaper;
  }
  return ReadingThemeMode.traditionalMushaf;
}

@immutable
class MushafToolbarPalette {
  const MushafToolbarPalette({
    required this.skyTop,
    required this.skyBottom,
    required this.borderColor,
    required this.secondaryStripBg,
    required this.iconChipBg,
    required this.pillBg,
    required this.pillBorder,
    required this.accentColor,
    required this.goldHighlight,
    required this.contentColor,
    required this.headerImageAlpha,
    required this.headerColorFilter,
  });

  final Color skyTop;
  final Color skyBottom;
  final Color borderColor;
  final Color secondaryStripBg;
  final Color iconChipBg;
  final Color pillBg;
  final Color pillBorder;
  final Color accentColor;
  final Color goldHighlight;
  final Color contentColor;
  final double headerImageAlpha;
  final ColorFilter? headerColorFilter;
}

class GlobalThemeManager {
  GlobalThemeManager._();

  static bool isDark(ReadingThemeMode mode) =>
      mode == ReadingThemeMode.nightDark ||
      mode == ReadingThemeMode.emeraldDark;

  static MushafToolbarPalette toolbarPalette(ReadingThemeMode mode) {
    final base = mushafPaletteFor(mode);
    switch (mode) {
      case ReadingThemeMode.traditionalMushaf:
        return MushafToolbarPalette(
          skyTop: const Color(0xFFF3EAD4),
          skyBottom: const Color(0xFFFCF7E8),
          borderColor: const Color(0xFFDECBA2),
          secondaryStripBg: const Color(0xFFFFFDF7).withValues(alpha: 0.96),
          iconChipBg: const Color(0xFFFFFDF6).withValues(alpha: 0.92),
          pillBg: const Color(0xFFF3EAD4),
          pillBorder: const Color(0xFFD8C394),
          accentColor: const Color(0xFF176B50),
          goldHighlight: const Color(0xFFB8862B),
          contentColor: const Color(0xFF173A2C),
          headerImageAlpha: 0.24,
          headerColorFilter: headerColorFilter(mode),
        );
      case ReadingThemeMode.dayLight:
        return MushafToolbarPalette(
          skyTop: const Color(0xFFCDEAFD),
          skyBottom: const Color(0xFFE8F5FE),
          borderColor: const Color(0xFFBBDDF5),
          secondaryStripBg: const Color(0xFFF6FBFF).withValues(alpha: 0.96),
          iconChipBg: Colors.white.withValues(alpha: 0.88),
          pillBg: const Color(0xFFE5F3FD),
          pillBorder: const Color(0xFFC3E1F7),
          accentColor: const Color(0xFF1267A8),
          goldHighlight: const Color(0xFFC08420),
          contentColor: base.toolbarContent,
          headerImageAlpha: 0.28,
          headerColorFilter: null,
        );
      case ReadingThemeMode.emeraldDark:
        return MushafToolbarPalette(
          skyTop: const Color(0xFF061E18),
          skyBottom: const Color(0xFF0B2B22),
          borderColor: const Color(0xFF1E5744),
          secondaryStripBg: const Color(0xFF08221B).withValues(alpha: 0.96),
          iconChipBg: const Color(0xFF103D30).withValues(alpha: 0.92),
          pillBg: const Color(0xFF103D30),
          pillBorder: const Color(0xFF286E58),
          accentColor: const Color(0xFF34D399),
          goldHighlight: const Color(0xFFEBC351),
          contentColor: const Color(0xFFECFDF5),
          headerImageAlpha: 0.16,
          headerColorFilter: headerColorFilter(mode),
        );
      case ReadingThemeMode.nightDark:
        return MushafToolbarPalette(
          skyTop: const Color(0xFF0B1C31),
          skyBottom: const Color(0xFF152A44),
          borderColor: const Color(0xFF2B4668),
          secondaryStripBg: const Color(0xFF0E1D30).withValues(alpha: 0.96),
          iconChipBg: const Color(0xFF1A3352).withValues(alpha: 0.90),
          pillBg: const Color(0xFF19304C),
          pillBorder: const Color(0xFF2F4E73),
          accentColor: const Color(0xFF7CC8FA),
          goldHighlight: const Color(0xFFFBBF24),
          contentColor: base.toolbarContent,
          headerImageAlpha: 0.14,
          headerColorFilter: null,
        );
      case ReadingThemeMode.sepiaPaper:
        return MushafToolbarPalette(
          skyTop: const Color(0xFFE6D5B7),
          skyBottom: const Color(0xFFF3E9D4),
          borderColor: const Color(0xFFD4BF9B),
          secondaryStripBg: const Color(0xFFFAF3E4).withValues(alpha: 0.96),
          iconChipBg: const Color(0xFFFCF7EC).withValues(alpha: 0.92),
          pillBg: const Color(0xFFEDE0C7),
          pillBorder: const Color(0xFFD4BE96),
          accentColor: const Color(0xFF7D5D33),
          goldHighlight: const Color(0xFF9E702B),
          contentColor: base.toolbarContent,
          headerImageAlpha: 0.18,
          headerColorFilter: headerColorFilter(mode),
        );
    }
  }

  static ColorFilter? headerColorFilter(ReadingThemeMode mode) => switch (mode) {
        ReadingThemeMode.dayLight || ReadingThemeMode.nightDark => null,
        ReadingThemeMode.traditionalMushaf => _tintedDesaturatedFilter(
            const Color(0xFFE7DFC7), 0.30, 0.98, 0.45),
        ReadingThemeMode.emeraldDark => _tintedDesaturatedFilter(
            const Color(0xFF145C46), 0.16, 0.84, 0.80),
        ReadingThemeMode.sepiaPaper => _tintedDesaturatedFilter(
            const Color(0xFFD8BC92), 0.18, 0.92, 0.72),
      };

  static ColorFilter? heroCardColorFilter(ReadingThemeMode mode) =>
      switch (mode) {
        ReadingThemeMode.dayLight => null,
        ReadingThemeMode.traditionalMushaf => _tintedDesaturatedFilter(
            const Color(0xFF115842), 0.12, 0.78, 0.88),
        ReadingThemeMode.emeraldDark => _tintedDesaturatedFilter(
            const Color(0xFF0A4D38), 0.10, 0.70, 0.92),
        ReadingThemeMode.nightDark => _tintedDesaturatedFilter(
            const Color(0xFF102A4B), 0.32, 0.76, 0.72),
        ReadingThemeMode.sepiaPaper => _tintedDesaturatedFilter(
            const Color(0xFF6B4925), 0.10, 0.78, 0.90),
      };

  static ColorFilter? bottomLatticeColorFilter(ReadingThemeMode mode) =>
      switch (mode) {
        ReadingThemeMode.dayLight => null,
        ReadingThemeMode.traditionalMushaf => _tintedDesaturatedFilter(
            const Color(0xFFD9C598), 0.14, 0.94, 0.75),
        ReadingThemeMode.emeraldDark => _tintedDesaturatedFilter(
            const Color(0xFF175E47), 0.14, 0.75, 0.85),
        ReadingThemeMode.nightDark => _tintedDesaturatedFilter(
            const Color(0xFF1D4168), 0.30, 0.82, 0.65),
        ReadingThemeMode.sepiaPaper => _tintedDesaturatedFilter(
            const Color(0xFFC5A87E), 0.12, 0.90, 0.82),
      };

  static ColorFilter _tintedDesaturatedFilter(
    Color target,
    double saturation,
    double brightness,
    double strength,
  ) {
    final invSat = 1.0 - saturation;
    final rW = 0.2126 * invSat;
    final gW = 0.7152 * invSat;
    final bW = 0.0722 * invSat;
    final sat = <double>[
      rW + saturation, gW, bW, 0, 0,
      rW, gW + saturation, bW, 0, 0,
      rW, gW, bW + saturation, 0, 0,
      0, 0, 0, 1, 0,
    ];
    final keep = 1.0 - strength;
    final tr = target.r;
    final tg = target.g;
    final tb = target.b;
    final rf = (keep + strength * tr * 1.15) * brightness;
    final gf = (keep + strength * tg * 1.15) * brightness;
    final bf = (keep + strength * tb * 1.15) * brightness;
    final tint = <double>[
      rf, 0, 0, 0, tr * strength * 36.0,
      0, gf, 0, 0, tg * strength * 36.0,
      0, 0, bf, 0, tb * strength * 36.0,
      0, 0, 0, 1, 0,
    ];
    final out = List<double>.filled(20, 0);
    for (int r = 0; r < 4; r++) {
      final ro = r * 5;
      for (int c = 0; c < 4; c++) {
        out[ro + c] = tint[ro + 0] * sat[0 + c] +
            tint[ro + 1] * sat[5 + c] +
            tint[ro + 2] * sat[10 + c] +
            tint[ro + 3] * sat[15 + c];
      }
      out[ro + 4] = tint[ro + 0] * sat[4] +
          tint[ro + 1] * sat[9] +
          tint[ro + 2] * sat[14] +
          tint[ro + 3] * sat[19] +
          tint[ro + 4];
    }
    return ColorFilter.matrix(out);
  }
}

ThemeData buildMaterialTheme(ReadingThemeMode mode) {
  final ColorScheme colorScheme;
  final Color scaffoldBg;

  switch (mode) {
    case ReadingThemeMode.emeraldDark:
      colorScheme = const ColorScheme.dark(
        primary: Color(0xFF34D399),
        onPrimary: Color(0xFF041B14),
        primaryContainer: Color(0xFF103D30),
        onPrimaryContainer: Color(0xFFECFDF5),
        secondary: Color(0xFFEBC351),
        onSecondary: Color(0xFF1E1704),
        tertiary: Color(0xFF6EE7B7),
        surface: Color(0xFF0B2B22),
        onSurface: Color(0xFFECFDF5),
        surfaceContainerHighest: Color(0xFF103D30),
        outlineVariant: Color(0xFF1E5744),
      );
      scaffoldBg = const Color(0xFF061B16);
    case ReadingThemeMode.nightDark:
      colorScheme = const ColorScheme.dark(
        primary: kNoorRoyalPrimary,
        onPrimary: Color(0xFF06131F),
        primaryContainer: Color(0xFF16324F),
        onPrimaryContainer: Color(0xFFE0F2FE),
        secondary: kNoorRoyalSecondary,
        onSecondary: Color(0xFF071629),
        tertiary: kNoorGoldVibrant,
        surface: kNoorRoyalCard,
        onSurface: Color(0xFFF1F5F9),
        surfaceContainerHighest: kNoorRoyalSurfaceVariant,
        outlineVariant: kNoorRoyalOutline,
      );
      scaffoldBg = kNoorRoyalBg;
    case ReadingThemeMode.sepiaPaper:
      colorScheme = const ColorScheme.light(
        primary: Color(0xFF6A4F33),
        onPrimary: kSepiaPaper,
        primaryContainer: Color(0xFFE5D7BC),
        onPrimaryContainer: Color(0xFF3A2817),
        secondary: Color(0xFFB58E49),
        onSecondary: kSepiaInk,
        tertiary: Color(0xFF4E3822),
        surface: Color(0xFFF8F2E4),
        onSurface: kSepiaInk,
        outlineVariant: Color(0xFFDFD3BC),
      );
      scaffoldBg = kSepiaPaper;
    case ReadingThemeMode.dayLight:
      colorScheme = const ColorScheme.light(
        primary: kNoorPrimaryNavy,
        onPrimary: Colors.white,
        primaryContainer: Color(0xFFD9EEFC),
        onPrimaryContainer: kNoorPrimaryNavy,
        secondary: kNoorSkySecondary,
        onSecondary: Colors.white,
        tertiary: kNoorSkySecondary,
        surface: kPearlCard,
        onSurface: kNoorPrimaryNavy,
        surfaceContainerHighest: kNoorIcySurfaceVariant,
        outlineVariant: kNoorIcyOutline,
      );
      scaffoldBg = kNoorIcyBg;
    case ReadingThemeMode.traditionalMushaf:
      colorScheme = const ColorScheme.light(
        primary: kEmeraldDeep,
        onPrimary: Colors.white,
        primaryContainer: kEmeraldSoft,
        onPrimaryContainer: kEmeraldDeep,
        secondary: kGoldAccent,
        onSecondary: Color(0xFF241B07),
        tertiary: kEmeraldPrimary,
        surface: kIvoryCard,
        onSurface: kInkDark,
        surfaceContainerHighest: Color(0xFFF2EAD4),
        outlineVariant: Color(0xFFE2D5B5),
      );
      scaffoldBg = kIvoryPaper;
  }

  return ThemeData(
    useMaterial3: true,
    colorScheme: colorScheme,
    scaffoldBackgroundColor: scaffoldBg,
    fontFamily: 'Cairo',
    extensions: <ThemeExtension<dynamic>>[
      skySanctuaryPaletteFor(mode),
    ],
  );
}
