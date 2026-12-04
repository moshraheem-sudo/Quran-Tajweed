import 'dart:convert';
import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';
import 'package:http/http.dart' as http;
import 'package:shared_preferences/shared_preferences.dart';
import '../engine/tajweed_engine.dart';
import '../models/noor_feature_models.dart';
import '../models/quran_models.dart';
import '../theme/mushaf_theme.dart';

class QuranRepository extends ChangeNotifier {
  static const int totalPages = 604;
  static const int totalSurahs = 114;
  static const int totalAyahs = 6236;

  bool _metadataInitialized = false;
  bool get isMetadataInitialized => _metadataInitialized;
  bool _initialized = false;
  bool get isInitialized => _initialized;
  Future<void>? _initFuture;

  List<Surah> surahs = const [];
  Map<int, Surah> surahsByNumber = const {};
  List<JuzInfo> juzList = const [];
  List<HizbInfo> hizbList = const [];
  List<ReciterInfo> reciters = const [];
  List<TajweedRule> tajweedRules = const [];
  late TajweedEngine tajweedEngine;

  List<Ayah> allAyahs = const [];
  Map<int, List<Ayah>> ayahsByPage = const {};
  Map<int, List<Ayah>> ayahsBySurah = const {};
  Map<String, Ayah> ayahsByKey = const {};

  List<String> _normalizedAyahTexts = const [];
  List<String> _normalizedAyahTextsAlef = const [];
  Map<int, String> _normalizedSurahNames = const {};

  List<dynamic>? _rawFixedPages;
  final Map<int, MushafFixedPage> _fixedPageCache = {};
  final Map<int, MushafPage> _pageCache = {};

  ReadingSettings _settings = const ReadingSettings();
  ReadingSettings get settings => _settings;

  List<BookmarkItem> _bookmarks = const [];
  List<BookmarkItem> get bookmarks => _bookmarks;
  Set<String> get bookmarkedAyahKeys =>
      _bookmarks.map((b) => '${b.surah}:${b.ayah}').toSet();
  bool isAyahBookmarked(int surah, int ayah) =>
      _bookmarks.any((b) => b.surah == surah && b.ayah == ayah);

  List<FavoriteAyahItem> _favorites = const [];
  List<FavoriteAyahItem> get favorites => _favorites;
  Set<int> get favoriteIds => _favorites.map((f) => f.globalAyahId).toSet();
  Set<String> get favoriteAyahKeys =>
      _favorites.map((f) => '${f.surah}:${f.ayah}').toSet();

  List<HifzMark> _hifzMarks = const [];
  List<HifzMark> get hifzMarks => _hifzMarks;
  Set<String> get hifzMarkKeys => _hifzMarks.map((h) => h.key).toSet();
  Set<String> get hifzMarkedAyahColonKeys =>
      _hifzMarks.map((h) => '${h.surahNumber}:${h.ayahNumber}').toSet();

  Map<int, JuzKhatmaProgress> _khatmaProgress = const {};
  Map<int, JuzKhatmaProgress> get khatmaProgress => _khatmaProgress;
  int get completedKhatmaJuzCount =>
      _khatmaProgress.values.where((p) => p.isCompleted).length;

  Set<String> _favoriteReciterIds = const {};
  Set<String> get favoriteReciterIds => _favoriteReciterIds;

  List<ReciterSurahBookmark> _reciterSurahBookmarks = const [];
  List<ReciterSurahBookmark> get reciterSurahBookmarks => _reciterSurahBookmarks;

  LastReciterPlayback? _lastReciterPlayback;
  LastReciterPlayback? get lastReciterPlayback => _lastReciterPlayback;

  final Map<int, List<ReciterStyle>> _stylesCache = {};

  SharedPreferences? _prefs;

  Future<void> initialize() {
    if (_initialized) return Future<void>.value();
    return _initFuture ??= _runInitialize();
  }

  Future<void> _runInitialize() async {
    _prefs = await SharedPreferences.getInstance();
    _loadUserState();

    // Phase 1: Lightweight metadata (~5ms) so HomeScreen renders real Surah & Reciters counts immediately
    final surahRaw = jsonDecode(await rootBundle.loadString('assets/quran/surahs.json')) as List<dynamic>;
    surahs = surahRaw.map((e) => Surah.fromJson(e as Map<String, dynamic>)).toList(growable: false);
    surahsByNumber = {for (final s in surahs) s.number: s};
    _normalizedSurahNames = {for (final s in surahs) s.number: ArabicNormalizer.normalizeForSearch(s.name)};

    final juzRaw = jsonDecode(await rootBundle.loadString('assets/quran/juz.json')) as List<dynamic>;
    juzList = juzRaw.map((e) => JuzInfo.fromJson(e as Map<String, dynamic>)).toList(growable: false);

    final hizbRaw = jsonDecode(await rootBundle.loadString('assets/quran/hizb.json')) as List<dynamic>;
    hizbList = hizbRaw.map((e) => HizbInfo.fromJson(e as Map<String, dynamic>)).toList(growable: false);

    final recRaw = jsonDecode(await rootBundle.loadString('assets/quran/reciters.json')) as List<dynamic>;
    reciters = recRaw.map((e) => ReciterInfo.fromJson(e as Map<String, dynamic>)).toList(growable: false);

    final rulesRaw = jsonDecode(await rootBundle.loadString('assets/quran/tajweed_rules.json')) as List<dynamic>;
    tajweedRules = rulesRaw.map((e) => TajweedRule.fromJson(e as Map<String, dynamic>)).toList(growable: false);
    tajweedEngine = TajweedEngine(tajweedRules);

    _metadataInitialized = true;
    notifyListeners();

    // Yield a frame so HomeScreen stays 100% responsive before loading full 6,236 Ayahs & 604-page layout
    await Future<void>.delayed(Duration.zero);

    // Phase 2: All 6,236 Ayahs & Fixed 604-page QUL Layout 19 index
    final ayahsRaw = jsonDecode(await rootBundle.loadString('assets/quran/quran_data.json')) as List<dynamic>;
    final ayahs = <Ayah>[];
    final byPage = <int, List<Ayah>>{};
    final bySurah = <int, List<Ayah>>{};
    final byKey = <String, Ayah>{};
    final norm = <String>[];
    final normAlef = <String>[];

    for (final raw in ayahsRaw) {
      final a = Ayah.fromJson(raw as Map<String, dynamic>);
      ayahs.add(a);
      byPage.putIfAbsent(a.page, () => []).add(a);
      bySurah.putIfAbsent(a.surahNumber, () => []).add(a);
      byKey['${a.surahNumber}:${a.ayahNumber}'] = a;
      norm.add(ArabicNormalizer.normalizeForSearch(a.uthmaniText));
      normAlef.add(ArabicNormalizer.normalizeWithDaggerAsAlef(a.uthmaniText));
    }

    allAyahs = ayahs;
    ayahsByPage = byPage;
    ayahsBySurah = bySurah;
    ayahsByKey = byKey;
    _normalizedAyahTexts = norm;
    _normalizedAyahTextsAlef = normAlef;

    _rawFixedPages = jsonDecode(
      await rootBundle.loadString('assets/quran/mushaf_layout_604.json'),
    ) as List<dynamic>;

    _initialized = true;
    notifyListeners();
  }

  Surah? getSurah(int number) => surahsByNumber[number];
  Ayah? getAyah(int surah, int ayah) => ayahsByKey['$surah:$ayah'];
  List<Ayah> getAyahsOfSurah(int surahNumber) => ayahsBySurah[surahNumber] ?? const [];
  ReciterInfo getReciter(String id) {
    if (reciters.isEmpty) {
      return const ReciterInfo(
        id: 'husary_murattal',
        arabicName: 'محمود خليل الحصري (المرتل)',
        englishName: 'Al-Husary',
        style: 'مرتل',
        bitrate: '128kbps',
        baseUrl: 'https://everyayah.com/data/Husary_128kbps/',
      );
    }
    return reciters.firstWhere((r) => r.id == id, orElse: () => reciters.first);
  }

  MushafPage getPage(int pageNumber) {
    final clamped = pageNumber.clamp(1, totalPages);
    if (_pageCache.containsKey(clamped)) return _pageCache[clamped]!;
    final pageAyahs = ayahsByPage[clamped] ?? const [];
    final first = pageAyahs.isNotEmpty ? pageAyahs.first : null;
    final primarySurah = first != null ? (surahsByNumber[first.surahNumber] ?? surahs.first) : surahs.first;
    final page = MushafPage(
      pageNumber: clamped,
      juzNumber: first?.juz ?? 1,
      hizbNumber: first?.hizbNumber ?? 1,
      hizbQuarter: first?.hizbQuarter ?? 1,
      primarySurah: primarySurah,
      allAyahs: pageAyahs,
    );
    if (_pageCache.length > 48) _pageCache.remove(_pageCache.keys.first);
    _pageCache[clamped] = page;
    return page;
  }

  MushafFixedPage getFixedPage(int pageNumber) {
    final clamped = pageNumber.clamp(1, totalPages);
    if (_fixedPageCache.containsKey(clamped)) return _fixedPageCache[clamped]!;
    final raw = _rawFixedPages;
    if (raw == null || clamped - 1 >= raw.length) {
      return MushafFixedPage(pageNumber: clamped, lines: const []);
    }
    final pObj = raw[clamped - 1] as Map<String, dynamic>;
    final lines = (pObj['lines'] as List<dynamic>)
        .map((l) => MushafFixedLine.fromJson(l as Map<String, dynamic>))
        .toList(growable: false);
    final fixed = MushafFixedPage(pageNumber: clamped, lines: lines);
    if (_fixedPageCache.length > 48) _fixedPageCache.remove(_fixedPageCache.keys.first);
    _fixedPageCache[clamped] = fixed;
    return fixed;
  }

  SearchResponse search(String rawQuery, {int limit = 80}) {
    final trimmed = rawQuery.trim();
    if (trimmed.isEmpty) return SearchResponse(query: rawQuery);
    final western = ArabicNormalizer.toWesternDigits(trimmed);
    final parsedPage = int.tryParse(western);
    final directPage = (parsedPage != null && parsedPage >= 1 && parsedPage <= totalPages)
        ? parsedPage
        : null;

    final normQuery = ArabicNormalizer.normalizeForSearch(trimmed);
    final lower = trimmed.toLowerCase();

    final surahMatches = surahs.where((s) {
      return (normQuery.isNotEmpty && (_normalizedSurahNames[s.number]?.contains(normQuery) ?? false)) ||
          s.englishName.toLowerCase().contains(lower) ||
          s.number.toString() == western;
    }).toList();

    final ayahMatches = <QuranSearchResult>[];
    if (normQuery.length >= 2) {
      for (int i = 0; i < allAyahs.length; i++) {
        if (_normalizedAyahTexts[i].contains(normQuery) ||
            _normalizedAyahTextsAlef[i].contains(normQuery)) {
          final ayah = allAyahs[i];
          final surah = surahsByNumber[ayah.surahNumber];
          if (surah != null) {
            ayahMatches.add(QuranSearchResult(ayah: ayah, surah: surah));
            if (ayahMatches.length >= limit) break;
          }
        }
      }
    }

    return SearchResponse(
      query: rawQuery,
      directPageMatch: directPage,
      matchingSurahs: surahMatches,
      matchingAyahs: ayahMatches,
    );
  }

  // --- Settings, Bookmarks & Favorites Persistence ---

  void _loadUserState() {
    final p = _prefs;
    if (p == null) return;
    final savedThemeName = p.getString('theme_mode_name');
    final ReadingThemeMode resolvedTheme;
    if (savedThemeName != null && savedThemeName.isNotEmpty) {
      resolvedTheme = ReadingThemeMode.values.firstWhere(
        (m) => m.name == savedThemeName,
        orElse: () => ReadingThemeMode.traditionalMushaf,
      );
    } else {
      final legacyIdx = p.getInt('theme_mode') ?? 0;
      resolvedTheme = switch (legacyIdx) {
        0 => ReadingThemeMode.traditionalMushaf,
        1 => ReadingThemeMode.dayLight,
        2 => ReadingThemeMode.emeraldDark,
        3 => ReadingThemeMode.nightDark,
        4 => ReadingThemeMode.sepiaPaper,
        _ => ReadingThemeMode.traditionalMushaf,
      };
    }
    final disabledKeys = p.getStringList('disabled_families') ?? const [];
    final customColorsRaw = p.getString('custom_rule_colors');
    final customMap = <String, int>{};
    if (customColorsRaw != null) {
      final decoded = jsonDecode(customColorsRaw) as Map<String, dynamic>;
      decoded.forEach((k, v) => customMap[k] = v as int);
    }

    _settings = ReadingSettings(
      themeMode: resolvedTheme,
      tajweedEnabled: p.getBool('tajweed_enabled') ?? true,
      ornamentsEnabled: p.getBool('ornaments_enabled') ?? true,
      autoHideToolbar: p.getBool('auto_hide_toolbar') ?? true,
      pageScale: p.getDouble('page_scale') ?? 1.0,
      lastReadPage: (p.getInt('last_read_page') ?? 1).clamp(1, totalPages),
      lastReadSurah: p.getInt('last_read_surah') ?? 1,
      lastReadAyah: p.getInt('last_read_ayah') ?? 1,
      selectedReciterId: p.getString('selected_reciter') ?? 'husary_murattal',
      disabledFamilies: disabledKeys.map(TajweedFamily.fromKey).toSet(),
      customRuleColors: customMap,
    );

    final bmRaw = p.getString('bookmarks_json');
    if (bmRaw != null) {
      _bookmarks = (jsonDecode(bmRaw) as List<dynamic>)
          .map((e) => BookmarkItem.fromJson(e as Map<String, dynamic>))
          .toList();
    }

    final favRaw = p.getString('favorites_json');
    if (favRaw != null) {
      _favorites = (jsonDecode(favRaw) as List<dynamic>)
          .map((e) => FavoriteAyahItem.fromJson(e as Map<String, dynamic>))
          .toList();
    }

    final hifzRaw = p.getString('hifz_marks_json');
    if (hifzRaw != null) {
      _hifzMarks = (jsonDecode(hifzRaw) as List<dynamic>)
          .map((e) => HifzMark.fromJson(e as Map<String, dynamic>))
          .toList();
    }

    final khatmaRaw = p.getString('khatma_progress_json');
    if (khatmaRaw != null) {
      final decoded = jsonDecode(khatmaRaw) as Map<String, dynamic>;
      final map = <int, JuzKhatmaProgress>{};
      decoded.forEach((k, v) {
        final juz = int.tryParse(k);
        if (juz != null && v is Map<String, dynamic>) {
          map[juz] = JuzKhatmaProgress.fromJson(v);
        }
      });
      _khatmaProgress = map;
    }

    _favoriteReciterIds = (p.getStringList('favorite_reciter_ids') ?? const []).toSet();

    final rbmRaw = p.getString('reciter_surah_bookmarks_json');
    if (rbmRaw != null) {
      _reciterSurahBookmarks = (jsonDecode(rbmRaw) as List<dynamic>)
          .map((e) => ReciterSurahBookmark.fromJson(e as Map<String, dynamic>))
          .toList();
    }

    final lastRecRaw = p.getString('last_reciter_playback_json');
    if (lastRecRaw != null) {
      try {
        final decoded = jsonDecode(lastRecRaw) as Map<String, dynamic>;
        final parsed = LastReciterPlayback.fromJson(decoded);
        if (parsed.reciterId.isNotEmpty && parsed.surahNumber >= 1) {
          _lastReciterPlayback = parsed;
        }
      } catch (_) {}
    }
  }

  Future<void> updateSettings(ReadingSettings updated) async {
    _settings = updated;
    notifyListeners();
    final p = _prefs;
    if (p == null) return;
    await p.setInt('theme_mode', updated.themeMode.index);
    await p.setString('theme_mode_name', updated.themeMode.name);
    await p.setBool('tajweed_enabled', updated.tajweedEnabled);
    await p.setBool('ornaments_enabled', updated.ornamentsEnabled);
    await p.setBool('auto_hide_toolbar', updated.autoHideToolbar);
    await p.setDouble('page_scale', updated.pageScale);
    await p.setInt('last_read_page', updated.lastReadPage);
    await p.setInt('last_read_surah', updated.lastReadSurah);
    await p.setInt('last_read_ayah', updated.lastReadAyah);
    await p.setString('selected_reciter', updated.selectedReciterId);
    await p.setStringList(
      'disabled_families',
      updated.disabledFamilies.map((f) => f.key).toList(),
    );
    await p.setString('custom_rule_colors', jsonEncode(updated.customRuleColors));
  }

  /// Saves general Mushaf / Classic Mushaf / Index last-read position ONLY.
  /// Strictly isolated from Khatma progress so browsing outside Khatma never alters Khatma state.
  Future<void> saveLastRead(int pageNumber) async {
    final clamped = pageNumber.clamp(1, totalPages);
    if (clamped == _settings.lastReadPage) return;
    final page = getPage(clamped);
    final first = page.allAyahs.isNotEmpty ? page.allAyahs.first : null;
    await updateSettings(_settings.copyWith(
      lastReadPage: page.pageNumber,
      lastReadSurah: first?.surahNumber ?? page.primarySurah.number,
      lastReadAyah: first?.ayahNumber ?? 1,
    ));
  }

  /// Saves the exact last-read / recited / selected Ayah without losing Ayah granularity.
  Future<void> saveLastReadAyah(Ayah ayah) async {
    if (_settings.lastReadPage == ayah.page &&
        _settings.lastReadSurah == ayah.surahNumber &&
        _settings.lastReadAyah == ayah.ayahNumber) {
      return;
    }
    await updateSettings(_settings.copyWith(
      lastReadPage: ayah.page,
      lastReadSurah: ayah.surahNumber,
      lastReadAyah: ayah.ayahNumber,
    ));
  }

  Future<void> cycleThemeMode() async {
    final nextIdx = (_settings.themeMode.index + 1) % ReadingThemeMode.values.length;
    await updateSettings(_settings.copyWith(themeMode: ReadingThemeMode.values[nextIdx]));
  }

  Future<void> savePageBookmark(int pageNumber) async {
    final page = getPage(pageNumber);
    final first = page.allAyahs.isNotEmpty ? page.allAyahs.first : null;
    final item = BookmarkItem(
      id: DateTime.now().millisecondsSinceEpoch,
      page: pageNumber,
      surah: page.primarySurah.number,
      ayah: first?.ayahNumber ?? 1,
      label: '${page.primarySurah.name} • ص ${TajweedEngine.toArabicDigits(pageNumber)}',
      createdAtMs: DateTime.now().millisecondsSinceEpoch,
    );
    _bookmarks = [item, ..._bookmarks];
    notifyListeners();
    await _prefs?.setString(
      'bookmarks_json',
      jsonEncode(_bookmarks.map((e) => e.toJson()).toList()),
    );
  }

  Future<bool> saveAyahBookmark(Ayah ayah) async {
    final exists = _bookmarks.any(
      (b) => b.surah == ayah.surahNumber && b.ayah == ayah.ayahNumber,
    );
    if (exists) {
      _bookmarks = _bookmarks
          .where((b) => !(b.surah == ayah.surahNumber && b.ayah == ayah.ayahNumber))
          .toList();
    } else {
      final surah = getSurah(ayah.surahNumber);
      final item = BookmarkItem(
        id: DateTime.now().millisecondsSinceEpoch,
        page: ayah.page,
        surah: ayah.surahNumber,
        ayah: ayah.ayahNumber,
        label: '${surah?.name ?? ""} — آية ${TajweedEngine.toArabicDigits(ayah.ayahNumber)}',
        createdAtMs: DateTime.now().millisecondsSinceEpoch,
      );
      _bookmarks = [item, ..._bookmarks];
    }
    notifyListeners();
    await _prefs?.setString(
      'bookmarks_json',
      jsonEncode(_bookmarks.map((e) => e.toJson()).toList()),
    );
    return !exists;
  }

  Future<void> deleteBookmark(int id) async {
    _bookmarks = _bookmarks.where((b) => b.id != id).toList();
    notifyListeners();
    await _prefs?.setString(
      'bookmarks_json',
      jsonEncode(_bookmarks.map((e) => e.toJson()).toList()),
    );
  }

  Future<void> toggleFavoriteAyah(Ayah ayah) async {
    final exists = _favorites.any((f) => f.globalAyahId == ayah.globalId);
    if (exists) {
      _favorites = _favorites.where((f) => f.globalAyahId != ayah.globalId).toList();
    } else {
      final surah = getSurah(ayah.surahNumber);
      _favorites = [
        FavoriteAyahItem(
          globalAyahId: ayah.globalId,
          surah: ayah.surahNumber,
          ayah: ayah.ayahNumber,
          page: ayah.page,
          surahName: surah?.name ?? '',
          excerpt: ayah.uthmaniText,
        ),
        ..._favorites,
      ];
    }
    notifyListeners();
    await _prefs?.setString(
      'favorites_json',
      jsonEncode(_favorites.map((e) => e.toJson()).toList()),
    );
  }

  // --- Hifz (Memorization) Marks ---

  bool isHifzMarked(int surah, int ayah) => hifzMarkKeys.contains('${surah}_$ayah');

  Future<bool> toggleHifzMark(Ayah ayah) async {
    final key = '${ayah.surahNumber}_${ayah.ayahNumber}';
    final exists = _hifzMarks.any((m) => m.key == key);
    if (exists) {
      _hifzMarks = _hifzMarks.where((m) => m.key != key).toList();
    } else {
      final surah = getSurah(ayah.surahNumber);
      _hifzMarks = [
        HifzMark(
          surahNumber: ayah.surahNumber,
          ayahNumber: ayah.ayahNumber,
          pageNumber: ayah.page,
          surahName: surah?.name ?? '',
          ayahText: ayah.uthmaniText,
          savedAtMs: DateTime.now().millisecondsSinceEpoch,
        ),
        ..._hifzMarks,
      ];
    }
    notifyListeners();
    await _prefs?.setString(
      'hifz_marks_json',
      jsonEncode(_hifzMarks.map((e) => e.toJson()).toList()),
    );
    return !exists;
  }

  Future<void> removeHifzMark(int surah, int ayah) async {
    final key = '${surah}_$ayah';
    _hifzMarks = _hifzMarks.where((m) => m.key != key).toList();
    notifyListeners();
    await _prefs?.setString(
      'hifz_marks_json',
      jsonEncode(_hifzMarks.map((e) => e.toJson()).toList()),
    );
  }

  // --- 30-Juz Khatmah Tracker ---

  List<KhatmaJuzMeta> getKhatmaJuzMetas() {
    if (juzList.isEmpty) return const [];
    final metas = <KhatmaJuzMeta>[];
    for (int i = 0; i < juzList.length; i++) {
      final j = juzList[i];
      final endPage = (i + 1 < juzList.length)
          ? (juzList[i + 1].page - 1).clamp(j.page, totalPages)
          : totalPages;
      final title = (j.juz >= 1 && j.juz <= kKhatmaJuzArabicNames.length)
          ? kKhatmaJuzArabicNames[j.juz - 1]
          : 'الجزء ${TajweedEngine.toArabicDigits(j.juz)}';
      metas.add(KhatmaJuzMeta(
        juzNumber: j.juz,
        arabicTitle: title,
        startPage: j.page,
        endPage: endPage,
        startSurahName: j.surahName,
        startAyah: j.ayah,
      ));
    }
    return metas;
  }

  /// Exclusively invoked from dedicated Khatma reading mode (MushafReaderScreen with isKhatmaMode = true).
  Future<void> syncKhatmaFromPage(int pageNumber) async {
    final metas = getKhatmaJuzMetas();
    if (metas.isEmpty) return;
    final page = getPage(pageNumber);
    final meta = metas.firstWhere(
      (m) => pageNumber >= m.startPage && pageNumber <= m.endPage,
      orElse: () => metas.first,
    );
    final existing = _khatmaProgress[meta.juzNumber];
    final pagesRead = (pageNumber - meta.startPage + 1).clamp(1, meta.totalPages);
    final fraction = (pagesRead / meta.totalPages).clamp(0.0, 1.0);
    final nowCompleted = (existing?.isCompleted ?? false) || pageNumber >= meta.endPage;
    final bestFraction = nowCompleted
        ? 1.0
        : (existing != null && existing.progressFraction > fraction
            ? existing.progressFraction
            : fraction);
    final firstAyah = page.allAyahs.isNotEmpty ? page.allAyahs.first.ayahNumber : 1;
    final nowMs = DateTime.now().millisecondsSinceEpoch;

    final updated = Map<int, JuzKhatmaProgress>.from(_khatmaProgress);

    // If the user crossed directly from the end of the immediately preceding Juz into this Juz,
    // mark that preceding Juz as completed without falsely marking unrelated earlier Ajza.
    if (meta.juzNumber > 1) {
      final prevJuzNumber = meta.juzNumber - 1;
      final prevMeta = metas.firstWhere(
        (m) => m.juzNumber == prevJuzNumber,
        orElse: () => meta,
      );
      final prev = updated[prevJuzNumber];
      if (prev != null &&
          !prev.isCompleted &&
          prevMeta.juzNumber == prevJuzNumber &&
          prev.lastReadPage >= prevMeta.endPage - 1 &&
          pageNumber <= meta.startPage + 1) {
        updated[prevJuzNumber] = prev.copyWith(
          lastReadPage: prevMeta.endPage,
          progressFraction: 1.0,
          isCompleted: true,
          updatedAtMs: nowMs,
        );
      }
    }

    updated[meta.juzNumber] = JuzKhatmaProgress(
      juzNumber: meta.juzNumber,
      lastReadPage: pageNumber,
      lastReadSurahName: page.primarySurah.name,
      lastReadAyah: firstAyah,
      progressFraction: bestFraction,
      isCompleted: nowCompleted,
      updatedAtMs: nowMs,
    );
    _khatmaProgress = updated;
    notifyListeners();
    await _persistKhatma();
  }

  Future<void> toggleKhatmaJuzCompleted(int juzNumber) async {
    final metas = getKhatmaJuzMetas();
    final meta = metas.firstWhere(
      (m) => m.juzNumber == juzNumber,
      orElse: () => KhatmaJuzMeta(
        juzNumber: juzNumber,
        arabicTitle: 'الجزء ${TajweedEngine.toArabicDigits(juzNumber)}',
        startPage: 1,
        endPage: 20,
        startSurahName: '',
        startAyah: 1,
      ),
    );
    final existing = _khatmaProgress[juzNumber];
    final nextCompleted = !(existing?.isCompleted ?? false);
    final updated = Map<int, JuzKhatmaProgress>.from(_khatmaProgress);
    updated[juzNumber] = JuzKhatmaProgress(
      juzNumber: juzNumber,
      lastReadPage: nextCompleted ? meta.endPage : (existing?.lastReadPage ?? meta.startPage),
      lastReadSurahName: existing?.lastReadSurahName.isNotEmpty == true
          ? existing!.lastReadSurahName
          : meta.startSurahName,
      lastReadAyah: existing?.lastReadAyah ?? meta.startAyah,
      progressFraction: nextCompleted ? 1.0 : 0.0,
      isCompleted: nextCompleted,
      updatedAtMs: DateTime.now().millisecondsSinceEpoch,
    );
    _khatmaProgress = updated;
    notifyListeners();
    await _persistKhatma();
  }

  Future<void> resetKhatmaJuz(int juzNumber) async {
    final updated = Map<int, JuzKhatmaProgress>.from(_khatmaProgress);
    updated.remove(juzNumber);
    _khatmaProgress = updated;
    notifyListeners();
    await _persistKhatma();
  }

  Future<void> resetAllKhatma() async {
    _khatmaProgress = const {};
    notifyListeners();
    await _prefs?.remove('khatma_progress_json');
  }

  Future<void> _persistKhatma() async {
    final encoded = <String, dynamic>{};
    _khatmaProgress.forEach((k, v) => encoded[k.toString()] = v.toJson());
    await _prefs?.setString('khatma_progress_json', jsonEncode(encoded));
  }

  // --- Reciters Favorites, Reciter-Surah Bookmarks & mp3quran.net Styles ---

  Future<void> toggleFavoriteReciter(String reciterId) async {
    final next = Set<String>.from(_favoriteReciterIds);
    if (!next.remove(reciterId)) {
      next.add(reciterId);
    }
    _favoriteReciterIds = next;
    notifyListeners();
    await _prefs?.setStringList('favorite_reciter_ids', next.toList());
  }

  bool isReciterSurahBookmarked(String reciterId, int styleId, int surahNumber) {
    final key = '${reciterId}_${styleId}_$surahNumber';
    return _reciterSurahBookmarks.any((b) => b.key == key);
  }

  Future<bool> toggleReciterSurahBookmark(
    ReciterInfo reciter,
    ReciterStyle style,
    Surah surah,
  ) async {
    final key = '${reciter.id}_${style.id}_${surah.number}';
    final exists = _reciterSurahBookmarks.any((b) => b.key == key);
    if (exists) {
      _reciterSurahBookmarks =
          _reciterSurahBookmarks.where((b) => b.key != key).toList();
    } else {
      _reciterSurahBookmarks = [
        ReciterSurahBookmark(
          reciterId: reciter.id,
          reciterName: reciter.arabicName,
          styleId: style.id,
          styleName: style.displayName,
          serverUrl: style.cleanServer,
          surahNumber: surah.number,
          surahName: surah.name,
          savedAtMs: DateTime.now().millisecondsSinceEpoch,
        ),
        ..._reciterSurahBookmarks,
      ];
    }
    notifyListeners();
    await _prefs?.setString(
      'reciter_surah_bookmarks_json',
      jsonEncode(_reciterSurahBookmarks.map((e) => e.toJson()).toList()),
    );
    return !exists;
  }

  Future<void> removeReciterSurahBookmark(String key) async {
    _reciterSurahBookmarks =
        _reciterSurahBookmarks.where((b) => b.key != key).toList();
    notifyListeners();
    await _prefs?.setString(
      'reciter_surah_bookmarks_json',
      jsonEncode(_reciterSurahBookmarks.map((e) => e.toJson()).toList()),
    );
  }

  Future<void> saveLastReciterPlayback(LastReciterPlayback playback) async {
    _lastReciterPlayback = playback;
    notifyListeners();
    await _prefs?.setString(
      'last_reciter_playback_json',
      jsonEncode(playback.toJson()),
    );
  }

  /// Dynamically fetches all available Riwayat & Mushaf styles (حفص، مجود، مرتل، معلم، ورش...)
  /// for a reciter from mp3quran.net v3 API, with graceful offline fallback to defaultServer.
  Future<List<ReciterStyle>> fetchReciterStyles(ReciterInfo reciter) async {
    final fallback = ReciterStyle(
      id: reciter.mp3QuranId > 0 ? reciter.mp3QuranId : 1,
      name: reciter.style.isNotEmpty ? reciter.style : 'حفص عن عاصم - مرتل',
      server: reciter.defaultServer,
      availableSurahs: List<int>.generate(114, (i) => i + 1),
    );

    if (reciter.mp3QuranId <= 0) {
      return [fallback];
    }
    if (_stylesCache.containsKey(reciter.mp3QuranId)) {
      return _stylesCache[reciter.mp3QuranId]!;
    }

    try {
      final uri = Uri.parse(
        'https://www.mp3quran.net/api/v3/reciters?language=ar&reciter=${reciter.mp3QuranId}',
      );
      final response = await http.get(uri).timeout(const Duration(seconds: 10));
      if (response.statusCode == 200) {
        final json = jsonDecode(utf8.decode(response.bodyBytes)) as Map<String, dynamic>;
        final recitersArr = json['reciters'] as List<dynamic>? ?? const [];
        if (recitersArr.isNotEmpty) {
          final firstRec = recitersArr.first as Map<String, dynamic>;
          final moshafArr = firstRec['moshaf'] as List<dynamic>? ?? const [];
          final parsed = <ReciterStyle>[];
          for (final m in moshafArr) {
            final map = m as Map<String, dynamic>;
            final srv = (map['server'] as String?) ?? '';
            if (srv.isEmpty) continue;
            final surahListRaw = (map['surah_list'] as String?) ?? '';
            final surahs = surahListRaw
                .split(',')
                .map((s) => int.tryParse(s.trim()))
                .whereType<int>()
                .where((n) => n >= 1 && n <= 114)
                .toList();
            parsed.add(ReciterStyle(
              id: (map['id'] as num?)?.toInt() ?? parsed.length + 1,
              name: (map['name'] as String?) ?? 'حفص عن عاصم - مرتل',
              server: srv,
              availableSurahs: surahs.isNotEmpty
                  ? surahs
                  : List<int>.generate(114, (i) => i + 1),
            ));
          }
          if (parsed.isNotEmpty) {
            _stylesCache[reciter.mp3QuranId] = parsed;
            return parsed;
          }
        }
      }
    } catch (_) {
      // Offline or API timeout: fall back cleanly to reciter's defaultServer
    }
    return [fallback];
  }
}
