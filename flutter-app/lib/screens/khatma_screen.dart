import 'package:flutter/material.dart';
import '../data/quran_repository.dart';
import '../engine/tajweed_engine.dart';
import '../models/noor_feature_models.dart';
import '../theme/mushaf_theme.dart';
import '../widgets/sky_sanctuary_chrome.dart';

/// 30-Juz Quran Khatmah Tracker Screen mirroring Android KhatmaScreen.kt 1:1
/// with theme-reactive Sky-Sanctuary materials across all 4 reading themes.
class KhatmaScreen extends StatelessWidget {
  const KhatmaScreen({
    super.key,
    required this.repository,
    required this.onOpenPage,
  });

  final QuranRepository repository;
  final ValueChanged<int> onOpenPage;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: repository,
      builder: (context, _) {
        final p = SkySanctuaryPalette.of(context);
        final metas = repository.getKhatmaJuzMetas();
        final progressMap = repository.khatmaProgress;
        final completedCount = repository.completedKhatmaJuzCount;
        final inProgressCount = metas.where((m) {
          final prog = progressMap[m.juzNumber];
          return prog != null && prog.status == KhatmaJuzStatus.inProgress;
        }).length;
        final remainingCount = (30 - completedCount).clamp(0, 30);
        final overallFraction = (completedCount / 30.0).clamp(0.0, 1.0);

        KhatmaJuzMeta? resumeMeta;
        int resumePageTarget = 1;
        bool hasStartedKhatma = false;
        if (metas.isNotEmpty) {
          final inProgressEntries = progressMap.values
              .where((prog) => !prog.isCompleted && prog.lastReadPage > 0)
              .toList()
            ..sort((a, b) => b.updatedAtMs.compareTo(a.updatedAtMs));
          if (inProgressEntries.isNotEmpty) {
            final latest = inProgressEntries.first;
            resumeMeta = metas.firstWhere(
              (m) => m.juzNumber == latest.juzNumber,
              orElse: () => metas.first,
            );
            resumePageTarget =
                latest.lastReadPage.clamp(resumeMeta.startPage, resumeMeta.endPage);
            hasStartedKhatma = true;
          } else {
            resumeMeta = metas.firstWhere(
              (m) => !(progressMap[m.juzNumber]?.isCompleted ?? false),
              orElse: () => metas.first,
            );
            resumePageTarget = resumeMeta.startPage;
            hasStartedKhatma = completedCount > 0;
          }
        }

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
                    title: 'الختمة القرآنية',
                    subtitle: 'متابعة يومية • ٣٠ جزءاً مستقلة',
                    onBack: () => Navigator.of(context).maybePop(),
                    trailingActionIcon: Icons.refresh_rounded,
                    trailingActionTooltip: 'بدء ختمة جديدة',
                    onTrailingAction: () => _confirmResetAll(context),
                  ),
                  const SizedBox(height: 12),

                  // Hero Progress Card
                  SkySapphireHeroCard(
                    child: Padding(
                      padding: const EdgeInsets.all(16),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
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
                                          width: 44,
                                          height: 44,
                                          decoration: BoxDecoration(
                                            color:
                                                Colors.white.withValues(alpha: 0.20),
                                            shape: BoxShape.circle,
                                          ),
                                          alignment: Alignment.center,
                                          child: Text(
                                            '${TajweedEngine.toArabicDigits((overallFraction * 100).round())}٪',
                                            style: TextStyle(
                                              fontFamily: 'Cairo',
                                              fontWeight: FontWeight.w800,
                                              fontSize: 13,
                                              color: p.goldHighlight,
                                            ),
                                          ),
                                        ),
                                        const SizedBox(width: 10),
                                        Expanded(
                                          child: Column(
                                            crossAxisAlignment:
                                                CrossAxisAlignment.start,
                                            children: [
                                              const Text(
                                                'تقدم الختمة الحالية',
                                                style: TextStyle(
                                                  fontFamily: 'Cairo',
                                                  fontWeight: FontWeight.bold,
                                                  fontSize: 18,
                                                  color: Colors.white,
                                                ),
                                              ),
                                              Text(
                                                'مكتمل ${TajweedEngine.toArabicDigits(completedCount)} من ٣٠ جزءاً',
                                                style: TextStyle(
                                                  fontFamily: 'Cairo',
                                                  fontWeight: FontWeight.bold,
                                                  fontSize: 12.5,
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
                                      completedCount == 30
                                          ? 'مبارك! أتممت قراءة القرآن الكريم كاملاً بفضل الله.'
                                          : 'قراءة الختمة منفصلة تماماً عن المصحف والفهرس — يُحفظ تقدمك بدقة عند القراءة من هذه الشاشة.',
                                      style: TextStyle(
                                        fontFamily: 'Cairo',
                                        fontSize: 11.5,
                                        height: 1.48,
                                        color:
                                            Colors.white.withValues(alpha: 0.92),
                                      ),
                                    ),
                                  ],
                                ),
                              ),
                              const SizedBox(width: 6),
                              Image.asset(
                                'assets/images/quran_rehal.png',
                                width: 96,
                                height: 82,
                                fit: BoxFit.contain,
                              ),
                            ],
                          ),
                          const SizedBox(height: 12),
                          ClipRRect(
                            borderRadius: BorderRadius.circular(4),
                            child: LinearProgressIndicator(
                              value: overallFraction,
                              minHeight: 8,
                              backgroundColor:
                                  Colors.white.withValues(alpha: 0.24),
                              color: p.goldHighlight,
                            ),
                          ),
                          const SizedBox(height: 12),
                          Wrap(
                            spacing: 8,
                            runSpacing: 8,
                            children: [
                              SkyHeroStatPill(
                                text:
                                    '${TajweedEngine.toArabicDigits(completedCount)} مكتمل',
                                icon: Icons.check_circle_rounded,
                              ),
                              SkyHeroStatPill(
                                text:
                                    '${TajweedEngine.toArabicDigits(inProgressCount)} قيد القراءة',
                                icon: Icons.schedule_rounded,
                              ),
                              SkyHeroStatPill(
                                text:
                                    '${TajweedEngine.toArabicDigits(remainingCount)} متبقي',
                                icon: Icons.layers_rounded,
                              ),
                            ],
                          ),
                          if (resumeMeta != null && completedCount < 30) ...[
                            const SizedBox(height: 12),
                            Material(
                              color: Colors.transparent,
                              borderRadius: BorderRadius.circular(22),
                              child: InkWell(
                                onTap: () => onOpenPage(resumePageTarget),
                                borderRadius: BorderRadius.circular(22),
                                child: Container(
                                  width: double.infinity,
                                  constraints:
                                      const BoxConstraints(minHeight: 48),
                                  padding: const EdgeInsets.symmetric(
                                      horizontal: 16, vertical: 11),
                                  decoration: BoxDecoration(
                                    gradient: LinearGradient(
                                      colors: p.heroCtaGradient,
                                    ),
                                    borderRadius: BorderRadius.circular(22),
                                    border: Border.all(
                                      color: p.heroCtaBorder,
                                    ),
                                    boxShadow: const [
                                      BoxShadow(
                                        color: Color(0x220E3B63),
                                        blurRadius: 6,
                                        offset: Offset(0, 2),
                                      ),
                                    ],
                                  ),
                                  child: Row(
                                    mainAxisAlignment: MainAxisAlignment.center,
                                    children: [
                                      Icon(
                                        Icons.menu_book_rounded,
                                        size: 18,
                                        color: p.heroPillIconTint,
                                      ),
                                      const SizedBox(width: 8),
                                      Flexible(
                                        child: Text(
                                          hasStartedKhatma
                                              ? 'متابعة الختمة: ${resumeMeta.arabicTitle} • صفحة ${TajweedEngine.toArabicDigits(resumePageTarget)}'
                                              : 'بدء الختمة: ${resumeMeta.arabicTitle} • صفحة ${TajweedEngine.toArabicDigits(resumePageTarget)}',
                                          maxLines: 1,
                                          overflow: TextOverflow.ellipsis,
                                          style: TextStyle(
                                            fontFamily: 'Cairo',
                                            fontSize: 12.5,
                                            fontWeight: FontWeight.bold,
                                            color: p.heroPillText,
                                          ),
                                        ),
                                      ),
                                      const SizedBox(width: 6),
                                      Icon(
                                        Icons.chevron_left_rounded,
                                        size: 18,
                                        color: p.heroPillIconTint,
                                      ),
                                    ],
                                  ),
                                ),
                              ),
                            ),
                          ],
                        ],
                      ),
                    ),
                  ),

                  const SizedBox(height: 14),
                  SkySectionLabelRow(
                    title: 'أجزاء الختمة الشريفة',
                    badgeText:
                        '${TajweedEngine.toArabicDigits(completedCount)} / ٣٠ مكتمل',
                  ),
                  const SizedBox(height: 10),

                  // 30 Ajza Cards
                  ...metas.map((meta) {
                    final prog = progressMap[meta.juzNumber];
                    final status = prog?.status ?? KhatmaJuzStatus.notStarted;
                    final resumePage = (prog != null && prog.lastReadPage > 0)
                        ? prog.lastReadPage
                        : meta.startPage;
                    final pct = prog?.percentageInt ?? 0;

                    final statusColor = status == KhatmaJuzStatus.completed
                        ? p.emeraldSuccess
                        : status == KhatmaJuzStatus.inProgress
                            ? p.sapphireAccent
                            : p.inkSubtitle;

                    final locationSubtitle = prog != null &&
                            !prog.isCompleted &&
                            prog.lastReadPage > 0
                        ? 'آخر موضع: ${prog.lastReadSurahName} • ص ${TajweedEngine.toArabicDigits(prog.lastReadPage)}'
                        : 'صفحة ${TajweedEngine.toArabicDigits(meta.startPage)} إلى ${TajweedEngine.toArabicDigits(meta.endPage)} • ${meta.startSurahName}';

                    return Center(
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
                            shadowColor: const Color(0x1C0E3B63),
                            child: InkWell(
                              onTap: () => onOpenPage(resumePage),
                              borderRadius: BorderRadius.circular(18),
                              child: Container(
                                padding: const EdgeInsets.symmetric(
                                  horizontal: 14,
                                  vertical: 12,
                                ),
                                decoration: BoxDecoration(
                                  borderRadius: BorderRadius.circular(18),
                                  border: Border.all(
                                    color: status == KhatmaJuzStatus.completed
                                        ? p.emeraldSuccess
                                            .withValues(alpha: 0.45)
                                        : p.pearlCardBorder,
                                    width: status == KhatmaJuzStatus.completed
                                        ? 1.3
                                        : 1,
                                  ),
                                ),
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Row(
                                      children: [
                                        Container(
                                          width: 42,
                                          height: 42,
                                          decoration: BoxDecoration(
                                            color: status ==
                                                    KhatmaJuzStatus.completed
                                                ? p.emeraldSuccess
                                                : p.icyBadgeBg,
                                            borderRadius:
                                                BorderRadius.circular(12),
                                          ),
                                          alignment: Alignment.center,
                                          child: Text(
                                            TajweedEngine.toArabicDigits(
                                                meta.juzNumber),
                                            style: TextStyle(
                                              fontFamily: 'Cairo',
                                              fontWeight: FontWeight.bold,
                                              fontSize: 14,
                                              color: status ==
                                                      KhatmaJuzStatus.completed
                                                  ? Colors.white
                                                  : p.inkPrimary,
                                            ),
                                          ),
                                        ),
                                        const SizedBox(width: 12),
                                        Expanded(
                                          child: Column(
                                            crossAxisAlignment:
                                                CrossAxisAlignment.start,
                                            children: [
                                              Row(
                                                children: [
                                                  Flexible(
                                                    child: Text(
                                                      meta.arabicTitle,
                                                      maxLines: 1,
                                                      overflow:
                                                          TextOverflow.ellipsis,
                                                      style: TextStyle(
                                                        fontFamily: 'Cairo',
                                                        fontSize: 15,
                                                        fontWeight:
                                                            FontWeight.bold,
                                                        color: p.inkPrimary,
                                                      ),
                                                    ),
                                                  ),
                                                  const SizedBox(width: 8),
                                                  Container(
                                                    padding: const EdgeInsets
                                                        .symmetric(
                                                      horizontal: 8,
                                                      vertical: 2,
                                                    ),
                                                    decoration: BoxDecoration(
                                                      color: statusColor
                                                          .withValues(
                                                              alpha: 0.13),
                                                      borderRadius:
                                                          BorderRadius.circular(
                                                              10),
                                                    ),
                                                    child: Text(
                                                      status ==
                                                              KhatmaJuzStatus
                                                                  .inProgress
                                                          ? '${status.arabicLabel} ${TajweedEngine.toArabicDigits(pct)}٪'
                                                          : status.arabicLabel,
                                                      style: TextStyle(
                                                        fontFamily: 'Cairo',
                                                        fontSize: 10.5,
                                                        fontWeight:
                                                            FontWeight.bold,
                                                        color: statusColor,
                                                      ),
                                                    ),
                                                  ),
                                                ],
                                              ),
                                              const SizedBox(height: 2),
                                              Text(
                                                locationSubtitle,
                                                maxLines: 1,
                                                overflow: TextOverflow.ellipsis,
                                                style: TextStyle(
                                                  fontFamily: 'Cairo',
                                                  fontSize: 11.5,
                                                  color: p.sapphireAccent,
                                                ),
                                              ),
                                            ],
                                          ),
                                        ),
                                        if (status !=
                                            KhatmaJuzStatus.notStarted)
                                          IconButton(
                                            tooltip: 'إعادة ضبط الجزء',
                                            onPressed: () =>
                                                _confirmResetJuz(context, meta),
                                            icon: Icon(
                                              Icons.refresh_rounded,
                                              size: 19,
                                              color: p.inkSubtitle,
                                            ),
                                          ),
                                        IconButton(
                                          tooltip:
                                              status == KhatmaJuzStatus.completed
                                                  ? 'إلغاء الإتمام'
                                                  : 'تحديد كمكتمل',
                                          onPressed: () => repository
                                              .toggleKhatmaJuzCompleted(
                                                  meta.juzNumber),
                                          icon: Icon(
                                            status == KhatmaJuzStatus.completed
                                                ? Icons.check_circle_rounded
                                                : Icons
                                                    .radio_button_unchecked_rounded,
                                            color: status ==
                                                    KhatmaJuzStatus.completed
                                                ? p.emeraldSuccess
                                                : p.goldOrnament,
                                          ),
                                        ),
                                      ],
                                    ),
                                    if (status == KhatmaJuzStatus.inProgress &&
                                        prog != null) ...[
                                      const SizedBox(height: 8),
                                      ClipRRect(
                                        borderRadius: BorderRadius.circular(3),
                                        child: LinearProgressIndicator(
                                          value: prog.progressFraction
                                              .clamp(0.0, 1.0),
                                          minHeight: 6,
                                          color: p.sapphireAccent,
                                          backgroundColor: p.icyBadgeBg,
                                        ),
                                      ),
                                    ],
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
            ),
          ),
        );
      },
    );
  }

  void _confirmResetAll(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    showDialog<void>(
      context: context,
      builder: (ctx) => Directionality(
        textDirection: TextDirection.rtl,
        child: AlertDialog(
          backgroundColor: p.pearlCardBg,
          title: Text(
            'بدء ختمة جديدة',
            style: TextStyle(
              fontFamily: 'Cairo',
              fontWeight: FontWeight.bold,
              color: p.inkPrimary,
            ),
          ),
          content: Text(
            'هل أنت متأكد من رغبتك في تصفير تقدم جميع الأجزاء والبدء في ختمة قرآنية جديدة من البداية؟',
            style: TextStyle(
              fontFamily: 'Cairo',
              color: p.inkBody,
            ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(ctx),
              child: Text(
                'إلغاء',
                style: TextStyle(
                  fontFamily: 'Cairo',
                  color: p.inkSubtitle,
                ),
              ),
            ),
            TextButton(
              onPressed: () {
                Navigator.pop(ctx);
                repository.resetAllKhatma();
              },
              child: Text(
                'بدء من جديد',
                style: TextStyle(
                  fontFamily: 'Cairo',
                  fontWeight: FontWeight.bold,
                  color: p.sapphireAccent,
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }

  void _confirmResetJuz(BuildContext context, KhatmaJuzMeta meta) {
    final p = SkySanctuaryPalette.of(context);
    showDialog<void>(
      context: context,
      builder: (ctx) => Directionality(
        textDirection: TextDirection.rtl,
        child: AlertDialog(
          backgroundColor: p.pearlCardBg,
          title: Text(
            'إعادة ضبط ${meta.arabicTitle}',
            style: TextStyle(
              fontFamily: 'Cairo',
              fontWeight: FontWeight.bold,
              color: p.inkPrimary,
            ),
          ),
          content: Text(
            'هل ترغب في إعادة تعيين تقدم هذا الجزء والبدء فيه من جديد؟',
            style: TextStyle(
              fontFamily: 'Cairo',
              color: p.inkBody,
            ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(ctx),
              child: Text(
                'إلغاء',
                style: TextStyle(
                  fontFamily: 'Cairo',
                  color: p.inkSubtitle,
                ),
              ),
            ),
            TextButton(
              onPressed: () {
                Navigator.pop(ctx);
                repository.resetKhatmaJuz(meta.juzNumber);
              },
              child: Text(
                'إعادة ضبط',
                style: TextStyle(
                  fontFamily: 'Cairo',
                  fontWeight: FontWeight.bold,
                  color: p.sapphireAccent,
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
