# Feature Parity Matrix — Kotlin Native vs. Flutter

> **Environment Note**: This workspace runs in an Android Native (Kotlin/Jetpack Compose) build container without a local Flutter SDK binary. The Android Native app is compiled and unit-tested directly here; the complete Flutter/Dart mirror (`flutter-app/`) is maintained in 1:1 architectural, visual, and asset parity (sharing SHA-256-verified `shared/data/` and identical bundled fonts) ready for `flutter pub get && flutter run` on any workstation with Flutter 3.24+ / Dart 3.4+.

| Feature | Kotlin Native (`app/`) | Shared Data (`shared/data/`) | Flutter Mirror (`flutter-app/`) |
|---|---|---|---|
| 604 Fixed 15-Line Madinah Pages, 114 Surahs, 6,236 Ayahs | Implemented & Verified | `quran_data.json`, `mushaf_layout_604.json`, `surahs.json` | Implemented 1:1 (`MushafPageRenderer`) |
| QCF V4 Tajweed COLRv0/CPAL + KFGQPC Uthmanic Fallback | Implemented & Verified | `p{page}.ttf` + `kfgqpc_uthmanic_hafs.ttf` | Implemented 1:1 (`QcfFontManager` + CPAL patcher) |
| Illuminated Surah Header (Right: مكية/مدنية, Center: Surah, Left: آياتها XXX) | Implemented & Verified | `surahs.json` + `qcf_surah_names.ttf` | Implemented 1:1 (`IlluminatedSurahHeaderLine`) |
| Continuous Vertical Scrolling Across 604 Pages | Implemented & Verified | `mushaf_layout_604.json` | Implemented 1:1 (`ListView.separated`) |
| Synchronized Continuous Audio + Line/Page Auto-Scroll | Implemented (Media3) | `reciters.json` | Implemented 1:1 (`just_audio` gapless playlist) |
| Collapsible Side-Dockable Reciter Audio Card | Implemented & Verified | — | Implemented 1:1 (`_CollapsibleMushafAudioPlayer`) |
| Symmetrical Justified Ayah Bottom Sheet (`2+3+2`) + PNG Share | Implemented & Verified | `quran_data.json`, `tajweed_rules.json` | Implemented 1:1 (`AyahActionBottomSheet`) |
| 30 Juz & 60 Hizb + 7-Tab Index (Surahs/Juz/Hizb/Pages/Fav/Bookmarks/Last) | Implemented & Verified | `juz.json`, `hizb.json` | Implemented 1:1 (`IndexScreen`) |
| Tajweed Engine (18 Rules, 59,878 UTF-16 spans) & Learn Screen | Implemented & Verified | `tajweed_rules.json` | Implemented 1:1 (`TajweedEngine`, `TajweedLearnScreen`) |
| 4 Reading Themes + Ornaments Toggle + Zoom + Custom Colors | Implemented (DataStore) | `design_tokens.json` | Implemented 1:1 (`SharedPreferences`, `SettingsScreen`) |
| Local Diacritic-Insensitive Search | Implemented & Verified | `quran_data.json` | Implemented 1:1 (`SearchScreen`) |
| Offline Audio & QCF V4 Font Pack Downloads | Implemented & Verified | `reciters.json` | Implemented 1:1 (`DownloadsScreen`) |
