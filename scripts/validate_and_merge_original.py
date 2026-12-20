#!/usr/bin/env python3
import glob
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BATCH_DIR = os.path.join(ROOT, "scripts", "kaadhal_batches")
CLASSICAL_PATH = os.path.join(ROOT, "app", "src", "main", "assets", "thirukkural_1330.json")
OUTPUT_PATH = os.path.join(ROOT, "app", "src", "main", "assets", "original_kaadhal_1330.json")

ASCII_ALPHA = re.compile(r"[A-Za-z]")
TAMIL_CHAR = re.compile(r"[\u0B80-\u0BFF]")

EXPECTED_SECTIONS = [
    ("orig_kaadhal", "காதல்"),
    ("orig_kaadhal_tholvi", "காதல் தோல்வி"),
    ("orig_pirivu", "பிரிவு"),
    ("orig_yekkam", "ஏக்கம்"),
    ("orig_ninaivugal", "நினைவுகள்"),
    ("orig_unarvugal", "உணர்வுகள்"),
    ("orig_manavunarvu", "மன உணர்ச்சி"),
    ("orig_paasam", "பாசம்"),
    ("orig_uravugal", "உறவுகள்"),
    ("orig_vaazhkkai", "வாழ்க்கை"),
]


def normalize_tamil(text: str) -> str:
    return re.sub(r"\s+", " ", text.strip())


def main() -> int:
    classical = json.load(open(CLASSICAL_PATH, "r", encoding="utf-8"))
    classical_couplets = {
        (normalize_tamil(r["line1"]), normalize_tamil(r["line2"]))
        for r in classical
    }
    classical_lines = {normalize_tamil(r["line1"]) for r in classical} | {
        normalize_tamil(r["line2"]) for r in classical
    }

    batch_files = sorted(glob.glob(os.path.join(BATCH_DIR, "batch_*.json")))
    if not batch_files:
        print("No batch files found.")
        return 1

    merged = []
    seen_couplets = set()
    seen_line1 = set()
    seen_meanings = set()
    section_counts = {}
    errors = []

    kural_number = 0
    for bf in batch_files:
        rows = json.load(open(bf, "r", encoding="utf-8"))
        for idx, row in enumerate(rows):
            if not isinstance(row, list) or len(row) != 8:
                errors.append(f"{os.path.basename(bf)}[{idx}]: expected 8 fields")
                continue
            section_id, chapter_name, line1, line2, meaning, explanation, example, lesson = [
                normalize_tamil(str(x)) for x in row
            ]
            kural_number += 1

            for fname, val in [
                ("chapterName", chapter_name),
                ("line1", line1),
                ("line2", line2),
                ("meaning", meaning),
                ("explanation", explanation),
                ("realLifeExample", example),
                ("lifeLesson", lesson),
            ]:
                if not val or not TAMIL_CHAR.search(val):
                    errors.append(f"#{kural_number} ({bf}): empty/non-Tamil {fname}")
                if ASCII_ALPHA.search(val):
                    errors.append(f"#{kural_number} ({bf}): ASCII letters in {fname}: {val}")

            if (line1, line2) in classical_couplets or line1 in classical_lines or line2 in classical_lines:
                errors.append(f"#{kural_number} ({bf}): overlaps classical Thirukkural!")

            if (line1, line2) in seen_couplets:
                errors.append(f"#{kural_number} ({bf}): duplicate couplet: {line1} / {line2}")
            if line1 in seen_line1:
                errors.append(f"#{kural_number} ({bf}): duplicate line1: {line1}")
            if meaning in seen_meanings:
                errors.append(f"#{kural_number} ({bf}): duplicate meaning: {meaning}")

            seen_couplets.add((line1, line2))
            seen_line1.add(line1)
            seen_meanings.add(meaning)
            section_counts[section_id] = section_counts.get(section_id, 0) + 1

            chapter_number = ((kural_number - 1) // 10) + 1
            merged.append(
                {
                    "id": kural_number,
                    "kuralNumber": kural_number,
                    "collectionId": "original_kaadhal",
                    "sectionId": section_id,
                    "paalName": "நம்முடைய காதல் திருக்குறள்கள்",
                    "chapterNumber": chapter_number,
                    "chapterName": chapter_name,
                    "line1": line1,
                    "line2": line2,
                    "meaning": meaning,
                    "explanation": explanation,
                    "realLifeExample": example,
                    "lifeLesson": lesson,
                }
            )

    if errors:
        print(f"VALIDATION FAILED with {len(errors)} error(s):")
        for e in errors[:20]:
            print("  -", e)
        return 1

    print(f"Validated {len(merged)} unique original couplets across {len(batch_files)} batch file(s).")
    print("Section counts:", section_counts)

    if "--write-assets" in sys.argv:
        if len(merged) != 1330:
            print(f"Refusing --write-assets because count is {len(merged)} != 1330")
            return 1
        for sec_id, _ in EXPECTED_SECTIONS:
            if section_counts.get(sec_id, 0) != 133:
                print(f"Expected 133 for {sec_id}, got {section_counts.get(sec_id, 0)}")
                return 1
        with open(OUTPUT_PATH, "w", encoding="utf-8") as f:
            json.dump(merged, f, ensure_ascii=False, indent=2)
        print(f"Successfully wrote {len(merged)} couplets to {OUTPUT_PATH}")

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
