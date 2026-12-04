# Sources, Licenses & Tajweed Validation Report

## 1. Data & Font Sources

| Asset | Source | License / Notes |
|---|---|---|
| Fixed 604-Page Word-by-Word Layout (`mushaf_layout_604.json`) | Quranic Universal Library (QUL) Layout ID 19 — Madinah 15-line QCF V4 (`verses.quran.foundation` / Quran.com API v4) | 604 pages, 77,429 words, 6,236 ayah-end medallions; verified line-by-line against printed Madinah Mushaf (Page 3 = 15 lines, Page 50 = 15 lines). |
| Primary Mushaf Glyph Fonts (`p1.ttf`..`p604.ttf`) | Official QCF V4 Tajweed COLRv0/CPAL Fonts (`verses.quran.foundation/fonts/quran/hafs/v4/colrv1/ttf`, QUL Resource 240) | 14 checkpoint pages (`1..5, 50, 100..500, 602..604`) pre-bundled in `assets/fonts/qcf4/` + on-demand permanent cache & 604-page offline pack downloader. Open Quranic distribution; verify commercial redistribution terms before Play Store launch. |
| Official Offline Quran Font (`kfgqpc_uthmanic_hafs.ttf`) | King Fahd Glorious Quran Printing Complex (KFGQPC) `UthmanicHafs1Ver18.ttf` | Pre-bundled in `res/font/` for 100% offline fixed 15-line rendering, verse previews, and PNG cards — zero silent system font fallback. |
| Calligraphic Surah Headers & Basmalah | `qcf_surah_names.ttf` (QCF Surah Names ligature font) + `ic_bismillah_calligraphy.xml` (Quran.com official Basmalah SVG) | Pre-bundled locally in `res/font/` and `res/drawable/`. |
| Quran Uthmani Hafs + Tajweed Spans (`quran_data.json`) | Al-Quran Cloud (`quran-tajweed`, Tanzil Uthmani + Dar Al-Ma'rifah Tajweed markup) | Open Quranic data; scholarly human review required before commercial store publication. |
| UI Arabic Typography | Google Fonts (`Amiri`, `Cairo`, `Tajawal`) bundled locally in `res/font/` | SIL Open Font License (OFL) 1.1 |
| Audio Recitations | EveryAyah.com public reciter archives (Al-Husary, Al-Husary Muallim, Al-Minshawi, Alafasy, Abdul Basit) | Open Islamic audio distribution; confirm reciter/publisher rights for commercial release. |

## 2. Critical Fix — Rendering Engine Architecture (V2)

### Root Cause of Previous Mismatch
1. Previous build used `Amiri Quran` (`R.font.amiri_quran`) inside a Compose `Text(AnnotatedString)` with `verticalScroll` and `TextAlign.Justify` paragraph wrapping instead of fixed 15-line Madinah word-line positioning — causing Page 3 to reflow into >15 lines and clip bottom ayahs into scroll.
2. Previous page chrome used a thick 4-sided box frame, generic `﴿٦﴾` brackets, and a single-row header instead of full-bleed emerald-and-gold mosaic top/bottom friezes, 3-column Surah/Hizb-Quarter/Juz bar, illuminated floral Surah header, calligraphic Basmalah, and circular green/rose Ayah medallions.

### New Fixed-Layout Engine (`MushafPageRenderer` + `QcfFontManager`)
- **Zero Paragraph Reflow**: Every word is drawn directly onto its canonical QUL Layout ID 19 line (`1..15`) via Android `Canvas` in strict RTL right-to-left order with edge-to-edge justification and deterministic slot-based pixel sizing (immune to Android system font-scale changes).
- **Native CPAL v0 Multi-Palette Switching**: `QcfFontManager.patchCpalDefaultPalette()` swaps `colorRecordIndices[0]` in the font's OpenType `CPAL` table and updates the SFNT table checksum so Android Skia natively renders:
  - **Palette 2**: Traditional Paper Tajweed (`#000000` ink + `#56A977` emerald green & `#D52B5E` rose-pink medallions — matching the reference Madinah Mushaf).
  - **Palette 1**: Night Dark Tajweed (`#FFFFFF` ink + accessible dark-mode Tajweed colors).
  - **Palettes 5 / 4**: Classic Monochrome (Tajweed OFF) for Paper / Night modes.
- **Verified Offline KFGQPC Mode**: For any uncached page when offline, renders the exact same 15-line fixed word layout using bundled `kfgqpc_uthmanic_hafs.ttf` with character-exact `SpannableString`/`StaticLayout` Tajweed coloring (preserving Arabic cursive shaping) and drawn circular green/rose Ayah medallions.

## 3. Automated Verification Summary

- **Surahs**: 114 (ordered 1..114; Basmalah strictly excluded from Surah 9 At-Tawbah and integrated as Ayah 1 of Surah 1 Al-Fatihah)
- **Ayahs**: 6,236 (zero missing, zero duplicate, zero leaked `[`/`]` tags)
- **Fixed Madinah Mushaf Layout (QUL ID 19)**: 604 pages, **77,429 words**, **6,236 ayah-end medallions**, **0 pages exceeding 15 lines**
  - Page 1 = 8 lines (`surah_name` + 7 `ayah` lines)
  - Page 2 = 8 lines (`surah_name` + `basmallah` + 6 `ayah` lines)
  - Page 3 = **15 fixed lines** (all `ayah`, zero overflow)
  - Page 50 = **15 fixed lines** (`L1: surah_name [3]`, `L2: basmallah`, `L3..15: ayahs 3:1–3:9`)
- **Juz / Hizb**: 30 Juz, 60 Hizb (240 quarters)
- **Tajweed Spans**: 59,878 verified UTF-16 spans across 18 rules, **0 out-of-bounds spans**
- **CPAL Binary Patching**: Verified on real `p50.ttf` across Palettes 1, 2, and 5 (exact byte length preserved, CPAL default index switched, SFNT checksum updated).

## 4. Known Upstream Anomaly & Human Review Items

1. **Surah 32 (As-Sajdah), Ayah 3**: Upstream `quran-tajweed` omitted the `n[` tag prefix in `ٱفْتَرَ[ٮٰ]هُ`. Deterministically normalized during dataset build (`tools/build_quran_dataset.py`) to `n` (`madd_2` dagger alif) and verified clean.
2. **Madd Muttasil vs. Munfasil split (`om` / `of`)**: Upstream `o` tags (4–5 counts) were heuristically classified into connected (`om`) vs. separated (`of`) based on same-word vs. next-word Hamza position. Recommended for human Qari spot-checking.
3. **Waqf/Wasl Context Rules**: Rules `p` (المد العارض للسكون), `of` (المد الجائز المنفصل), `h` (همزة الوصل), and cross-word Idgham (`a`, `u`, `w`) are explicitly tagged in `tajweed_rules.json` with `WASL_DEPENDENT` / `WAQF_DEPENDENT` metadata and surfaced in the UI.
4. **Scholarly Human Verification**: Automated structural & glyph checks do NOT replace formal review by a qualified Qari / Islamic scholarly committee before public store publication.
