import '../theme/mushaf_theme.dart';

class Surah {
  const Surah({
    required this.number,
    required this.name,
    required this.englishName,
    required this.englishNameTranslation,
    required this.revelationType,
    required this.ayahCount,
    required this.startPage,
    required this.endPage,
    required this.hasBasmalah,
  });

  final int number;
  final String name;
  final String englishName;
  final String englishNameTranslation;
  final String revelationType;
  final int ayahCount;
  final int startPage;
  final int endPage;
  final bool hasBasmalah;

  String get arabicRevelationType =>
      revelationType.toLowerCase() == 'meccan' ? 'مكية' : 'مدنية';

  factory Surah.fromJson(Map<String, dynamic> json) => Surah(
        number: json['number'] as int,
        name: json['name'] as String,
        englishName: json['englishName'] as String,
        englishNameTranslation: json['englishNameTranslation'] as String,
        revelationType: json['revelationType'] as String,
        ayahCount: json['ayahCount'] as int,
        startPage: json['startPage'] as int,
        endPage: json['endPage'] as int,
        hasBasmalah: json['hasBasmalah'] as bool,
      );
}

class TajweedSpan {
  const TajweedSpan({
    required this.start,
    required this.end,
    required this.ruleCode,
  });

  final int start;
  final int end;
  final String ruleCode;
}

class Ayah {
  const Ayah({
    required this.globalId,
    required this.surahNumber,
    required this.ayahNumber,
    required this.page,
    required this.juz,
    required this.hizbQuarter,
    required this.hasSajda,
    required this.uthmaniText,
    required this.tajweedSpans,
  });

  final int globalId;
  final int surahNumber;
  final int ayahNumber;
  final int page;
  final int juz;
  final int hizbQuarter;
  final bool hasSajda;
  final String uthmaniText;
  final List<TajweedSpan> tajweedSpans;

  int get hizbNumber => ((hizbQuarter - 1) ~/ 4) + 1;
  int get quarterInHizb => ((hizbQuarter - 1) % 4) + 1;

  factory Ayah.fromJson(Map<String, dynamic> json) {
    final rawSpans = (json['tj'] as List<dynamic>? ?? const []);
    final spans = rawSpans
        .map((e) {
          final arr = e as List<dynamic>;
          return TajweedSpan(
            start: arr[0] as int,
            end: arr[1] as int,
            ruleCode: arr[2] as String,
          );
        })
        .toList(growable: false);
    return Ayah(
      globalId: json['id'] as int,
      surahNumber: json['s'] as int,
      ayahNumber: json['a'] as int,
      page: json['p'] as int,
      juz: json['j'] as int,
      hizbQuarter: json['h'] as int,
      hasSajda: json['sj'] as bool,
      uthmaniText: json['t'] as String,
      tajweedSpans: spans,
    );
  }
}

enum TajweedFamily {
  madd('MADD', 'المدود'),
  ghunnah('GHUNNAH', 'الغنة'),
  nunSakinah('NUN_SAKINAH', 'النون الساكنة'),
  meemSakinah('MEEM_SAKINAH', 'الميم الساكنة'),
  idgham('IDGHAM', 'الإدغام'),
  qalqalah('QALQALAH', 'القلقلة'),
  silent('SILENT', 'الحروف الصامتة والوصل');

  const TajweedFamily(this.key, this.arabicLabel);
  final String key;
  final String arabicLabel;

  static TajweedFamily fromKey(String key) {
    return TajweedFamily.values.firstWhere(
      (f) => f.key == key,
      orElse: () => TajweedFamily.madd,
    );
  }
}

enum TajweedContextType {
  fixed('FIXED', 'حكم ثابت'),
  waslDependent('WASL_DEPENDENT', 'في حالة الوصل'),
  waqfDependent('WAQF_DEPENDENT', 'في حالة الوقف');

  const TajweedContextType(this.key, this.arabicLabel);
  final String key;
  final String arabicLabel;

  static TajweedContextType fromKey(String key) {
    return TajweedContextType.values.firstWhere(
      (c) => c.key == key,
      orElse: () => TajweedContextType.fixed,
    );
  }
}

class TajweedRule {
  const TajweedRule({
    required this.code,
    required this.id,
    required this.family,
    required this.arabicName,
    required this.englishName,
    required this.defaultColorHex,
    required this.defaultColorValue,
    required this.maddDuration,
    required this.contextType,
    required this.shortDescription,
    required this.detailedExplanation,
    required this.referenceSource,
    required this.exampleText,
    required this.exampleSurahAyah,
    required this.occurrences,
  });

  final String code;
  final String id;
  final TajweedFamily family;
  final String arabicName;
  final String englishName;
  final String defaultColorHex;
  final int defaultColorValue;
  final String maddDuration;
  final TajweedContextType contextType;
  final String shortDescription;
  final String detailedExplanation;
  final String referenceSource;
  final String exampleText;
  final String exampleSurahAyah;
  final int occurrences;

  factory TajweedRule.fromJson(Map<String, dynamic> json) {
    final hex = json['defaultColorHex'] as String;
    final clean = hex.replaceFirst('#', '');
    final parsed = int.parse(clean.length == 6 ? 'FF$clean' : clean, radix: 16);
    return TajweedRule(
      code: json['code'] as String,
      id: json['id'] as String,
      family: TajweedFamily.fromKey(json['family'] as String),
      arabicName: json['arabicName'] as String,
      englishName: json['englishName'] as String,
      defaultColorHex: hex,
      defaultColorValue: parsed,
      maddDuration: json['maddDuration'] as String,
      contextType: TajweedContextType.fromKey(json['contextType'] as String),
      shortDescription: json['shortDescription'] as String,
      detailedExplanation: json['detailedExplanation'] as String,
      referenceSource: json['referenceSource'] as String,
      exampleText: json['exampleText'] as String,
      exampleSurahAyah: json['exampleSurahAyah'] as String,
      occurrences: json['occurrences'] as int,
    );
  }
}

class JuzInfo {
  const JuzInfo({
    required this.juz,
    required this.surah,
    required this.ayah,
    required this.page,
    required this.surahName,
  });

  final int juz;
  final int surah;
  final int ayah;
  final int page;
  final String surahName;

  factory JuzInfo.fromJson(Map<String, dynamic> json) => JuzInfo(
        juz: json['juz'] as int,
        surah: json['surah'] as int,
        ayah: json['ayah'] as int,
        page: json['page'] as int,
        surahName: json['surahName'] as String,
      );
}

class HizbInfo {
  const HizbInfo({
    required this.hizb,
    required this.hizbQuarter,
    required this.surah,
    required this.ayah,
    required this.page,
    required this.juz,
    required this.surahName,
  });

  final int hizb;
  final int hizbQuarter;
  final int surah;
  final int ayah;
  final int page;
  final int juz;
  final String surahName;

  factory HizbInfo.fromJson(Map<String, dynamic> json) => HizbInfo(
        hizb: json['hizb'] as int,
        hizbQuarter: json['hizbQuarter'] as int,
        surah: json['surah'] as int,
        ayah: json['ayah'] as int,
        page: json['page'] as int,
        juz: json['juz'] as int,
        surahName: json['surahName'] as String,
      );
}

class ReciterInfo {
  const ReciterInfo({
    required this.id,
    required this.arabicName,
    required this.englishName,
    required this.style,
    required this.bitrate,
    required this.baseUrl,
    this.mp3QuranId = 0,
    this.defaultServer = '',
    this.tags = const [],
  });

  final String id;
  final String arabicName;
  final String englishName;
  final String style;
  final String bitrate;
  final String baseUrl;
  final int mp3QuranId;
  final String defaultServer;
  final List<String> tags;

  String get tagsSubtitle => tags.isNotEmpty ? tags.join(' • ') : style;

  String buildAyahUrl(int surah, int ayah) {
    final s = surah.toString().padLeft(3, '0');
    final a = ayah.toString().padLeft(3, '0');
    return '$baseUrl$s$a.mp3';
  }

  String buildSurahUrl(int surah, {String? serverOverride}) {
    final srv = (serverOverride != null && serverOverride.isNotEmpty)
        ? serverOverride
        : defaultServer;
    final cleanSrv = srv.endsWith('/') ? srv : '$srv/';
    final s = surah.toString().padLeft(3, '0');
    return '$cleanSrv$s.mp3';
  }

  String ayahFileName(int surah, int ayah) {
    final s = surah.toString().padLeft(3, '0');
    final a = ayah.toString().padLeft(3, '0');
    return '$s$a.mp3';
  }

  factory ReciterInfo.fromJson(Map<String, dynamic> json) => ReciterInfo(
        id: json['id'] as String,
        arabicName: json['arabicName'] as String,
        englishName: json['englishName'] as String,
        style: json['style'] as String,
        bitrate: json['bitrate'] as String,
        baseUrl: json['baseUrl'] as String,
        mp3QuranId: (json['mp3QuranId'] as num?)?.toInt() ?? 0,
        defaultServer: (json['defaultServer'] as String?) ?? '',
        tags: (json['tags'] as List<dynamic>? ?? const [])
            .map((e) => e.toString())
            .toList(growable: false),
      );
}

enum MushafLineType { surahName, basmallah, ayah }

enum MushafLineAlignment { center, justify }

class MushafWord {
  const MushafWord({
    required this.wordId,
    required this.position,
    required this.surahNumber,
    required this.ayahNumber,
    required this.glyphCodeV2,
    required this.textUthmani,
    required this.isAyahEnd,
  });

  final int wordId;
  final int position;
  final int surahNumber;
  final int ayahNumber;
  final String glyphCodeV2;
  final String textUthmani;
  final bool isAyahEnd;

  factory MushafWord.fromJson(Map<String, dynamic> json) => MushafWord(
        wordId: json['id'] as int,
        position: json['pos'] as int,
        surahNumber: json['s'] as int,
        ayahNumber: json['a'] as int,
        glyphCodeV2: json['g'] as String,
        textUthmani: json['t'] as String,
        isAyahEnd: json['e'] as bool,
      );
}

class MushafFixedLine {
  const MushafFixedLine({
    required this.lineNumber,
    required this.type,
    required this.alignment,
    required this.surahNumber,
    required this.words,
  });

  final int lineNumber;
  final MushafLineType type;
  final MushafLineAlignment alignment;
  final int surahNumber;
  final List<MushafWord> words;

  factory MushafFixedLine.fromJson(Map<String, dynamic> json) {
    final rawType = json['type'] as String;
    final type = rawType == 'surah_name'
        ? MushafLineType.surahName
        : rawType == 'basmallah'
            ? MushafLineType.basmallah
            : MushafLineType.ayah;
    final align = (json['align'] as String) == 'center'
        ? MushafLineAlignment.center
        : MushafLineAlignment.justify;
    final words = (json['words'] as List<dynamic>)
        .map((w) => MushafWord.fromJson(w as Map<String, dynamic>))
        .toList(growable: false);
    return MushafFixedLine(
      lineNumber: json['ln'] as int,
      type: type,
      alignment: align,
      surahNumber: json['surah'] as int,
      words: words,
    );
  }
}

class MushafFixedPage {
  const MushafFixedPage({required this.pageNumber, required this.lines});
  final int pageNumber;
  final List<MushafFixedLine> lines;
  bool get isOpeningSpread => pageNumber == 1 || pageNumber == 2;
}

class MushafPage {
  const MushafPage({
    required this.pageNumber,
    required this.juzNumber,
    required this.hizbNumber,
    required this.hizbQuarter,
    required this.primarySurah,
    required this.allAyahs,
  });

  final int pageNumber;
  final int juzNumber;
  final int hizbNumber;
  final int hizbQuarter;
  final Surah primarySurah;
  final List<Ayah> allAyahs;
}

class BookmarkItem {
  const BookmarkItem({
    required this.id,
    required this.page,
    required this.surah,
    required this.ayah,
    required this.label,
    required this.createdAtMs,
  });

  final int id;
  final int page;
  final int surah;
  final int ayah;
  final String label;
  final int createdAtMs;

  Map<String, dynamic> toJson() => {
        'id': id,
        'page': page,
        'surah': surah,
        'ayah': ayah,
        'label': label,
        'createdAtMs': createdAtMs,
      };

  factory BookmarkItem.fromJson(Map<String, dynamic> json) => BookmarkItem(
        id: json['id'] as int,
        page: json['page'] as int,
        surah: json['surah'] as int,
        ayah: json['ayah'] as int,
        label: json['label'] as String,
        createdAtMs: json['createdAtMs'] as int,
      );
}

class FavoriteAyahItem {
  const FavoriteAyahItem({
    required this.globalAyahId,
    required this.surah,
    required this.ayah,
    required this.page,
    required this.surahName,
    required this.excerpt,
  });

  final int globalAyahId;
  final int surah;
  final int ayah;
  final int page;
  final String surahName;
  final String excerpt;

  Map<String, dynamic> toJson() => {
        'globalAyahId': globalAyahId,
        'surah': surah,
        'ayah': ayah,
        'page': page,
        'surahName': surahName,
        'excerpt': excerpt,
      };

  factory FavoriteAyahItem.fromJson(Map<String, dynamic> json) =>
      FavoriteAyahItem(
        globalAyahId: json['globalAyahId'] as int,
        surah: json['surah'] as int,
        ayah: json['ayah'] as int,
        page: json['page'] as int,
        surahName: json['surahName'] as String,
        excerpt: json['excerpt'] as String,
      );
}

class ReadingSettings {
  const ReadingSettings({
    this.themeMode = ReadingThemeMode.traditionalMushaf,
    this.tajweedEnabled = true,
    this.ornamentsEnabled = true,
    this.autoHideToolbar = true,
    this.pageScale = 1.0,
    this.lastReadPage = 1,
    this.lastReadSurah = 1,
    this.lastReadAyah = 1,
    this.selectedReciterId = 'husary_murattal',
    this.disabledFamilies = const {},
    this.customRuleColors = const {},
  });

  final ReadingThemeMode themeMode;
  final bool tajweedEnabled;
  final bool ornamentsEnabled;
  final bool autoHideToolbar;
  final double pageScale;
  final int lastReadPage;
  final int lastReadSurah;
  final int lastReadAyah;
  final String selectedReciterId;
  final Set<TajweedFamily> disabledFamilies;
  final Map<String, int> customRuleColors;

  ReadingSettings copyWith({
    ReadingThemeMode? themeMode,
    bool? tajweedEnabled,
    bool? ornamentsEnabled,
    bool? autoHideToolbar,
    double? pageScale,
    int? lastReadPage,
    int? lastReadSurah,
    int? lastReadAyah,
    String? selectedReciterId,
    Set<TajweedFamily>? disabledFamilies,
    Map<String, int>? customRuleColors,
  }) {
    return ReadingSettings(
      themeMode: themeMode ?? this.themeMode,
      tajweedEnabled: tajweedEnabled ?? this.tajweedEnabled,
      ornamentsEnabled: ornamentsEnabled ?? this.ornamentsEnabled,
      autoHideToolbar: autoHideToolbar ?? this.autoHideToolbar,
      pageScale: pageScale ?? this.pageScale,
      lastReadPage: lastReadPage ?? this.lastReadPage,
      lastReadSurah: lastReadSurah ?? this.lastReadSurah,
      lastReadAyah: lastReadAyah ?? this.lastReadAyah,
      selectedReciterId: selectedReciterId ?? this.selectedReciterId,
      disabledFamilies: disabledFamilies ?? this.disabledFamilies,
      customRuleColors: customRuleColors ?? this.customRuleColors,
    );
  }
}

class QuranSearchResult {
  const QuranSearchResult({required this.ayah, required this.surah});
  final Ayah ayah;
  final Surah surah;
}

class SearchResponse {
  const SearchResponse({
    required this.query,
    this.directPageMatch,
    this.matchingSurahs = const [],
    this.matchingAyahs = const [],
  });

  final String query;
  final int? directPageMatch;
  final List<Surah> matchingSurahs;
  final List<QuranSearchResult> matchingAyahs;
}
