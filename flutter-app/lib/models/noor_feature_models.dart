import 'package:flutter/material.dart';
import '../engine/tajweed_engine.dart';

/// Memorization / Hifz Bookmark attached directly to any Ayah.
class HifzMark {
  const HifzMark({
    required this.surahNumber,
    required this.ayahNumber,
    required this.pageNumber,
    required this.surahName,
    required this.ayahText,
    required this.savedAtMs,
    this.note = '',
  });

  final int surahNumber;
  final int ayahNumber;
  final int pageNumber;
  final String surahName;
  final String ayahText;
  final int savedAtMs;
  final String note;

  String get key => '${surahNumber}_$ayahNumber';

  String get formattedDate {
    final dt = DateTime.fromMillisecondsSinceEpoch(savedAtMs);
    final y = TajweedEngine.toArabicDigits(dt.year);
    final m = TajweedEngine.toArabicDigits(dt.month).padLeft(2, '٠');
    final d = TajweedEngine.toArabicDigits(dt.day).padLeft(2, '٠');
    final hh = TajweedEngine.toArabicDigits(dt.hour).padLeft(2, '٠');
    final mm = TajweedEngine.toArabicDigits(dt.minute).padLeft(2, '٠');
    return 'حُفظت في $y/$m/$d • $hh:$mm';
  }

  Map<String, dynamic> toJson() => {
        'surahNumber': surahNumber,
        'ayahNumber': ayahNumber,
        'pageNumber': pageNumber,
        'surahName': surahName,
        'ayahText': ayahText,
        'savedAtMs': savedAtMs,
        'note': note,
      };

  factory HifzMark.fromJson(Map<String, dynamic> json) => HifzMark(
        surahNumber: (json['surahNumber'] as num).toInt(),
        ayahNumber: (json['ayahNumber'] as num).toInt(),
        pageNumber: (json['pageNumber'] as num).toInt(),
        surahName: (json['surahName'] as String?) ?? '',
        ayahText: (json['ayahText'] as String?) ?? '',
        savedAtMs: (json['savedAtMs'] as num?)?.toInt() ?? 0,
        note: (json['note'] as String?) ?? '',
      );
}

/// A Riwayah / Recitation Style (Moshaf) fetched from mp3quran.net v3 API for a Reciter
/// (e.g., حفص عن عاصم - مرتل، المصحف المجود، المصحف المعلم، ورش عن نافع...).
class ReciterStyle {
  const ReciterStyle({
    required this.id,
    required this.name,
    required this.server,
    required this.availableSurahs,
  });

  final int id;
  final String name;
  final String server;
  final List<int> availableSurahs;

  String get cleanServer => server.endsWith('/') ? server : '$server/';

  String buildSurahUrl(int surahNumber) {
    final s = surahNumber.toString().padLeft(3, '0');
    return '$cleanServer$s.mp3';
  }

  /// Faithful Arabic display name formatting matching Noor Al-Atra's ReciterStyle.
  String get displayName {
    final lower = name.trim();
    if (lower.contains('المجود') || lower.contains('مجود')) {
      return lower.contains('حفص') ? 'حفص عن عاصم — المجود' : 'المصحف المجود';
    }
    if (lower.contains('المعلم') || lower.contains('معلم')) {
      return 'المصحف المعلم';
    }
    if (lower.contains('ورش')) {
      return lower.contains('المجود') ? 'ورش عن نافع — المجود' : 'ورش عن نافع';
    }
    if (lower.contains('قالون')) return 'قالون عن نافع';
    if (lower.contains('الدوري')) return 'الدوري عن أبي عمرو';
    if (lower.contains('السوسي')) return 'السوسي عن أبي عمرو';
    if (lower.contains('شعبة')) return 'شعبة عن عاصم';
    if (lower.contains('خلف')) return 'خلف عن حمزة';
    if (lower.contains('البزي')) return 'البزي عن ابن كثير';
    if (lower.contains('قنبل')) return 'قنبل عن ابن كثير';
    if (lower.contains('حفص') && lower.contains('مرتل')) {
      return 'حفص عن عاصم — مرتل';
    }
    if (lower.contains('مرتل')) return 'المصحف المرتل';
    return lower.isNotEmpty ? lower : 'حفص عن عاصم — مرتل';
  }
}

/// Saved Reciter-Surah Bookmark ("علامات الحفظ للقراء") so users can jump straight back to any
/// reciter's Surah recitation & style.
class ReciterSurahBookmark {
  const ReciterSurahBookmark({
    required this.reciterId,
    required this.reciterName,
    required this.styleId,
    required this.styleName,
    required this.serverUrl,
    required this.surahNumber,
    required this.surahName,
    required this.savedAtMs,
  });

  final String reciterId;
  final String reciterName;
  final int styleId;
  final String styleName;
  final String serverUrl;
  final int surahNumber;
  final String surahName;
  final int savedAtMs;

  String get key => '${reciterId}_${styleId}_$surahNumber';

  Map<String, dynamic> toJson() => {
        'reciterId': reciterId,
        'reciterName': reciterName,
        'styleId': styleId,
        'styleName': styleName,
        'serverUrl': serverUrl,
        'surahNumber': surahNumber,
        'surahName': surahName,
        'savedAtMs': savedAtMs,
      };

  factory ReciterSurahBookmark.fromJson(Map<String, dynamic> json) =>
      ReciterSurahBookmark(
        reciterId: (json['reciterId'] as String?) ?? '',
        reciterName: (json['reciterName'] as String?) ?? '',
        styleId: (json['styleId'] as num?)?.toInt() ?? 0,
        styleName: (json['styleName'] as String?) ?? '',
        serverUrl: (json['serverUrl'] as String?) ?? '',
        surahNumber: (json['surahNumber'] as num?)?.toInt() ?? 1,
        surahName: (json['surahName'] as String?) ?? '',
        savedAtMs: (json['savedAtMs'] as num?)?.toInt() ?? 0,
      );
}

/// Persisted state of the last Surah recitation played in the Reciters Hub ("آخر تلاوة وصل إليها القارئ")
/// so the user can resume seamlessly from the exact Surah, reciter, style, and timestamp.
class LastReciterPlayback {
  const LastReciterPlayback({
    required this.reciterId,
    required this.reciterName,
    required this.styleId,
    required this.styleName,
    required this.serverUrl,
    required this.surahNumber,
    required this.surahName,
    this.positionMs = 0,
    this.durationMs = 0,
    this.updatedAtMs = 0,
  });

  final String reciterId;
  final String reciterName;
  final int styleId;
  final String styleName;
  final String serverUrl;
  final int surahNumber;
  final String surahName;
  final int positionMs;
  final int durationMs;
  final int updatedAtMs;

  double get progressRatio =>
      durationMs > 0 ? (positionMs / durationMs).clamp(0.0, 1.0) : 0.0;

  Map<String, dynamic> toJson() => {
        'reciterId': reciterId,
        'reciterName': reciterName,
        'styleId': styleId,
        'styleName': styleName,
        'serverUrl': serverUrl,
        'surahNumber': surahNumber,
        'surahName': surahName,
        'positionMs': positionMs,
        'durationMs': durationMs,
        'updatedAtMs': updatedAtMs,
      };

  factory LastReciterPlayback.fromJson(Map<String, dynamic> json) =>
      LastReciterPlayback(
        reciterId: (json['reciterId'] as String?) ?? '',
        reciterName: (json['reciterName'] as String?) ?? '',
        styleId: (json['styleId'] as num?)?.toInt() ?? 0,
        styleName: (json['styleName'] as String?) ?? '',
        serverUrl: (json['serverUrl'] as String?) ?? '',
        surahNumber: (json['surahNumber'] as num?)?.toInt() ?? 1,
        surahName: (json['surahName'] as String?) ?? '',
        positionMs: (json['positionMs'] as num?)?.toInt() ?? 0,
        durationMs: (json['durationMs'] as num?)?.toInt() ?? 0,
        updatedAtMs: (json['updatedAtMs'] as num?)?.toInt() ?? 0,
      );
}


// --- 30-Juz Khatmah Tracker Models ---

const List<String> kKhatmaJuzArabicNames = [
  'الجزء الأول',
  'الجزء الثاني',
  'الجزء الثالث',
  'الجزء الرابع',
  'الجزء الخامس',
  'الجزء السادس',
  'الجزء السابع',
  'الجزء الثامن',
  'الجزء التاسع',
  'الجزء العاشر',
  'الجزء الحادي عشر',
  'الجزء الثاني عشر',
  'الجزء الثالث عشر',
  'الجزء الرابع عشر',
  'الجزء الخامس عشر',
  'الجزء السادس عشر',
  'الجزء السابع عشر',
  'الجزء الثامن عشر',
  'الجزء التاسع عشر',
  'الجزء العشرون',
  'الجزء الحادي والعشرون',
  'الجزء الثاني والعشرون',
  'الجزء الثالث والعشرون',
  'الجزء الرابع والعشرون',
  'الجزء الخامس والعشرون',
  'الجزء السادس والعشرون',
  'الجزء السابع والعشرون',
  'الجزء الثامن والعشرون',
  'الجزء التاسع والعشرون',
  'الجزء الثلاثون',
];

enum KhatmaJuzStatus {
  notStarted('لم يبدأ'),
  inProgress('قيد القراءة'),
  completed('مكتمل');

  const KhatmaJuzStatus(this.arabicLabel);
  final String arabicLabel;
}

class KhatmaJuzMeta {
  const KhatmaJuzMeta({
    required this.juzNumber,
    required this.arabicTitle,
    required this.startPage,
    required this.endPage,
    required this.startSurahName,
    required this.startAyah,
  });

  final int juzNumber;
  final String arabicTitle;
  final int startPage;
  final int endPage;
  final String startSurahName;
  final int startAyah;

  int get totalPages => (endPage - startPage + 1).clamp(1, 30);
}

class JuzKhatmaProgress {
  const JuzKhatmaProgress({
    required this.juzNumber,
    required this.lastReadPage,
    required this.lastReadSurahName,
    required this.lastReadAyah,
    required this.progressFraction,
    required this.isCompleted,
    required this.updatedAtMs,
  });

  final int juzNumber;
  final int lastReadPage;
  final String lastReadSurahName;
  final int lastReadAyah;
  final double progressFraction;
  final bool isCompleted;
  final int updatedAtMs;

  KhatmaJuzStatus get status {
    if (isCompleted) return KhatmaJuzStatus.completed;
    if (progressFraction > 0.0 || updatedAtMs > 0) return KhatmaJuzStatus.inProgress;
    return KhatmaJuzStatus.notStarted;
  }

  int get percentageInt => isCompleted ? 100 : (progressFraction * 100).round().clamp(0, 99);

  JuzKhatmaProgress copyWith({
    int? juzNumber,
    int? lastReadPage,
    String? lastReadSurahName,
    int? lastReadAyah,
    double? progressFraction,
    bool? isCompleted,
    int? updatedAtMs,
  }) =>
      JuzKhatmaProgress(
        juzNumber: juzNumber ?? this.juzNumber,
        lastReadPage: lastReadPage ?? this.lastReadPage,
        lastReadSurahName: lastReadSurahName ?? this.lastReadSurahName,
        lastReadAyah: lastReadAyah ?? this.lastReadAyah,
        progressFraction: progressFraction ?? this.progressFraction,
        isCompleted: isCompleted ?? this.isCompleted,
        updatedAtMs: updatedAtMs ?? this.updatedAtMs,
      );

  Map<String, dynamic> toJson() => {
        'juzNumber': juzNumber,
        'lastReadPage': lastReadPage,
        'lastReadSurahName': lastReadSurahName,
        'lastReadAyah': lastReadAyah,
        'progressFraction': progressFraction,
        'isCompleted': isCompleted,
        'updatedAtMs': updatedAtMs,
      };

  factory JuzKhatmaProgress.fromJson(Map<String, dynamic> json) =>
      JuzKhatmaProgress(
        juzNumber: (json['juzNumber'] as num).toInt(),
        lastReadPage: (json['lastReadPage'] as num?)?.toInt() ?? 1,
        lastReadSurahName: (json['lastReadSurahName'] as String?) ?? '',
        lastReadAyah: (json['lastReadAyah'] as num?)?.toInt() ?? 1,
        progressFraction: (json['progressFraction'] as num?)?.toDouble() ?? 0.0,
        isCompleted: (json['isCompleted'] as bool?) ?? false,
        updatedAtMs: (json['updatedAtMs'] as num?)?.toInt() ?? 0,
      );
}

// --- Luxury Verse Share Studio Models (8 Noor Al-Atra Themes + 6 Aspect Ratios) ---

class VerseCardTheme {
  const VerseCardTheme({
    required this.id,
    required this.name,
    required this.gradientTop,
    required this.gradientBottom,
    required this.textColor,
    required this.accentColor,
    required this.isDark,
  });

  final String id;
  final String name;
  final Color gradientTop;
  final Color gradientBottom;
  final Color textColor;
  final Color accentColor;
  final bool isDark;

  static const List<VerseCardTheme> presets = [
    VerseCardTheme(
      id: 'navy_gold',
      name: 'كحلي ليلي فاخر',
      gradientTop: Color(0xFF0A1A36),
      gradientBottom: Color(0xFF15325B),
      textColor: Color(0xFFFDFBF5),
      accentColor: Color(0xFFE0BA63),
      isDark: true,
    ),
    VerseCardTheme(
      id: 'emerald_gold',
      name: 'أخضر زمردي فاخر',
      gradientTop: Color(0xFF0A3B2E),
      gradientBottom: Color(0xFF145B47),
      textColor: Color(0xFFFDFBF5),
      accentColor: Color(0xFFE0BA63),
      isDark: true,
    ),
    VerseCardTheme(
      id: 'classic_ivory',
      name: 'عاجي ورقي كلاسيكي',
      gradientTop: Color(0xFFFFFCF3),
      gradientBottom: Color(0xFFF3E8D0),
      textColor: Color(0xFF1C1710),
      accentColor: Color(0xFFB58A35),
      isDark: false,
    ),
    VerseCardTheme(
      id: 'luminous_sky',
      name: 'سمائي ثلجي هادئ',
      gradientTop: Color(0xFFEBF6FE),
      gradientBottom: Color(0xFFD2EAF9),
      textColor: Color(0xFF0B2C4A),
      accentColor: Color(0xFF136CA8),
      isDark: false,
    ),
    VerseCardTheme(
      id: 'royal_burgundy',
      name: 'عنابي ملكي دافئ',
      gradientTop: Color(0xFF3E0F1B),
      gradientBottom: Color(0xFF641A2C),
      textColor: Color(0xFFFDF9F3),
      accentColor: Color(0xFFE5C068),
      isDark: true,
    ),
    VerseCardTheme(
      id: 'midnight_amethyst',
      name: 'بنفسجي ليلي فاخر',
      gradientTop: Color(0xFF1D1038),
      gradientBottom: Color(0xFF381E66),
      textColor: Color(0xFFFBF8FF),
      accentColor: Color(0xFFE0B86A),
      isDark: true,
    ),
    VerseCardTheme(
      id: 'andalusian_teal',
      name: 'تركواز أندلسي راقي',
      gradientTop: Color(0xFF0B3A46),
      gradientBottom: Color(0xFF155E6F),
      textColor: Color(0xFFF8FDFD),
      accentColor: Color(0xFFE5C46C),
      isDark: true,
    ),
    VerseCardTheme(
      id: 'charcoal_gold',
      name: 'فحمي داكن مع ذهب',
      gradientTop: Color(0xFF161618),
      gradientBottom: Color(0xFF28282D),
      textColor: Color(0xFFFAF8F4),
      accentColor: Color(0xFFDAB356),
      isDark: true,
    ),
  ];
}

enum CardAspectRatioOption {
  auto('تلقائي', null),
  story9x16('٩:١٦ ستوري', 9 / 16),
  post4x5('٤:٥ منشور', 4 / 5),
  square1x1('١:١ مربع', 1.0),
  portrait3x4('٣:٤ عمودي', 3 / 4),
  wide16x9('١٦:٩ عريض', 16 / 9);

  const CardAspectRatioOption(this.arabicLabel, this.aspectRatio);
  final String arabicLabel;
  final double? aspectRatio;
}
