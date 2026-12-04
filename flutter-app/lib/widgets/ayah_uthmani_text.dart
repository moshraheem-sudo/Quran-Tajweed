import 'package:flutter/material.dart';
import '../engine/tajweed_engine.dart';
import '../models/quran_models.dart';
import '../theme/mushaf_theme.dart';

/// Renders a complete Uthmani Ayah (never truncated) using authentic KFGQPC
/// Uthmanic Hafs typography alongside a crisp circular Mushaf Ayah End
/// Medallion so verse numbers are always 100% legible without missing
/// U+FD3E/U+FD3F bracket fallback artifacts.
class UthmaniAyahWithMedallion extends StatelessWidget {
  const UthmaniAyahWithMedallion({
    super.key,
    required this.ayahText,
    required this.ayahNumber,
    this.ayah,
    this.tajweedEngine,
    this.renderConfig,
    this.hasSajda = false,
    this.fontSize = 20,
    this.lineHeight = 1.85,
    this.textColor,
    this.medallionTint,
    this.textAlign = TextAlign.right,
  });

  final String ayahText;
  final int ayahNumber;
  final Ayah? ayah;
  final TajweedEngine? tajweedEngine;
  final TajweedRenderConfig? renderConfig;
  final bool hasSajda;
  final double fontSize;
  final double lineHeight;
  final Color? textColor;
  final Color? medallionTint;
  final TextAlign textAlign;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final isDark = theme.brightness == Brightness.dark;
    final resolvedTextColor = textColor ?? theme.colorScheme.onSurface;
    final resolvedTint = medallionTint ??
        (isDark ? const Color(0xFF47B385) : kEmeraldPrimary);
    final roseAccent = isDark ? const Color(0xFFE36B8B) : const Color(0xFFD52B5E);
    final digits = TajweedEngine.toArabicDigits(ayahNumber);

    final baseStyle = TextStyle(
      fontFamily: 'KFGQPCUthmanicHafs',
      fontSize: fontSize,
      height: lineHeight,
      color: resolvedTextColor,
    );

    final InlineSpan contentSpan;
    if (ayah != null && tajweedEngine != null && renderConfig != null) {
      contentSpan = tajweedEngine!.buildStyledAyahText(
        ayah!,
        renderConfig!,
        baseStyle: baseStyle,
      );
    } else {
      contentSpan = TextSpan(text: ayahText, style: baseStyle);
    }

    final diameter = fontSize * (ayahNumber >= 100 ? 1.56 : 1.38);
    final numFontSize = fontSize *
        (ayahNumber >= 100 ? 0.48 : (ayahNumber >= 10 ? 0.54 : 0.60));

    return Text.rich(
      TextSpan(
        style: baseStyle,
        children: [
          contentSpan,
          if (hasSajda)
            TextSpan(
              text: ' ۩',
              style: baseStyle.copyWith(color: resolvedTint),
            ),
          const TextSpan(text: ' '),
          WidgetSpan(
            alignment: PlaceholderAlignment.middle,
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 2),
              child: SizedBox(
                width: diameter,
                height: diameter,
                child: Stack(
                  alignment: Alignment.center,
                  children: [
                    CustomPaint(
                      size: Size.square(diameter),
                      painter: _AyahInlineMedallionPainter(
                        ringColor: resolvedTint,
                        roseColor: roseAccent,
                        fillColor: resolvedTint.withValues(alpha: isDark ? 0.16 : 0.08),
                      ),
                    ),
                    Text(
                      digits,
                      textDirection: TextDirection.rtl,
                      maxLines: 1,
                      style: TextStyle(
                        fontFamily: 'Cairo',
                        fontWeight: FontWeight.bold,
                        fontSize: numFontSize,
                        height: 1.0,
                        color: resolvedTextColor,
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ),
        ],
      ),
      textAlign: textAlign,
      textDirection: TextDirection.rtl,
    );
  }
}

class _AyahInlineMedallionPainter extends CustomPainter {
  const _AyahInlineMedallionPainter({
    required this.ringColor,
    required this.roseColor,
    required this.fillColor,
  });

  final Color ringColor;
  final Color roseColor;
  final Color fillColor;

  @override
  void paint(Canvas canvas, Size size) {
    final center = Offset(size.width / 2, size.height / 2);
    final radius = size.shortestSide * 0.42;

    canvas.drawCircle(center, radius, Paint()..color = fillColor);
    canvas.drawCircle(
      center,
      radius,
      Paint()
        ..color = ringColor
        ..style = PaintingStyle.stroke
        ..strokeWidth = (size.shortestSide * 0.075).clamp(1.6, 3.0),
    );

    final dotRadius = (size.shortestSide * 0.068).clamp(1.5, 2.8);
    final dotPaint = Paint()..color = roseColor;
    canvas.drawCircle(Offset(center.dx, center.dy - radius * 0.98), dotRadius, dotPaint);
    canvas.drawCircle(Offset(center.dx, center.dy + radius * 0.98), dotRadius, dotPaint);
  }

  @override
  bool shouldRepaint(covariant _AyahInlineMedallionPainter oldDelegate) {
    return oldDelegate.ringColor != ringColor ||
        oldDelegate.roseColor != roseColor ||
        oldDelegate.fillColor != fillColor;
  }
}
