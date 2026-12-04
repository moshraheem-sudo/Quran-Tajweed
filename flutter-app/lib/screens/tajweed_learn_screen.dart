import 'package:flutter/material.dart';
import '../data/quran_repository.dart';
import '../engine/tajweed_engine.dart';
import '../models/quran_models.dart';
import '../theme/mushaf_theme.dart';
import '../widgets/sky_sanctuary_chrome.dart';

class TajweedLearnScreen extends StatefulWidget {
  const TajweedLearnScreen({super.key, required this.repository});
  final QuranRepository repository;

  @override
  State<TajweedLearnScreen> createState() => _TajweedLearnScreenState();
}

class _TajweedLearnScreenState extends State<TajweedLearnScreen> {
  TajweedFamily? _selectedFamily;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    final settings = widget.repository.settings;
    final palette = mushafPaletteFor(settings.themeMode);
    final config = TajweedRenderConfig(
      enabled: true,
      baseTextColor: palette.textPrimary,
      ayahNumberColor: palette.ayahNumberAccent,
      customRuleColors: settings.customRuleColors,
      disabledFamilies: const {},
      isDarkSurface: palette.isDark,
    );

    final allRules = widget.repository.tajweedRules;
    final rules = _selectedFamily == null
        ? allRules
        : allRules.where((r) => r.family == _selectedFamily).toList();
    final bottomPad = MediaQuery.of(context).padding.bottom;

    return Directionality(
      textDirection: TextDirection.rtl,
      child: Scaffold(
        backgroundColor: p.pageContainerBg,
        body: SkySanctuaryPageScaffoldBox(
          child: ListView(
            padding: EdgeInsets.only(bottom: bottomPad + 24),
            children: [
              SkySanctuarySectionHeader(
                title: 'تعلم أحكام التجويد',
                subtitle: 'دليل تفاعلي بالألوان والأمثلة القرآنية',
                onBack: () => Navigator.of(context).maybePop(),
              ),
              const SizedBox(height: 12),

              // Overview Hero Card
              SkySapphireHeroCard(
                child: Padding(
                  padding: const EdgeInsets.all(16),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        children: [
                          Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Row(
                                  children: [
                                    Container(
                                      width: 42,
                                      height: 42,
                                      decoration: BoxDecoration(
                                        color:
                                            Colors.white.withValues(alpha: 0.20),
                                        shape: BoxShape.circle,
                                      ),
                                      alignment: Alignment.center,
                                      child: Icon(
                                        Icons.school_rounded,
                                        color: p.goldHighlight,
                                        size: 22,
                                      ),
                                    ),
                                    const SizedBox(width: 10),
                                    Expanded(
                                      child: Column(
                                        crossAxisAlignment:
                                            CrossAxisAlignment.start,
                                        children: [
                                          const Text(
                                            'أحكام التجويد المصوّرة',
                                            style: TextStyle(
                                              fontFamily: 'Cairo',
                                              fontWeight: FontWeight.bold,
                                              fontSize: 17.5,
                                              color: Colors.white,
                                            ),
                                          ),
                                          Text(
                                            'مرتبطة تلقائياً بألوان مصحف التجويد',
                                            style: TextStyle(
                                              fontFamily: 'Cairo',
                                              fontWeight: FontWeight.bold,
                                              fontSize: 12,
                                              color: p.goldHighlight,
                                            ),
                                          ),
                                        ],
                                      ),
                                    ),
                                  ],
                                ),
                                const SizedBox(height: 6),
                                Text(
                                  'استعرض أحكام النون والميم والمدود والقلقلة واللامات برواية حفص عن عاصم مع شواهد قرآنية موثقة.',
                                  style: TextStyle(
                                    fontFamily: 'Cairo',
                                    fontSize: 11.5,
                                    height: 1.48,
                                    color: Colors.white.withValues(alpha: 0.92),
                                  ),
                                ),
                              ],
                            ),
                          ),
                          const SizedBox(width: 6),
                          Image.asset(
                            'assets/images/quran_rehal.png',
                            width: 92,
                            height: 80,
                            fit: BoxFit.contain,
                          ),
                        ],
                      ),
                      const SizedBox(height: 12),
                      Wrap(
                        spacing: 8,
                        runSpacing: 8,
                        children: [
                          SkyHeroStatPill(
                            text:
                                '${TajweedEngine.toArabicDigits(allRules.length)} حكماً',
                            icon: Icons.palette_rounded,
                          ),
                          SkyHeroStatPill(
                            text:
                                '${TajweedEngine.toArabicDigits(TajweedFamily.values.length)} أبواب',
                            icon: Icons.category_rounded,
                          ),
                          const SkyHeroStatPill(
                            text: 'أمثلة موثقة',
                            icon: Icons.menu_book_rounded,
                          ),
                        ],
                      ),
                    ],
                  ),
                ),
              ),
              const SizedBox(height: 12),

              // Family filter pills strip
              Center(
                child: ConstrainedBox(
                  constraints: const BoxConstraints(
                    maxWidth: SkySanctuaryTokens.maxContentWidth,
                  ),
                  child: SingleChildScrollView(
                    scrollDirection: Axis.horizontal,
                    padding:
                        const EdgeInsets.symmetric(horizontal: 16, vertical: 2),
                    child: Row(
                      children: [
                        _TajweedFilterPill(
                          label:
                              'الكل (${TajweedEngine.toArabicDigits(allRules.length)})',
                          selected: _selectedFamily == null,
                          onTap: () => setState(() => _selectedFamily = null),
                        ),
                        const SizedBox(width: 8),
                        ...TajweedFamily.values.map(
                          (fam) => Padding(
                            padding: const EdgeInsetsDirectional.only(end: 8),
                            child: _TajweedFilterPill(
                              label: fam.arabicLabel,
                              selected: _selectedFamily == fam,
                              onTap: () =>
                                  setState(() => _selectedFamily = fam),
                            ),
                          ),
                        ),
                      ],
                    ),
                  ),
                ),
              ),
              const SizedBox(height: 12),

              SkySectionLabelRow(
                title: _selectedFamily?.arabicLabel ?? 'جميع أحكام التجويد',
                badgeText: '${TajweedEngine.toArabicDigits(rules.length)} حكم',
              ),
              const SizedBox(height: 10),

              ...rules.map((rule) {
                final liveColor = widget.repository.tajweedEngine
                        .resolveColor(rule.code, config) ??
                    Color(rule.defaultColorValue);

                return Center(
                  child: ConstrainedBox(
                    constraints: const BoxConstraints(
                      maxWidth: SkySanctuaryTokens.maxContentWidth,
                    ),
                    child: Padding(
                      padding: const EdgeInsets.fromLTRB(16, 0, 16, 12),
                      child: Container(
                        padding: const EdgeInsets.all(16),
                        decoration: BoxDecoration(
                          color: p.pearlCardBg,
                          borderRadius: BorderRadius.circular(20),
                          border: Border.all(
                            color: liveColor.withValues(alpha: 0.45),
                            width: 1.2,
                          ),
                          boxShadow: const [
                            BoxShadow(
                              color: Color(0x180E3B63),
                              blurRadius: 8,
                              offset: Offset(0, 3),
                            ),
                          ],
                        ),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Row(
                              mainAxisAlignment: MainAxisAlignment.spaceBetween,
                              children: [
                                Expanded(
                                  child: Row(
                                    children: [
                                      Container(
                                        width: 34,
                                        height: 34,
                                        decoration: BoxDecoration(
                                          color:
                                              liveColor.withValues(alpha: 0.16),
                                          shape: BoxShape.circle,
                                        ),
                                        alignment: Alignment.center,
                                        child: Container(
                                          width: 18,
                                          height: 18,
                                          decoration: BoxDecoration(
                                            color: liveColor,
                                            shape: BoxShape.circle,
                                          ),
                                        ),
                                      ),
                                      const SizedBox(width: 10),
                                      Expanded(
                                        child: Column(
                                          crossAxisAlignment:
                                              CrossAxisAlignment.start,
                                          children: [
                                            Text(
                                              rule.arabicName,
                                              style: TextStyle(
                                                fontFamily: 'Cairo',
                                                fontWeight: FontWeight.bold,
                                                fontSize: 15.5,
                                                color: p.inkPrimary,
                                              ),
                                            ),
                                            Text(
                                              rule.englishName,
                                              style: TextStyle(
                                                fontFamily: 'Cairo',
                                                fontSize: 11,
                                                color: p.inkSubtitle,
                                              ),
                                            ),
                                          ],
                                        ),
                                      ),
                                    ],
                                  ),
                                ),
                                const SizedBox(width: 8),
                                Container(
                                  padding: const EdgeInsets.symmetric(
                                    horizontal: 9,
                                    vertical: 4,
                                  ),
                                  decoration: BoxDecoration(
                                    color: liveColor.withValues(alpha: 0.14),
                                    borderRadius: BorderRadius.circular(10),
                                    border: Border.all(
                                      color: liveColor.withValues(alpha: 0.25),
                                    ),
                                  ),
                                  child: Text(
                                    rule.maddDuration,
                                    style: TextStyle(
                                      fontFamily: 'Cairo',
                                      fontWeight: FontWeight.bold,
                                      fontSize: 11,
                                      color: liveColor,
                                    ),
                                  ),
                                ),
                              ],
                            ),
                            const SizedBox(height: 10),
                            Wrap(
                              spacing: 8,
                              runSpacing: 6,
                              children: [
                                Container(
                                  padding: const EdgeInsets.symmetric(
                                    horizontal: 9,
                                    vertical: 4,
                                  ),
                                  decoration: BoxDecoration(
                                    color: p.icyBadgeBg,
                                    borderRadius: BorderRadius.circular(8),
                                  ),
                                  child: Text(
                                    rule.contextType.arabicLabel,
                                    style: TextStyle(
                                      fontFamily: 'Cairo',
                                      fontSize: 11,
                                      fontWeight: FontWeight.w600,
                                      color: p.inkPrimary,
                                    ),
                                  ),
                                ),
                                Container(
                                  padding: const EdgeInsets.symmetric(
                                    horizontal: 9,
                                    vertical: 4,
                                  ),
                                  decoration: BoxDecoration(
                                    color: p.icyBadgeBg,
                                    borderRadius: BorderRadius.circular(8),
                                  ),
                                  child: Text(
                                    '${TajweedEngine.toArabicDigits(rule.occurrences)} موضع في المصحف',
                                    style: TextStyle(
                                      fontFamily: 'Cairo',
                                      fontSize: 11,
                                      fontWeight: FontWeight.w600,
                                      color: p.sapphireAccent,
                                    ),
                                  ),
                                ),
                              ],
                            ),
                            const SizedBox(height: 10),
                            Text(
                              rule.detailedExplanation,
                              style: TextStyle(
                                fontFamily: 'Cairo',
                                fontSize: 13,
                                height: 1.55,
                                color: p.inkBody,
                              ),
                            ),
                            const SizedBox(height: 10),
                            Container(
                              width: double.infinity,
                              padding: const EdgeInsets.all(12),
                              decoration: BoxDecoration(
                                color: liveColor.withValues(alpha: 0.08),
                                borderRadius: BorderRadius.circular(14),
                                border: Border.all(
                                  color: liveColor.withValues(alpha: 0.26),
                                ),
                              ),
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(
                                    'أمثلة قرآنية موثقة (${rule.exampleSurahAyah}):',
                                    style: TextStyle(
                                      fontFamily: 'Cairo',
                                      fontSize: 11,
                                      fontWeight: FontWeight.w600,
                                      color: p.inkSubtitle,
                                    ),
                                  ),
                                  const SizedBox(height: 4),
                                  Text(
                                    rule.exampleText,
                                    style: TextStyle(
                                      fontFamily: 'KFGQPCUthmanicHafs',
                                      fontSize: 21,
                                      color: liveColor,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                            const SizedBox(height: 8),
                            Text(
                              'المرجع: ${rule.referenceSource}',
                              style: TextStyle(
                                fontFamily: 'Cairo',
                                fontSize: 11,
                                color: p.inkSubtitle,
                              ),
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),
                );
              }),
            ],
          ),
        ),
      ),
    );
  }
}

class _TajweedFilterPill extends StatelessWidget {
  const _TajweedFilterPill({
    required this.label,
    required this.selected,
    required this.onTap,
  });

  final String label;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    return Material(
      color: selected ? Colors.transparent : p.pearlCardBg,
      borderRadius: BorderRadius.circular(18),
      elevation: selected ? 2.5 : 1,
      shadowColor: const Color(0x1C0E3B63),
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(18),
        child: Container(
          constraints: const BoxConstraints(minHeight: 40),
          padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 9),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(18),
            gradient: selected
                ? LinearGradient(colors: p.sapphireButtonGradient)
                : null,
            border: selected
                ? null
                : Border.all(color: p.pearlCardStrongBorder),
          ),
          alignment: Alignment.center,
          child: Text(
            label,
            style: TextStyle(
              fontFamily: 'Cairo',
              fontWeight: selected ? FontWeight.bold : FontWeight.w600,
              fontSize: 12,
              color: selected ? Colors.white : p.inkPrimary,
            ),
          ),
        ),
      ),
    );
  }
}
