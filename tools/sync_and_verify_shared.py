#!/usr/bin/env python3
"""
Synchronizes shared/data/ resources into app/src/main/assets/quran/ (and flutter-app/assets/quran/
when present) and verifies SHA-256 checksums against shared/data/data_manifest.json.
"""
import hashlib
import json
import os
import shutil
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHARED_DIR = os.path.join(ROOT, "shared", "data")
TARGETS = [
    os.path.join(ROOT, "app", "src", "main", "assets", "quran"),
]
FLUTTER_TARGET = os.path.join(ROOT, "flutter-app", "assets", "quran")
if os.path.isdir(os.path.join(ROOT, "flutter-app")):
    TARGETS.append(FLUTTER_TARGET)


def sha256_file(path: str) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def main():
    manifest_path = os.path.join(SHARED_DIR, "data_manifest.json")
    with open(manifest_path, "r", encoding="utf-8") as f:
        manifest = json.load(f)

    files = manifest["files"]
    for target in TARGETS:
        os.makedirs(target, exist_ok=True)
        for fname, meta in files.items():
            src = os.path.join(SHARED_DIR, fname)
            dst = os.path.join(target, fname)
            src_hash = sha256_file(src)
            if src_hash != meta["sha256"]:
                print(f"ERROR: Source SHA-256 mismatch for {fname}", file=sys.stderr)
                sys.exit(1)
            shutil.copy2(src, dst)
            dst_hash = sha256_file(dst)
            if dst_hash != meta["sha256"]:
                print(f"ERROR: Target SHA-256 mismatch for {dst}", file=sys.stderr)
                sys.exit(1)
        shutil.copy2(manifest_path, os.path.join(target, "data_manifest.json"))
        print(f"Verified & synchronized {len(files)} shared assets -> {target}")

    # Synchronize bundled typography & QCF V4 fonts to Flutter mirror when present
    flutter_root = os.path.join(ROOT, "flutter-app")
    if os.path.isdir(flutter_root):
        flutter_fonts = os.path.join(flutter_root, "assets", "fonts")
        flutter_qcf4 = os.path.join(flutter_fonts, "qcf4")
        os.makedirs(flutter_qcf4, exist_ok=True)
        android_res_font = os.path.join(ROOT, "app", "src", "main", "res", "font")
        for font_name in [
            "kfgqpc_uthmanic_hafs.ttf",
            "qcf_surah_names.ttf",
            "amiri.ttf",
            "cairo.ttf",
            "tajawal.ttf",
        ]:
            src_f = os.path.join(android_res_font, font_name)
            if os.path.isfile(src_f):
                shutil.copy2(src_f, os.path.join(flutter_fonts, font_name))
        android_qcf4 = os.path.join(ROOT, "app", "src", "main", "assets", "fonts", "qcf4")
        if os.path.isdir(android_qcf4):
            qcf_count = 0
            for fname in sorted(os.listdir(android_qcf4)):
                if fname.endswith(".ttf"):
                    shutil.copy2(os.path.join(android_qcf4, fname), os.path.join(flutter_qcf4, fname))
                    qcf_count += 1
            print(f"Synchronized 5 typography fonts + {qcf_count} QCF V4 fonts -> {flutter_fonts}")


if __name__ == "__main__":
    main()
