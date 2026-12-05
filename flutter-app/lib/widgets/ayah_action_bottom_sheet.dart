import 'dart:io';
import 'dart:ui' as ui;
import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter/services.dart';
import 'package:path_provider/path_provider.dart';
import 'package:share_plus/share_plus.dart';
import '../engine/tajweed_engine.dart';
import '../models/quran_models.dart';
import '../theme/mushaf_theme.dart';
import 'ayah_uthmani_text.dart';

/// Ayah Action & Tajweed Inspector Bottom Sheet (1:1 mirror of Android AyahActionBottomSheet.kt).
/// Features:
/// - KFGQPC Uthmani Ayah preview ALWAYS styled with live Tajweed colors matching the rule list below.
/// - Symmetrical edge-to-edge justified action buttons (3 equal-width stretched rows: 2 + 3 + 2).
/// - Real PNG image card export via RepaintBoundary, clipboard copy, text share, bookmark, favorite, and recitation.
class AyahActionBottomSheet extends StatefulWidget {
  const AyahActionBottomSheet({
    super.key,
    required this.ayah,
    required this.surah,
    required this.isFavorite,
    this.isBookmarked = false,
    required this.tajweedEngine,
    required this.renderConfig,
    required this.onPlayAyah,
    required this.onRepeatAyah,
    this.onShareImageStudio,
    this.onShareAudio,
    required this.onToggleFavorite,
    required this.onSaveBookmark,
  });

  final Ayah ayah;
  final Surah surah;
  final bool isFavorite;
  final bool isBookmarked;
  final TajweedEngine tajweedEngine;
  final TajweedRenderConfig renderConfig;
  final VoidCallback onPlayAyah;
  final VoidCallback onRepeatAyah;
  final VoidCallback? onShareImageStudio;
  final VoidCallback? onShareAudio;
  final VoidCallback onToggleFavorite;
  final VoidCallback onSaveBookmark;

  @override
  State<AyahActionBottomSheet> createState() => _AyahActionBottomSheetState();
}

class _AyahActionBottomSheetState extends State<AyahActionBottomSheet> {
  final GlobalKey _shareCardKey = GlobalKey();
  late bool _isFavorite;
  late bool _isBookmarked;

  @override
  void initState() {
    super.initState();
    _isFavorite = widget.isFavorite;
    _isBookmarked = widget.isBookmarked;
  }

  Future<void> _copyAyah() async {
    final text =
        '﴿${widget.ayah.uthmaniText}﴾\n— ${widget.surah.name} : الآية ${TajweedEngine.toArabicDigits(widget.ayah.ayahNumber)}';
    await Clipboard.setData(ClipboardData(text: text));
    if (mounted) {
      Navigator.pop(context);
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('تم نسخ الآية الكريمة')),
      );
    }
  }

  Future<void> _shareText() async {
    final text =
        '﴿${widget.ayah.uthmaniText}﴾\n— ${widget.surah.name} • الآية ${TajweedEngine.toArabicDigits(widget.ayah.ayahNumber)} (صفحة ${TajweedEngine.toArabicDigits(widget.ayah.page)})';
    if (mounted) Navigator.pop(context);
    await Share.share(text);
  }

  Future<void> _shareImage() async {
    try {
      final boundary =
          _shareCardKey.currentContext?.findRenderObject() as RenderRepaintBoundary?;
      if (boundary == null) return;
      final image = await boundary.toImage(pixelRatio: 3.0);
      final byteData = await image.toByteData(format: ui.ImageByteFormat.png);
      if (byteData == null) return;
      final dir = await getTemporaryDirectory();
      final file = File(
        '${dir.path}/ayah_${widget.ayah.surahNumber}_${widget.ayah.ayahNumber}.png',
      );
      await file.writeAsBytes(byteData.buffer.asUint8List());
      if (mounted) Navigator.pop(context);
      await Share.shareXFiles(
        [XFile(file.path)],
        text: '${widget.surah.name} — الآية ${TajweedEngine.toArabicDigits(widget.ayah.ayahNumber)}',
      );
    } catch (_) {
      await _shareText();
    }
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final inspectorConfig = widget.renderConfig.copyWith(enabled: true);
    final ayahRules = widget.tajweedEngine.analyzeAyahRules(widget.ayah);

    return Directionality(
      textDirection: TextDirection.rtl,
      child: DraggableScrollableSheet(
        initialChildSize: 0.72,
        minChildSize: 0.45,
        maxChildSize: 0.92,
        expand: false,
        builder: (context, scrollController) {
          return Container(
            decoration: BoxDecoration(
              color: theme.colorScheme.surface,
              borderRadius: const BorderRadius.vertical(top: Radius.circular(24)),
            ),
            child: ListView(
              controller: scrollController,
              padding: const EdgeInsets.fromLTRB(16, 10, 16, 26),
              children: [
                Center(
                  child: Container(
                    width: 40,
                    height: 4,
                    margin: const EdgeInsets.only(bottom: 14),
                    decoration: BoxDecoration(
                      color: theme.colorScheme.outlineVariant,
                      borderRadius: BorderRadius.circular(2),
                    ),
                  ),
                ),

                // Surah & Ayah Header
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Expanded(
                      child: Text(
                        '${widget.surah.name} — الآية ${TajweedEngine.toArabicDigits(widget.ayah.ayahNumber)}',
                        style: TextStyle(
                          fontFamily: 'Cairo',
                          fontSize: 16,
                          fontWeight: FontWeight.bold,
                          color: theme.colorScheme.primary,
                        ),
                      ),
                    ),
                    Container(
                      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
                      decoration: BoxDecoration(
                        color: kGoldAccent.withValues(alpha: 0.18),
                        borderRadius: BorderRadius.circular(8),
                      ),
                      child: Text(
                        'ص ${TajweedEngine.toArabicDigits(widget.ayah.page)} • ج ${TajweedEngine.toArabicDigits(widget.ayah.juz)} • ح ${TajweedEngine.toArabicDigits(widget.ayah.hizbNumber)}',
                        style: const TextStyle(fontSize: 11, fontWeight: FontWeight.w600),
                      ),
                    ),
                  ],
                ),

                if (widget.ayah.hasSajda) ...[
                  const SizedBox(height: 6),
                  Align(
                    alignment: AlignmentDirectional.centerStart,
                    child: Container(
                      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                      decoration: BoxDecoration(
                        color: kGoldAccent.withValues(alpha: 0.25),
                        borderRadius: BorderRadius.circular(8),
                      ),
                      child: const Text('۩ موضع سجدة تلاوة', style: TextStyle(fontSize: 12)),
                    ),
                  ),
                ],

                const SizedBox(height: 12),

                // Authentic KFGQPC Uthmani Ayah Preview Box (wrapped in RepaintBoundary for PNG image sharing)
                RepaintBoundary(
                  key: _shareCardKey,
                  child: Container(
                    width: double.infinity,
                    padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 14),
                    decoration: BoxDecoration(
                      color: theme.colorScheme.surfaceContainerHighest.withValues(alpha: 0.45),
                      borderRadius: BorderRadius.circular(14),
                      border: Border.all(color: kGoldAccent.withValues(alpha: 0.5)),
                    ),
                    child: UthmaniAyahWithMedallion(
                      ayahText: widget.ayah.uthmaniText,
                      ayahNumber: widget.ayah.ayahNumber,
                      ayah: widget.ayah,
                      tajweedEngine: widget.tajweedEngine,
                      renderConfig: inspectorConfig,
                      hasSajda: widget.ayah.hasSajda,
                      fontSize: 22,
                      lineHeight: 1.85,
                      textColor: theme.colorScheme.onSurface,
                      medallionTint: theme.colorScheme.primary,
                      textAlign: TextAlign.center,
                    ),
                  ),
                ),

                const SizedBox(height: 14),

                // Symmetrical edge-to-edge justified action buttons (3 stretched rows: 2 + 3 + 2)
                Row(
                  children: [
                    Expanded(
                      child: _JustifiedActionButton(
                        icon: Icons.play_arrow_rounded,
                        label: 'تشغيل التلاوة',
                        accent: theme.colorScheme.primary,
                        isPrimaryFilled: true,
                        onTap: () {
                          widget.onPlayAyah();
                          Navigator.pop(context);
                        },
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: _JustifiedActionButton(
                        icon: Icons.repeat_one_rounded,
                        label: 'تكرار الآية',
                        accent: theme.colorScheme.tertiary,
                        onTap: () {
                          widget.onRepeatAyah();
                          Navigator.pop(context);
                        },
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 8),
                Row(
                  children: [
                    Expanded(
                      child: _JustifiedActionButton(
                        icon: Icons.content_copy_rounded,
                        label: 'نسخ الآية',
                        accent: theme.colorScheme.primary,
                        isCompact: true,
                        onTap: _copyAyah,
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: _JustifiedActionButton(
                        icon: Icons.share_rounded,
                        label: 'مشاركة نص',
                        accent: theme.colorScheme.primary,
                        isCompact: true,
                        onTap: _shareText,
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: _JustifiedActionButton(
                        icon: Icons.image_rounded,
                        label: 'مشاركة صورة',
                        accent: kGoldAccent,
                        isCompact: true,
                        labelFontSize: 9.5,
                        onTap: () {
                          if (widget.onShareImageStudio != null) {
                            Navigator.pop(context);
                            widget.onShareImageStudio!();
                          } else {
                            _shareImage();
                          }
                        },
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 8),
                // Row 3: Unified clean 3-button row (Share Audio, Favorite, Unified Bookmark)
                Row(
                  children: [
                    Expanded(
                      child: _JustifiedActionButton(
                        icon: Icons.audio_file_rounded,
                        label: 'مشاركة صوت',
                        accent: theme.colorScheme.primary,
                        isCompact: true,
                        onTap: () {
                          Navigator.pop(context);
                          widget.onShareAudio?.call();
                        },
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: _JustifiedActionButton(
                        icon: _isFavorite ? Icons.favorite_rounded : Icons.favorite_border_rounded,
                        label: _isFavorite ? 'في المفضلة' : 'المفضلة',
                        accent: _isFavorite ? const Color(0xFFC62828) : theme.colorScheme.primary,
                        isCompact: true,
                        onTap: () {
                          setState(() => _isFavorite = !_isFavorite);
                          widget.onToggleFavorite();
                        },
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: _JustifiedActionButton(
                        icon: _isBookmarked
                            ? Icons.bookmark_added_rounded
                            : Icons.bookmark_add_rounded,
                        label: _isBookmarked ? 'في العلامات' : 'علامة مرجعية',
                        accent: const Color(0xFF16876B),
                        isPrimaryFilled: _isBookmarked,
                        isCompact: true,
                        onTap: () {
                          setState(() => _isBookmarked = !_isBookmarked);
                          widget.onSaveBookmark();
                        },
                      ),
                    ),
                  ],
                ),

                const SizedBox(height: 16),
                Divider(color: theme.colorScheme.outlineVariant),
                const SizedBox(height: 10),

                // Tajweed rules inside this Ayah
                Text(
                  'أحكام التجويد في هذه الآية (${TajweedEngine.toArabicDigits(ayahRules.length)})',
                  style: const TextStyle(fontSize: 14, fontWeight: FontWeight.bold),
                ),
                const SizedBox(height: 8),
                if (ayahRules.isEmpty)
                  const Text(
                    'لا توجد مواضع ملونة مسجلة في هذه الآية وفق المصدر المعتمد.',
                    style: TextStyle(fontSize: 12),
                  )
                else
                  ...ayahRules.map((entry) {
                    final rule = entry.key;
                    final excerpts = entry.value;
                    final color = widget.tajweedEngine.resolveColor(rule.code, inspectorConfig) ??
                        Color(rule.defaultColorValue);
                    return InkWell(
                      onTap: () => showRuleDetailDialog(context, rule, color),
                      borderRadius: BorderRadius.circular(12),
                      child: Container(
                        margin: const EdgeInsets.symmetric(vertical: 4),
                        padding: const EdgeInsets.all(10),
                        decoration: BoxDecoration(
                          color: theme.colorScheme.surfaceContainerHighest.withValues(alpha: 0.38),
                          borderRadius: BorderRadius.circular(12),
                          border: Border.all(color: color.withValues(alpha: 0.35)),
                        ),
                        child: Row(
                          children: [
                            Container(
                              width: 14,
                              height: 14,
                              decoration: BoxDecoration(color: color, shape: BoxShape.circle),
                            ),
                            const SizedBox(width: 10),
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(
                                    '${rule.arabicName} (${TajweedEngine.toArabicDigits(excerpts.length)})',
                                    style: const TextStyle(
                                      fontSize: 13,
                                      fontWeight: FontWeight.bold,
                                    ),
                                  ),
                                  Text(
                                    excerpts.take(3).join('  •  '),
                                    style: TextStyle(
                                      fontFamily: 'KFGQPCUthmanicHafs',
                                      fontSize: 16,
                                      color: color,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                            Text(
                              rule.maddDuration,
                              style: TextStyle(
                                fontSize: 11,
                                color: theme.colorScheme.onSurfaceVariant,
                              ),
                            ),
                          ],
                        ),
                      ),
                    );
                  }),
              ],
            ),
          );
        },
      ),
    );
  }
}

class _JustifiedActionButton extends StatelessWidget {
  const _JustifiedActionButton({
    required this.icon,
    required this.label,
    required this.accent,
    required this.onTap,
    this.isPrimaryFilled = false,
    this.isCompact = false,
    this.labelFontSize,
  });

  final IconData icon;
  final String label;
  final Color accent;
  final VoidCallback onTap;
  final bool isPrimaryFilled;
  final bool isCompact;
  final double? labelFontSize;

  @override
  Widget build(BuildContext context) {
    final bg = isPrimaryFilled ? accent : accent.withValues(alpha: 0.11);
    final fg = isPrimaryFilled ? Colors.white : Theme.of(context).colorScheme.onSurface;
    final iconColor = isPrimaryFilled ? Colors.white : accent;
    final resolvedFontSize = labelFontSize ?? (isCompact ? 10.2 : 12.0);

    return Material(
      color: bg,
      borderRadius: BorderRadius.circular(12),
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(12),
        child: Container(
          constraints: const BoxConstraints(minHeight: 48),
          padding: EdgeInsets.symmetric(
            horizontal: isCompact ? 5 : 8,
            vertical: isCompact ? 8 : 10,
          ),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(12),
            border: Border.all(
              color: isPrimaryFilled ? accent : accent.withValues(alpha: 0.35),
            ),
          ),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              Icon(icon, size: isCompact ? 15 : 17, color: iconColor),
              SizedBox(width: isCompact ? 4 : 5),
              Flexible(
                child: Text(
                  label,
                  maxLines: 1,
                  softWrap: false,
                  overflow: TextOverflow.ellipsis,
                  textAlign: TextAlign.center,
                  style: TextStyle(
                    fontFamily: 'Cairo',
                    fontSize: resolvedFontSize,
                    fontWeight: isPrimaryFilled ? FontWeight.bold : FontWeight.w600,
                    color: fg,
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

void showRuleDetailDialog(BuildContext context, TajweedRule rule, Color liveColor) {
  showDialog<void>(
    context: context,
    builder: (ctx) => Directionality(
      textDirection: TextDirection.rtl,
      child: AlertDialog(
        title: Row(
          children: [
            Container(
              width: 16,
              height: 16,
              decoration: BoxDecoration(color: liveColor, shape: BoxShape.circle),
            ),
            const SizedBox(width: 8),
            Expanded(child: Text(rule.arabicName, style: const TextStyle(fontSize: 17))),
          ],
        ),
        content: SingleChildScrollView(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(rule.detailedExplanation, style: const TextStyle(fontSize: 14)),
              const SizedBox(height: 10),
              Container(
                width: double.infinity,
                padding: const EdgeInsets.all(10),
                decoration: BoxDecoration(
                  color: liveColor.withValues(alpha: 0.1),
                  borderRadius: BorderRadius.circular(10),
                ),
                child: Text(
                  rule.exampleText,
                  textAlign: TextAlign.center,
                  style: TextStyle(
                    fontFamily: 'KFGQPCUthmanicHafs',
                    fontSize: 20,
                    color: liveColor,
                  ),
                ),
              ),
              const SizedBox(height: 8),
              Text(
                'المقدار: ${rule.maddDuration} • ${rule.contextType.arabicLabel}',
                style: const TextStyle(fontSize: 12),
              ),
            ],
          ),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: const Text('إغلاق'),
          ),
        ],
      ),
    ),
  );
}
