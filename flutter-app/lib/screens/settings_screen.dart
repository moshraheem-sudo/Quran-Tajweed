import 'package:flutter/material.dart';
import '../data/quran_repository.dart';
import '../engine/tajweed_engine.dart';
import '../models/quran_models.dart';
import '../services/app_update_manager.dart';
import '../theme/mushaf_theme.dart';
import '../widgets/sky_sanctuary_chrome.dart';

class SettingsScreen extends StatefulWidget {
  const SettingsScreen({super.key, required this.repository});
  final QuranRepository repository;

  @override
  State<SettingsScreen> createState() => _SettingsScreenState();
}

class _SettingsScreenState extends State<SettingsScreen> {
  bool _isCheckingUpdate = false;
  AppReleaseInfo? _checkedRelease;
  String? _updateError;

  Future<void> _checkUpdates() async {
    if (_isCheckingUpdate) return;
    setState(() {
      _isCheckingUpdate = true;
      _updateError = null;
    });
    try {
      final info = await AppUpdateManager.checkForUpdate();
      if (!mounted) return;
      setState(() {
        _isCheckingUpdate = false;
        _checkedRelease = info;
      });
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _isCheckingUpdate = false;
        _updateError = 'تعذر التحقق من التحديثات حالياً';
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final repository = widget.repository;
    return ListenableBuilder(
      listenable: repository,
      builder: (context, _) {
        final s = repository.settings;
        final p = SkySanctuaryPalette.of(context);
        final bottomPad = MediaQuery.of(context).padding.bottom;
        ReciterInfo? activeReciter;
        for (final rec in repository.reciters) {
          if (rec.id == s.selectedReciterId) {
            activeReciter = rec;
            break;
          }
        }

        return Directionality(
          textDirection: TextDirection.rtl,
          child: Scaffold(
            backgroundColor: p.pageContainerBg,
            body: SkySanctuaryPageScaffoldBox(
              child: ListView(
                padding: EdgeInsets.only(bottom: bottomPad + 24),
                children: [
                  SkySanctuarySectionHeader(
                    title: 'إعدادات القراءة والتلاوة',
                    subtitle: 'المظهر • التجويد • التلاوة والتحديثات',
                    onBack: () => Navigator.of(context).maybePop(),
                  ),
                  const SizedBox(height: 12),

                  // Overview Hero Card
                  SkySapphireHeroCard(
                    borderRadius: 22,
                    child: Padding(
                      padding: const EdgeInsets.symmetric(
                          horizontal: 16, vertical: 14),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          Row(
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
                                  Icons.tune_rounded,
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
                                      'تخصيص تجربة المصحف والتلاوة',
                                      maxLines: 2,
                                      style: TextStyle(
                                        fontFamily: 'Cairo',
                                        fontWeight: FontWeight.bold,
                                        fontSize: 15,
                                        height: 1.3,
                                        color: Colors.white,
                                      ),
                                    ),
                                    const SizedBox(height: 2),
                                    Text(
                                      '${s.themeMode.arabicName} • ${activeReciter?.arabicName ?? 'القارئ الافتراضي'}',
                                      maxLines: 2,
                                      style: TextStyle(
                                        fontFamily: 'Cairo',
                                        fontSize: 12,
                                        height: 1.35,
                                        color:
                                            Colors.white.withValues(alpha: 0.92),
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
                            children: [
                              SkyHeroStatPill(
                                text: s.themeMode.arabicName,
                                icon: Icons.palette_rounded,
                              ),
                              SkyHeroStatPill(
                                text: s.tajweedEnabled
                                    ? 'التجويد مفعّل'
                                    : 'التجويد غير مفعّل',
                                icon: Icons.auto_awesome_rounded,
                              ),
                              SkyHeroStatPill(
                                text:
                                    'تكبير ${TajweedEngine.toArabicDigits((s.pageScale * 100).round())}٪',
                                icon: Icons.zoom_in_rounded,
                              ),
                            ],
                          ),
                        ],
                      ),
                    ),
                  ),
                  const SizedBox(height: 12),

                  const SkySectionLabelRow(
                    title: 'أقسام الإعدادات',
                    badgeText: '٦ أقسام',
                  ),
                  const SizedBox(height: 10),

                  // 1. Reading Themes
                  _SettingsSectionCard(
                    title: 'أنماط القراءة والثيمات',
                    subtitle: s.themeMode.arabicName,
                    icon: Icons.palette_rounded,
                    child: Column(
                      children: ReadingThemeMode.values.map((mode) {
                        final selected = s.themeMode == mode;
                        final pal = mushafPaletteFor(mode);
                        return Padding(
                          padding: const EdgeInsets.only(bottom: 8),
                          child: Material(
                            color: selected ? p.icyChipBg : p.icyInsetBg,
                            borderRadius: BorderRadius.circular(14),
                            child: InkWell(
                              onTap: () => repository
                                  .updateSettings(s.copyWith(themeMode: mode)),
                              borderRadius: BorderRadius.circular(14),
                              child: Container(
                                padding: const EdgeInsets.all(12),
                                decoration: BoxDecoration(
                                  borderRadius: BorderRadius.circular(14),
                                  border: Border.all(
                                    color: selected
                                        ? p.sapphireAccent
                                        : p.pearlCardBorder,
                                    width: selected ? 1.6 : 1.0,
                                  ),
                                ),
                                child: Row(
                                  children: [
                                    Container(
                                      width: 36,
                                      height: 36,
                                      decoration: BoxDecoration(
                                        color: pal.pageBackground,
                                        shape: BoxShape.circle,
                                        border: Border.all(
                                            color: pal.ornamentGold, width: 2),
                                      ),
                                      child: selected
                                          ? Icon(
                                              Icons.check_rounded,
                                              size: 18,
                                              color: pal.ornamentPrimary,
                                            )
                                          : null,
                                    ),
                                    const SizedBox(width: 12),
                                    Expanded(
                                      child: Column(
                                        crossAxisAlignment:
                                            CrossAxisAlignment.start,
                                        children: [
                                          Text(
                                            mode.arabicName,
                                            style: TextStyle(
                                              fontFamily: 'Cairo',
                                              fontWeight: FontWeight.bold,
                                              fontSize: 13.5,
                                              color: p.inkPrimary,
                                            ),
                                          ),
                                          Text(
                                            mode.subtitle,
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
                              ),
                            ),
                          ),
                        );
                      }).toList(),
                    ),
                  ),
                  const SizedBox(height: 12),

                  // 2. Display & Reading Behavior
                  _SettingsSectionCard(
                    title: 'خيارات العرض والقراءة',
                    subtitle: 'التجويد • الزخارف • التكبير',
                    icon: Icons.tune_rounded,
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        _SettingSwitchRow(
                          title: 'تفعيل ألوان أحكام التجويد',
                          subtitle:
                              'تلوين الحروف وفق المصدر المعتمد دون تعديل النص القرآني',
                          value: s.tajweedEnabled,
                          onChanged: (v) => repository
                              .updateSettings(s.copyWith(tajweedEnabled: v)),
                        ),
                        Divider(color: p.pearlCardBorder),
                        _SettingSwitchRow(
                          title: 'إظهار الإطارات والزخارف الإسلامية',
                          subtitle:
                              'إطار المصحف وزخارف رؤوس السور وأرقام الصفحات',
                          value: s.ornamentsEnabled,
                          onChanged: (v) => repository
                              .updateSettings(s.copyWith(ornamentsEnabled: v)),
                        ),
                        Divider(color: p.pearlCardBorder),
                        _SettingSwitchRow(
                          title: 'إخفاء شريط الأدوات تلقائياً',
                          subtitle:
                              'القراءة بملء الشاشة مع إمكانية الاستعادة بلمسة',
                          value: s.autoHideToolbar,
                          onChanged: (v) => repository
                              .updateSettings(s.copyWith(autoHideToolbar: v)),
                        ),
                        const SizedBox(height: 10),
                        Text(
                          'تكبير صفحة المصحف: ${(s.pageScale * 100).round()}%',
                          style: TextStyle(
                            fontFamily: 'Cairo',
                            fontWeight: FontWeight.bold,
                            fontSize: 13,
                            color: p.inkPrimary,
                          ),
                        ),
                        SliderTheme(
                          data: SliderTheme.of(context).copyWith(
                            activeTrackColor: p.sapphireAccent,
                            inactiveTrackColor: p.icyBadgeBg,
                            thumbColor: p.sapphireDeepAccent,
                          ),
                          child: Slider(
                            value: s.pageScale.clamp(0.85, 1.6),
                            min: 0.85,
                            max: 1.6,
                            onChanged: (v) => repository
                                .updateSettings(s.copyWith(pageScale: v)),
                          ),
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(height: 12),

                  // 3. Tajweed Families
                  _SettingsSectionCard(
                    title: 'تخصيص عائلات أحكام التجويد',
                    subtitle: 'تفعيل أو إيقاف عائلات الأحكام',
                    icon: Icons.color_lens_rounded,
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: [
                        Text(
                          'تفعيل أو إيقاف عائلات الأحكام:',
                          style: TextStyle(
                            fontFamily: 'Cairo',
                            fontWeight: FontWeight.bold,
                            fontSize: 13,
                            color: p.inkPrimary,
                          ),
                        ),
                        const SizedBox(height: 10),
                        ...List.generate(
                          (TajweedFamily.values.length / 2).ceil(),
                          (rowIndex) {
                            final start = rowIndex * 2;
                            final end =
                                (start + 2).clamp(0, TajweedFamily.values.length);
                            final rowItems =
                                TajweedFamily.values.sublist(start, end);
                            return Padding(
                              padding: EdgeInsets.only(
                                bottom: end < TajweedFamily.values.length ? 8 : 0,
                              ),
                              child: Row(
                                children: [
                                  for (int i = 0; i < rowItems.length; i++) ...[
                                    if (i > 0) const SizedBox(width: 8),
                                    Expanded(
                                      child: _SkyToggleGridButton(
                                        label: rowItems[i].arabicLabel,
                                        selected: !s.disabledFamilies
                                            .contains(rowItems[i]),
                                        onTap: () {
                                          final fam = rowItems[i];
                                          final enabled = !s.disabledFamilies
                                              .contains(fam);
                                          final next = Set<TajweedFamily>.from(
                                              s.disabledFamilies);
                                          if (!enabled) {
                                            next.remove(fam);
                                          } else {
                                            next.add(fam);
                                          }
                                          repository.updateSettings(
                                            s.copyWith(disabledFamilies: next),
                                          );
                                        },
                                      ),
                                    ),
                                  ],
                                ],
                              ),
                            );
                          },
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(height: 12),

                  // 4. Default Reciter
                  _SettingsSectionCard(
                    title: 'القارئ الافتراضي للتلاوة',
                    subtitle: activeReciter?.arabicName ?? 'اختيار القارئ',
                    icon: Icons.record_voice_over_rounded,
                    child: Column(
                      children: repository.reciters.map((rec) {
                        final selected = s.selectedReciterId == rec.id;
                        return Padding(
                          padding: const EdgeInsets.only(bottom: 8),
                          child: Material(
                            color: selected ? p.icyChipBg : p.icyInsetBg,
                            borderRadius: BorderRadius.circular(14),
                            child: InkWell(
                              onTap: () => repository.updateSettings(
                                  s.copyWith(selectedReciterId: rec.id)),
                              borderRadius: BorderRadius.circular(14),
                              child: Container(
                                padding: const EdgeInsets.all(12),
                                decoration: BoxDecoration(
                                  borderRadius: BorderRadius.circular(14),
                                  border: Border.all(
                                    color: selected
                                        ? p.sapphireAccent
                                        : p.pearlCardBorder,
                                    width: selected ? 1.5 : 1.0,
                                  ),
                                ),
                                child: Row(
                                  children: [
                                    Expanded(
                                      child: Column(
                                        crossAxisAlignment:
                                            CrossAxisAlignment.start,
                                        children: [
                                          Text(
                                            rec.arabicName,
                                            style: TextStyle(
                                              fontFamily: 'Cairo',
                                              fontWeight: FontWeight.bold,
                                              fontSize: 13.5,
                                              color: p.inkPrimary,
                                            ),
                                          ),
                                          Text(
                                            '${rec.style} • ${rec.bitrate}',
                                            style: TextStyle(
                                              fontFamily: 'Cairo',
                                              fontSize: 11.5,
                                              color: p.inkSubtitle,
                                            ),
                                          ),
                                        ],
                                      ),
                                    ),
                                    if (selected)
                                      Container(
                                        width: 28,
                                        height: 28,
                                        decoration: BoxDecoration(
                                          color: p.sapphireAccent,
                                          shape: BoxShape.circle,
                                        ),
                                        alignment: Alignment.center,
                                        child: Icon(
                                          Icons.check_rounded,
                                          color: p.isDark
                                              ? const Color(0xFF0B1120)
                                              : Colors.white,
                                          size: 16,
                                        ),
                                      ),
                                  ],
                                ),
                              ),
                            ),
                          ),
                        );
                      }).toList(),
                    ),
                  ),
                  const SizedBox(height: 12),

                  // 5. Reset Settings
                  _SettingsSectionCard(
                    title: 'إعادة ضبط الإعدادات',
                    subtitle: 'استعادة القيم الافتراضية للتطبيق',
                    icon: Icons.restart_alt_rounded,
                    iconTint: p.dangerRed,
                    iconBg: p.dangerRed.withValues(alpha: 0.14),
                    child: SizedBox(
                      width: double.infinity,
                      height: 48,
                      child: OutlinedButton.icon(
                        onPressed: () =>
                            repository.updateSettings(const ReadingSettings()),
                        style: OutlinedButton.styleFrom(
                          foregroundColor: p.dangerRed,
                          side: BorderSide(
                            color: p.dangerRed.withValues(alpha: 0.48),
                          ),
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(14),
                          ),
                        ),
                        icon: const Icon(Icons.restart_alt_rounded),
                        label: const Text(
                          'استعادة جميع الإعدادات الافتراضية',
                          style: TextStyle(
                              fontFamily: 'Cairo', fontWeight: FontWeight.bold),
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(height: 12),

                  // 6. About & Official Updates
                  _SettingsSectionCard(
                    title: 'حول التطبيق والتحديثات',
                    subtitle: 'الإصدار ${AppUpdateManager.currentVersion}',
                    icon: Icons.system_update_rounded,
                    iconTint: p.goldTextAccent,
                    iconBg: p.goldOrnament.withValues(alpha: 0.18),
                    borderColor: p.goldOrnament.withValues(alpha: 0.60),
                    child: Column(
                      children: [
                        Container(
                          decoration: BoxDecoration(
                            shape: BoxShape.circle,
                            border: Border.all(
                              color: p.goldOrnament,
                              width: 2,
                            ),
                          ),
                          child: ClipOval(
                            child: Image.asset(
                              'assets/icon.png',
                              width: 60,
                              height: 60,
                              fit: BoxFit.cover,
                            ),
                          ),
                        ),
                        const SizedBox(height: 8),
                        Text(
                          'صوت القرآن',
                          textAlign: TextAlign.center,
                          style: TextStyle(
                            fontFamily: 'Cairo',
                            fontSize: 17,
                            fontWeight: FontWeight.w800,
                            color: p.inkPrimary,
                          ),
                        ),
                        const SizedBox(height: 2),
                        Text(
                          'الإصدار الحالي: ${AppUpdateManager.currentVersion} • مصحف المدينة المنورة',
                          textAlign: TextAlign.center,
                          style: TextStyle(
                            fontFamily: 'Cairo',
                            fontSize: 12,
                            fontWeight: FontWeight.w600,
                            color: p.inkSubtitle,
                          ),
                        ),
                        const SizedBox(height: 10),
                        InkWell(
                          onTap: () => AppUpdateManager.copyAndNotifyUrl(
                            context,
                            AppUpdateManager.repoUrl,
                            'الموقع الرسمي للتحديثات',
                          ),
                          borderRadius: BorderRadius.circular(12),
                          child: Container(
                            constraints: const BoxConstraints(minHeight: 48),
                            padding: const EdgeInsets.symmetric(
                                horizontal: 14, vertical: 10),
                            decoration: BoxDecoration(
                              color: p.icyBadgeBg,
                              borderRadius: BorderRadius.circular(12),
                              border: Border.all(color: p.icyChipBorder),
                            ),
                            child: Row(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                Icon(
                                  Icons.open_in_new_rounded,
                                  size: 16,
                                  color: p.sapphireDeepAccent,
                                ),
                                const SizedBox(width: 8),
                                Flexible(
                                  child: Text(
                                    'الموقع الرسمي للتحديثات',
                                    textAlign: TextAlign.center,
                                    style: TextStyle(
                                      fontFamily: 'Cairo',
                                      fontSize: 12.5,
                                      fontWeight: FontWeight.bold,
                                      color: p.inkPrimary,
                                    ),
                                  ),
                                ),
                              ],
                            ),
                          ),
                        ),
                        const SizedBox(height: 12),
                        SizedBox(
                          width: double.infinity,
                          child: Material(
                            color: Colors.transparent,
                            borderRadius: BorderRadius.circular(14),
                            child: InkWell(
                              onTap: _isCheckingUpdate ? null : _checkUpdates,
                              borderRadius: BorderRadius.circular(14),
                              child: Container(
                                constraints: const BoxConstraints(minHeight: 48),
                                padding: const EdgeInsets.symmetric(
                                    vertical: 12, horizontal: 16),
                                decoration: BoxDecoration(
                                  gradient: LinearGradient(
                                    colors: p.sapphireButtonGradient,
                                  ),
                                  borderRadius: BorderRadius.circular(14),
                                ),
                                alignment: Alignment.center,
                                child: Row(
                                  mainAxisSize: MainAxisSize.min,
                                  children: [
                                    if (_isCheckingUpdate) ...[
                                      const SizedBox(
                                        width: 16,
                                        height: 16,
                                        child: CircularProgressIndicator(
                                          strokeWidth: 2,
                                          color: Colors.white,
                                        ),
                                      ),
                                      const SizedBox(width: 8),
                                      const Flexible(
                                        child: Text(
                                          'جاري التحقق من التحديثات...',
                                          textAlign: TextAlign.center,
                                          style: TextStyle(
                                            fontFamily: 'Cairo',
                                            fontWeight: FontWeight.bold,
                                            fontSize: 13,
                                            color: Colors.white,
                                          ),
                                        ),
                                      ),
                                    ] else ...[
                                      Icon(
                                        Icons.system_update_rounded,
                                        size: 18,
                                        color: p.goldHighlight,
                                      ),
                                      const SizedBox(width: 8),
                                      const Text(
                                        'التحقق من وجود تحديثات',
                                        style: TextStyle(
                                          fontFamily: 'Cairo',
                                          fontWeight: FontWeight.bold,
                                          fontSize: 13,
                                          color: Colors.white,
                                        ),
                                      ),
                                    ],
                                  ],
                                ),
                              ),
                            ),
                          ),
                        ),
                        if (_updateError != null) ...[
                          const SizedBox(height: 10),
                          Text(
                            _updateError!,
                            style: TextStyle(
                              fontFamily: 'Cairo',
                              fontSize: 12,
                              color: p.dangerRed,
                            ),
                          ),
                        ],
                        if (_checkedRelease != null) ...[
                          const SizedBox(height: 12),
                          Container(
                            width: double.infinity,
                            padding: const EdgeInsets.all(12),
                            decoration: BoxDecoration(
                              color: p.icyInsetBg,
                              borderRadius: BorderRadius.circular(14),
                              border: Border.all(
                                color: p.sapphireAccent.withValues(alpha: 0.35),
                              ),
                            ),
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(
                                  _checkedRelease!.isNewerAvailable
                                      ? 'يتوفر إصدار جديد: ${_checkedRelease!.tagName}'
                                      : 'التطبيق محدث بأحدث إصدار (${_checkedRelease!.tagName})',
                                  style: TextStyle(
                                    fontFamily: 'Cairo',
                                    fontWeight: FontWeight.bold,
                                    fontSize: 13.5,
                                    color: p.inkPrimary,
                                  ),
                                ),
                                const SizedBox(height: 4),
                                Text(
                                  _checkedRelease!.releaseNotes,
                                  style: TextStyle(
                                    fontFamily: 'Cairo',
                                    fontSize: 12,
                                    color: p.inkBody,
                                  ),
                                ),
                                if (_checkedRelease!.isNewerAvailable) ...[
                                  const SizedBox(height: 8),
                                  Row(
                                    children: [
                                      Expanded(
                                        child: ElevatedButton.icon(
                                          onPressed: () =>
                                              AppUpdateManager.copyAndNotifyUrl(
                                            context,
                                            _checkedRelease!.downloadUrl,
                                            'رابط تحميل التحديث',
                                          ),
                                          style: ElevatedButton.styleFrom(
                                            backgroundColor:
                                                p.sapphireButtonGradient.first,
                                            foregroundColor: Colors.white,
                                            shape: RoundedRectangleBorder(
                                              borderRadius:
                                                  BorderRadius.circular(12),
                                            ),
                                          ),
                                          icon: const Icon(
                                              Icons.download_rounded,
                                              size: 16),
                                          label: const Text(
                                            'تحميل التحديث',
                                            style: TextStyle(
                                                fontFamily: 'Cairo',
                                                fontSize: 12),
                                          ),
                                        ),
                                      ),
                                      const SizedBox(width: 8),
                                      Expanded(
                                        child: OutlinedButton(
                                          onPressed: () =>
                                              AppUpdateManager.copyAndNotifyUrl(
                                            context,
                                            _checkedRelease!.htmlUrl,
                                            'رابط صفحة الإصدار',
                                          ),
                                          style: OutlinedButton.styleFrom(
                                            foregroundColor: p.inkPrimary,
                                            side: BorderSide(
                                                color: p.sapphireAccent),
                                            shape: RoundedRectangleBorder(
                                              borderRadius:
                                                  BorderRadius.circular(12),
                                            ),
                                          ),
                                          child: const Text(
                                            'صفحة الإصدار',
                                            style: TextStyle(
                                                fontFamily: 'Cairo',
                                                fontSize: 12),
                                          ),
                                        ),
                                      ),
                                    ],
                                  ),
                                ],
                              ],
                            ),
                          ),
                        ],
                      ],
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

class _SettingsSectionCard extends StatefulWidget {
  const _SettingsSectionCard({
    required this.title,
    required this.subtitle,
    required this.icon,
    required this.child,
    this.iconTint,
    this.iconBg,
    this.borderColor,
  });

  final String title;
  final String subtitle;
  final IconData icon;
  final Widget child;
  final Color? iconTint;
  final Color? iconBg;
  final Color? borderColor;

  @override
  State<_SettingsSectionCard> createState() => _SettingsSectionCardState();
}

class _SettingsSectionCardState extends State<_SettingsSectionCard> {
  bool _expanded = false;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    final resolvedTint = widget.iconTint ?? p.sapphireDeepAccent;
    final resolvedBg = widget.iconBg ?? p.icyBadgeBg;
    final resolvedBorder = widget.borderColor ?? p.pearlCardBorder;

    return Center(
      child: ConstrainedBox(
        constraints:
            const BoxConstraints(maxWidth: SkySanctuaryTokens.maxContentWidth),
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16),
          child: Material(
            color: p.pearlCardBg,
            borderRadius: BorderRadius.circular(20),
            elevation: 2,
            shadowColor: const Color(0x1A0E3B63),
            child: Container(
              decoration: BoxDecoration(
                borderRadius: BorderRadius.circular(20),
                border: Border.all(color: resolvedBorder),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  InkWell(
                    onTap: () => setState(() => _expanded = !_expanded),
                    borderRadius: BorderRadius.circular(20),
                    child: Padding(
                      padding: const EdgeInsets.symmetric(
                          horizontal: 14, vertical: 13),
                      child: Row(
                        children: [
                          Container(
                            width: 38,
                            height: 38,
                            decoration: BoxDecoration(
                              color: resolvedBg,
                              borderRadius: BorderRadius.circular(12),
                            ),
                            alignment: Alignment.center,
                            child: Icon(widget.icon,
                                color: resolvedTint, size: 20),
                          ),
                          const SizedBox(width: 12),
                          Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(
                                  widget.title,
                                  style: TextStyle(
                                    fontFamily: 'Cairo',
                                    fontSize: 14.5,
                                    fontWeight: FontWeight.bold,
                                    color: p.inkPrimary,
                                  ),
                                ),
                                Text(
                                  widget.subtitle,
                                  maxLines: 2,
                                  style: TextStyle(
                                    fontFamily: 'Cairo',
                                    fontSize: 11.5,
                                    color: p.inkSubtitle,
                                  ),
                                ),
                              ],
                            ),
                          ),
                          const SizedBox(width: 8),
                          Container(
                            width: 30,
                            height: 30,
                            decoration: BoxDecoration(
                              color: p.icyBadgeBg,
                              shape: BoxShape.circle,
                            ),
                            alignment: Alignment.center,
                            child: Icon(
                              _expanded
                                  ? Icons.keyboard_arrow_up_rounded
                                  : Icons.keyboard_arrow_down_rounded,
                              color: p.inkPrimary,
                              size: 19,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                  AnimatedCrossFade(
                    firstChild:
                        const SizedBox(width: double.infinity, height: 0),
                    secondChild: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Divider(
                          height: 1,
                          thickness: 0.8,
                          color: p.pearlCardBorder,
                        ),
                        Padding(
                          padding: const EdgeInsets.fromLTRB(14, 12, 14, 14),
                          child: widget.child,
                        ),
                      ],
                    ),
                    crossFadeState: _expanded
                        ? CrossFadeState.showSecond
                        : CrossFadeState.showFirst,
                    duration: const Duration(milliseconds: 220),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _SettingSwitchRow extends StatelessWidget {
  const _SettingSwitchRow({
    required this.title,
    required this.subtitle,
    required this.value,
    required this.onChanged,
  });

  final String title;
  final String subtitle;
  final bool value;
  final ValueChanged<bool> onChanged;

  @override
  Widget build(BuildContext context) {
    final p = SkySanctuaryPalette.of(context);
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 4),
      child: Row(
        children: [
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: TextStyle(
                    fontFamily: 'Cairo',
                    fontWeight: FontWeight.bold,
                    fontSize: 13.5,
                    color: p.inkPrimary,
                  ),
                ),
                Text(
                  subtitle,
                  style: TextStyle(
                    fontFamily: 'Cairo',
                    fontSize: 11.5,
                    color: p.inkSubtitle,
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(width: 8),
          Switch(
            value: value,
            onChanged: onChanged,
            activeThumbColor:
                p.isDark ? const Color(0xFF0B1120) : Colors.white,
            activeTrackColor: p.sapphireAccent,
            inactiveThumbColor: p.inkSubtitle,
            inactiveTrackColor: p.icyBadgeBg,
          ),
        ],
      ),
    );
  }
}

class _SkyToggleGridButton extends StatelessWidget {
  const _SkyToggleGridButton({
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
      color: selected ? p.icyChipBg : p.icyInsetBg,
      borderRadius: BorderRadius.circular(14),
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(14),
        child: Container(
          constraints: const BoxConstraints(minHeight: 48),
          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(14),
            border: Border.all(
              color: selected ? p.sapphireAccent : p.pearlCardBorder,
              width: selected ? 1.5 : 1.0,
            ),
          ),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              Container(
                width: 18,
                height: 18,
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  color: selected ? p.sapphireAccent : Colors.transparent,
                  border: selected
                      ? null
                      : Border.all(
                          color: p.pearlCardStrongBorder,
                          width: 1.4,
                        ),
                ),
                alignment: Alignment.center,
                child: selected
                    ? Icon(
                        Icons.check_rounded,
                        size: 12,
                        color:
                            p.isDark ? const Color(0xFF0B1120) : Colors.white,
                      )
                    : null,
              ),
              const SizedBox(width: 8),
              Flexible(
                child: Text(
                  label,
                  maxLines: 2,
                  softWrap: true,
                  textAlign: TextAlign.center,
                  style: TextStyle(
                    fontFamily: 'Cairo',
                    fontWeight: selected ? FontWeight.bold : FontWeight.w500,
                    fontSize: 12.5,
                    color: selected ? p.inkPrimary : p.inkSubtitle,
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
