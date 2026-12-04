import 'package:flutter/material.dart';
import '../models/quran_models.dart';

class TajweedRenderConfig {
  const TajweedRenderConfig({
    required this.enabled,
    required this.baseTextColor,
    required this.ayahNumberColor,
    this.customRuleColors = const {},
    this.disabledFamilies = const {},
    this.isDarkSurface = false,
  });

  final bool enabled;
  final Color baseTextColor;
  final Color ayahNumberColor;
  final Map<String, int> customRuleColors;
  final Set<TajweedFamily> disabledFamilies;
  final bool isDarkSurface;

  TajweedRenderConfig copyWith({
    bool? enabled,
    Color? baseTextColor,
    Color? ayahNumberColor,
    Map<String, int>? customRuleColors,
    Set<TajweedFamily>? disabledFamilies,
    bool? isDarkSurface,
  }) {
    return TajweedRenderConfig(
      enabled: enabled ?? this.enabled,
      baseTextColor: baseTextColor ?? this.baseTextColor,
      ayahNumberColor: ayahNumberColor ?? this.ayahNumberColor,
      customRuleColors: customRuleColors ?? this.customRuleColors,
      disabledFamilies: disabledFamilies ?? this.disabledFamilies,
      isDarkSurface: isDarkSurface ?? this.isDarkSurface,
    );
  }
}

class ArabicNormalizer {
  static final RegExp _diacriticsRe = RegExp(
    r'[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640]',
  );

  static String toWesternDigits(String input) {
    const arabicIndic = '٠١٢٣٤٥٦٧٨٩';
    const persianIndic = '۰۱۲۳۴۵۶۷۸۹';
    final buf = StringBuffer();
    for (final ch in input.split('')) {
      final a = arabicIndic.indexOf(ch);
      final p = persianIndic.indexOf(ch);
      if (a >= 0) {
        buf.write(a);
      } else if (p >= 0) {
        buf.write(p);
      } else {
        buf.write(ch);
      }
    }
    return buf.toString();
  }

  static String normalizeForSearch(String input) {
    return input
        .replaceAll(_diacriticsRe, '')
        .replaceAll('أ', 'ا')
        .replaceAll('إ', 'ا')
        .replaceAll('آ', 'ا')
        .replaceAll('ٱ', 'ا')
        .replaceAll('ى', 'ي')
        .replaceAll('ة', 'ه')
        .replaceAll('ؤ', 'و')
        .replaceAll('ئ', 'ي')
        .replaceAll(RegExp(r'\s+'), ' ')
        .trim();
  }

  static String normalizeWithDaggerAsAlef(String input) {
    return normalizeForSearch(input.replaceAll('\u0670', 'ا'));
  }
}

class TajweedEngine {
  TajweedEngine(List<TajweedRule> rules)
      : _rulesByCode = {for (final r in rules) r.code: r};

  final Map<String, TajweedRule> _rulesByCode;

  static String toArabicDigits(int number) {
    const digits = ['٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩'];
    return number
        .toString()
        .split('')
        .map((c) {
          final code = c.codeUnitAt(0) - 48;
          return (code >= 0 && code <= 9) ? digits[code] : c;
        })
        .join();
  }

  TajweedRule? getRule(String code) => _rulesByCode[code];

  Color? resolveColor(String ruleCode, TajweedRenderConfig config) {
    if (!config.enabled) return null;
    final rule = _rulesByCode[ruleCode];
    if (rule == null) return null;
    if (config.disabledFamilies.contains(rule.family)) return null;
    final rawValue = config.customRuleColors[ruleCode] ?? rule.defaultColorValue;
    final base = Color(rawValue);
    if (!config.isDarkSurface) return base;
    // Boost luminance gently on dark surfaces for accessible contrast
    final hsl = HSLColor.fromColor(base);
    return hsl.withLightness((hsl.lightness + 0.18).clamp(0.48, 0.86)).toColor();
  }

  TextSpan buildStyledAyahText(
    Ayah ayah,
    TajweedRenderConfig config, {
    required TextStyle baseStyle,
  }) {
    final text = ayah.uthmaniText;
    if (!config.enabled || ayah.tajweedSpans.isEmpty) {
      return TextSpan(text: text, style: baseStyle.copyWith(color: config.baseTextColor));
    }

    final sorted = List<TajweedSpan>.from(ayah.tajweedSpans)
      ..sort((a, b) => a.start.compareTo(b.start));

    final children = <InlineSpan>[];
    int cursor = 0;

    for (final span in sorted) {
      final start = span.start.clamp(0, text.length);
      final end = span.end.clamp(0, text.length);
      if (start >= end || end <= cursor) continue;
      final effectiveStart = start < cursor ? cursor : start;
      if (effectiveStart > cursor) {
        children.add(TextSpan(
          text: text.substring(cursor, effectiveStart),
          style: baseStyle.copyWith(color: config.baseTextColor),
        ));
      }
      final color = resolveColor(span.ruleCode, config) ?? config.baseTextColor;
      children.add(TextSpan(
        text: text.substring(effectiveStart, end),
        style: baseStyle.copyWith(color: color),
      ));
      cursor = end;
    }

    if (cursor < text.length) {
      children.add(TextSpan(
        text: text.substring(cursor),
        style: baseStyle.copyWith(color: config.baseTextColor),
      ));
    }

    return TextSpan(children: children, style: baseStyle);
  }

  List<MapEntry<TajweedRule, List<String>>> analyzeAyahRules(Ayah ayah) {
    final grouped = <String, List<String>>{};
    final text = ayah.uthmaniText;
    for (final sp in ayah.tajweedSpans) {
      if (sp.start >= 0 && sp.end <= text.length && sp.start < sp.end) {
        final excerpt = text.substring(sp.start, sp.end).trim();
        if (excerpt.isNotEmpty) {
          grouped.putIfAbsent(sp.ruleCode, () => []).add(excerpt);
        }
      }
    }
    final result = <MapEntry<TajweedRule, List<String>>>[];
    for (final entry in grouped.entries) {
      final rule = _rulesByCode[entry.key];
      if (rule != null) {
        result.add(MapEntry(rule, entry.value));
      }
    }
    return result;
  }
}
