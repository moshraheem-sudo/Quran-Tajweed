import 'dart:io';
import 'dart:math' as math;
import 'dart:ui' as ui;
import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';
import 'package:path_provider/path_provider.dart';
import 'package:share_plus/share_plus.dart';
import '../data/quran_repository.dart';
import '../engine/tajweed_engine.dart';
import '../fonts/qcf_font_manager.dart';
import '../models/noor_feature_models.dart';
import '../models/quran_models.dart';
import '../theme/mushaf_theme.dart';
import 'ayah_uthmani_text.dart';
import 'mushaf_page_renderer.dart';

/// Interactive Luxury Verse Share Studio (1:1 parity with Android VerseShareStudioSheet.kt
/// & Noor Al-Atra QuranVerseShareSheet):
/// - 8 Luxury Themes (كحلي ليلي، أخضر زمردي، عاجي كلاسيكي، سمائي ثلجي، عنابي ملكي، بنفسجي، تركواز، فحمي).
/// - 6 Aspect Ratios (تلقائي، 9:16 ستوري، 4:5 منشور، 1:1 مربع، 3:4 عمودي، 16:9 عريض).
/// - Unified single-canvas card that fills the exact chosen aspect ratio seamlessly (no nested boxes).
/// - Basmala, Sadaqallah, Tajweed colors toggles & font size slider.
/// - Real high-res PNG capture via RepaintBoundary (3x pixelRatio) + direct Audio MP3 share.
class VerseShareStudioSheet extends StatefulWidget {
  const VerseShareStudioSheet({
    super.key,
    required this.ayah,
    required this.surah,
    required this.tajweedEngine,
    required this.baseRenderConfig,
    required this.onShareAudio,
    this.repository,
    this.qcfFontManager,
  });

  final Ayah ayah;
  final Surah surah;
  final TajweedEngine tajweedEngine;
  final TajweedRenderConfig baseRenderConfig;
  final Future<void> Function() onShareAudio;
  final QuranRepository? repository;
  final QcfFontManager? qcfFontManager;

  @override
  State<VerseShareStudioSheet> createState() => _VerseShareStudioSheetState();
}

class _VerseShareStudioSheetState extends State<VerseShareStudioSheet> {
  final GlobalKey _cardKey = GlobalKey();
  VerseCardTheme _selectedTheme = VerseCardTheme.presets.first;
  CardAspectRatioOption _selectedRatio = CardAspectRatioOption.auto;
  bool _showBasmala = true;
  bool _showSadaqallah = true;
  bool _useTajweedColors = false;
  double _fontSize = 23.0;
  bool _exporting = false;
  List<({int pageNumber, MushafWord word})> _mushafTokens = const [];

  QcfPaletteVariant get _paletteVariant {
    if (_useTajweedColors && _selectedTheme.isDark) {
      return QcfPaletteVariant.darkTajweed;
    } else if (_useTajweedColors && !_selectedTheme.isDark) {
      return QcfPaletteVariant.paperTajweed;
    } else if (!_useTajweedColors && _selectedTheme.isDark) {
      return QcfPaletteVariant.darkClassic;
    } else {
      return QcfPaletteVariant.paperClassic;
    }
  }

  @override
  void initState() {
    super.initState();
    _resolveTokensAndLoadFonts();
  }

  void _resolveTokensAndLoadFonts() {
    final repo = widget.repository;
    if (repo != null) {
      final firstPage = widget.ayah.page.clamp(1, QuranRepository.totalPages);
      final lastCandidate = math.min(QuranRepository.totalPages, firstPage + 2);
      final collected = <({int pageNumber, MushafWord word})>[];
      for (int pageNum = firstPage; pageNum <= lastCandidate; pageNum++) {
        final fixed = repo.getFixedPage(pageNum);
        for (final line in fixed.lines) {
          for (final word in line.words) {
            if (word.surahNumber == widget.ayah.surahNumber &&
                word.ayahNumber == widget.ayah.ayahNumber) {
              collected.add((pageNumber: pageNum, word: word));
            }
          }
        }
        if (collected.any((t) => t.word.isAyahEnd)) break;
      }
      _mushafTokens = collected;
    }
    _ensureStudioFontsLoaded();
  }

  void _ensureStudioFontsLoaded() {
    final fontMgr = widget.qcfFontManager;
    if (fontMgr == null || _mushafTokens.isEmpty) return;
    final variant = _paletteVariant;
    final pages = _mushafTokens.map((t) => t.pageNumber).toSet();
    for (final p in pages) {
      fontMgr.loadQcfFontFamily(p, variant);
    }
  }

  Future<void> _exportAndSharePng() async {
    if (_exporting) return;
    setState(() => _exporting = true);
    try {
      await WidgetsBinding.instance.endOfFrame;
      final boundary =
          _cardKey.currentContext?.findRenderObject() as RenderRepaintBoundary?;
      if (boundary == null) {
        if (mounted) {
          ScaffoldMessenger.of(context).showSnackBar(
            const SnackBar(content: Text('تعذر تجهيز صورة البطاقة')),
          );
        }
        return;
      }
      final image = await boundary.toImage(pixelRatio: 3.0);
      final byteData = await image.toByteData(format: ui.ImageByteFormat.png);
      if (byteData == null) return;
      final dir = await getTemporaryDirectory();
      final outDir = Directory('${dir.path}/ayah_cards');
      if (!await outDir.exists()) await outDir.create(recursive: true);
      final file = File(
        '${outDir.path}/card_${widget.ayah.surahNumber}_${widget.ayah.ayahNumber}_${_selectedTheme.id}_${_selectedRatio.name}.png',
      );
      await file.writeAsBytes(byteData.buffer.asUint8List(), flush: true);

      if (mounted) Navigator.pop(context);
      await Share.shareXFiles(
        [XFile(file.path, mimeType: 'image/png')],
        text:
            '${widget.surah.name} — الآية ${TajweedEngine.toArabicDigits(widget.ayah.ayahNumber)} • صوت القرءان',
      );
    } catch (_) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('حدث خطأ أثناء إنشاء بطاقة الصورة')),
        );
      }
    } finally {
      if (mounted) setState(() => _exporting = false);
    }
  }

  Widget _buildUnifiedCard({
    required double? width,
    required double? height,
    required TajweedRenderConfig previewConfig,
  }) {
    final ratio = _selectedRatio.aspectRatio;
    final isWide = ratio != null && ratio > 1.3;
    final isTall = ratio != null && ratio < 0.72;
    final widthScale = width != null ? (width / 320.0).clamp(0.58, 1.12) : 1.0;
    final lengthScale = widget.ayah.text.length > 260
        ? 0.72
        : widget.ayah.text.length > 160
            ? 0.84
            : 1.0;
    final ratioScale = isWide ? 0.76 : (isTall ? 0.88 : 1.0);
    final effectiveFontSize =
        (_fontSize * widthScale * lengthScale * ratioScale).clamp(11.5, 32.0);
    final headerFontSize =
        (effectiveFontSize * 0.72).clamp(10.5, 20.0);
    final footerFontSize = (10.5 * widthScale).clamp(8.5, 12.5);
    final innerPadH = (20.0 * widthScale).clamp(12.0, 26.0);
    final innerPadV = isWide
        ? 14.0
        : isTall
            ? 24.0
            : (20.0 * widthScale).clamp(14.0, 24.0);

    final Widget ayahWidget;
    final fontMgr = widget.qcfFontManager;
    final repo = widget.repository;
    if (_mushafTokens.isNotEmpty && fontMgr != null && repo != null) {
      final variant = _paletteVariant;
      ayahWidget = ListenableBuilder(
        listenable: fontMgr,
        builder: (context, _) {
          return Directionality(
            textDirection: TextDirection.rtl,
            child: Wrap(
              textDirection: TextDirection.rtl,
              alignment: WrapAlignment.center,
              crossAxisAlignment: WrapCrossAlignment.center,
              spacing: effectiveFontSize * 0.14,
              runSpacing: effectiveFontSize * (isWide ? 0.28 : 0.42),
              children: _mushafTokens.map((token) {
                final qcfFamily = fontMgr.getLoadedFontFamily(token.pageNumber, variant);
                if (qcfFamily != null) {
                  return Text(
                    token.word.glyphCodeV2,
                    textDirection: TextDirection.rtl,
                    style: TextStyle(
                      fontFamily: qcfFamily,
                      fontSize: effectiveFontSize * 1.12,
                      color: _selectedTheme.textColor,
                      height: isWide ? 1.38 : 1.56,
                    ),
                  );
                }
                if (token.word.isAyahEnd) {
                  return OfflineAyahMedallion(
                    ayahNumber: token.word.ayahNumber,
                    diameter: (effectiveFontSize * 1.14).clamp(20.0, 38.0),
                    isDark: _selectedTheme.isDark,
                  );
                }
                return RichText(
                  textDirection: TextDirection.rtl,
                  text: buildOfflineMushafWordSpan(
                    word: token.word,
                    fontFamily: 'KFGQPCUthmanicHafs',
                    fontSize: effectiveFontSize,
                    overrideTextColor: _selectedTheme.textColor,
                    ayahsByKey: repo.ayahsByKey,
                    tajweedEngine: widget.tajweedEngine,
                    renderConfig: previewConfig,
                    height: isWide ? 1.45 : 1.65,
                  ),
                );
              }).toList(growable: false),
            ),
          );
        },
      );
    } else {
      ayahWidget = UthmaniAyahWithMedallion(
        ayahText: widget.ayah.uthmaniText,
        ayahNumber: widget.ayah.ayahNumber,
        ayah: widget.ayah,
        tajweedEngine: widget.tajweedEngine,
        renderConfig: previewConfig,
        hasSajda: widget.ayah.hasSajda,
        fontSize: effectiveFontSize,
        lineHeight: isWide ? 1.55 : 1.82,
        textColor: _selectedTheme.textColor,
        medallionTint: _selectedTheme.accentColor,
        textAlign: TextAlign.center,
      );
    }

    final topSection = Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        if (_showBasmala && widget.surah.number != 9) ...[
          Text(
            'بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ',
            textAlign: TextAlign.center,
            style: TextStyle(
              fontFamily: 'KFGQPCUthmanicHafs',
              fontSize: headerFontSize,
              color: _selectedTheme.accentColor,
            ),
          ),
          SizedBox(height: isWide ? 4 : 8),
        ],
        Container(
          width: isWide ? 48 : 68,
          height: 1,
          color: _selectedTheme.accentColor.withValues(alpha: 0.45),
        ),
      ],
    );

    final bottomSection = Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        if (_showSadaqallah) ...[
          Text(
            'صَدَقَ اللَّهُ الْعَلِيُّ الْعَظِيمُ',
            textAlign: TextAlign.center,
            style: TextStyle(
              fontFamily: 'Amiri',
              fontSize: (footerFontSize + 1.5).clamp(9.5, 14.0),
              fontWeight: FontWeight.bold,
              color: _selectedTheme.accentColor,
            ),
          ),
          SizedBox(height: isWide ? 4 : 6),
        ],
        Container(
          height: 1,
          width: isWide ? 80 : 112,
          color: _selectedTheme.accentColor.withValues(alpha: 0.42),
        ),
        SizedBox(height: isWide ? 4 : 6),
        Text(
          '${widget.surah.name} • الآية ${TajweedEngine.toArabicDigits(widget.ayah.ayahNumber)} • ص ${TajweedEngine.toArabicDigits(widget.ayah.page)}',
          textAlign: TextAlign.center,
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
          style: TextStyle(
            fontFamily: 'Cairo',
            fontSize: footerFontSize,
            fontWeight: FontWeight.w600,
            color: _selectedTheme.textColor.withValues(alpha: 0.86),
          ),
        ),
        const SizedBox(height: 2),
        Text(
          'صوت القرءان',
          textAlign: TextAlign.center,
          style: TextStyle(
            fontFamily: 'Amiri',
            fontSize: (footerFontSize + 0.5).clamp(9.0, 12.5),
            fontWeight: FontWeight.bold,
            color: _selectedTheme.accentColor.withValues(alpha: 0.92),
          ),
        ),
      ],
    );

    return Container(
      width: width ?? double.infinity,
      height: height,
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(18),
        gradient: LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [_selectedTheme.gradientTop, _selectedTheme.gradientBottom],
        ),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withValues(alpha: 0.22),
            blurRadius: 16,
            offset: const Offset(0, 6),
          ),
        ],
      ),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(18),
        child: CustomPaint(
          painter: _LuxuryCardFramePainter(
            accentColor: _selectedTheme.accentColor,
            isDark: _selectedTheme.isDark,
          ),
          child: Padding(
            padding: EdgeInsets.symmetric(horizontal: innerPadH, vertical: innerPadV),
            child: height != null
                ? Column(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      topSection,
                      Expanded(
                        child: Center(
                          child: FittedBox(
                            fit: BoxFit.scaleDown,
                            child: ConstrainedBox(
                              constraints: BoxConstraints(
                                maxWidth: math.max(120.0, (width ?? 300.0) - innerPadH * 2),
                              ),
                              child: ayahWidget,
                            ),
                          ),
                        ),
                      ),
                      bottomSection,
                    ],
                  )
                : Column(
                    mainAxisSize: MainAxisSize.min,
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      topSection,
                      const SizedBox(height: 14),
                      ayahWidget,
                      const SizedBox(height: 14),
                      bottomSection,
                    ],
                  ),
          ),
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final previewConfig = widget.baseRenderConfig.copyWith(
      enabled: _useTajweedColors,
      baseTextColor: _selectedTheme.textColor,
      ayahNumberColor: _selectedTheme.accentColor,
      isDarkSurface: _selectedTheme.isDark,
    );

    return Directionality(
      textDirection: TextDirection.rtl,
      child: DraggableScrollableSheet(
        initialChildSize: 0.90,
        minChildSize: 0.62,
        maxChildSize: 0.96,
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
                    width: 42,
                    height: 4,
                    margin: const EdgeInsets.only(bottom: 12),
                    decoration: BoxDecoration(
                      color: kGoldAccent.withValues(alpha: 0.65),
                      borderRadius: BorderRadius.circular(2),
                    ),
                  ),
                ),
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Row(
                      children: [
                        Icon(Icons.auto_awesome_rounded, color: theme.colorScheme.primary),
                        const SizedBox(width: 8),
                        const Text(
                          'استوديو مشاركة الآية',
                          style: TextStyle(fontSize: 17, fontWeight: FontWeight.bold),
                        ),
                      ],
                    ),
                    IconButton(
                      onPressed: () => Navigator.pop(context),
                      icon: const Icon(Icons.close_rounded),
                    ),
                  ],
                ),

                const SizedBox(height: 8),

                // Unified Live Card Preview wrapped in RepaintBoundary (exact aspect ratio, zero nested boxes)
                LayoutBuilder(
                  builder: (context, constraints) {
                    final availW = math.min(constraints.maxWidth, 400.0);
                    const maxPreviewH = 360.0;
                    final ratio = _selectedRatio.aspectRatio;
                    double? finalW;
                    double? finalH;
                    if (ratio != null) {
                      final hAtFullW = availW / ratio;
                      if (hAtFullW <= maxPreviewH) {
                        finalW = availW;
                        finalH = hAtFullW;
                      } else {
                        finalH = maxPreviewH;
                        finalW = maxPreviewH * ratio;
                      }
                    } else {
                      finalW = availW;
                      finalH = null;
                    }

                    return Center(
                      child: RepaintBoundary(
                        key: _cardKey,
                        child: _buildUnifiedCard(
                          width: finalW,
                          height: finalH,
                          previewConfig: previewConfig,
                        ),
                      ),
                    );
                  },
                ),

                const SizedBox(height: 16),

                // 8 Luxury Themes Selector
                const Text(
                  'اختر القالب اللوني (٨ تصاميم فاخرة)',
                  style: TextStyle(fontSize: 13, fontWeight: FontWeight.bold),
                ),
                const SizedBox(height: 8),
                SizedBox(
                  height: 76,
                  child: ListView.separated(
                    scrollDirection: Axis.horizontal,
                    itemCount: VerseCardTheme.presets.length,
                    separatorBuilder: (_, __) => const SizedBox(width: 8),
                    itemBuilder: (_, idx) {
                      final t = VerseCardTheme.presets[idx];
                      final selected = t.id == _selectedTheme.id;
                      return InkWell(
                        onTap: () {
                          setState(() => _selectedTheme = t);
                          _ensureStudioFontsLoaded();
                        },
                        borderRadius: BorderRadius.circular(14),
                        child: Container(
                          width: 96,
                          padding: const EdgeInsets.all(6),
                          decoration: BoxDecoration(
                            gradient: LinearGradient(
                              begin: Alignment.topCenter,
                              end: Alignment.bottomCenter,
                              colors: [t.gradientTop, t.gradientBottom],
                            ),
                            borderRadius: BorderRadius.circular(14),
                            border: Border.all(
                              color: selected
                                  ? kGoldDomeBright
                                  : t.accentColor.withValues(alpha: 0.4),
                              width: selected ? 2.4 : 1,
                            ),
                          ),
                          child: Column(
                            mainAxisAlignment: MainAxisAlignment.center,
                            children: [
                              if (selected)
                                Icon(Icons.check_circle_rounded, size: 16, color: t.accentColor),
                              Text(
                                t.name,
                                maxLines: 2,
                                overflow: TextOverflow.ellipsis,
                                textAlign: TextAlign.center,
                                style: TextStyle(
                                  fontSize: 10.5,
                                  fontWeight: FontWeight.bold,
                                  color: t.textColor,
                                ),
                              ),
                            ],
                          ),
                        ),
                      );
                    },
                  ),
                ),

                const SizedBox(height: 14),

                // 6 Aspect Ratios Selector
                const Text(
                  'مقاس البطاقة',
                  style: TextStyle(fontSize: 13, fontWeight: FontWeight.bold),
                ),
                const SizedBox(height: 8),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: CardAspectRatioOption.values.map((opt) {
                    final selected = opt == _selectedRatio;
                    return ChoiceChip(
                      label: Text(opt.arabicLabel, style: const TextStyle(fontSize: 12)),
                      selected: selected,
                      onSelected: (_) => setState(() => _selectedRatio = opt),
                    );
                  }).toList(),
                ),

                const SizedBox(height: 12),

                // Font Size Slider
                Row(
                  children: [
                    const Text('حجم الخط', style: TextStyle(fontSize: 13, fontWeight: FontWeight.bold)),
                    Expanded(
                      child: Slider(
                        value: _fontSize,
                        min: 16,
                        max: 34,
                        activeColor: theme.colorScheme.primary,
                        onChanged: (v) => setState(() => _fontSize = v),
                      ),
                    ),
                    Text(
                      TajweedEngine.toArabicDigits(_fontSize.round()),
                      style: const TextStyle(fontSize: 12, fontWeight: FontWeight.bold),
                    ),
                  ],
                ),

                // Toggle Switches Row
                Wrap(
                  spacing: 8,
                  runSpacing: 6,
                  children: [
                    FilterChip(
                      label: const Text('البسملة', style: TextStyle(fontSize: 12)),
                      selected: _showBasmala,
                      onSelected: (v) => setState(() => _showBasmala = v),
                    ),
                    FilterChip(
                      label: const Text('صدق الله العلي العظيم', style: TextStyle(fontSize: 12)),
                      selected: _showSadaqallah,
                      onSelected: (v) => setState(() => _showSadaqallah = v),
                    ),
                    FilterChip(
                      label: const Text('ألوان التجويد', style: TextStyle(fontSize: 12)),
                      selected: _useTajweedColors,
                      onSelected: (v) {
                        setState(() => _useTajweedColors = v);
                        _ensureStudioFontsLoaded();
                      },
                    ),
                  ],
                ),

                const SizedBox(height: 16),

                // Bottom Action Row: Share PNG Image + Share Audio MP3
                Row(
                  children: [
                    Expanded(
                      flex: 3,
                      child: ElevatedButton.icon(
                        onPressed: _exporting ? null : _exportAndSharePng,
                        style: ElevatedButton.styleFrom(
                          backgroundColor: theme.colorScheme.primary,
                          foregroundColor: theme.colorScheme.onPrimary,
                          padding: const EdgeInsets.symmetric(vertical: 13),
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(14),
                          ),
                        ),
                        icon: _exporting
                            ? const SizedBox(
                                width: 18,
                                height: 18,
                                child: CircularProgressIndicator(
                                  strokeWidth: 2,
                                  color: Colors.white,
                                ),
                              )
                            : const Icon(Icons.image_rounded),
                        label: const Text(
                          'مشاركة البطاقة كصورة',
                          style: TextStyle(fontWeight: FontWeight.bold),
                        ),
                      ),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      flex: 2,
                      child: OutlinedButton.icon(
                        onPressed: () async {
                          Navigator.pop(context);
                          await widget.onShareAudio();
                        },
                        style: OutlinedButton.styleFrom(
                          padding: const EdgeInsets.symmetric(vertical: 13),
                          side: const BorderSide(color: kGoldAccent, width: 1.3),
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(14),
                          ),
                        ),
                        icon: const Icon(Icons.audio_file_rounded, color: kGoldAccent),
                        label: const Text(
                          'مشاركة كصوت',
                          style: TextStyle(fontWeight: FontWeight.bold),
                        ),
                      ),
                    ),
                  ],
                ),
              ],
            ),
          );
        },
      ),
    );
  }
}

/// Paints the Noor Al-Atra luxury radial sanctuary glow, outer border,
/// uniformly inset inner gilded frame, and 4 golden corner ornament dots.
class _LuxuryCardFramePainter extends CustomPainter {
  const _LuxuryCardFramePainter({
    required this.accentColor,
    required this.isDark,
  });

  final Color accentColor;
  final bool isDark;

  @override
  void paint(Canvas canvas, Size size) {
    final center = Offset(size.width / 2, size.height / 2);
    final radius = math.max(size.width, size.height) * 0.65;

    // Subtle radial sanctuary glow
    final glowPaint = Paint()
      ..shader = ui.Gradient.radial(
        center,
        radius,
        [
          accentColor.withValues(alpha: isDark ? 0.14 : 0.08),
          accentColor.withValues(alpha: 0.0),
        ],
      );
    canvas.drawRect(Offset.zero & size, glowPaint);

    // Outer subtle border
    final outerRect = RRect.fromRectAndRadius(
      Rect.fromLTWH(2.5, 2.5, size.width - 5.0, size.height - 5.0),
      const Radius.circular(16),
    );
    final outerPaint = Paint()
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.1
      ..color = accentColor.withValues(alpha: 0.32);
    canvas.drawRRect(outerRect, outerPaint);

    // Inner gilded frame uniformly inset across any aspect ratio
    const inset = 10.0;
    final innerRect = RRect.fromRectAndRadius(
      Rect.fromLTWH(
        inset,
        inset,
        math.max(20.0, size.width - inset * 2),
        math.max(20.0, size.height - inset * 2),
      ),
      const Radius.circular(12),
    );
    final innerPaint = Paint()
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.5
      ..color = accentColor.withValues(alpha: 0.72);
    canvas.drawRRect(innerRect, innerPaint);

    // 4 Golden corner ornament dots
    final dotPaint = Paint()..color = accentColor.withValues(alpha: 0.88);
    const dInset = inset + 7.0;
    final corners = [
      Offset(dInset, dInset),
      Offset(size.width - dInset, dInset),
      Offset(dInset, size.height - dInset),
      Offset(size.width - dInset, size.height - dInset),
    ];
    for (final c in corners) {
      canvas.drawCircle(c, 2.6, dotPaint);
    }
  }

  @override
  bool shouldRepaint(covariant _LuxuryCardFramePainter oldDelegate) {
    return oldDelegate.accentColor != accentColor || oldDelegate.isDark != isDark;
  }
}
