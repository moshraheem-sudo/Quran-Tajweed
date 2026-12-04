import 'dart:io';
import 'dart:typed_data';
import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';
import 'package:http/http.dart' as http;
import 'package:path_provider/path_provider.dart';

enum QcfPaletteVariant {
  paperTajweed(2),
  lightTajweed(0),
  darkTajweed(1),
  paperClassic(5),
  darkClassic(4);

  const QcfPaletteVariant(this.cpalIndex);
  final int cpalIndex;
}

class QcfFontPackProgress {
  const QcfFontPackProgress({
    required this.downloadedCount,
    required this.totalCount,
    required this.inProgress,
    this.error,
  });

  final int downloadedCount;
  final int totalCount;
  final bool inProgress;
  final String? error;
}

class QcfFontManager extends ChangeNotifier {
  static const String qcfV4BaseUrl =
      'https://verses.quran.foundation/fonts/quran/hafs/v4/colrv1/ttf';

  static const Set<int> _bundledAssetPages = {
    1, 2, 3, 4, 5, 50, 100, 200, 300, 400, 500, 602, 603, 604,
  };

  final Map<String, String> _loadedFamilies = {};
  final Set<String> _loadingKeys = {};
  QcfFontPackProgress? _packProgress;
  int _cachedPageCount = _bundledAssetPages.length;

  QcfFontPackProgress? get packProgress => _packProgress;
  int get cachedPageCount => _cachedPageCount;

  String? getLoadedFontFamily(int page, QcfPaletteVariant palette) {
    return _loadedFamilies[_cacheKey(page, palette)];
  }

  Future<String?> loadQcfFontFamily(
    int page,
    QcfPaletteVariant palette, {
    bool allowNetworkDownload = true,
  }) async {
    final key = _cacheKey(page, palette);
    if (_loadedFamilies.containsKey(key)) return _loadedFamilies[key];
    if (_loadingKeys.contains(key)) return null;
    _loadingKeys.add(key);

    try {
      final rawBytes = await _readLocalRawFontBytes(page) ??
          (allowNetworkDownload ? await _downloadRawFontBytes(page) : null);
      if (rawBytes == null) return null;

      final finalBytes = palette.cpalIndex == 0
          ? rawBytes
          : patchCpalDefaultPalette(rawBytes, palette.cpalIndex);

      final familyName = 'QcfV4_$key';
      final loader = FontLoader(familyName)
        ..addFont(Future.value(ByteData.sublistView(finalBytes)));
      await loader.load();

      _loadedFamilies[key] = familyName;
      notifyListeners();
      return familyName;
    } catch (_) {
      return null;
    } finally {
      _loadingKeys.remove(key);
    }
  }

  Future<void> preloadAdjacentPages(int page, QcfPaletteVariant palette) async {
    for (final delta in const [-1, 1]) {
      final target = page + delta;
      if (target >= 1 && target <= 604) {
        await loadQcfFontFamily(target, palette, allowNetworkDownload: true);
      }
    }
  }

  Future<void> refreshLocalCount() async {
    final dir = await _rawFontDir();
    final diskPages = <int>{};
    if (await dir.exists()) {
      await for (final entity in dir.list()) {
        if (entity is File) {
          final name = entity.uri.pathSegments.last;
          if (name.startsWith('p') && name.endsWith('.ttf')) {
            final numStr = name.substring(1, name.length - 4);
            final p = int.tryParse(numStr);
            if (p != null && await entity.length() > 10000) {
              diskPages.add(p);
            }
          }
        }
      }
    }
    _cachedPageCount = {..._bundledAssetPages, ...diskPages}.length;
    notifyListeners();
  }

  bool _cancelRequested = false;

  void cancelQcfFontDownload() {
    _cancelRequested = true;
    _packProgress = null;
    notifyListeners();
  }

  Future<void> downloadAllQcfFonts() async {
    _cancelRequested = false;
    await refreshLocalCount();
    int done = _cachedPageCount;
    _packProgress = QcfFontPackProgress(
      downloadedCount: done,
      totalCount: 604,
      inProgress: true,
    );
    notifyListeners();

    for (int page = 1; page <= 604; page++) {
      if (_cancelRequested) {
        _packProgress = null;
        notifyListeners();
        return;
      }
      final local = await _readLocalRawFontBytes(page);
      if (local == null) {
        final downloaded = await _downloadRawFontBytes(page);
        if (_cancelRequested) {
          _packProgress = null;
          notifyListeners();
          return;
        }
        if (downloaded == null) {
          _packProgress = QcfFontPackProgress(
            downloadedCount: done,
            totalCount: 604,
            inProgress: false,
            error: 'انقطع الاتصال أثناء تحميل خطوط الصفحات ($done / 604).',
          );
          notifyListeners();
          return;
        }
        done++;
        _cachedPageCount = done;
        _packProgress = QcfFontPackProgress(
          downloadedCount: done,
          totalCount: 604,
          inProgress: true,
        );
        notifyListeners();
      }
    }

    _packProgress = const QcfFontPackProgress(
      downloadedCount: 604,
      totalCount: 604,
      inProgress: false,
    );
    notifyListeners();
  }

  Future<Directory> _rawFontDir() async {
    final base = await getApplicationDocumentsDirectory();
    final dir = Directory('${base.path}/fonts/qcf4_raw');
    if (!await dir.exists()) await dir.create(recursive: true);
    return dir;
  }

  Future<Uint8List?> _readLocalRawFontBytes(int page) async {
    if (_bundledAssetPages.contains(page)) {
      try {
        final data = await rootBundle.load('assets/fonts/qcf4/p$page.ttf');
        return data.buffer.asUint8List(data.offsetInBytes, data.lengthInBytes);
      } catch (_) {}
    }
    final dir = await _rawFontDir();
    final file = File('${dir.path}/p$page.ttf');
    if (await file.exists() && await file.length() > 10000) {
      return file.readAsBytes();
    }
    return null;
  }

  Future<Uint8List?> _downloadRawFontBytes(int page) async {
    try {
      final resp = await http
          .get(Uri.parse('$qcfV4BaseUrl/p$page.ttf'))
          .timeout(const Duration(seconds: 25));
      if (resp.statusCode != 200 || resp.bodyBytes.length < 10000) return null;
      final dir = await _rawFontDir();
      final out = File('${dir.path}/p$page.ttf');
      await out.writeAsBytes(resp.bodyBytes, flush: true);
      return resp.bodyBytes;
    } catch (_) {
      return null;
    }
  }

  String _cacheKey(int page, QcfPaletteVariant palette) =>
      'p${page}_pal${palette.cpalIndex}';

  /// Spec-compliant OpenType CPAL v0 default palette switcher (identical to Kotlin QcfFontManager).
  static Uint8List patchCpalDefaultPalette(
    Uint8List fontBytes,
    int targetPaletteIndex,
  ) {
    if (targetPaletteIndex <= 0 || fontBytes.length < 64) return fontBytes;
    final copy = Uint8List.fromList(fontBytes);
    final bd = ByteData.sublistView(copy);
    final numTables = bd.getUint16(4, Endian.big);

    int cpalDirEntryPos = -1;
    int cpalOffset = 0;
    int cpalLength = 0;

    for (int i = 0; i < numTables; i++) {
      final entryOff = 12 + i * 16;
      if (entryOff + 16 > copy.length) break;
      if (copy[entryOff] == 0x43 && // 'C'
          copy[entryOff + 1] == 0x50 && // 'P'
          copy[entryOff + 2] == 0x41 && // 'A'
          copy[entryOff + 3] == 0x4C) {
        // 'L'
        cpalDirEntryPos = entryOff;
        cpalOffset = bd.getUint32(entryOff + 8, Endian.big);
        cpalLength = bd.getUint32(entryOff + 12, Endian.big);
        break;
      }
    }

    if (cpalDirEntryPos < 0 || cpalOffset + 12 > copy.length) return copy;
    final numPalettes = bd.getUint16(cpalOffset + 4, Endian.big);
    if (targetPaletteIndex >= numPalettes) return copy;

    final idx0Pos = cpalOffset + 12;
    final idxTargetPos = cpalOffset + 12 + targetPaletteIndex * 2;
    if (idxTargetPos + 2 > copy.length) return copy;

    final firstIdx0 = bd.getUint16(idx0Pos, Endian.big);
    final firstIdxTarget = bd.getUint16(idxTargetPos, Endian.big);
    bd.setUint16(idx0Pos, firstIdxTarget, Endian.big);
    bd.setUint16(idxTargetPos, firstIdx0, Endian.big);

    int sum = 0;
    final nLongs = (cpalLength + 3) ~/ 4;
    for (int k = 0; k < nLongs; k++) {
      final p = cpalOffset + k * 4;
      final b0 = p < copy.length ? copy[p] : 0;
      final b1 = p + 1 < copy.length ? copy[p + 1] : 0;
      final b2 = p + 2 < copy.length ? copy[p + 2] : 0;
      final b3 = p + 3 < copy.length ? copy[p + 3] : 0;
      final word = ((b0 << 24) | (b1 << 16) | (b2 << 8) | b3) & 0xFFFFFFFF;
      sum = (sum + word) & 0xFFFFFFFF;
    }
    bd.setUint32(cpalDirEntryPos + 4, sum, Endian.big);
    return copy;
  }
}
