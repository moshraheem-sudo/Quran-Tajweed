import 'dart:math' as math;
import 'package:flutter/material.dart';

/// Celestial mosque dome, clouds, and golden arch filigree header backdrop
/// matched to the Sky-Azure & Gold Download Center design (with Dark/Sepia variants).
class DownloadsHubTopSkyBanner extends StatelessWidget {
  const DownloadsHubTopSkyBanner({
    super.key,
    required this.isDark,
    required this.isSepia,
  });

  final bool isDark;
  final bool isSepia;

  @override
  Widget build(BuildContext context) {
    final skyTop = isDark
        ? const Color(0xFF0E2138)
        : isSepia
            ? const Color(0xFFE1D0B0)
            : const Color(0xFFB5DEF8);
    final skyMid = isDark
        ? const Color(0xFF152E4D)
        : isSepia
            ? const Color(0xFFECE0C8)
            : const Color(0xFFD9EEFC);
    final skyFade = isDark
        ? const Color(0xFF0B1120)
        : isSepia
            ? const Color(0xFFF4ECD8)
            : const Color(0xFFEAF5FD);

    return DecoratedBox(
      decoration: BoxDecoration(
        gradient: LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [skyTop, skyMid, skyFade],
        ),
      ),
      child: CustomPaint(
        painter: _TopSkyBannerPainter(
          isDark: isDark,
          isSepia: isSepia,
        ),
      ),
    );
  }
}

class _TopSkyBannerPainter extends CustomPainter {
  const _TopSkyBannerPainter({
    required this.isDark,
    required this.isSepia,
  });

  final bool isDark;
  final bool isSepia;

  @override
  void paint(Canvas canvas, Size size) {
    final w = size.width;
    final h = size.height;

    final domePrimary = isDark
        ? const Color(0xFF38BDF8).withValues(alpha: 0.28)
        : isSepia
            ? const Color(0xFF9D7D50).withValues(alpha: 0.36)
            : const Color(0xFF2896D3);

    final domeSecondary = isDark
        ? const Color(0xFF1E5F96).withValues(alpha: 0.42)
        : isSepia
            ? const Color(0xFFC3A576).withValues(alpha: 0.42)
            : const Color(0xFF69BEEA);

    final domeMist = isDark
        ? const Color(0xFF16273E).withValues(alpha: 0.85)
        : isSepia
            ? const Color(0xFFF4ECD8).withValues(alpha: 0.88)
            : const Color(0xFFF5FAFE).withValues(alpha: 0.88);

    final goldFiligree = isDark
        ? const Color(0xFFFBBF24).withValues(alpha: 0.50)
        : isSepia
            ? const Color(0xFFA67C37).withValues(alpha: 0.55)
            : const Color(0xFFD6AE5C).withValues(alpha: 0.72);

    // Soft luminous clouds
    final cloudPaint1 = Paint()
      ..shader = RadialGradient(
        colors: [
          Colors.white.withValues(alpha: isDark ? 0.10 : 0.55),
          Colors.transparent,
        ],
      ).createShader(Rect.fromCircle(center: Offset(w * 0.48, h * 0.32), radius: w * 0.36));
    canvas.drawCircle(Offset(w * 0.48, h * 0.32), w * 0.36, cloudPaint1);

    final cloudPaint2 = Paint()
      ..shader = RadialGradient(
        colors: [
          Colors.white.withValues(alpha: isDark ? 0.08 : 0.48),
          Colors.transparent,
        ],
      ).createShader(Rect.fromCircle(center: Offset(w * 0.28, h * 0.18), radius: w * 0.28));
    canvas.drawCircle(Offset(w * 0.28, h * 0.18), w * 0.28, cloudPaint2);

    // Top-left arch filigree frame
    final archPath = Path()
      ..moveTo(0, h * 0.84)
      ..cubicTo(w * 0.03, h * 0.36, w * 0.14, h * 0.08, w * 0.34, 0);
    canvas.drawPath(
      archPath,
      Paint()
        ..color = Colors.white.withValues(alpha: isDark ? 0.18 : 0.65)
        ..style = PaintingStyle.stroke
        ..strokeWidth = 7,
    );
    canvas.drawPath(
      archPath,
      Paint()
        ..color = goldFiligree
        ..style = PaintingStyle.stroke
        ..strokeWidth = 2.2,
    );

    final innerArch = Path()
      ..moveTo(0, h * 0.70)
      ..cubicTo(w * 0.02, h * 0.32, w * 0.11, h * 0.08, w * 0.28, 0);
    canvas.drawPath(
      innerArch,
      Paint()
        ..color = goldFiligree.withValues(alpha: 0.55)
        ..style = PaintingStyle.stroke
        ..strokeWidth = 1.4,
    );

    for (int i = 1; i <= 4; i++) {
      canvas.drawCircle(
        Offset(w * 0.05, h * 0.10),
        i * 18.0,
        Paint()
          ..color = goldFiligree.withValues(alpha: 0.26)
          ..style = PaintingStyle.stroke
          ..strokeWidth = 1.2,
      );
    }

    // Mosque silhouette on left half
    final mosqueCenterX = w * 0.23;
    final baseY = h * 0.90;
    final domeRadius = math.min(w * 0.135, h * 0.50);

    final mistHalo = Paint()
      ..shader = RadialGradient(
        colors: [domeSecondary.withValues(alpha: 0.35), Colors.transparent],
      ).createShader(
        Rect.fromCircle(
          center: Offset(mosqueCenterX, baseY - domeRadius * 0.7),
          radius: domeRadius * 2.1,
        ),
      );
    canvas.drawCircle(Offset(mosqueCenterX, baseY - domeRadius * 0.7), domeRadius * 2.1, mistHalo);

    final minaretOffsets = [
      (-domeRadius * 1.65, 1.85),
      (domeRadius * 1.48, 1.55),
      (domeRadius * 2.05, 1.28),
    ];
    for (final (dx, heightScale) in minaretOffsets) {
      final mx = mosqueCenterX + dx;
      final topY = baseY - domeRadius * heightScale;
      final mw = domeRadius * 0.16;
      canvas.drawRect(
        Rect.fromLTWH(mx - mw * 0.5, topY + domeRadius * 0.28, mw, baseY - (topY + domeRadius * 0.28)),
        Paint()..color = domeSecondary,
      );
      canvas.drawRect(
        Rect.fromLTWH(mx - mw * 0.78, topY + domeRadius * 0.34, mw * 1.56, 4),
        Paint()..color = domePrimary,
      );
      final cap = Path()
        ..moveTo(mx - mw * 0.6, topY + domeRadius * 0.28)
        ..quadraticBezierTo(mx, topY + domeRadius * 0.04, mx, topY)
        ..quadraticBezierTo(mx, topY + domeRadius * 0.04, mx + mw * 0.6, topY + domeRadius * 0.28)
        ..close();
      canvas.drawPath(cap, Paint()..color = domePrimary);
      canvas.drawLine(
        Offset(mx, topY),
        Offset(mx, topY - 12),
        Paint()
          ..color = domePrimary
          ..strokeWidth = 2.2
          ..strokeCap = StrokeCap.round,
      );
    }

    final domePath = Path()
      ..moveTo(mosqueCenterX - domeRadius, baseY - domeRadius * 0.42)
      ..cubicTo(
        mosqueCenterX - domeRadius * 1.05,
        baseY - domeRadius * 1.15,
        mosqueCenterX - domeRadius * 0.38,
        baseY - domeRadius * 1.45,
        mosqueCenterX,
        baseY - domeRadius * 1.68,
      )
      ..cubicTo(
        mosqueCenterX + domeRadius * 0.38,
        baseY - domeRadius * 1.45,
        mosqueCenterX + domeRadius * 1.05,
        baseY - domeRadius * 1.15,
        mosqueCenterX + domeRadius,
        baseY - domeRadius * 0.42,
      )
      ..close();

    final domePaint = Paint()
      ..shader = LinearGradient(
        begin: Alignment.topCenter,
        end: Alignment.bottomCenter,
        colors: [domePrimary, domeSecondary],
      ).createShader(
        Rect.fromLTRB(
          mosqueCenterX - domeRadius,
          baseY - domeRadius * 1.68,
          mosqueCenterX + domeRadius,
          baseY - domeRadius * 0.42,
        ),
      );
    canvas.drawPath(domePath, domePaint);

    canvas.drawLine(
      Offset(mosqueCenterX, baseY - domeRadius * 1.68),
      Offset(mosqueCenterX, baseY - domeRadius * 1.98),
      Paint()
        ..color = domePrimary
        ..strokeWidth = 2.8
        ..strokeCap = StrokeCap.round,
    );
    canvas.drawCircle(
      Offset(mosqueCenterX, baseY - domeRadius * 1.80),
      3.2,
      Paint()..color = Colors.white.withValues(alpha: isDark ? 0.30 : 0.75),
    );

    final facadeLeft = mosqueCenterX - domeRadius * 1.45;
    final facadeTop = baseY - domeRadius * 0.44;
    final facadeWidth = domeRadius * 2.90;
    final facadeHeight = baseY - facadeTop;
    canvas.drawRect(
      Rect.fromLTWH(facadeLeft, facadeTop, facadeWidth, facadeHeight),
      Paint()..color = domeSecondary.withValues(alpha: 0.72),
    );

    const archCount = 7;
    final step = facadeWidth / (archCount + 1);
    for (int i = 1; i <= archCount; i++) {
      final ax = facadeLeft + step * i;
      final archW = step * 0.56;
      final archH = facadeHeight * 0.55;
      final aTop = facadeTop + facadeHeight * 0.25;
      final win = Path()
        ..moveTo(ax - archW * 0.5, aTop + archH)
        ..lineTo(ax - archW * 0.5, aTop + archH * 0.45)
        ..quadraticBezierTo(ax, aTop, ax + archW * 0.5, aTop + archH * 0.45)
        ..lineTo(ax + archW * 0.5, aTop + archH)
        ..close();
      canvas.drawPath(
        win,
        Paint()..color = Colors.white.withValues(alpha: isDark ? 0.14 : 0.55),
      );
    }

    final fadeRect = Rect.fromLTWH(0, h * 0.62, w, h * 0.38);
    canvas.drawRect(
      fadeRect,
      Paint()
        ..shader = LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [Colors.transparent, domeMist],
        ).createShader(fadeRect),
    );
  }

  @override
  bool shouldRepaint(covariant _TopSkyBannerPainter old) =>
      old.isDark != isDark || old.isSepia != isSepia;
}

class GoldRosetteOrnamentDivider extends StatelessWidget {
  const GoldRosetteOrnamentDivider({
    super.key,
    this.width = 156,
    this.goldColor = const Color(0xFFD9A343),
  });

  final double width;
  final Color goldColor;

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      width: width,
      height: 22,
      child: Row(
        children: [
          Expanded(
            child: Container(
              height: 2,
              decoration: BoxDecoration(
                gradient: LinearGradient(
                  colors: [goldColor.withValues(alpha: 0), goldColor],
                ),
              ),
            ),
          ),
          SizedBox(
            width: 22,
            height: 22,
            child: CustomPaint(painter: _RosettePainter(goldColor: goldColor)),
          ),
          Expanded(
            child: Container(
              height: 2,
              decoration: BoxDecoration(
                gradient: LinearGradient(
                  colors: [goldColor, goldColor.withValues(alpha: 0)],
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _RosettePainter extends CustomPainter {
  const _RosettePainter({required this.goldColor});
  final Color goldColor;

  @override
  void paint(Canvas canvas, Size size) {
    final c = Offset(size.width / 2, size.height / 2);
    final r = size.shortestSide * 0.36;
    final paint = Paint()..color = goldColor;
    for (int i = 0; i < 8; i++) {
      canvas.save();
      canvas.translate(c.dx, c.dy);
      canvas.rotate(i * (math.pi / 4));
      canvas.drawOval(Rect.fromLTWH(-r * 0.28, -r, r * 0.56, r * 0.88), paint);
      canvas.restore();
    }
    canvas.drawCircle(c, r * 0.34, Paint()..color = const Color(0xFFFFF4D2));
    canvas.drawCircle(c, r * 0.16, paint);
  }

  @override
  bool shouldRepaint(covariant _RosettePainter old) => old.goldColor != goldColor;
}

class OpenMushafRehalIllustration extends StatelessWidget {
  const OpenMushafRehalIllustration({
    super.key,
    this.glowColor = const Color(0xFF90D5FF),
  });

  final Color glowColor;

  @override
  Widget build(BuildContext context) {
    return CustomPaint(painter: _OpenMushafRehalPainter(glowColor: glowColor));
  }
}

class _OpenMushafRehalPainter extends CustomPainter {
  const _OpenMushafRehalPainter({required this.glowColor});
  final Color glowColor;

  @override
  void paint(Canvas canvas, Size size) {
    final w = size.width;
    final h = size.height;
    final cx = w * 0.50;
    final cy = h * 0.48;

    final haloPaint = Paint()
      ..shader = RadialGradient(
        colors: [
          Colors.white.withValues(alpha: 0.52),
          glowColor.withValues(alpha: 0.28),
          Colors.transparent,
        ],
      ).createShader(Rect.fromCircle(center: Offset(cx, cy * 0.90), radius: w * 0.56));
    canvas.drawCircle(Offset(cx, cy * 0.90), w * 0.56, haloPaint);

    final rayPaint = Paint()
      ..color = Colors.white.withValues(alpha: 0.14)
      ..strokeWidth = 5
      ..strokeCap = StrokeCap.round;
    for (int idx = -2; idx <= 2; idx++) {
      final angle = (-90 + idx * 18) * (math.pi / 180.0);
      canvas.drawLine(
        Offset(cx, cy * 0.95),
        Offset(cx + math.cos(angle) * w * 0.45, cy + math.sin(angle) * h * 0.48),
        rayPaint,
      );
    }

    const woodLight = Color(0xFFDCB06B);
    const woodDark = Color(0xFF9E6B2E);

    final legLeft = Path()
      ..moveTo(cx - w * 0.27, h * 0.89)
      ..lineTo(cx - w * 0.17, h * 0.92)
      ..lineTo(cx + w * 0.14, h * 0.58)
      ..lineTo(cx + w * 0.06, h * 0.55)
      ..close();
    final legRight = Path()
      ..moveTo(cx + w * 0.27, h * 0.89)
      ..lineTo(cx + w * 0.17, h * 0.92)
      ..lineTo(cx - w * 0.14, h * 0.58)
      ..lineTo(cx - w * 0.06, h * 0.55)
      ..close();
    canvas.drawPath(legLeft, Paint()..color = woodDark);
    canvas.drawPath(
      legRight,
      Paint()
        ..shader = const LinearGradient(colors: [woodLight, woodDark])
            .createShader(Rect.fromLTWH(cx - w * 0.14, h * 0.55, w * 0.41, h * 0.37)),
    );

    final outerBook = Path()
      ..moveTo(cx, h * 0.69)
      ..lineTo(cx - w * 0.38, h * 0.49)
      ..lineTo(cx - w * 0.30, h * 0.17)
      ..lineTo(cx, h * 0.30)
      ..lineTo(cx + w * 0.30, h * 0.17)
      ..lineTo(cx + w * 0.38, h * 0.49)
      ..close();
    canvas.drawPath(outerBook, Paint()..color = const Color(0xFF0A3967));
    canvas.drawPath(
      outerBook,
      Paint()
        ..color = const Color(0xFFE7BD5D)
        ..style = PaintingStyle.stroke
        ..strokeWidth = 2.4
        ..strokeJoin = StrokeJoin.round,
    );

    final leftPage = Path()
      ..moveTo(cx, h * 0.64)
      ..cubicTo(cx - w * 0.14, h * 0.61, cx - w * 0.26, h * 0.54, cx - w * 0.34, h * 0.47)
      ..lineTo(cx - w * 0.27, h * 0.19)
      ..cubicTo(cx - w * 0.18, h * 0.24, cx - w * 0.09, h * 0.29, cx, h * 0.32)
      ..close();
    canvas.drawPath(
      leftPage,
      Paint()
        ..shader = const LinearGradient(colors: [Color(0xFFFAF3DF), Color(0xFFF3E6C9)])
            .createShader(Rect.fromLTWH(cx - w * 0.34, h * 0.19, w * 0.34, h * 0.45)),
    );
    canvas.drawPath(
      leftPage,
      Paint()
        ..color = const Color(0xFF1F6FB8)
        ..style = PaintingStyle.stroke
        ..strokeWidth = 2.0
        ..strokeJoin = StrokeJoin.round,
    );

    final rightPage = Path()
      ..moveTo(cx, h * 0.64)
      ..cubicTo(cx + w * 0.14, h * 0.61, cx + w * 0.26, h * 0.54, cx + w * 0.34, h * 0.47)
      ..lineTo(cx + w * 0.27, h * 0.19)
      ..cubicTo(cx + w * 0.18, h * 0.24, cx + w * 0.09, h * 0.29, cx, h * 0.32)
      ..close();
    canvas.drawPath(
      rightPage,
      Paint()
        ..shader = const LinearGradient(colors: [Color(0xFFEADABA), Color(0xFFFCF6E6)])
            .createShader(Rect.fromLTWH(cx, h * 0.19, w * 0.34, h * 0.45)),
    );
    canvas.drawPath(
      rightPage,
      Paint()
        ..color = const Color(0xFF1F6FB8)
        ..style = PaintingStyle.stroke
        ..strokeWidth = 2.0
        ..strokeJoin = StrokeJoin.round,
    );

    canvas.drawLine(
      Offset(cx, h * 0.32),
      Offset(cx, h * 0.64),
      Paint()
        ..color = const Color(0xFF967543).withValues(alpha: 0.55)
        ..strokeWidth = 2.2,
    );

    final scriptPaint = Paint()
      ..color = const Color(0xFF285884).withValues(alpha: 0.65)
      ..strokeWidth = 1.6
      ..strokeCap = StrokeCap.round;
    final medallionFill = Paint()..color = const Color(0xFF1A68AE).withValues(alpha: 0.22);
    final medallionBorder = Paint()
      ..color = const Color(0xFFD6A03E)
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.4;

    final leftMedallion = Rect.fromLTWH(cx - w * 0.24, h * 0.28, w * 0.16, h * 0.14);
    canvas.drawOval(leftMedallion, medallionFill);
    canvas.drawOval(leftMedallion, medallionBorder);

    final rightMedallion = Rect.fromLTWH(cx + w * 0.08, h * 0.28, w * 0.16, h * 0.14);
    canvas.drawOval(rightMedallion, medallionFill);
    canvas.drawOval(rightMedallion, medallionBorder);

    for (int lineIdx = 0; lineIdx <= 3; lineIdx++) {
      final ly = h * (0.45 + lineIdx * 0.036);
      canvas.drawLine(Offset(cx - w * 0.25, ly - h * 0.03), Offset(cx - w * 0.06, ly), scriptPaint);
      canvas.drawLine(Offset(cx + w * 0.06, ly), Offset(cx + w * 0.25, ly - h * 0.03), scriptPaint);
    }
  }

  @override
  bool shouldRepaint(covariant _OpenMushafRehalPainter old) => old.glowColor != glowColor;
}

class GeometricCornerLatticePainter extends CustomPainter {
  const GeometricCornerLatticePainter({required this.strokeColor});
  final Color strokeColor;

  @override
  void paint(Canvas canvas, Size size) {
    final w = size.width;
    final h = size.height;
    final origin = Offset(0, h);
    final ringPaint = Paint()
      ..color = strokeColor
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.3;
    for (int r = 1; r <= 4; r++) {
      canvas.drawCircle(origin, r * 26.0, ringPaint);
    }
    final rayPaint = Paint()
      ..color = strokeColor.withValues(alpha: 0.10)
      ..strokeWidth = 1.0;
    for (int deg = 0; deg < 90; deg += 15) {
      final rad = deg * (math.pi / 180.0);
      canvas.drawLine(
        origin,
        Offset(math.cos(rad) * 108.0, h - math.sin(rad) * 108.0),
        rayPaint,
      );
    }
    final topPaint = Paint()
      ..color = strokeColor.withValues(alpha: 0.09)
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.1;
    for (int r = 1; r <= 2; r++) {
      canvas.drawCircle(Offset(w, 0), r * 22.0, topPaint);
    }
  }

  @override
  bool shouldRepaint(covariant GeometricCornerLatticePainter old) => old.strokeColor != strokeColor;
}

class DownloadsHubBottomSkyline extends StatelessWidget {
  const DownloadsHubBottomSkyline({
    super.key,
    required this.isDark,
    required this.isSepia,
  });

  final bool isDark;
  final bool isSepia;

  @override
  Widget build(BuildContext context) {
    return CustomPaint(
      painter: _BottomSkylinePainter(
        isDark: isDark,
        isSepia: isSepia,
      ),
    );
  }
}

class _BottomSkylinePainter extends CustomPainter {
  const _BottomSkylinePainter({
    required this.isDark,
    required this.isSepia,
  });

  final bool isDark;
  final bool isSepia;

  @override
  void paint(Canvas canvas, Size size) {
    final w = size.width;
    final h = size.height;
    final cx = w * 0.5;
    final baseY = h;

    final silhouetteColor = isDark
        ? const Color(0xFF38BDF8).withValues(alpha: 0.20)
        : isSepia
            ? const Color(0xFFB58E49).withValues(alpha: 0.26)
            : const Color(0xFF8ECAF0).withValues(alpha: 0.58);

    final latticeColor = isDark
        ? const Color(0xFF38BDF8).withValues(alpha: 0.12)
        : isSepia
            ? const Color(0xFFB58E49).withValues(alpha: 0.16)
            : const Color(0xFF9CD4F6).withValues(alpha: 0.45);

    final goldCurveColor = isDark
        ? const Color(0xFFFBBF24).withValues(alpha: 0.42)
        : isSepia
            ? const Color(0xFF9E7432).withValues(alpha: 0.55)
            : const Color(0xFFD6AC57).withValues(alpha: 0.75);

    final latPaint = Paint()
      ..color = latticeColor
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.2;
    for (int i = 1; i <= 4; i++) {
      canvas.drawCircle(Offset(0, baseY), i * 24.0, latPaint);
      canvas.drawCircle(Offset(w, baseY), i * 24.0, latPaint);
    }

    final silPaint = Paint()..color = silhouetteColor;
    canvas.drawRect(Rect.fromLTWH(cx - w * 0.28, baseY - h * 0.34, w * 0.56, h * 0.34), silPaint);

    final domeR = math.min(h * 0.48, w * 0.10);
    final dome = Path()
      ..moveTo(cx - domeR, baseY - h * 0.34)
      ..cubicTo(cx - domeR, baseY - h * 0.72, cx - domeR * 0.35, baseY - h * 0.85, cx, baseY - h * 0.94)
      ..cubicTo(cx + domeR * 0.35, baseY - h * 0.85, cx + domeR, baseY - h * 0.72, cx + domeR, baseY - h * 0.34)
      ..close();
    canvas.drawPath(dome, silPaint);
    canvas.drawLine(
      Offset(cx, baseY - h * 0.94),
      Offset(cx, baseY - h * 1.02),
      Paint()
        ..color = silhouetteColor
        ..strokeWidth = 2.2
        ..strokeCap = StrokeCap.round,
    );

    for (final dx in [-w * 0.13, w * 0.13]) {
      canvas.drawCircle(Offset(cx + dx, baseY - h * 0.34), domeR * 0.62, silPaint);
    }
    for (final dx in [-w * 0.21, w * 0.21]) {
      canvas.drawRRect(
        RRect.fromRectAndRadius(
          Rect.fromLTWH(cx + dx - 4, baseY - h * 0.86, 8, h * 0.86),
          const Radius.circular(4),
        ),
        silPaint,
      );
    }

    final goldCurve = Path()
      ..moveTo(0, baseY - h * 0.45)
      ..quadraticBezierTo(cx, baseY + h * 0.30, w, baseY - h * 0.45);
    canvas.drawPath(
      goldCurve,
      Paint()
        ..color = goldCurveColor
        ..style = PaintingStyle.stroke
        ..strokeWidth = 2.0,
    );
  }

  @override
  bool shouldRepaint(covariant _BottomSkylinePainter old) =>
      old.isDark != isDark || old.isSepia != isSepia;
}
