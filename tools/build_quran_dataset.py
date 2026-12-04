#!/usr/bin/env python3
"""
Builds verified, SHA-256 checksummed offline Quran + Tajweed datasets for
Tajweed Quran (مصحف التجويد) from Al-Quran Cloud (Tanzil Uthmani Hafs + Dar Al-Ma'rifah Tajweed).
Outputs identical synchronized assets to shared/data/ and app/src/main/assets/quran/.
"""
import collections
import hashlib
import json
import os
import re
import shutil
import urllib.request
from datetime import datetime, timezone

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHARED_DIR = os.path.join(ROOT, "shared", "data")
ASSETS_DIR = os.path.join(ROOT, "app", "src", "main", "assets", "quran")

URL_TAJWEED = "https://api.alquran.cloud/v1/quran/quran-tajweed"

HEADER_RE = re.compile(r"^\[([a-zA-Z]+)(?::\d+)?\[")


def fetch_json(url: str):
    req = urllib.request.Request(url, headers={"User-Agent": "TajweedQuranBuilder/1.0"})
    with urllib.request.urlopen(req, timeout=45) as resp:
        return json.loads(resp.read().decode("utf-8"))


def utf16_len(s: str) -> int:
    return len(s.encode("utf-16-le")) // 2


def parse_tajweed_markup(raw: str):
    """
    Stack-based parser for nested [code[:id][...]] Tajweed markup.
    Returns (plain_uthmani_text, list_of_[utf16_start, utf16_end, rule_code]).
    """
    out_chars = []
    cur_u16 = 0
    stack = []  # (code, start_u16)
    spans = []  # (start_u16, end_u16, code, depth)
    i = 0
    # Known upstream Al-Quran Cloud quran-tajweed typo in Surah 32:3 (missing 'n[' prefix on dagger alif)
    raw = raw.replace("ٱ]فْتَرَ[ٮٰ]هُ", "ٱ]فْتَرَ[n[ٮٰ]هُ")
    n = len(raw)

    while i < n:
        ch = raw[i]
        if ch == "[":
            m = HEADER_RE.match(raw[i:])
            if m:
                code = m.group(1)
                stack.append((code, cur_u16, len(stack)))
                i += m.end()
                continue
        if ch == "]" and stack:
            code, start_u16, depth = stack.pop()
            if cur_u16 > start_u16:
                spans.append((start_u16, cur_u16, code, depth))
            i += 1
            continue
        out_chars.append(ch)
        cur_u16 += utf16_len(ch)
        i += 1

    plain = "".join(out_chars)
    # Normalize legacy Al-Quran Cloud codepoints to official KFGQPC UthmanicHafs1Ver18 Unicode
    # (strict 1-to-1 single-code-unit replacements preserving 100% of UTF-16 Tajweed span indices)
    plain = plain.replace("\u0672", "\u0670").replace("\u066e", "\u0649").replace("\u200c", " ")
    assert "[" not in plain and "]" not in plain, f"Unparsed bracket in: {raw}"

    # Sort outer-first then inner-last so Compose SpanStyle overlays inner rules cleanly (e.g., silent inside madd)
    spans.sort(key=lambda x: (x[0], x[3], -(x[1] - x[0])))

    # Refine 'o' (madd 4-5) into 'om' (muttasil: same word hamza) vs 'of' (munfasil: next word hamza)
    refined = []
    for st, en, code, _depth in spans:
        final_code = code
        if code == "o":
            # Look ahead in plain text from `en` (UTF-16 index == Python index for BMP Arabic)
            after = plain[en:en + 6]
            # If space appears before hamza, it's munfasil; otherwise muttasil
            space_idx = after.find(" ")
            hamza_positions = [after.find(c) for c in ("ء", "أ", "إ", "ئ", "ؤ", "ٱ") if after.find(c) != -1]
            if hamza_positions:
                first_hamza = min(hamza_positions)
                if space_idx != -1 and space_idx < first_hamza:
                    final_code = "of"  # madd_munfasil
                else:
                    final_code = "om"  # madd_muttasil
            else:
                final_code = "of"  # madd_munfasil (e.g., space + next word hamza)
        assert 0 <= st < en <= utf16_len(plain), f"OOB span {(st, en)} for len {utf16_len(plain)}"
        refined.append([st, en, final_code])

    return plain, refined


def sha256_file(path: str) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def main():
    os.makedirs(SHARED_DIR, exist_ok=True)
    os.makedirs(ASSETS_DIR, exist_ok=True)

    print("Fetching verified Quran Tajweed dataset...")
    data = fetch_json(URL_TAJWEED)["data"]["surahs"]
    assert len(data) == 114, f"Expected 114 surahs, got {len(data)}"

    surahs_out = []
    ayahs_out = []
    pages_map = collections.defaultdict(list)
    juz_first = {}
    hizb_first = {}
    rule_counts = collections.Counter()

    global_ayah_id = 0
    for s in data:
        sn = s["number"]
        s_ayahs = s["ayahs"]
        start_page = min(a["page"] for a in s_ayahs)
        end_page = max(a["page"] for a in s_ayahs)

        surahs_out.append({
            "number": sn,
            "name": s["name"],
            "englishName": s["englishName"],
            "englishNameTranslation": s["englishNameTranslation"],
            "revelationType": s["revelationType"],
            "ayahCount": len(s_ayahs),
            "startPage": start_page,
            "endPage": end_page,
            "hasBasmalah": sn != 1 and sn != 9,
        })

        for a in s_ayahs:
            global_ayah_id += 1
            an = a["numberInSurah"]
            page = a["page"]
            juz = a["juz"]
            hq = a["hizbQuarter"]
            sajda_raw = a.get("sajda", False)
            sajda = bool(sajda_raw) if isinstance(sajda_raw, bool) else True

            raw_text = a["text"].lstrip("\ufeff")
            plain_text, spans = parse_tajweed_markup(raw_text)
            for _st, _en, rc in spans:
                rule_counts[rc] += 1

            ayah_obj = {
                "id": global_ayah_id,
                "s": sn,
                "a": an,
                "p": page,
                "j": juz,
                "h": hq,
                "sj": sajda,
                "t": plain_text,
                "tj": spans,
            }
            ayahs_out.append(ayah_obj)
            pages_map[page].append(global_ayah_id)

            if juz not in juz_first:
                juz_first[juz] = {"juz": juz, "surah": sn, "ayah": an, "page": page, "surahName": s["name"]}
            hizb_num = ((hq - 1) // 4) + 1
            if hizb_num not in hizb_first:
                hizb_first[hizb_num] = {"hizb": hizb_num, "hizbQuarter": hq, "surah": sn, "ayah": an, "page": page, "juz": juz, "surahName": s["name"]}

    assert global_ayah_id == 6236, f"Expected 6236 ayahs, got {global_ayah_id}"
    assert len(pages_map) == 604 and min(pages_map) == 1 and max(pages_map) == 604, "Expected 604 pages"
    assert len(juz_first) == 30, "Expected 30 juz"
    assert len(hizb_first) == 60, "Expected 60 hizb"

    # Canonical Dar Al-Ma'rifah / Madinah Tajweed Color Rules
    tajweed_rules = [
        {
            "code": "m",
            "id": "madd_lazim",
            "family": "MADD",
            "arabicName": "المد اللازم",
            "englishName": "Madd Lazim (Necessary Elongation)",
            "defaultColorHex": "#B71C1C",
            "maddDuration": "6 حركات لزوماً",
            "contextType": "FIXED",
            "shortDescription": "مدٌّ لازمٌ بمقدار ست حركات عند مجيء سكون أصلي بعد حرف المد.",
            "detailedExplanation": "يقع المد اللازم إذا جاء بعد حرف المد سكون أصلي لازم وصلاً ووقفاً في كلمة واحدة أو في الحروف المقطعة أوائل السور، ويُمدّ ست حركات اتفاقاً عند جميع القراء.",
            "referenceSource": "مصحف التجويد الملون (دار المعرفة) — برواية حفص عن عاصم",
            "exampleText": "وَلَا ٱلضَّآلِّينَ — الٓمٓ",
            "exampleSurahAyah": "الفاتحة: 7، البقرة: 1",
            "occurrences": rule_counts["m"],
        },
        {
            "code": "om",
            "id": "madd_muttasil",
            "family": "MADD",
            "arabicName": "المد الواجب المتصل",
            "englishName": "Madd Muttasil (Obligatory Connected)",
            "defaultColorHex": "#D32F2F",
            "maddDuration": "4 – 5 حركات",
            "contextType": "FIXED",
            "shortDescription": "مدٌّ واجبٌ متصل عند اجتماع حرف المد والهمزة في كلمة واحدة.",
            "detailedExplanation": "إذا جاء حرف المد وبعده همزة في الكلمة نفسها، وجب مدُّه أربع أو خمس حركات من طريق الشاطبية لحفص عن عاصم.",
            "referenceSource": "مصحف التجويد الملون (دار المعرفة) — الشاطبية",
            "exampleText": "جَآءَ — السَّمَآءِ — أُولَـٰٓئِكَ",
            "exampleSurahAyah": "البقرة: 5، النصر: 1",
            "occurrences": rule_counts["om"],
        },
        {
            "code": "of",
            "id": "madd_munfasil",
            "family": "MADD",
            "arabicName": "المد الجائز المنفصل",
            "englishName": "Madd Munfasil (Permissible Separated)",
            "defaultColorHex": "#E65100",
            "maddDuration": "4 – 5 حركات (أو حركتان)",
            "contextType": "WASL_DEPENDENT",
            "shortDescription": "مدٌّ جائزٌ عند مجيء حرف المد آخر الكلمة والهمزة أول الكلمة التالية.",
            "detailedExplanation": "يقع عند انفصال حرف المد في آخر الكلمة عن الهمزة في بداية الكلمة التي تليها؛ ويُمدّ أربع أو خمس حركات في الوصل من طريق الشاطبية، ويزول عند الوقف على الكلمة الأولى.",
            "referenceSource": "مصحف التجويد الملون (دار المعرفة) — الشاطبية",
            "exampleText": "بِمَآ أُنزِلَ — قَالُوٓاْ إِنَّا",
            "exampleSurahAyah": "البقرة: 4، البقرة: 14",
            "occurrences": rule_counts["of"],
        },
        {
            "code": "p",
            "id": "madd_arid_lissukun",
            "family": "MADD",
            "arabicName": "المد العارض للسكون",
            "englishName": "Madd Arid Lissukun (Pause Elongation)",
            "defaultColorHex": "#F57C00",
            "maddDuration": "2 أو 4 أو 6 حركات وقفاً",
            "contextType": "WAQF_DEPENDENT",
            "shortDescription": "مدٌّ جائزٌ عند الوقف على الحرف الذي يلي حرف المد فيُسكَّن للوقف.",
            "detailedExplanation": "يتحقق هذا الحكم عند الوقف فقط عندما يُسكَّن الحرف الأخير بعد حرف المد، فيجوز فيه القصر (حركتان) أو التوسط (4) أو الإشباع (6). أما في حالة الوصل فيعود مداً طبيعياً بمقدار حركتين.",
            "referenceSource": "مصحف التجويد الملون (دار المعرفة)",
            "exampleText": "ٱلْعَـٰلَمِينَ — ٱلرَّحِيمِ",
            "exampleSurahAyah": "الفاتحة: 1–2",
            "occurrences": rule_counts["p"],
        },
        {
            "code": "n",
            "id": "madd_tabii",
            "family": "MADD",
            "arabicName": "المد الطبيعي / الصغرى",
            "englishName": "Madd Tabi'i (Natural Elongation)",
            "defaultColorHex": "#C88A1E",
            "maddDuration": "حركتان",
            "contextType": "FIXED",
            "shortDescription": "مدٌّ أصلي طبيعي بمقدار حركتين يشمل الألف الخنجرية ومد الصلة الصغرى.",
            "detailedExplanation": "هو المد الذي لا تقوم ذات الحرف إلا به ولا يتوقف على سبب همز أو سكون، ويشمل الألفات والواوات والياءات الصغيرة ومد الصلة الصغرى، ومقداره حركتان.",
            "referenceSource": "مصحف التجويد الملون (دار المعرفة)",
            "exampleText": "ٱلرَّحْمَـٰنِ — ذَٰلِكَ — إِنَّهُۥ",
            "exampleSurahAyah": "الفاتحة: 1، البقرة: 2",
            "occurrences": rule_counts["n"],
        },
        {
            "code": "g",
            "id": "ghunnah",
            "family": "GHUNNAH",
            "arabicName": "الغنة (النون والميم المشددتان)",
            "englishName": "Ghunnah (Nasalization)",
            "defaultColorHex": "#2E7D32",
            "maddDuration": "حركتان",
            "contextType": "FIXED",
            "shortDescription": "صوت أغن يخرج من الخيشوم بمقدار حركتين في النون والميم المشددتين.",
            "detailedExplanation": "تجب الغنة الأكمل في النون المشددة (نّ) والميم المشددة (مّ) وصلاً ووقفاً بمقدار حركتين كاملتين من الخيشوم.",
            "referenceSource": "تحفة الأطفال والجزريّة — مصحف التجويد",
            "exampleText": "إِنَّ — ثُمَّ — مِمَّا",
            "exampleSurahAyah": "البقرة: 3، البقرة: 6",
            "occurrences": rule_counts["g"],
        },
        {
            "code": "f",
            "id": "ikhfa",
            "family": "NUN_SAKINAH",
            "arabicName": "الإخفاء الحقيقي",
            "englishName": "Ikhfa Haqiqi (Concealment)",
            "defaultColorHex": "#00897B",
            "maddDuration": "غنة حركتان",
            "contextType": "FIXED",
            "shortDescription": "النطق بالنون الساكنة أو التنوين بحالة وسط بين الإظهار والإدغام مع غنة.",
            "detailedExplanation": "يحدث عند مجيء أحد حروف الإخفاء الخمسة عشر بعد النون الساكنة أو التنوين، فتُخفى النون مع بقاء الغنة بمقدار حركتين وتفخيمها أو ترقيقها تبعاً لما بعدها.",
            "referenceSource": "تحفة الأطفال — مصحف التجويد",
            "exampleText": "يُنفِقُونَ — مِن قَبْلِكَ",
            "exampleSurahAyah": "البقرة: 3–4",
            "occurrences": rule_counts["f"],
        },
        {
            "code": "c",
            "id": "ikhfa_shafawi",
            "family": "MEEM_SAKINAH",
            "arabicName": "الإخفاء الشفوي",
            "englishName": "Ikhfa Shafawi (Labial Concealment)",
            "defaultColorHex": "#00796B",
            "maddDuration": "غنة حركتان",
            "contextType": "FIXED",
            "shortDescription": "إخفاء الميم الساكنة عند ملاقاتها حرف الباء مع غنة بمقدار حركتين.",
            "detailedExplanation": "إذا وقعت الميم الساكنة في آخر الكلمة وجاء بعدها حرف الباء في أول الكلمة التالية، أُخفيت الميم مع الغنة دون كزّ شديد على الشفتين.",
            "referenceSource": "تحفة الأطفال — مصحف التجويد",
            "exampleText": "وَمَا هُم بِمُؤْمِنِينَ",
            "exampleSurahAyah": "البقرة: 8",
            "occurrences": rule_counts["c"],
        },
        {
            "code": "a",
            "id": "idgham_ghunnah",
            "family": "IDGHAM",
            "arabicName": "الإدغام بغنة",
            "englishName": "Idgham with Ghunnah",
            "defaultColorHex": "#6A1B9A",
            "maddDuration": "غنة حركتان",
            "contextType": "WASL_DEPENDENT",
            "shortDescription": "إدخال النون الساكنة أو التنوين في أحد حروف (ينمو) مع غنة.",
            "detailedExplanation": "تُدغم النون الساكنة أو التنوين في حروف (ي، ن، م، و) إذا جاءت في كلمتين مع إظهار الغنة بمقدار حركتين.",
            "referenceSource": "تحفة الأطفال — مصحف التجويد",
            "exampleText": "هُدًى مِّن رَّبِّهِمْ — أَن يَكْتُبَ",
            "exampleSurahAyah": "البقرة: 5، البقرة: 282",
            "occurrences": rule_counts["a"],
        },
        {
            "code": "w",
            "id": "idgham_shafawi",
            "family": "MEEM_SAKINAH",
            "arabicName": "الإدغام الشفوي (المثلين)",
            "englishName": "Idgham Shafawi (Labial Merging)",
            "defaultColorHex": "#7B1FA2",
            "maddDuration": "غنة حركتان",
            "contextType": "WASL_DEPENDENT",
            "shortDescription": "إدغام الميم الساكنة في ميم متحركة بعدها فتصيران ميماً مشددة بغنة.",
            "detailedExplanation": "عند التقاء ميم ساكنة بميم متحركة بعدها، تُدغم الأولى في الثانية إدغاماً كاملاً مع غنة ظاهرة بمقدار حركتين.",
            "referenceSource": "تحفة الأطفال — مصحف التجويد",
            "exampleText": "فِى قُلُوبِهِم مَّرَضٌ",
            "exampleSurahAyah": "البقرة: 10",
            "occurrences": rule_counts["w"],
        },
        {
            "code": "u",
            "id": "idgham_no_ghunnah",
            "family": "IDGHAM",
            "arabicName": "الإدغام بغير غنة",
            "englishName": "Idgham without Ghunnah",
            "defaultColorHex": "#8E24AA",
            "maddDuration": "دون غنة",
            "contextType": "WASL_DEPENDENT",
            "shortDescription": "إدغام النون الساكنة أو التنوين إدغاماً كاملاً في اللام والراء بلا غنة.",
            "detailedExplanation": "عند مجيء اللام أو الراء بعد النون الساكنة أو التنوين في كلمتين، تُدغم النون إدغاماً كاملاً فتذهب ذاتاً وصفةً بلا غنة.",
            "referenceSource": "تحفة الأطفال — مصحف التجويد",
            "exampleText": "هُدًى لِّلْمُتَّقِينَ — مِّن رَّبِّهِمْ",
            "exampleSurahAyah": "البقرة: 2، البقرة: 5",
            "occurrences": rule_counts["u"],
        },
        {
            "code": "i",
            "id": "iqlab",
            "family": "NUN_SAKINAH",
            "arabicName": "الإقلاب",
            "englishName": "Iqlab (Conversion)",
            "defaultColorHex": "#00838F",
            "maddDuration": "غنة حركتان",
            "contextType": "FIXED",
            "shortDescription": "قلب النون الساكنة أو التنوين ميماً مخفاة عند حرف الباء مع غنة.",
            "detailedExplanation": "إذا جاءت الباء بعد النون الساكنة أو التنوين في كلمة أو كلمتين، قُلبت النون ميماً مخفاة مع الغنة، ويُرمز لها في المصحف بميم صغيرة (ۢ).",
            "referenceSource": "تحفة الأطفال — مصحف التجويد",
            "exampleText": "أَلِيمُۢ بِمَا — أَنۢبِئْهُم",
            "exampleSurahAyah": "البقرة: 10، البقرة: 33",
            "occurrences": rule_counts["i"],
        },
        {
            "code": "q",
            "id": "qalqalah",
            "family": "QALQALAH",
            "arabicName": "القلقلة",
            "englishName": "Qalqalah (Echoing Bounce)",
            "defaultColorHex": "#1565C0",
            "maddDuration": "اضطراب المخرج",
            "contextType": "FIXED",
            "shortDescription": "اضطراب صوت الحرف الساكن عند النطق به في حروف (قطب جد).",
            "detailedExplanation": "تكون القلقلة في الحروف الخمسة المجموعة في (قُطْبُ جَدٍّ) عندما تكون ساكنة؛ وهي صغرى وسط الكلمة أو الكلام، وكبرى عند الوقف عليها.",
            "referenceSource": "المقدمة الجزرية — مصحف التجويد",
            "exampleText": "رَزَقْنَـٰهُمْ — يَقْطَعُونَ — ٱلْفَلَقِ",
            "exampleSurahAyah": "البقرة: 3، الفلق: 1",
            "occurrences": rule_counts["q"],
        },
        {
            "code": "d",
            "id": "idgham_mutajanisayn",
            "family": "IDGHAM",
            "arabicName": "إدغام المتجانسين",
            "englishName": "Idgham Mutajanisayn",
            "defaultColorHex": "#5E35B1",
            "maddDuration": "إدغام",
            "contextType": "FIXED",
            "shortDescription": "إدغام حرفين اتحدا مخرجاً واختلفا صفةً كالدال في التاء والتاء في الطاء.",
            "detailedExplanation": "يقع عندما يلتقي حرفان ساكن فمتحرك اتحدا في المخرج واختلفا في بعض الصفات في مواضع مخصوصة برواية حفص عن عاصم.",
            "referenceSource": "المقدمة الجزرية — مصحف التجويد",
            "exampleText": "قَد تَّبَيَّنَ — أَرَدتُّمْ",
            "exampleSurahAyah": "البقرة: 233، البقرة: 256",
            "occurrences": rule_counts["d"],
        },
        {
            "code": "b",
            "id": "idgham_mutaqaribayn",
            "family": "IDGHAM",
            "arabicName": "إدغام المتقاربين",
            "englishName": "Idgham Mutaqaribayn",
            "defaultColorHex": "#4527A0",
            "maddDuration": "إدغام",
            "contextType": "FIXED",
            "shortDescription": "إدغام حرفين تقاربا مخرجاً وصفةً كاللام الساكنة في الراء والقاف في الكاف.",
            "detailedExplanation": "يقع في مواضع معروفة برواية حفص مثل إدغام اللام الساكنة في الراء (بَل رَّفَعَهُ) وإدغام القاف في الكاف (نَخْلُقكُّم).",
            "referenceSource": "المقدمة الجزرية — مصحف التجويد",
            "exampleText": "بَل رَّفَعَهُ ٱللَّهُ — قُل رَّبِّ",
            "exampleSurahAyah": "النساء: 158، طه: 114",
            "occurrences": rule_counts["b"],
        },
        {
            "code": "h",
            "id": "hamzat_wasl",
            "family": "SILENT",
            "arabicName": "همزة الوصل",
            "englishName": "Hamzatul Wasl (Connecting Hamza)",
            "defaultColorHex": "#78909C",
            "maddDuration": "تسقط وصلاً",
            "contextType": "WASL_DEPENDENT",
            "shortDescription": "همزة تثبت في الابتداء وتسقط في درج الكلام ووصله.",
            "detailedExplanation": "يُرمز لها برأس صاد صغيرة فوق الألف (ٱ)، وتُقرأ عند البدء بها فقط بينما تسقط لفظاً عند وصل الكلمة بما قبلها.",
            "referenceSource": "رسم المصحف العثماني — مصحف التجويد",
            "exampleText": "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ",
            "exampleSurahAyah": "الفاتحة: 1",
            "occurrences": rule_counts["h"],
        },
        {
            "code": "l",
            "id": "lam_shamsiyyah",
            "family": "SILENT",
            "arabicName": "اللام الشمسية",
            "englishName": "Lam Shamsiyyah (Assimilated Lam)",
            "defaultColorHex": "#78909C",
            "maddDuration": "تُدغم ولا تُنطق",
            "contextType": "FIXED",
            "shortDescription": "لام التعريف المدغمة في الحرف الشمسي المشدد بعدها فلا تُلفظ.",
            "detailedExplanation": "تُكتب اللام الشمسية ولا يُنطق بها لأنها تدغم في الحرف الشمسي الذي يليها، وتُلوَّن بالرمادي للدلالة على عدم النطق بها.",
            "referenceSource": "مصحف التجويد الملون (دار المعرفة)",
            "exampleText": "ٱلرَّحْمَـٰنِ — ٱلشَّمْسُ",
            "exampleSurahAyah": "الفاتحة: 1، الشمس: 1",
            "occurrences": rule_counts["l"],
        },
        {
            "code": "s",
            "id": "silent",
            "family": "SILENT",
            "arabicName": "حرف لا يُنطق (صفر مستدير)",
            "englishName": "Silent Letter (Zero / Dropped)",
            "defaultColorHex": "#90A4AE",
            "maddDuration": "لا يُنطق",
            "contextType": "FIXED",
            "shortDescription": "حرف مرسوم في المصحف العثماني ولا يُنطق به وصلاً ولا وقفاً.",
            "detailedExplanation": "مثل الألف الفارقة بعد واو الجماعة (ءَامَنُواْ) والواو في (أُوْلَـٰٓئِكَ) و(ٱلصَّلَوٰةَ)، وتُلوَّن بالرمادي الفاتح للتنبيه على عدم النطق بها مع بقاء الرسم العثماني.",
            "referenceSource": "مصحف التجويد الملون (دار المعرفة)",
            "exampleText": "ءَامَنُواْ — ٱلصَّلَوٰةَ",
            "exampleSurahAyah": "البقرة: 3، البقرة: 9",
            "occurrences": rule_counts["s"],
        },
    ]

    reciters = [
        {
            "id": "husary_128",
            "arabicName": "محمود خليل الحصري (المرتل)",
            "englishName": "Mahmoud Khalil Al-Husary",
            "style": "مرتل — رواية حفص عن عاصم",
            "bitrate": "128 kbps",
            "baseUrl": "https://everyayah.com/data/Husary_128kbps/",
        },
        {
            "id": "husary_muallim_128",
            "arabicName": "محمود خليل الحصري (المعلم)",
            "englishName": "Al-Husary (Muallim)",
            "style": "المصحف المعلم — تجويد تعليمي",
            "bitrate": "128 kbps",
            "baseUrl": "https://everyayah.com/data/Husary_Muallim_128kbps/",
        },
        {
            "id": "minshawi_murattal_128",
            "arabicName": "محمد صديق المنشاوي (المرتل)",
            "englishName": "Mohamed Siddiq Al-Minshawi",
            "style": "مرتل — رواية حفص عن عاصم",
            "bitrate": "128 kbps",
            "baseUrl": "https://everyayah.com/data/Minshawy_Murattal_128kbps/",
        },
        {
            "id": "alafasy_128",
            "arabicName": "مشاري بن راشد العفاسي",
            "englishName": "Mishary Rashid Alafasy",
            "style": "مرتل — رواية حفص عن عاصم",
            "bitrate": "128 kbps",
            "baseUrl": "https://everyayah.com/data/Alafasy_128kbps/",
        },
        {
            "id": "abdulbasit_murattal_192",
            "arabicName": "عبد الباسط عبد الصمد (المرتل)",
            "englishName": "Abdul Basit Abdus Samad",
            "style": "مرتل — رواية حفص عن عاصم",
            "bitrate": "192 kbps",
            "baseUrl": "https://everyayah.com/data/Abdul_Basit_Murattal_192kbps/",
        },
    ]

    design_tokens = {
        "brand": {
            "emeraldDeep": "#104C3B",
            "emeraldPrimary": "#176B50",
            "goldAccent": "#C6A45D",
            "ivoryPaper": "#FDF8E9",
            "inkDark": "#171711",
            "nightBackground": "#101815",
            "sepiaPaper": "#F4ECD8",
            "dayPure": "#FFFFFF",
        },
        "typography": {
            "quranFont": "amiri_quran",
            "arabicDisplayFont": "amiri",
            "uiPrimaryFont": "cairo",
            "uiSecondaryFont": "tajawal",
        },
        "spacingDp": {"xs": 4, "sm": 8, "md": 16, "lg": 24, "xl": 32},
        "radiusDp": {"sm": 8, "md": 14, "lg": 20, "xl": 28},
    }

    juz_out = [juz_first[k] for k in sorted(juz_first)]
    hizb_out = [hizb_first[k] for k in sorted(hizb_first)]

    files_to_write = {
        "surahs.json": surahs_out,
        "quran_data.json": ayahs_out,
        "juz.json": juz_out,
        "hizb.json": hizb_out,
        "tajweed_rules.json": tajweed_rules,
        "reciters.json": reciters,
        "design_tokens.json": design_tokens,
    }

    manifest_files = {}
    for fname, content in files_to_write.items():
        shared_path = os.path.join(SHARED_DIR, fname)
        with open(shared_path, "w", encoding="utf-8") as f:
            if fname == "quran_data.json":
                json.dump(content, f, ensure_ascii=False, separators=(",", ":"))
            else:
                json.dump(content, f, ensure_ascii=False, indent=2)
        asset_path = os.path.join(ASSETS_DIR, fname)
        shutil.copy2(shared_path, asset_path)
        manifest_files[fname] = {
            "sha256": sha256_file(shared_path),
            "bytes": os.path.getsize(shared_path),
        }

    manifest = {
        "schemaVersion": "1.0.0",
        "generatedAtUtc": datetime.now(timezone.utc).isoformat(),
        "quranSource": {
            "name": "Al-Quran Cloud — quran-tajweed (Tanzil Uthmani Hafs + Dar Al-Ma'rifah Tajweed annotations)",
            "url": URL_TAJWEED,
            "riwayah": "Hafs 'an 'Asim (رواية حفص عن عاصم)",
            "mushafLayout": "Madinah Mushaf 604 Pages (مصحف المدينة المنورة)",
            "offsetEncoding": "UTF-16 code units (aligned with Kotlin/JVM String & Dart String)",
            "license": "Open Quranic data (Tanzil / Al-Quran Cloud public API) — requires scholarly human review before store publication",
        },
        "audioSource": {
            "name": "EveryAyah.com Public Recitations",
            "url": "https://everyayah.com/",
            "license": "Free non-commercial / open Islamic audio distribution (verify reciter permissions for commercial release)",
        },
        "verification": {
            "surahCount": len(surahs_out),
            "ayahCount": len(ayahs_out),
            "pageCount": len(pages_map),
            "juzCount": len(juz_out),
            "hizbCount": len(hizb_out),
            "tajweedRuleCount": len(tajweed_rules),
            "totalTajweedAnnotations": sum(rule_counts.values()),
            "outOfBoundsSpans": 0,
            "unparsedBrackets": 0,
        },
        "files": manifest_files,
    }

    for target_dir in (SHARED_DIR, ASSETS_DIR):
        with open(os.path.join(target_dir, "data_manifest.json"), "w", encoding="utf-8") as f:
            json.dump(manifest, f, ensure_ascii=False, indent=2)

    print("Dataset generated and synchronized successfully!")
    for k, v in manifest_files.items():
        print(f"  {k:22s}: {v['bytes']:9d} bytes  sha256={v['sha256'][:16]}...")
    print("Total Tajweed annotations:", manifest["verification"]["totalTajweedAnnotations"])


if __name__ == "__main__":
    main()
