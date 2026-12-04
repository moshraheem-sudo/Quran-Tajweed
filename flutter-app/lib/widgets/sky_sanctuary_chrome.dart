import 'package:flutter/material.dart';
import '../theme/mushaf_theme.dart';
import 'downloads_hub_artwork.dart';

/// Legacy static defaults kept for non-themed const contexts;
/// all theme-reactive widgets should prefer `SkySanctuaryPalette.of(context)`.
class SkySanctuaryTokens {
  static const Color pageContainerBg = Color(0xFFEAF6FD);
  static const List<Color> pageGradientColors = [
    Color(0xFFDCF0FC),
    Color(0xFFEDF7FE),
    Color(0xFFF6FBFF),
  ];

  static const Color inkPrimary = Color(0xFF0E3B63);
  static const Color inkSubtitle = Color(0xFF47637B);
  static const Color inkBody = Color(0xFF2B4964);
  static const Color inkMuted = Color(0xFF5A7691);

  static const Color sapphireHeroBase = Color(0xFF0D5A9A);
  static const Color sapphireHeroBorder = Color(0xFFB3DCF6);
  static const Color sapphireAccent = Color(0xFF1577BE);
  static const Color sapphireDeepAccent = Color(0xFF1267A8);
  static const Color sapphireIconTint = Color(0xFF1162A3);

  static const List<Color> sapphireButtonGradient = [
    Color(0xFF1469AC),
    Color(0xFF0B4374),
  ];
  static const List<Color> skyPillGradient = [
    Color(0xFFCFE8FA),
    Color(0xFF9FD1F4),
  ];
  static const Color skyPillBorder = Color(0xFFB3D8F3);

  static Color get pearlCardBg => Colors.white.withValues(alpha: 0.96);
  static const Color pearlCardBorder = Color(0xFFD6E9F8);
  static const Color pearlCardStrongBorder = Color(0xFFC4DFF2);
  static Color get frostedButtonBg => Colors.white.withValues(alpha: 0.86);
  static const Color frostedButtonBorder = Color(0xFFC5E3F6);

  static const Color icyBadgeBg = Color(0xFFE4F2FC);
  static Color get icyChipBg => const Color(0xFFD6ECFB).withValues(alpha: 0.92);
  static const Color icyChipBorder = Color(0xFFBAE0F7);
  static const Color icyInsetBg = Color(0xFFF6FBFF);

  static const Color goldOrnament = Color(0xFFD6A44C);
  static const Color goldHighlight = Color(0xFFF4CA64);
  static const Color emeraldSuccess = Color(0xFF16876B);
  static const Color dangerRed = Color(0xFFB71C1C);

  static const double maxContentWidth = 680;
}

Widget applyOptionalColorFilter(ColorFilter? filter, Widget child) {
  if (filter == null) return child;
  return ColorFiltered(colorFilter: filter, child: child);
}

/// Theme-reactive full-bleed canvas with feathered bottom geometric lattice artwork and pinned status-bar scrim.
class SkySanctuaryPageScaffoldBox extends StatelessWidget {
  const SkySanctuaryPageScaffoldBox({super.key, required this.child});

  final Widget child;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    final mode = readingThemeModeOf(context);
    final topPad = MediaQuery.of(context).padding.top;
    return Container(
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
          child,
          Positioned(
            top: 0,
            left: 0,
            right: 0,
            height: topPad + 14,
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
        ],
      ),
    );
  }
}

/// Theme-reactive Sky & Mosque Dome section header with wrapped multiline title/subtitle and crisp backdrop.
class SkySanctuarySectionHeader extends StatelessWidget {
  const SkySanctuarySectionHeader({
    super.key,
    required this.title,
    required this.subtitle,
    required this.onBack,
    this.trailingActionIcon,
    this.trailingActionTooltip,
    this.onTrailingAction,
  });

  final String title;
  final String subtitle;
  final VoidCallback onBack;
  final IconData? trailingActionIcon;
  final String? trailingActionTooltip;
  final VoidCallback? onTrailingAction;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    final mode = readingThemeModeOf(context);
    final topPad = MediaQuery.of(context).padding.top;
    return ConstrainedBox(
      constraints: BoxConstraints(minHeight: 176 + topPad * 0.45),
      child: Stack(
        children: [
          Positioned.fill(
            child: DecoratedBox(
              decoration: BoxDecoration(
                gradient: LinearGradient(
                  begin: Alignment.topCenter,
                  end: Alignment.bottomCenter,
                  colors: [p.pageGradientColors.first, p.headerBottomFade],
                ),
              ),
            ),
          ),
          Positioned.fill(
            child: ShaderMask(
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
          ),
          if (p.headerScrimColor.a > 0)
            Positioned.fill(
              child: ColoredBox(color: p.headerScrimColor),
            ),
          Positioned(
            left: 0,
            right: 0,
            bottom: 0,
            height: 44,
            child: IgnorePointer(
              child: DecoratedBox(
                decoration: BoxDecoration(
                  gradient: LinearGradient(
                    begin: Alignment.topCenter,
                    end: Alignment.bottomCenter,
                    colors: [
                      Colors.transparent,
                      p.headerBottomFade.withValues(alpha: 0.94),
                    ],
                  ),
                ),
              ),
            ),
          ),
          SafeArea(
            bottom: false,
            child: Padding(
              padding: const EdgeInsets.fromLTRB(16, 8, 16, 12),
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      _FrostedCircleHeaderButton(
                        icon: Icons.arrow_back_rounded,
                        tooltip: 'رجوع',
                        onTap: onBack,
                      ),
                      if (trailingActionIcon != null && onTrailingAction != null)
                        _FrostedCircleHeaderButton(
                          icon: trailingActionIcon!,
                          tooltip: trailingActionTooltip ?? '',
                          onTap: onTrailingAction!,
                        ),
                    ],
                  ),
                  const SizedBox(height: 8),
                  ConstrainedBox(
                    constraints: const BoxConstraints(
                        maxWidth: SkySanctuaryTokens.maxContentWidth),
                    child: Container(
                      width: double.infinity,
                      padding: const EdgeInsets.symmetric(
                          horizontal: 18, vertical: 10),
                      decoration: BoxDecoration(
                        color: p.pearlCardBg
                            .withValues(alpha: p.isDark ? 0.78 : 0.74),
                        borderRadius: BorderRadius.circular(20),
                        border: Border.all(
                          color: p.pearlCardBorder.withValues(alpha: 0.78),
                        ),
                      ),
                      child: Column(
                        mainAxisSize: MainAxisSize.min,
                      children: [
                        Text(
                          title,
                          textAlign: TextAlign.center,
                          style: TextStyle(
                            fontFamily: 'Cairo',
                            fontWeight: FontWeight.w800,
                            fontSize: 21,
                            height: 1.32,
                            color: p.inkPrimary,
                          ),
                        ),
                        const SizedBox(height: 2),
                        Text(
                          subtitle,
                          textAlign: TextAlign.center,
                          style: TextStyle(
                            fontFamily: 'Cairo',
                            fontWeight: FontWeight.w600,
                            fontSize: 12.5,
                            height: 1.4,
                            color: p.inkSubtitle,
                          ),
                        ),
                        const SizedBox(height: 6),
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
          ),
        ],
      ),
    );
  }
}

class _FrostedCircleHeaderButton extends StatelessWidget {
  const _FrostedCircleHeaderButton({
    required this.icon,
    required this.tooltip,
    required this.onTap,
  });

  final IconData icon;
  final String tooltip;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    return Tooltip(
      message: tooltip,
      child: Material(
        color: p.frostedButtonBg,
        shape: CircleBorder(
          side: BorderSide(color: p.frostedButtonBorder),
        ),
        elevation: 2,
        shadowColor: const Color(0x330E3B63),
        child: InkWell(
          customBorder: const CircleBorder(),
          onTap: onTap,
          child: SizedBox(
            width: 44,
            height: 44,
            child: Icon(icon, color: p.inkPrimary, size: 22),
          ),
        ),
      ),
    );
  }
}

/// Theme-reactive hero card backed by the local lattice texture (`quran_card_background.png`).
class SkySapphireHeroCard extends StatelessWidget {
  const SkySapphireHeroCard({
    super.key,
    required this.child,
    this.borderRadius = 24,
  });

  final Widget child;
  final double borderRadius;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    final mode = readingThemeModeOf(context);
    return Center(
      child: ConstrainedBox(
        constraints:
            const BoxConstraints(maxWidth: SkySanctuaryTokens.maxContentWidth),
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16),
          child: Container(
            decoration: BoxDecoration(
              color: p.sapphireHeroBase,
              borderRadius: BorderRadius.circular(borderRadius),
              border: Border.all(color: p.sapphireHeroBorder),
              boxShadow: [
                BoxShadow(
                  color: p.sapphireHeroBase.withValues(alpha: 0.25),
                  blurRadius: 14,
                  offset: const Offset(0, 5),
                ),
              ],
            ),
            child: ClipRRect(
              borderRadius: BorderRadius.circular(borderRadius),
              child: Stack(
                children: [
                  Positioned.fill(
                    child: Opacity(
                      opacity: p.isDark ? 0.56 : 0.88,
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
                      child: ColoredBox(color: p.heroCardScrimColor),
                    ),
                  child,
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

/// Theme-reactive frosted stat pill inside hero cards — supports natural wrapping without clipping.
class SkyHeroStatPill extends StatelessWidget {
  const SkyHeroStatPill({
    super.key,
    required this.text,
    required this.icon,
  });

  final String text;
  final IconData icon;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    return Container(
      constraints: const BoxConstraints(minHeight: 40),
      padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 7),
      decoration: BoxDecoration(
        color: p.heroPillBg,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: p.heroPillBorder),
        boxShadow: const [
          BoxShadow(
            color: Color(0x160E3B63),
            blurRadius: 4,
            offset: Offset(0, 2),
          ),
        ],
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Icon(icon, size: 15, color: p.heroPillIconTint),
          const SizedBox(width: 5),
          Flexible(
            child: Text(
              text,
              softWrap: true,
              maxLines: 2,
              textAlign: TextAlign.center,
              style: TextStyle(
                fontFamily: 'Cairo',
                fontWeight: FontWeight.bold,
                fontSize: 11.5,
                height: 1.35,
                color: p.heroPillText,
              ),
            ),
          ),
        ],
      ),
    );
  }
}

/// Section label + count pill row.
class SkySectionLabelRow extends StatelessWidget {
  const SkySectionLabelRow({
    super.key,
    required this.title,
    required this.badgeText,
  });

  final String title;
  final String badgeText;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    return Center(
      child: ConstrainedBox(
        constraints:
            const BoxConstraints(maxWidth: SkySanctuaryTokens.maxContentWidth),
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 2),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                title,
                style: TextStyle(
                  fontFamily: 'Cairo',
                  fontWeight: FontWeight.bold,
                  fontSize: 14,
                  color: p.inkPrimary,
                ),
              ),
              Container(
                padding:
                    const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                decoration: BoxDecoration(
                  color: p.icyChipBg,
                  borderRadius: BorderRadius.circular(14),
                  border: Border.all(color: p.icyChipBorder),
                ),
                child: Text(
                  badgeText,
                  style: TextStyle(
                    fontFamily: 'Cairo',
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
    );
  }
}

/// Theme-reactive Frosted Pearl search bar.
class SkyPearlSearchField extends StatelessWidget {
  const SkyPearlSearchField({
    super.key,
    required this.controller,
    required this.hintText,
    required this.onChanged,
  });

  final TextEditingController controller;
  final String hintText;
  final ValueChanged<String> onChanged;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    return Center(
      child: ConstrainedBox(
        constraints:
            const BoxConstraints(maxWidth: SkySanctuaryTokens.maxContentWidth),
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16),
          child: Container(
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
            child: TextField(
              controller: controller,
              onChanged: onChanged,
              style: TextStyle(
                fontFamily: 'Cairo',
                fontSize: 14,
                color: p.inkPrimary,
              ),
              decoration: InputDecoration(
                hintText: hintText,
                hintStyle: TextStyle(
                  fontFamily: 'Cairo',
                  fontSize: 13,
                  color: p.inkMuted,
                ),
                prefixIcon: Icon(
                  Icons.search_rounded,
                  color: p.sapphireDeepAccent,
                ),
                suffixIcon: controller.text.isNotEmpty
                    ? IconButton(
                        onPressed: () {
                          controller.clear();
                          onChanged('');
                        },
                        icon: Icon(
                          Icons.clear_rounded,
                          color: p.inkSubtitle,
                        ),
                      )
                    : null,
                border: OutlineInputBorder(
                  borderRadius: BorderRadius.circular(20),
                  borderSide: BorderSide.none,
                ),
                focusedBorder: OutlineInputBorder(
                  borderRadius: BorderRadius.circular(20),
                  borderSide: BorderSide(
                    color: p.sapphireAccent,
                    width: 1.4,
                  ),
                ),
                contentPadding:
                    const EdgeInsets.symmetric(horizontal: 14, vertical: 14),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

/// Theme-reactive gradient compact badge pill ("ص ١", "قراءة").
class SkyGradientBadgePill extends StatelessWidget {
  const SkyGradientBadgePill({
    super.key,
    required this.text,
    this.icon,
  });

  final String text;
  final IconData? icon;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 7),
      decoration: BoxDecoration(
        gradient: LinearGradient(colors: p.skyPillGradient),
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: p.skyPillBorder),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          if (icon != null) ...[
            Icon(icon, size: 15, color: p.inkPrimary),
            const SizedBox(width: 5),
          ],
          Flexible(
            child: Text(
              text,
              maxLines: 2,
              softWrap: true,
              textAlign: TextAlign.center,
              style: TextStyle(
                fontFamily: 'Cairo',
                fontWeight: FontWeight.bold,
                fontSize: 12,
                color: p.inkPrimary,
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class SkySegmentedTabSpec {
  const SkySegmentedTabSpec({required this.title, required this.icon});

  final String title;
  final IconData icon;
}

/// Theme-reactive segmented tab capsule that wraps cleanly on narrow or large-text screens.
class SkySegmentedTabBar extends StatelessWidget {
  const SkySegmentedTabBar({
    super.key,
    required this.tabs,
    required this.selectedIndex,
    required this.onSelect,
  });

  final List<SkySegmentedTabSpec> tabs;
  final int selectedIndex;
  final ValueChanged<int> onSelect;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    final textScale = MediaQuery.textScalerOf(context).scale(14) / 14.0;
    return Center(
      child: ConstrainedBox(
        constraints:
            const BoxConstraints(maxWidth: SkySanctuaryTokens.maxContentWidth),
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16),
          child: Container(
            padding: const EdgeInsets.all(6),
            decoration: BoxDecoration(
              color: p.pearlCardBg,
              borderRadius: BorderRadius.circular(20),
              border: Border.all(color: p.pearlCardStrongBorder),
              boxShadow: const [
                BoxShadow(
                  color: Color(0x180E3B63),
                  blurRadius: 10,
                  offset: Offset(0, 3),
                ),
              ],
            ),
            child: LayoutBuilder(
              builder: (context, constraints) {
                final useEqualRow = tabs.length <= 4 &&
                    constraints.maxWidth >= 260 &&
                    textScale <= 1.35;
                final compactTabs = tabs.length >= 3;
                final denseTabs = tabs.length >= 4;
                const spacing = 4.0;

                Widget buildTabPill(int index) {
                  final spec = tabs[index];
                  final isSelected = index == selectedIndex;
                  return Material(
                    color: Colors.transparent,
                    borderRadius: BorderRadius.circular(15),
                    child: InkWell(
                      borderRadius: BorderRadius.circular(15),
                      onTap: () => onSelect(index),
                      child: Container(
                        constraints: const BoxConstraints(minHeight: 46),
                        padding: EdgeInsets.symmetric(
                          horizontal: denseTabs ? 4 : (compactTabs ? 5 : 10),
                          vertical: 8,
                        ),
                        decoration: BoxDecoration(
                          borderRadius: BorderRadius.circular(15),
                          gradient: isSelected
                              ? LinearGradient(
                                  colors: p.sapphireButtonGradient,
                                )
                              : null,
                        ),
                        child: Row(
                          mainAxisAlignment: MainAxisAlignment.center,
                          mainAxisSize:
                              useEqualRow ? MainAxisSize.max : MainAxisSize.min,
                          children: [
                            Icon(
                              spec.icon,
                              size: compactTabs ? 14 : 16,
                              color: isSelected
                                  ? Colors.white
                                  : p.sapphireDeepAccent,
                            ),
                            SizedBox(width: compactTabs ? 3 : 5),
                            Flexible(
                              child: Text(
                                spec.title,
                                maxLines: 2,
                                softWrap: true,
                                textAlign: TextAlign.center,
                                style: TextStyle(
                                  fontFamily: 'Cairo',
                                  fontWeight: isSelected
                                      ? FontWeight.bold
                                      : FontWeight.w600,
                                  fontSize: compactTabs ? 10.5 : 12.0,
                                  height: 1.25,
                                  color:
                                      isSelected ? Colors.white : p.inkPrimary,
                                ),
                              ),
                            ),
                          ],
                        ),
                      ),
                    ),
                  );
                }

                if (useEqualRow) {
                  return Row(
                    children: [
                      for (int index = 0; index < tabs.length; index++) ...[
                        if (index > 0) const SizedBox(width: spacing),
                        Expanded(child: buildTabPill(index)),
                      ],
                    ],
                  );
                }

                return SingleChildScrollView(
                  scrollDirection: Axis.horizontal,
                  child: Row(
                    children: [
                      for (int index = 0; index < tabs.length; index++) ...[
                        if (index > 0) const SizedBox(width: spacing),
                        ConstrainedBox(
                          constraints: const BoxConstraints(minWidth: 84),
                          child: buildTabPill(index),
                        ),
                      ],
                    ],
                  ),
                );
              },
            ),
          ),
        ),
      ),
    );
  }
}
