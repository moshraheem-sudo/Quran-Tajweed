import 'package:flutter/material.dart';
import '../engine/tajweed_engine.dart';
import '../models/quran_models.dart';
import '../theme/mushaf_theme.dart';

const List<String> _arabicJuzOrdinals = [
  '',
  'الأول', 'الثاني', 'الثالث', 'الرابع', 'الخامس',
  'السادس', 'السابع', 'الثامن', 'التاسع', 'العاشر',
  'الحادي عشر', 'الثاني عشر', 'الثالث عشر', 'الرابع عشر', 'الخامس عشر',
  'السادس عشر', 'السابع عشر', 'الثامن عشر', 'التاسع عشر', 'العشرون',
  'الحادي والعشرون', 'الثاني والعشرون', 'الثالث والعشرون', 'الرابع والعشرون', 'الخامس والعشرون',
  'السادس والعشرون', 'السابع والعشرون', 'الثامن والعشرون', 'التاسع والعشرون', 'الثلاثون',
];

String formatJuzArabicOrdinal(int juzNumber) {
  final ord = (juzNumber >= 1 && juzNumber < _arabicJuzOrdinals.length)
      ? _arabicJuzOrdinals[juzNumber]
      : TajweedEngine.toArabicDigits(juzNumber);
  return 'الجزء $ord';
}

String formatHizbQuarterArabic(int hizbQuarter) {
  final hizb = ((hizbQuarter - 1) ~/ 4) + 1;
  final q = ((hizbQuarter - 1) % 4) + 1;
  final hArabic = TajweedEngine.toArabicDigits(hizb);
  switch (q) {
    case 1:
      return 'الحزب $hArabic';
    case 2:
      return 'ربع الحزب $hArabic';
    case 3:
      return 'نصف الحزب $hArabic';
    default:
      return 'ثلاثة أرباع الحزب $hArabic';
  }
}

final RegExp _surahDiacriticsRegex = RegExp(r'[\u064B-\u065F\u0670]');

String cleanSurahHeaderLabel(Surah surah) {
  final noDiacritics = surah.name
      .replaceAll(_surahDiacriticsRegex, '')
      .replaceAll('ٱ', 'ا')
      .replaceAll('سورة ', '')
      .trim();
  return 'سورة $noDiacritics';
}

/// Top emerald & gold interlocking geometric mosaic frieze with golden scalloped lace.
class MushafTopMosaicFrieze extends StatelessWidget {
  const MushafTopMosaicFrieze({super.key, required this.palette});
  final MushafPalette palette;

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      width: double.infinity,
      height: 22,
      child: CustomPaint(painter: _MosaicFriezePainter(palette: palette, isBottom: false)),
    );
  }
}

/// Bottom mosaic frieze mirroring top with centered octagonal page number medallion.
class MushafBottomMosaicFrieze extends StatelessWidget {
  const MushafBottomMosaicFrieze({
    super.key,
    required this.pageNumber,
    required this.showOrnaments,
    required this.palette,
  });

  final int pageNumber;
  final bool showOrnaments;
  final MushafPalette palette;

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      width: double.infinity,
      height: showOrnaments ? 32 : 26,
      child: Stack(
        alignment: Alignment.bottomCenter,
        children: [
          if (showOrnaments)
            SizedBox(
              width: double.infinity,
              height: 24,
              child: CustomPaint(painter: _MosaicFriezePainter(palette: palette, isBottom: true)),
            ),
          Padding(
            padding: const EdgeInsets.only(bottom: 1),
            child: SizedBox(
              width: 52,
              height: 28,
              child: CustomPaint(
                painter: _OctagonBadgePainter(palette: palette),
                child: Center(
                  child: Text(
                    TajweedEngine.toArabicDigits(pageNumber),
                    style: TextStyle(
                      fontFamily: 'Cairo',
                      fontSize: 12,
                      fontWeight: FontWeight.bold,
                      color: palette.textPrimary,
                    ),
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

/// 3-Column illuminated header bar: Right = Surah | Center = Hizb Quarter | Left = Juz Ordinal.
class MushafReferenceTopHeaderBar extends StatelessWidget {
  const MushafReferenceTopHeaderBar({
    super.key,
    required this.surah,
    required this.juzNumber,
    required this.hizbQuarter,
    required this.showOrnaments,
    required this.palette,
  });

  final Surah surah;
  final int juzNumber;
  final int hizbQuarter;
  final bool showOrnaments;
  final MushafPalette palette;

  @override
  Widget build(BuildContext context) {
    final textStyle = TextStyle(
      fontFamily: 'Amiri',
      fontSize: 13,
      fontWeight: FontWeight.bold,
      color: palette.textSecondary,
    );

    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 4),
      child: SizedBox(
        height: 28,
        child: CustomPaint(
          painter: showOrnaments ? _TopHeaderBarPainter(palette: palette) : null,
          child: Directionality(
            textDirection: TextDirection.rtl,
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 8),
              child: Row(
                children: [
                  Expanded(
                    flex: 32,
                    child: Text(
                      cleanSurahHeaderLabel(surah),
                      style: textStyle,
                      textAlign: TextAlign.center,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                    ),
                  ),
                  Expanded(
                    flex: 36,
                    child: Text(
                      formatHizbQuarterArabic(hizbQuarter),
                      style: textStyle.copyWith(fontSize: 12.5),
                      textAlign: TextAlign.center,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                    ),
                  ),
                  Expanded(
                    flex: 32,
                    child: Text(
                      formatJuzArabicOrdinal(juzNumber),
                      style: textStyle,
                      textAlign: TextAlign.center,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                    ),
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

/// Illuminated emerald-green & antique-gold Madinah Surah header cartouche (1:1 mirror of Android).
/// Replaces floral rosettes with symmetrical authentic metadata wings:
/// - Right wing (اليمين): Surah revelation type ("مكية" / "مدنية")
/// - Center medallion (الوسط): Calligraphic Surah name via bundled `qcf_surah_names.ttf`
/// - Left wing (اليسار): Complete Ayah count ("آياتها ٢٨٦")
class IlluminatedSurahHeaderLine extends StatelessWidget {
  const IlluminatedSurahHeaderLine({
    super.key,
    required this.surah,
    required this.showOrnaments,
    required this.slotHeight,
    required this.palette,
  });

  final Surah surah;
  final bool showOrnaments;
  final double slotHeight;
  final MushafPalette palette;

  @override
  Widget build(BuildContext context) {
    final paddedNum = surah.number.toString().padLeft(3, '0');
    final revelationLabel = surah.arabicRevelationType;
    final ayahCountLabel = 'آياتها ${TajweedEngine.toArabicDigits(surah.ayahCount)}';
    final wingTextColor = palette.surahWingText;
    final metaFontSize = (slotHeight * 0.29).clamp(10.5, 13.5);
    final surahGlyphSize = (slotHeight * 0.66).clamp(18.0, 33.0);

    return Semantics(
      label: '${surah.name}، $revelationLabel، $ayahCountLabel',
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 1),
        child: SizedBox(
          width: double.infinity,
          height: slotHeight,
          child: CustomPaint(
            painter: _SurahCartouchePainter(
              palette: palette,
              showOrnaments: showOrnaments,
            ),
            child: Directionality(
              textDirection: TextDirection.rtl,
              child: Padding(
                padding: const EdgeInsets.symmetric(horizontal: 4),
                child: Row(
                  crossAxisAlignment: CrossAxisAlignment.center,
                  children: [
                    // Right Wing (اليمين): Revelation Type (مكية / مدنية)
                    Expanded(
                      flex: 275,
                      child: Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 4),
                        child: Text(
                          revelationLabel,
                          textAlign: TextAlign.center,
                          maxLines: 1,
                          softWrap: false,
                          overflow: TextOverflow.ellipsis,
                          style: TextStyle(
                            fontFamily: 'Amiri',
                            fontSize: metaFontSize,
                            fontWeight: FontWeight.bold,
                            color: showOrnaments ? wingTextColor : palette.textSecondary,
                          ),
                        ),
                      ),
                    ),
                    // Center Medallion (الوسط): Calligraphic Surah Name
                    Expanded(
                      flex: 450,
                      child: Center(
                        child: Directionality(
                          textDirection: TextDirection.ltr,
                          child: Row(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              Text(
                                paddedNum,
                                maxLines: 1,
                                style: TextStyle(
                                  fontFamily: 'QcfSurahNames',
                                  fontSize: surahGlyphSize,
                                  color: palette.surahBannerText,
                                ),
                              ),
                              Text(
                                'surah',
                                maxLines: 1,
                                style: TextStyle(
                                  fontFamily: 'QcfSurahNames',
                                  fontSize: surahGlyphSize,
                                  color: palette.surahBannerText,
                                ),
                              ),
                            ],
                          ),
                        ),
                      ),
                    ),
                    // Left Wing (اليسار): Complete Ayah Count (آياتها ٢٨٦)
                    Expanded(
                      flex: 275,
                      child: Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 4),
                        child: Text(
                          ayahCountLabel,
                          textAlign: TextAlign.center,
                          maxLines: 1,
                          softWrap: false,
                          overflow: TextOverflow.ellipsis,
                          style: TextStyle(
                            fontFamily: 'Amiri',
                            fontSize: metaFontSize,
                            fontWeight: FontWeight.bold,
                            color: showOrnaments ? wingTextColor : palette.textSecondary,
                          ),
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
    );
  }
}

/// Authentic Basmalah calligraphic line occupying its exact fixed slot.
class CalligraphicBasmalahLine extends StatelessWidget {
  const CalligraphicBasmalahLine({
    super.key,
    required this.slotHeight,
    required this.palette,
  });

  final double slotHeight;
  final MushafPalette palette;

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      width: double.infinity,
      height: slotHeight,
      child: Center(
        child: FittedBox(
          fit: BoxFit.scaleDown,
          child: Text(
            'بِسۡمِ ٱللَّهِ ٱلرَّحۡمَـٰنِ ٱلرَّحِيمِ',
            textDirection: TextDirection.rtl,
            style: TextStyle(
              fontFamily: 'KFGQPCUthmanicHafs',
              fontSize: (slotHeight * 0.56).clamp(16.0, 30.0),
              color: palette.textPrimary,
            ),
          ),
        ),
      ),
    );
  }
}

class MushafReferencePageScaffold extends StatelessWidget {
  const MushafReferencePageScaffold({
    super.key,
    required this.surah,
    required this.pageNumber,
    required this.juzNumber,
    required this.hizbQuarter,
    required this.showOrnaments,
    required this.palette,
    required this.body,
    this.expandToContent = false,
  });

  final Surah surah;
  final int pageNumber;
  final int juzNumber;
  final int hizbQuarter;
  final bool showOrnaments;
  final MushafPalette palette;
  final Widget body;
  final bool expandToContent;

  @override
  Widget build(BuildContext context) {
    final paddedBody = Padding(
      padding: EdgeInsets.symmetric(
        horizontal: 10,
        vertical: expandToContent ? 4 : 0,
      ),
      child: body,
    );
    return Container(
      color: palette.pageBackground,
      child: Column(
        mainAxisSize: expandToContent ? MainAxisSize.min : MainAxisSize.max,
        children: [
          if (showOrnaments) MushafTopMosaicFrieze(palette: palette),
          MushafReferenceTopHeaderBar(
            surah: surah,
            juzNumber: juzNumber,
            hizbQuarter: hizbQuarter,
            showOrnaments: showOrnaments,
            palette: palette,
          ),
          if (expandToContent)
            paddedBody
          else
            Expanded(child: paddedBody),
          MushafBottomMosaicFrieze(
            pageNumber: pageNumber,
            showOrnaments: showOrnaments,
            palette: palette,
          ),
        ],
      ),
    );
  }
}

class _MosaicFriezePainter extends CustomPainter {
  const _MosaicFriezePainter({required this.palette, required this.isBottom});
  final MushafPalette palette;
  final bool isBottom;

  @override
  void paint(Canvas canvas, Size size) {
    final emerald = palette.ornamentPrimary;
    final gold = palette.ornamentGold;
    final innerCream = palette.isDark ? const Color(0xFF14211C) : const Color(0xFFFFFDF5);

    final bandTop = isBottom ? 6.0 : 0.0;
    final bandH = isBottom ? size.height - 6.0 : 15.0;

    canvas.drawRect(
      Rect.fromLTWH(0, bandTop, size.width, bandH),
      Paint()..color = emerald,
    );

    final goldLine = Paint()
      ..color = gold
      ..strokeWidth = 1.3;
    canvas.drawLine(Offset(0, bandTop + 1), Offset(size.width, bandTop + 1), goldLine);
    canvas.drawLine(Offset(0, bandTop + bandH - 1), Offset(size.width, bandTop + bandH - 1), goldLine);

    const tileW = 14.0;
    final count = (size.width / tileW).ceil() + 1;
    final cy = bandTop + bandH / 2;
    final halfH = bandH * 0.34;
    const halfW = tileW * 0.44;

    final diamondStroke = Paint()
      ..color = gold
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.25;
    final creamFill = Paint()..color = innerCream;

    for (int i = 0; i < count; i++) {
      final cx = i * tileW + tileW / 2;
      final path = Path()
        ..moveTo(cx, cy - halfH)
        ..lineTo(cx + halfW, cy)
        ..lineTo(cx, cy + halfH)
        ..lineTo(cx - halfW, cy)
        ..close();
      canvas.drawPath(path, diamondStroke);
      canvas.drawCircle(Offset(cx, cy), 2.0, creamFill);
    }

    final lacePaint = Paint()
      ..color = gold.withValues(alpha: 0.85)
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.0;

    for (int i = 0; i < count; i++) {
      final startX = i * tileW;
      final yBase = isBottom ? bandTop : bandH;
      final ctrlY = isBottom ? yBase - 7.5 : yBase + 7.5;
      final arch = Path()
        ..moveTo(startX, yBase)
        ..quadraticBezierTo(startX + tileW / 2, ctrlY, startX + tileW, yBase);
      canvas.drawPath(arch, lacePaint);
    }
  }

  @override
  bool shouldRepaint(covariant _MosaicFriezePainter old) =>
      old.palette != palette || old.isBottom != isBottom;
}

class _OctagonBadgePainter extends CustomPainter {
  const _OctagonBadgePainter({required this.palette});
  final MushafPalette palette;

  @override
  void paint(Canvas canvas, Size size) {
    final w = size.width;
    final h = size.height;
    const cut = 8.0;
    final oct = Path()
      ..moveTo(cut, 0)
      ..lineTo(w - cut, 0)
      ..lineTo(w, cut)
      ..lineTo(w, h - cut)
      ..lineTo(w - cut, h)
      ..lineTo(cut, h)
      ..lineTo(0, h - cut)
      ..lineTo(0, cut)
      ..close();

    canvas.drawPath(oct, Paint()..color = palette.pageBackground);
    canvas.drawPath(
      oct,
      Paint()
        ..color = palette.ornamentGold
        ..style = PaintingStyle.stroke
        ..strokeWidth = 1.6,
    );
  }

  @override
  bool shouldRepaint(covariant _OctagonBadgePainter old) => old.palette != palette;
}

class _TopHeaderBarPainter extends CustomPainter {
  const _TopHeaderBarPainter({required this.palette});
  final MushafPalette palette;

  @override
  void paint(Canvas canvas, Size size) {
    final rrect = RRect.fromRectAndRadius(Offset.zero & size, const Radius.circular(10));
    canvas.drawRRect(rrect, Paint()..color = palette.surahBannerBg);
    canvas.drawRRect(
      rrect,
      Paint()
        ..color = palette.ornamentGold
        ..style = PaintingStyle.stroke
        ..strokeWidth = 1.0,
    );
    final divPaint = Paint()
      ..color = palette.ornamentGold
      ..strokeWidth = 0.9;
    final x1 = size.width * 0.32;
    final x2 = size.width * 0.68;
    canvas.drawLine(Offset(x1, 4), Offset(x1, size.height - 4), divPaint);
    canvas.drawLine(Offset(x2, 4), Offset(x2, size.height - 4), divPaint);
  }

  @override
  bool shouldRepaint(covariant _TopHeaderBarPainter old) => old.palette != palette;
}

class _SurahCartouchePainter extends CustomPainter {
  const _SurahCartouchePainter({
    required this.palette,
    required this.showOrnaments,
  });

  final MushafPalette palette;
  final bool showOrnaments;

  @override
  void paint(Canvas canvas, Size size) {
    final w = size.width;
    final h = size.height;
    final gold = palette.ornamentGold;

    if (!showOrnaments) {
      final linePaint = Paint()
        ..color = gold.withValues(alpha: 0.55)
        ..strokeWidth = 0.8;
      canvas.drawLine(const Offset(0, 1), Offset(w, 1), linePaint);
      canvas.drawLine(Offset(0, h - 1), Offset(w, h - 1), linePaint);
      return;
    }

    final wingGreen = palette.surahBannerBorder;
    final wingCardBg = palette.surahWingBg;
    const outerR = 6.0;
    const inset = 2.0;
    const innerPad = 3.5;
    final panelH = (h - innerPad * 2).clamp(6.0, h);

    // Parchment base + double outer frame
    canvas.drawRRect(
      RRect.fromRectAndRadius(Offset.zero & size, const Radius.circular(outerR)),
      Paint()..color = palette.surahBannerBg,
    );
    canvas.drawRRect(
      RRect.fromRectAndRadius(Offset.zero & size, const Radius.circular(outerR)),
      Paint()
        ..color = wingGreen.withValues(alpha: 0.78)
        ..style = PaintingStyle.stroke
        ..strokeWidth = 1.4,
    );
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        Rect.fromLTWH(inset, inset, w - inset * 2, h - inset * 2),
        const Radius.circular(4.5),
      ),
      Paint()
        ..color = gold
        ..style = PaintingStyle.stroke
        ..strokeWidth = 0.85,
    );

    // Symmetrical left & right metadata wing panels harmonized with page theme
    final wingW = (w - innerPad * 2) * 0.275;
    final leftWingX = innerPad;
    final rightWingX = w - innerPad - wingW;

    for (final wx in [leftWingX, rightWingX]) {
      canvas.drawRRect(
        RRect.fromRectAndRadius(
          Rect.fromLTWH(wx, innerPad, wingW, panelH),
          const Radius.circular(4.0),
        ),
        Paint()..color = wingCardBg,
      );
      const subInset = 1.8;
      canvas.drawRRect(
        RRect.fromRectAndRadius(
          Rect.fromLTWH(
            wx + subInset,
            innerPad + subInset,
            (wingW - subInset * 2).clamp(2.0, wingW),
            (panelH - subInset * 2).clamp(2.0, panelH),
          ),
          const Radius.circular(3.0),
        ),
        Paint()
          ..color = gold.withValues(alpha: 0.82)
          ..style = PaintingStyle.stroke
          ..strokeWidth = 0.8,
      );
    }

    // Central scalloped ivory cartouche for calligraphic Surah name
    const cartGap = 4.0;
    final cartLeft = leftWingX + wingW + cartGap;
    final cartRight = rightWingX - cartGap;
    if (cartRight > cartLeft) {
      final cartW = cartRight - cartLeft;
      final cartRadius = (panelH * 0.46).clamp(4.0, cartW * 0.22);
      final cartRect = Rect.fromLTWH(cartLeft, innerPad, cartW, panelH);

      canvas.drawRRect(
        RRect.fromRectAndRadius(cartRect, Radius.circular(cartRadius)),
        Paint()..color = palette.pageBackground,
      );
      canvas.drawRRect(
        RRect.fromRectAndRadius(cartRect, Radius.circular(cartRadius)),
        Paint()
          ..color = gold
          ..style = PaintingStyle.stroke
          ..strokeWidth = 1.25,
      );
      canvas.drawRRect(
        RRect.fromRectAndRadius(
          cartRect.deflate(2.0),
          Radius.circular((cartRadius - 1.0).clamp(2.0, cartRadius)),
        ),
        Paint()
          ..color = wingGreen.withValues(alpha: 0.28)
          ..style = PaintingStyle.stroke
          ..strokeWidth = 0.65,
      );

      // Gold diamond clasps connecting the wings to the center cartouche
      const claspR = 2.3;
      final cy = h / 2;
      final claspPaint = Paint()..color = gold;
      for (final cx in [cartLeft - cartGap * 0.5, cartRight + cartGap * 0.5]) {
        final diamond = Path()
          ..moveTo(cx, cy - claspR)
          ..lineTo(cx + claspR, cy)
          ..lineTo(cx, cy + claspR)
          ..lineTo(cx - claspR, cy)
          ..close();
        canvas.drawPath(diamond, claspPaint);
      }
    }
  }

  @override
  bool shouldRepaint(covariant _SurahCartouchePainter old) =>
      old.palette != palette || old.showOrnaments != showOrnaments;
}
