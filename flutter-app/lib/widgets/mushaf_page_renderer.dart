import 'dart:math' as math;
import 'package:flutter/material.dart';
import '../engine/tajweed_engine.dart';
import '../fonts/qcf_font_manager.dart';
import '../models/quran_models.dart';
import '../theme/mushaf_theme.dart';
import 'mushaf_ornaments.dart';

/// Fixed 15-line Madinah Mushaf Page Renderer (QUL Layout ID 19 + QCF V4 COLR/CPAL + KFGQPC fallback).
/// 1:1 architectural mirror of Android `MushafPageRenderer.kt`.
class MushafPageRenderer extends StatefulWidget {
  const MushafPageRenderer({
    super.key,
    required this.fixedPage,
    required this.surahsByNumber,
    required this.ayahsByKey,
    required this.qcfFontManager,
    required this.tajweedEngine,
    required this.renderConfig,
    required this.palette,
    required this.showOrnaments,
    required this.highlightedAyahKey,
    this.focusedAyahKey,
    this.bookmarkedAyahKeys = const {},
    this.favoriteAyahKeys = const {},
    this.hifzMarkedAyahKeys = const {},
    required this.onWordTapped,
    required this.onWordLongPressed,
  });

  final MushafFixedPage fixedPage;
  final Map<int, Surah> surahsByNumber;
  final Map<String, Ayah> ayahsByKey;
  final QcfFontManager qcfFontManager;
  final TajweedEngine tajweedEngine;
  final TajweedRenderConfig renderConfig;
  final MushafPalette palette;
  final bool showOrnaments;
  final String? highlightedAyahKey;
  final String? focusedAyahKey;
  final Set<String> bookmarkedAyahKeys;
  final Set<String> favoriteAyahKeys;
  final Set<String> hifzMarkedAyahKeys;
  final ValueChanged<MushafWord> onWordTapped;
  final ValueChanged<MushafWord> onWordLongPressed;

  @override
  State<MushafPageRenderer> createState() => _MushafPageRendererState();
}

class _MushafPageRendererState extends State<MushafPageRenderer> {
  QcfPaletteVariant get _paletteVariant {
    if (widget.renderConfig.enabled && widget.palette.isDark) {
      return QcfPaletteVariant.darkTajweed;
    } else if (widget.renderConfig.enabled && !widget.palette.isDark) {
      return QcfPaletteVariant.paperTajweed;
    } else if (!widget.renderConfig.enabled && widget.palette.isDark) {
      return QcfPaletteVariant.darkClassic;
    } else {
      return QcfPaletteVariant.paperClassic;
    }
  }

  @override
  void initState() {
    super.initState();
    _ensureFontLoaded();
  }

  @override
  void didUpdateWidget(covariant MushafPageRenderer oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.fixedPage.pageNumber != widget.fixedPage.pageNumber ||
        oldWidget.renderConfig.enabled != widget.renderConfig.enabled ||
        oldWidget.palette.isDark != widget.palette.isDark) {
      _ensureFontLoaded();
    }
  }

  void _ensureFontLoaded() {
    final variant = _paletteVariant;
    widget.qcfFontManager.loadQcfFontFamily(widget.fixedPage.pageNumber, variant);
    widget.qcfFontManager.preloadAdjacentPages(widget.fixedPage.pageNumber, variant);
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: widget.qcfFontManager,
      builder: (context, _) {
        final qcfFamily = widget.qcfFontManager.getLoadedFontFamily(
          widget.fixedPage.pageNumber,
          _paletteVariant,
        );

        return LayoutBuilder(
          builder: (context, constraints) {
            final totalH = constraints.maxHeight;
            final totalW = constraints.maxWidth;
            final isOpening = widget.fixedPage.isOpeningSpread;
            final slotCount = isOpening
                ? math.max(8, widget.fixedPage.lines.length)
                : math.max(15, widget.fixedPage.lines.length);
            final slotHeight = isOpening
                ? (totalH * 0.72) / slotCount
                : totalH / slotCount;

            final usingQcf = qcfFamily != null;
            final baseFontSize = _computeOptimalFontSize(
              lines: widget.fixedPage.lines,
              fontFamily: qcfFamily ?? 'KFGQPCUthmanicHafs',
              usingQcf: usingQcf,
              availableWidth: totalW,
              slotHeight: slotHeight,
              isOpening: isOpening,
            );

            return Padding(
              padding: EdgeInsets.symmetric(vertical: isOpening ? 10 : 0),
              child: Column(
                mainAxisAlignment: isOpening
                    ? MainAxisAlignment.center
                    : MainAxisAlignment.spaceBetween,
                children: widget.fixedPage.lines.map((line) {
                  switch (line.type) {
                    case MushafLineType.surahName:
                      final surah = widget.surahsByNumber[line.surahNumber];
                      if (surah == null) return SizedBox(height: slotHeight);
                      return IlluminatedSurahHeaderLine(
                        surah: surah,
                        showOrnaments: widget.showOrnaments,
                        slotHeight: slotHeight,
                        palette: widget.palette,
                      );
                    case MushafLineType.basmallah:
                      return CalligraphicBasmalahLine(
                        slotHeight: slotHeight,
                        palette: widget.palette,
                      );
                    case MushafLineType.ayah:
                      return _FixedAyahLineWidget(
                        line: line,
                        qcfFamily: qcfFamily,
                        baseFontSize: baseFontSize,
                        slotHeight: slotHeight,
                        palette: widget.palette,
                        ayahsByKey: widget.ayahsByKey,
                        tajweedEngine: widget.tajweedEngine,
                        renderConfig: widget.renderConfig,
                        highlightedAyahKey: widget.highlightedAyahKey,
                        focusedAyahKey: widget.focusedAyahKey,
                        bookmarkedAyahKeys: widget.bookmarkedAyahKeys,
                        favoriteAyahKeys: widget.favoriteAyahKeys,
                        hifzMarkedAyahKeys: widget.hifzMarkedAyahKeys,
                        onWordTapped: widget.onWordTapped,
                        onWordLongPressed: widget.onWordLongPressed,
                      );
                  }
                }).toList(growable: false),
              ),
            );
          },
        );
      },
    );
  }

  double _computeOptimalFontSize({
    required List<MushafFixedLine> lines,
    required String fontFamily,
    required bool usingQcf,
    required double availableWidth,
    required double slotHeight,
    required bool isOpening,
  }) {
    final verticalCap = slotHeight * (usingQcf ? 0.64 : 0.54);
    double best = isOpening
        ? math.min(verticalCap, availableWidth / 10.5)
        : math.min(verticalCap, availableWidth / 12.2);

    final minGapRatio = usingQcf ? 0.04 : 0.14;
    final usableWidth = availableWidth * 0.99;

    for (final line in lines) {
      if (line.type != MushafLineType.ayah || line.words.isEmpty) continue;
      double totalAt100 = 0;
      for (final w in line.words) {
        if (usingQcf) {
          totalAt100 += _measureTextWidth(w.glyphCodeV2, fontFamily, 100);
        } else if (w.isAyahEnd) {
          totalAt100 += 105;
        } else {
          totalAt100 += _measureTextWidth(w.textUthmani, fontFamily, 100);
        }
      }
      final gaps = math.max(0, line.words.length - 1) * (100 * minGapRatio);
      final needed = totalAt100 + gaps;
      if (needed > 0) {
        final maxLineSize = (usableWidth / needed) * 100;
        final softFloor = maxLineSize * 1.06;
        if (softFloor < best) best = softFloor;
      }
    }
    return best.clamp(15.0, math.max(20.0, verticalCap));
  }

  double _measureTextWidth(String text, String family, double fontSize) {
    final tp = TextPainter(
      text: TextSpan(
        text: text,
        style: TextStyle(fontFamily: family, fontSize: fontSize),
      ),
      textDirection: TextDirection.rtl,
      maxLines: 1,
    )..layout();
    return tp.width;
  }
}

class _FixedAyahLineWidget extends StatelessWidget {
  const _FixedAyahLineWidget({
    required this.line,
    required this.qcfFamily,
    required this.baseFontSize,
    required this.slotHeight,
    required this.palette,
    required this.ayahsByKey,
    required this.tajweedEngine,
    required this.renderConfig,
    required this.highlightedAyahKey,
    required this.focusedAyahKey,
    required this.bookmarkedAyahKeys,
    required this.favoriteAyahKeys,
    required this.hifzMarkedAyahKeys,
    required this.onWordTapped,
    required this.onWordLongPressed,
  });

  final MushafFixedLine line;
  final String? qcfFamily;
  final double baseFontSize;
  final double slotHeight;
  final MushafPalette palette;
  final Map<String, Ayah> ayahsByKey;
  final TajweedEngine tajweedEngine;
  final TajweedRenderConfig renderConfig;
  final String? highlightedAyahKey;
  final String? focusedAyahKey;
  final Set<String> bookmarkedAyahKeys;
  final Set<String> favoriteAyahKeys;
  final Set<String> hifzMarkedAyahKeys;
  final ValueChanged<MushafWord> onWordTapped;
  final ValueChanged<MushafWord> onWordLongPressed;

  @override
  Widget build(BuildContext context) {
    final usingQcf = qcfFamily != null;
    final activeFamily = qcfFamily ?? 'KFGQPCUthmanicHafs';
    final isJustified =
        line.alignment == MushafLineAlignment.justify && line.words.length > 1;

    return SizedBox(
      width: double.infinity,
      height: slotHeight,
      child: FittedBox(
        fit: BoxFit.scaleDown,
        child: SizedBox(
          width: MediaQuery.sizeOf(context).width - 20,
          height: slotHeight,
          child: Directionality(
            textDirection: TextDirection.rtl,
            child: Row(
              mainAxisAlignment: isJustified
                  ? MainAxisAlignment.spaceBetween
                  : MainAxisAlignment.center,
              crossAxisAlignment: CrossAxisAlignment.center,
              children: line.words.map((word) {
                final key = '${word.surahNumber}:${word.ayahNumber}';
                final isHighlighted = highlightedAyahKey == key;
                final isFocused = focusedAyahKey == key;
                final isBookmarked = bookmarkedAyahKeys.contains(key);
                final isFavorite = favoriteAyahKeys.contains(key) || hifzMarkedAyahKeys.contains(key);

                final Color focusBg = palette.isDark
                    ? const Color(0x5CFBBF24)
                    : const Color(0x52F59E0B);
                final Color focusBar = palette.isDark
                    ? const Color(0xFFFFD166)
                    : const Color(0xFFE07A00);
                final Color bookmarkBg = palette.isDark
                    ? const Color(0x4222A89A)
                    : const Color(0x3316876B);
                final Color bookmarkBar = palette.isDark
                    ? const Color(0xCC4ADBC8)
                    : const Color(0xBF127359);
                final Color favoriteBg = palette.isDark
                    ? const Color(0x40E8BF5A)
                    : const Color(0x36D49B24);
                final Color favoriteBar = palette.isDark
                    ? const Color(0xCCE8C774)
                    : const Color(0xBFA87B12);

                BoxDecoration? decoration;
                if (isFocused) {
                  decoration = BoxDecoration(
                    color: focusBg,
                    borderRadius: BorderRadius.circular(6),
                    border: Border(
                      top: BorderSide(color: focusBar, width: 2.2),
                      bottom: BorderSide(color: focusBar, width: 2.2),
                    ),
                  );
                } else if (isHighlighted) {
                  decoration = BoxDecoration(
                    color: palette.ayahHighlightBg,
                    borderRadius: BorderRadius.circular(6),
                  );
                } else if (isBookmarked) {
                  decoration = BoxDecoration(
                    color: bookmarkBg,
                    borderRadius: BorderRadius.circular(6),
                    border: Border(
                      bottom: BorderSide(color: bookmarkBar, width: 2.2),
                      top: isFavorite
                          ? BorderSide(color: favoriteBar, width: 2.0)
                          : BorderSide.none,
                    ),
                  );
                } else if (isFavorite) {
                  decoration = BoxDecoration(
                    color: favoriteBg,
                    borderRadius: BorderRadius.circular(6),
                    border: Border(
                      bottom: BorderSide(color: favoriteBar, width: 2.0),
                    ),
                  );
                }

                Widget child;
                if (usingQcf) {
                  child = Text(
                    word.glyphCodeV2,
                    textDirection: TextDirection.rtl,
                    maxLines: 1,
                    style: TextStyle(
                      fontFamily: activeFamily,
                      fontSize: baseFontSize,
                      color: palette.textPrimary,
                      height: 1.0,
                    ),
                  );
                } else if (word.isAyahEnd) {
                  child = OfflineAyahMedallion(
                    ayahNumber: word.ayahNumber,
                    diameter: (slotHeight * 0.68).clamp(20.0, 32.0),
                    isDark: palette.isDark,
                  );
                } else {
                  child = RichText(
                    textDirection: TextDirection.rtl,
                    maxLines: 1,
                    text: buildOfflineMushafWordSpan(
                      word: word,
                      fontFamily: activeFamily,
                      fontSize: baseFontSize,
                      palette: palette,
                      ayahsByKey: ayahsByKey,
                      tajweedEngine: tajweedEngine,
                      renderConfig: renderConfig,
                    ),
                  );
                }

                return GestureDetector(
                  behavior: HitTestBehavior.opaque,
                  onTap: () => onWordTapped(word),
                  onLongPress: () => onWordLongPressed(word),
                  child: Container(
                    padding: EdgeInsets.symmetric(
                      horizontal: isJustified ? 0.5 : 2.5,
                      vertical: 2,
                    ),
                    decoration: decoration,
                    child: child,
                  ),
                );
              }).toList(growable: false),
            ),
          ),
        ),
      ),
    );
  }
}

TextSpan buildOfflineMushafWordSpan({
  required MushafWord word,
  required String fontFamily,
  required double fontSize,
  required MushafPalette palette,
  required Map<String, Ayah> ayahsByKey,
  required TajweedEngine tajweedEngine,
  required TajweedRenderConfig renderConfig,
  double height = 1.0,
}) {
  final baseStyle = TextStyle(
    fontFamily: fontFamily,
    fontSize: fontSize,
    color: palette.textPrimary,
    height: height,
  );
  if (!renderConfig.enabled) {
    return TextSpan(text: word.textUthmani, style: baseStyle);
  }

  final ayah = ayahsByKey['${word.surahNumber}:${word.ayahNumber}'];
  if (ayah == null || ayah.tajweedSpans.isEmpty) {
    return TextSpan(text: word.textUthmani, style: baseStyle);
  }

  final tokens = ayah.uthmaniText.split(' ');
  final idx = (word.position - 1).clamp(0, math.max(0, tokens.length - 1));
  int offset = 0;
  for (int t = 0; t < idx; t++) {
    offset += tokens[t].length + 1;
  }
  final endOffset = math.min(
    ayah.uthmaniText.length,
    offset + (idx < tokens.length ? tokens[idx].length : 0),
  );

  final text = word.textUthmani;
  final children = <InlineSpan>[];
  int cursor = 0;

  for (final sp in ayah.tajweedSpans) {
    if (sp.end <= offset || sp.start >= endOffset) continue;
    final resolved = tajweedEngine.resolveColor(sp.ruleCode, renderConfig);
    if (resolved == null) continue;
    final ls = (sp.start - offset).clamp(0, text.length);
    final le = (sp.end - offset).clamp(0, text.length);
    if (ls >= le || le <= cursor) continue;
    final effStart = math.max(ls, cursor);
    if (effStart > cursor) {
      children.add(TextSpan(text: text.substring(cursor, effStart), style: baseStyle));
    }
    children.add(TextSpan(
      text: text.substring(effStart, le),
      style: baseStyle.copyWith(color: resolved),
    ));
    cursor = le;
  }
  if (children.isEmpty) return TextSpan(text: text, style: baseStyle);
  if (cursor < text.length) {
    children.add(TextSpan(text: text.substring(cursor), style: baseStyle));
  }
  return TextSpan(children: children, style: baseStyle);
}

class OfflineAyahMedallion extends StatelessWidget {
  const OfflineAyahMedallion({
    super.key,
    required this.ayahNumber,
    required this.diameter,
    required this.isDark,
  });

  final int ayahNumber;
  final double diameter;
  final bool isDark;

  @override
  Widget build(BuildContext context) {
    final green = isDark ? const Color(0xFF47B385) : const Color(0xFF56A977);
    final rose = isDark ? const Color(0xFFE36B8B) : const Color(0xFFD52B5E);
    final inner = isDark ? const Color(0xFF16241F) : const Color(0xFFFFFDF5);
    final numColor = isDark ? Colors.white : const Color(0xFF171711);

    return SizedBox(
      width: diameter,
      height: diameter,
      child: CustomPaint(
        painter: _OfflineMedallionPainter(
          green: green,
          rose: rose,
          inner: inner,
        ),
        child: Center(
          child: Text(
            TajweedEngine.toArabicDigits(ayahNumber),
            style: TextStyle(
              fontFamily: 'KFGQPCUthmanicHafs',
              fontSize: ayahNumber >= 100 ? diameter * 0.36 : diameter * 0.45,
              color: numColor,
              height: 1.0,
            ),
          ),
        ),
      ),
    );
  }
}

class _OfflineMedallionPainter extends CustomPainter {
  const _OfflineMedallionPainter({
    required this.green,
    required this.rose,
    required this.inner,
  });

  final Color green;
  final Color rose;
  final Color inner;

  @override
  void paint(Canvas canvas, Size size) {
    final center = Offset(size.width / 2, size.height / 2);
    final radius = (size.shortestSide / 2) * 0.86;

    final fillPaint = Paint()
      ..color = inner
      ..style = PaintingStyle.fill;
    final ringPaint = Paint()
      ..color = green
      ..style = PaintingStyle.stroke
      ..strokeWidth = (radius * 0.24).clamp(1.2, 3.2);
    final rosePaint = Paint()
      ..color = rose
      ..style = PaintingStyle.fill;

    canvas.drawCircle(center, radius * 0.92, fillPaint);
    canvas.drawCircle(center, radius * 0.92, ringPaint);
    canvas.drawCircle(
      Offset(center.dx, center.dy - radius * 0.95),
      radius * 0.22,
      rosePaint,
    );
    canvas.drawCircle(
      Offset(center.dx, center.dy + radius * 0.95),
      radius * 0.22,
      rosePaint,
    );
  }

  @override
  bool shouldRepaint(covariant _OfflineMedallionPainter oldDelegate) =>
      oldDelegate.green != green ||
      oldDelegate.rose != rose ||
      oldDelegate.inner != inner;
}
