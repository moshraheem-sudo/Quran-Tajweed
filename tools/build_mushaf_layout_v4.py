#!/usr/bin/env python3
"""
Builds the authentic 604-page Fixed Madinah Mushaf Layout (QUL Layout ID 19 / QCF V4)
from Quran.com v4 API and downloads official KFGQPC & QCF V4 COLR/CPAL fonts.

Outputs:
- shared/data/mushaf_layout_604.json & app/src/main/assets/quran/mushaf_layout_604.json
  Every page 1..604 with exact line_number (1..15), line_type (surah_name, basmallah, ayah),
  alignment (center / justify), and word-level glyph codes (code_v2), word_id, position,
  surah, ayah, is_end, and uthmani word text.
- app/src/main/res/font/kfgqpc_uthmanic_hafs.ttf (KFGQPC Uthmanic Hafs v18)
- app/src/main/res/font/qcf_surah_names.ttf (Official calligraphic surah names)
- shared/fonts/qcf4/p{N}.ttf & app/src/main/assets/fonts/qcf4/p{N}.ttf (pre-bundled QCF V4 COLR/CPAL fonts)
"""
import concurrent.futures
import hashlib
import json
import os
import shutil
import sys
import time
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHARED_DATA = os.path.join(ROOT, "shared", "data")
ASSETS_DATA = os.path.join(ROOT, "app", "src", "main", "assets", "quran")
SHARED_FONTS = os.path.join(ROOT, "shared", "fonts", "qcf4")
ASSETS_FONTS = os.path.join(ROOT, "app", "src", "main", "assets", "fonts", "qcf4")
RES_FONT = os.path.join(ROOT, "app", "src", "main", "res", "font")

PREBUNDLED_QCF_PAGES = [1, 2, 3, 4, 5, 50, 100, 200, 300, 400, 500, 602, 603, 604]

# Pages that use centered lines in the Madinah Mushaf (Opening spread + last short surahs)
CENTERED_PAGES = {1, 2}


def fetch_bytes(url: str, retries: int = 4) -> bytes:
    last_err = None
    for attempt in range(retries):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "TajweedQuranLayoutBuilder/2.0"})
            with urllib.request.urlopen(req, timeout=25) as r:
                return r.read()
        except Exception as e:
            last_err = e
            time.sleep(0.6 * (attempt + 1))
    raise RuntimeError(f"Failed to fetch {url}: {last_err}")


def fetch_page_layout(page_num: int):
    url = (
        f"https://api.quran.com/api/v4/verses/by_page/{page_num}"
        f"?words=true&word_fields=code_v2,text_uthmani,line_number,position&per_page=50"
    )
    data = json.loads(fetch_bytes(url).decode("utf-8"))
    verses = data["verses"]

    # Group words by line_number (1..15) preserving exact order
    words_by_line = {}
    surah_start_lines = {}  # surah_num -> first_word_line_number
    for v in verses:
        vk = v["verse_key"]
        s_str, a_str = vk.split(":")
        sn, an = int(s_str), int(a_str)
        first_ln = None
        for w in v["words"]:
            ln = int(w["line_number"])
            if first_ln is None:
                first_ln = ln
            is_end = w.get("char_type_name") == "end"
            words_by_line.setdefault(ln, []).append({
                "id": int(w["id"]),
                "pos": int(w["position"]),
                "s": sn,
                "a": an,
                "g": w["code_v2"],
                "t": w.get("text_uthmani", ""),
                "e": is_end,
            })
        if an == 1 and sn not in surah_start_lines and first_ln is not None:
            surah_start_lines[sn] = first_ln

    # Build canonical line objects (surah_name, basmallah, ayah) for this page
    lines_map = {}
    for sn, first_ln in surah_start_lines.items():
        has_basmalah = (sn != 1 and sn != 9)
        if has_basmalah:
            # Surah header occupies first_ln - 2, Basmalah occupies first_ln - 1
            if first_ln - 2 >= 1:
                lines_map[first_ln - 2] = {
                    "ln": first_ln - 2,
                    "type": "surah_name",
                    "align": "center",
                    "surah": sn,
                    "words": [],
                }
            if first_ln - 1 >= 1:
                lines_map[first_ln - 1] = {
                    "ln": first_ln - 1,
                    "type": "basmallah",
                    "align": "center",
                    "surah": sn,
                    "words": [],
                }
        else:
            # Surah 1 (Al-Fatihah) or Surah 9 (At-Tawbah): only Surah header at first_ln - 1
            if first_ln - 1 >= 1:
                lines_map[first_ln - 1] = {
                    "ln": first_ln - 1,
                    "type": "surah_name",
                    "align": "center",
                    "surah": sn,
                    "words": [],
                }

    # Handle rare case where a Surah starts at line 1 of the next page and its header is at line 15 of previous page
    # (will be stitched cleanly in second pass below!)

    for ln, wlist in words_by_line.items():
        align = "center" if (page_num in CENTERED_PAGES or (page_num >= 602 and len(wlist) <= 5)) else "justify"
        lines_map[ln] = {
            "ln": ln,
            "type": "ayah",
            "align": align,
            "surah": wlist[0]["s"],
            "words": wlist,
        }

    return page_num, {
        "p": page_num,
        "linesMap": lines_map,
        "surahStarts": surah_start_lines,
    }


def sha256_file(path: str) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def main():
    os.makedirs(SHARED_DATA, exist_ok=True)
    os.makedirs(ASSETS_DATA, exist_ok=True)
    os.makedirs(SHARED_FONTS, exist_ok=True)
    os.makedirs(ASSETS_FONTS, exist_ok=True)
    os.makedirs(RES_FONT, exist_ok=True)

    # 1. Download official KFGQPC Uthmanic Hafs + Surah Names calligraphy fonts
    print("Downloading official KFGQPC Uthmanic Hafs & Surah Names fonts...")
    kfgqpc_path = os.path.join(RES_FONT, "kfgqpc_uthmanic_hafs.ttf")
    with open(kfgqpc_path, "wb") as f:
        f.write(fetch_bytes("https://verses.quran.foundation/fonts/quran/hafs/uthmanic_hafs/UthmanicHafs1Ver18.ttf"))
    surah_font_path = os.path.join(RES_FONT, "qcf_surah_names.ttf")
    with open(surah_font_path, "wb") as f:
        f.write(fetch_bytes("https://raw.githubusercontent.com/quran/quran.com-frontend-next/master/public/fonts/quran/surah-names/v1/sura_names.ttf"))
    print(f"  kfgqpc_uthmanic_hafs.ttf: {os.path.getsize(kfgqpc_path)} bytes")
    print(f"  qcf_surah_names.ttf:      {os.path.getsize(surah_font_path)} bytes")

    # 2. Download pre-bundled QCF V4 Tajweed COLR/CPAL page fonts
    print(f"Downloading {len(PREBUNDLED_QCF_PAGES)} pre-bundled QCF V4 Tajweed COLR/CPAL page fonts...")
    def dl_qcf(p):
        data = fetch_bytes(f"https://verses.quran.foundation/fonts/quran/hafs/v4/colrv1/ttf/p{p}.ttf")
        for d in (SHARED_FONTS, ASSETS_FONTS):
            with open(os.path.join(d, f"p{p}.ttf"), "wb") as f:
                f.write(data)
        return p, len(data)

    with concurrent.futures.ThreadPoolExecutor(max_workers=8) as ex:
        for p, sz in ex.map(dl_qcf, PREBUNDLED_QCF_PAGES):
            print(f"  p{p}.ttf: {sz} bytes")

    # 3. Fetch ALL 604 pages of exact QUL Layout 19 / QCF V4 word-by-word line layout
    print("Fetching exact word-level 15-line layout for all 604 Madinah Mushaf pages...")
    t0 = time.time()
    raw_pages = {}
    with concurrent.futures.ThreadPoolExecutor(max_workers=16) as ex:
        futures = {ex.submit(fetch_page_layout, p): p for p in range(1, 605)}
        done = 0
        for fut in concurrent.futures.as_completed(futures):
            p, obj = fut.result()
            raw_pages[p] = obj
            done += 1
            if done % 100 == 0 or done == 604:
                print(f"  Fetched {done}/604 pages ({time.time() - t0:.1f}s)")

    # Second pass: stitch rare cross-page Surah header / Basmalah placements (e.g. if first_ln == 1 or 2)
    for p in range(2, 605):
        starts = raw_pages[p]["surahStarts"]
        prev_map = raw_pages[p - 1]["linesMap"]
        cur_map = raw_pages[p]["linesMap"]
        for sn, first_ln in starts.items():
            has_basmalah = (sn != 1 and sn != 9)
            if has_basmalah:
                if first_ln == 1:
                    # Surah header at line 14 of prev page, Basmalah at line 15 of prev page (or if line 14 occupied, line 15)
                    if 15 not in prev_map:
                        prev_map[15] = {"ln": 15, "type": "basmallah", "align": "center", "surah": sn, "words": []}
                    if 14 not in prev_map:
                        prev_map[14] = {"ln": 14, "type": "surah_name", "align": "center", "surah": sn, "words": []}
                elif first_ln == 2:
                    # Basmalah is on line 1 of current page; Surah header is on line 15 of previous page
                    if 15 not in prev_map:
                        prev_map[15] = {"ln": 15, "type": "surah_name", "align": "center", "surah": sn, "words": []}
            else:
                if first_ln == 1 and 15 not in prev_map:
                    prev_map[15] = {"ln": 15, "type": "surah_name", "align": "center", "surah": sn, "words": []}

    # Finalize ordered 604-page JSON structure
    pages_out = []
    total_words = 0
    total_end_markers = 0
    for p in range(1, 605):
        lmap = raw_pages[p]["linesMap"]
        ordered_lines = [lmap[k] for k in sorted(lmap.keys())]
        for line in ordered_lines:
            for w in line["words"]:
                if w["e"]:
                    total_end_markers += 1
                else:
                    total_words += 1
        pages_out.append({
            "p": p,
            "lines": ordered_lines,
        })

    assert len(pages_out) == 604, f"Expected 604 pages, got {len(pages_out)}"
    assert total_end_markers == 6236, f"Expected 6236 ayah end glyphs, got {total_end_markers}"

    # Verify Page 3 has exactly 15 lines and Page 50 has exactly 15 lines (1 surah + 1 basmalah + 13 ayah)
    p3_lines = len(pages_out[2]["lines"])
    p50_lines = len(pages_out[49]["lines"])
    print(f"Verified! Pages=604, Words={total_words}, AyahEndGlyphs={total_end_markers}, Page3Lines={p3_lines}, Page50Lines={p50_lines}")
    assert p3_lines == 15, f"Page 3 must have 15 lines, got {p3_lines}"
    assert p50_lines == 15, f"Page 50 must have 15 lines, got {p50_lines}"

    out_shared = os.path.join(SHARED_DATA, "mushaf_layout_604.json")
    out_assets = os.path.join(ASSETS_DATA, "mushaf_layout_604.json")
    with open(out_shared, "w", encoding="utf-8") as f:
        json.dump(pages_out, f, ensure_ascii=False, separators=(",", ":"))
    shutil.copy2(out_shared, out_assets)

    # Update data_manifest.json with SHA-256 of mushaf_layout_604.json
    manifest_shared = os.path.join(SHARED_DATA, "data_manifest.json")
    with open(manifest_shared, "r", encoding="utf-8") as f:
        manifest = json.load(f)
    manifest["files"]["mushaf_layout_604.json"] = {
        "sha256": sha256_file(out_shared),
        "bytes": os.path.getsize(out_shared),
    }
    manifest["mushafLayoutV4"] = {
        "source": "Quran.com API v4 / QUL Layout 19 (QCF V4 Tajweed COLRv0/CPAL)",
        "pages": 604,
        "totalWords": total_words,
        "totalAyahEndGlyphs": total_end_markers,
        "prebundledQcfPages": PREBUNDLED_QCF_PAGES,
        "page3Lines": p3_lines,
        "page50Lines": p50_lines,
    }
    for target_dir in (SHARED_DATA, ASSETS_DATA):
        with open(os.path.join(target_dir, "data_manifest.json"), "w", encoding="utf-8") as f:
            json.dump(manifest, f, ensure_ascii=False, indent=2)

    print(f"mushaf_layout_604.json: {os.path.getsize(out_shared)} bytes, sha256={sha256_file(out_shared)[:16]}...")


if __name__ == "__main__":
    main()
