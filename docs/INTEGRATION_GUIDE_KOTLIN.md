# Integration Guide — Kotlin Native (Future Reuse in Noor Al-Itrah)

> **Status**: Standalone verification phase. Do **NOT** modify Noor Al-Itrah until explicitly approved after human scholarly review.

## 1. Reusable Core Package / AAR Boundary

Extract `com.example.qurancore` into a standalone Android Library module (`:quran-core`):
- `qurancore/model/QuranModels.kt`
- `qurancore/engine/TajweedEngine.kt`
- `qurancore/engine/ArabicNormalizer.kt`
- `qurancore/data/QuranRepository.kt`
- `qurancore/export/AyahImageRenderer.kt`

Copy verified assets from `shared/data/` into `quran-core/src/main/assets/quran/` and verify SHA-256 against `shared/data/data_manifest.json`.

## 2. Host App Dependencies Required

- Jetpack Compose (`ui`, `material3`)
- Kotlin Coroutines (`kotlinx-coroutines-android`)
- Bundled Quran font (`res/font/amiri_quran.ttf`)
- Optional for Audio: `androidx.media3:media3-exoplayer`, `androidx.media3:media3-session`, `okhttp`

## 3. Integrating Safely Without Affecting Existing Databases

1. Keep `QuranRepository` read-only from bundled assets — zero migrations needed on Noor Al-Itrah's existing Room/SQLite DB.
2. Store Mushaf reading settings in a namespaced DataStore (`tajweed_quran_reading_prefs`) so existing user preferences remain isolated.
3. Gate the new Mushaf reader behind a feature flag in the host app for safe instant rollback if any regression occurs.
4. Run `QuranIntegrityRobolectricTest` in CI on every release to guarantee 114 surahs, 6,236 ayahs, 604 pages, and 0 out-of-bounds Tajweed ranges.
