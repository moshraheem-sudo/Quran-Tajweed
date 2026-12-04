import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:http/http.dart' as http;
import 'package:shared_preferences/shared_preferences.dart';

class AppReleaseInfo {
  const AppReleaseInfo({
    required this.appName,
    required this.tagName,
    required this.releaseName,
    required this.releaseNotes,
    required this.downloadUrl,
    required this.htmlUrl,
    required this.publishedAt,
    required this.assetSizeBytes,
    required this.isNewerAvailable,
  });

  final String appName;
  final String tagName;
  final String releaseName;
  final String releaseNotes;
  final String downloadUrl;
  final String htmlUrl;
  final String publishedAt;
  final int assetSizeBytes;
  final bool isNewerAvailable;
}

/// Checks for application updates directly from the official GitHub repository:
/// https://github.com/moshraheem-sudo/Sawt-Al-Quran-
class AppUpdateManager {
  AppUpdateManager._();

  static const String appName = 'صوت القرآن';
  static const String currentVersion = 'v3.60.0';
  static const String repoUrl =
      'https://github.com/moshraheem-sudo/Sawt-Al-Quran-';
  static const String releasesApiUrl =
      'https://api.github.com/repos/moshraheem-sudo/Sawt-Al-Quran-/releases/latest';
  static const String releasesPageUrl =
      'https://github.com/moshraheem-sudo/Sawt-Al-Quran-/releases/latest';

  static const String _postponedKey = 'sawt_alquran_postponed_release_tag';

  static Future<bool> isVersionPostponed(String tagName) async {
    final prefs = await SharedPreferences.getInstance();
    final saved = prefs.getString(_postponedKey) ?? '';
    return saved.isNotEmpty && saved == tagName;
  }

  static Future<void> postponeVersion(String tagName) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_postponedKey, tagName);
  }

  static Future<AppReleaseInfo> checkForUpdate() async {
    final resp = await http.get(
      Uri.parse(releasesApiUrl),
      headers: const {
        'User-Agent': 'SawtAlQuran/3.60.0',
        'Accept': 'application/vnd.github.v3+json',
      },
    ).timeout(const Duration(seconds: 15));

    if (resp.statusCode < 200 || resp.statusCode >= 300) {
      throw Exception('تعذر الوصول إلى خادم التحديثات (HTTP ${resp.statusCode})');
    }

    final json = jsonDecode(resp.body) as Map<String, dynamic>;
    final tagName = (json['tag_name'] as String? ?? currentVersion).trim();
    final rawName = (json['name'] as String? ?? '').trim();
    final releaseName =
        rawName.isNotEmpty ? rawName : 'إصدار صوت القرآن $tagName';
    final rawNotes = (json['body'] as String? ?? '').trim();
    final releaseNotes = rawNotes.isNotEmpty
        ? rawNotes
        : 'يتضمن هذا التحديث تحسينات في الأداء وإصلاحات عامة لتطبيق صوت القرآن.';
    final rawHtml = (json['html_url'] as String? ?? '').trim();
    final htmlUrl = rawHtml.isNotEmpty ? rawHtml : releasesPageUrl;
    final publishedAt =
        ((json['published_at'] as String?) ?? '').padRight(10).substring(0, 10).trim();

    String downloadUrl = '';
    int assetSizeBytes = 0;
    final assets = json['assets'] as List<dynamic>? ?? const [];
    for (final item in assets) {
      if (item is Map<String, dynamic>) {
        final assetUrl = (item['browser_download_url'] as String? ?? '').trim();
        if (assetUrl.toLowerCase().contains('.apk')) {
          downloadUrl = assetUrl;
          assetSizeBytes = (item['size'] as num?)?.toInt() ?? 0;
          break;
        }
      }
    }
    if (downloadUrl.isEmpty) {
      downloadUrl = htmlUrl;
    }

    return AppReleaseInfo(
      appName: appName,
      tagName: tagName,
      releaseName: releaseName,
      releaseNotes: releaseNotes,
      downloadUrl: downloadUrl,
      htmlUrl: htmlUrl,
      publishedAt: publishedAt,
      assetSizeBytes: assetSizeBytes,
      isNewerAvailable: isVersionNewer(tagName, currentVersion),
    );
  }

  static bool isVersionNewer(String newVer, String currVer) {
    final cleanNew = newVer.trim().replaceFirst(RegExp(r'^[vV]'), '');
    final cleanCurr = currVer.trim().replaceFirst(RegExp(r'^[vV]'), '');
    if (cleanNew.isEmpty || cleanNew == cleanCurr) return false;

    final newParts = _parseParts(cleanNew);
    final currParts = _parseParts(cleanCurr);
    if (newParts.isEmpty || currParts.isEmpty) return cleanNew != cleanCurr;

    final maxLen = newParts.length > currParts.length
        ? newParts.length
        : currParts.length;
    for (int i = 0; i < maxLen; i++) {
      final pNew = i < newParts.length ? newParts[i] : 0;
      final pCurr = i < currParts.length ? currParts[i] : 0;
      if (pNew > pCurr) return true;
      if (pNew < pCurr) return false;
    }
    return false;
  }

  static List<int> _parseParts(String version) {
    final result = <int>[];
    for (final part in version.split(RegExp(r'[.\-+]'))) {
      final match = RegExp(r'^\d+').firstMatch(part);
      if (match != null) {
        result.add(int.parse(match.group(0)!));
      }
    }
    return result;
  }

  static Future<void> copyAndNotifyUrl(BuildContext context, String url, String label) async {
    await Clipboard.setData(ClipboardData(text: url));
    if (!context.mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text('تم نسخ $label لفتحه في المتصفح')),
    );
  }
}
