#!/usr/bin/env python3
"""
Strict dataset validator for all 22 Eighth Schedule Indian language Kural translations.

Verifies against the two immutable original Tamil source datasets:
- Exact 1,330 unique Kural IDs per language/collection (1..1330)
- No missing IDs or duplicate IDs
- Non-blank line1, line2, and meaning
- Exact collectionId, languageCode, and sectionId match (when present)
- No copied Tamil source text
- Valid UTF-8 and target language Unicode script range compliance
- Zero Tamil script leakage (U+0B80..U+0BFF) in non-Tamil translations
- Provenance and needsReview review-status statistics
"""
import argparse
import json
import os
import sys
from collections import Counter

LANGUAGES = [
    ("as", "Assamese"), ("bn", "Bengali"), ("brx", "Bodo"), ("doi", "Dogri"),
    ("en", "English"), ("gu", "Gujarati"), ("hi", "Hindi"), ("kn", "Kannada"),
    ("ks", "Kashmiri"), ("kok", "Konkani"), ("mai", "Maithili"), ("ml", "Malayalam"),
    ("mni", "Manipuri"), ("mr", "Marathi"), ("ne", "Nepali"), ("or", "Odia"),
    ("pa", "Punjabi"), ("sa", "Sanskrit"), ("sat", "Santali"), ("sd", "Sindhi"),
    ("ta", "Tamil"), ("te", "Telugu"), ("ur", "Urdu"),
]

# Allowed primary Unicode script code-point ranges per non-Tamil language.
# Manipuri accepts Bengali-Assamese or Meitei Mayek; Sindhi accepts Devanagari or Perso-Arabic.
SCRIPT_RANGES = {
    "as":  [(0x0980, 0x09FF)],                      # Bengali-Assamese
    "bn":  [(0x0980, 0x09FF)],                      # Bengali
    "brx": [(0x0900, 0x097F)],                      # Devanagari
    "doi": [(0x0900, 0x097F)],                      # Devanagari
    "en":  [(0x0041, 0x005A), (0x0061, 0x007A)],    # Latin
    "gu":  [(0x0A80, 0x0AFF)],                      # Gujarati
    "hi":  [(0x0900, 0x097F)],                      # Devanagari
    "kn":  [(0x0C80, 0x0CFF)],                      # Kannada
    "ks":  [(0x0600, 0x06FF), (0x0750, 0x077F), (0xFB50, 0xFDFF), (0xFE70, 0xFEFF)],  # Perso-Arabic
    "kok": [(0x0900, 0x097F)],                      # Devanagari
    "mai": [(0x0900, 0x097F)],                      # Devanagari
    "ml":  [(0x0D00, 0x0D7F)],                      # Malayalam
    "mni": [(0x0980, 0x09FF), (0xABC0, 0xABFF)],    # Bengali or Meitei Mayek
    "mr":  [(0x0900, 0x097F)],                      # Devanagari
    "ne":  [(0x0900, 0x097F)],                      # Devanagari
    "or":  [(0x0B00, 0x0B7F)],                      # Odia
    "pa":  [(0x0A00, 0x0A7F)],                      # Gurmukhi
    "sa":  [(0x0900, 0x097F)],                      # Devanagari
    "sat": [(0x1C50, 0x1C7F)],                      # Ol Chiki
    "sd":  [(0x0900, 0x097F), (0x0600, 0x06FF), (0x0750, 0x077F), (0xFB50, 0xFDFF), (0xFE70, 0xFEFF)],
    "te":  [(0x0C00, 0x0C7F)],                      # Telugu
    "ur":  [(0x0600, 0x06FF), (0x0750, 0x077F), (0xFB50, 0xFDFF), (0xFE70, 0xFEFF)],  # Perso-Arabic
}

TAMIL_RANGE = (0x0B80, 0x0BFF)

COLLECTIONS = [
    ("original_kaadhal", "original_kaadhal_1330.json", 1330),
    ("thiruvalluvar", "thirukkural_1330.json", 1330),
]

ASSETS_DIR = os.path.join("app", "src", "main", "assets")
TRANSLATIONS_DIR = os.path.join(ASSETS_DIR, "translations")


def has_tamil_script(text):
    return any(TAMIL_RANGE[0] <= ord(ch) <= TAMIL_RANGE[1] for ch in text)


def has_target_script(text, lang_code):
    ranges = SCRIPT_RANGES.get(lang_code)
    if not ranges:
        return True
    for ch in text:
        cp = ord(ch)
        if any(lo <= cp <= hi for lo, hi in ranges):
            return True
    return False


def check_entry_script(lang_code, line1, line2, meaning):
    """Returns (script_ok, has_tamil_leak)."""
    combined = f"{line1} {line2} {meaning}".strip()
    if lang_code == "ta":
        return (has_tamil_script(combined), False)
    tamil_leak = has_tamil_script(combined)
    script_ok = (
        has_target_script(line1, lang_code)
        and has_target_script(line2, lang_code)
        and has_target_script(meaning, lang_code)
    )
    return (script_ok, tamil_leak)


def load_source(filename):
    path = os.path.join(ASSETS_DIR, filename)
    with open(path, "r", encoding="utf-8") as f:
        data = json.load(f)
    items = data if isinstance(data, list) else data.get("kurals", data.get("items", []))
    by_num = {}
    for item in items:
        num = item.get("kuralNumber") or item.get("id")
        if num is not None:
            by_num[int(num)] = item
    return by_num


def validate_entry(obj, lang_code, col_id, source_by_num, expected_count):
    """Validates a single translation record. Returns list of issue codes."""
    issues = []
    num = obj.get("kuralNumber", obj.get("id"))
    if not isinstance(num, int) or isinstance(num, bool) or num < 1 or num > expected_count:
        return ["invalid_id"]

    l_code = str(obj.get("languageCode", lang_code)).strip()
    c_id = str(obj.get("collectionId", col_id)).strip()
    if l_code.lower() != lang_code.lower() or (c_id and c_id != col_id):
        issues.append("invalid_meta")

    src = source_by_num.get(num)
    if src:
        entry_section = str(obj.get("sectionId", "")).strip()
        src_section = str(src.get("sectionId", "")).strip()
        if entry_section and src_section and entry_section != src_section:
            issues.append("section_mismatch")

    line1 = str(obj.get("line1", "")).strip()
    line2 = str(obj.get("line2", "")).strip()
    meaning = str(obj.get("meaning", "")).strip()
    explanation = str(obj.get("explanation", "")).strip()
    chapter_name = str(obj.get("chapterName", "")).strip()
    if not line1 or not line2 or not meaning:
        issues.append("empty_required_field")
    if not explanation:
        issues.append("missing_explanation")
    if not chapter_name:
        issues.append("missing_chapter_name")

    if src and lang_code != "ta":
        src_l1 = str(src.get("line1", "")).strip()
        src_l2 = str(src.get("line2", "")).strip()
        src_m = str(src.get("meaning", "")).strip()
        if (
            (line1 and line1 == src_l1)
            or (line2 and line2 == src_l2)
            or (meaning and meaning == src_m)
        ):
            issues.append("copied_tamil")

    if line1 and line2 and meaning:
        script_ok, tamil_leak = check_entry_script(lang_code, line1, line2, meaning)
        if not script_ok:
            issues.append("wrong_script")
        if tamil_leak:
            issues.append("tamil_leak")

    return issues


def validate_file(lang_code, col_id, source_by_num, expected_count):
    preferred_name = (
        "original_kaadhal_1330.json" if col_id == "original_kaadhal" else "thirukkural_1330.json"
    )
    candidates = [
        os.path.join(TRANSLATIONS_DIR, lang_code, preferred_name),
        os.path.join(TRANSLATIONS_DIR, lang_code, f"{col_id}.json"),
    ]
    found_path = next((p for p in candidates if os.path.isfile(p)), None)
    if not found_path:
        return {
            "status": "NOT_BUNDLED",
            "path": None,
            "records": 0,
            "missing": expected_count,
            "duplicates": 0,
            "empty": 0,
            "copied_tamil": 0,
            "wrong_script": 0,
            "tamil_leak": 0,
            "invalid_meta": 0,
            "section_mismatch": 0,
            "needs_review": 0,
            "provenance": {},
        }

    try:
        with open(found_path, "r", encoding="utf-8") as f:
            raw = json.load(f)
    except (UnicodeDecodeError, json.JSONDecodeError):
        return {
            "status": "INVALID_UTF8_OR_JSON",
            "path": found_path,
            "records": 0,
            "missing": expected_count,
            "duplicates": 0,
            "empty": 0,
            "copied_tamil": 0,
            "wrong_script": 0,
            "tamil_leak": 0,
            "invalid_meta": 1,
            "section_mismatch": 0,
            "needs_review": 0,
            "provenance": {},
        }

    arr = raw if isinstance(raw, list) else raw.get("translations", [])
    ids = []
    issue_counts = Counter()
    needs_review_count = 0
    provenance_counts = Counter()

    for obj in arr:
        if not isinstance(obj, dict):
            issue_counts["invalid_meta"] += 1
            continue
        num = obj.get("kuralNumber", obj.get("id"))
        issues = validate_entry(obj, lang_code, col_id, source_by_num, expected_count)
        if "invalid_id" in issues:
            issue_counts["invalid_meta"] += 1
            continue
        ids.append(num)
        for issue in issues:
            issue_counts[issue] += 1
        if obj.get("needsReview", False):
            needs_review_count += 1
        prov = str(obj.get("provenance", "unknown")).strip() or "unknown"
        provenance_counts[prov] += 1

    counts = Counter(ids)
    duplicates = sum(1 for _, c in counts.items() if c > 1)
    unique_ids = set(ids)
    missing = expected_count - len([i for i in range(1, expected_count + 1) if i in unique_ids])

    ok = (
        len(unique_ids) == expected_count
        and missing == 0
        and duplicates == 0
        and issue_counts["empty_required_field"] == 0
        and issue_counts["missing_explanation"] == 0
        and issue_counts["missing_chapter_name"] == 0
        and issue_counts["copied_tamil"] == 0
        and issue_counts["wrong_script"] == 0
        and issue_counts["tamil_leak"] == 0
        and issue_counts["invalid_meta"] == 0
        and issue_counts["section_mismatch"] == 0
    )
    return {
        "status": "VALID_COMPLETE" if ok else "INCOMPLETE_OR_INVALID",
        "path": found_path,
        "records": len(unique_ids),
        "missing": missing,
        "duplicates": duplicates,
        "empty": issue_counts["empty_required_field"],
        "missing_explanation": issue_counts["missing_explanation"],
        "missing_chapter_name": issue_counts["missing_chapter_name"],
        "copied_tamil": issue_counts["copied_tamil"],
        "wrong_script": issue_counts["wrong_script"],
        "tamil_leak": issue_counts["tamil_leak"],
        "invalid_meta": issue_counts["invalid_meta"],
        "section_mismatch": issue_counts["section_mismatch"],
        "needs_review": needs_review_count,
        "provenance": dict(provenance_counts),
    }


def main():
    parser = argparse.ArgumentParser(description="Validate 22-language Kural translation datasets.")
    parser.add_argument(
        "--strict",
        action="store_true",
        help="Exit non-zero if any of the 44 datasets is missing or invalid.",
    )
    args = parser.parse_args()

    sources = {col_id: load_source(fname) for col_id, fname, _ in COLLECTIONS}
    print("=== Kaadhal Olaichuvadi 22-Language Bundled Translation Audit ===")

    total_expected_all = len(LANGUAGES) * sum(expected for _, _, expected in COLLECTIONS)
    total_expected_tamil = sum(expected for _, _, expected in COLLECTIONS)
    total_expected_non_tamil = total_expected_all - total_expected_tamil

    total_present_tamil = 0
    total_present_non_tamil = 0
    total_missing = 0
    total_needs_review = 0
    complete_datasets = 0
    total_datasets = len(LANGUAGES) * len(COLLECTIONS)
    invalid_datasets = 0

    for code, name in LANGUAGES:
        parts = []
        for col_id, _, expected in COLLECTIONS:
            if code == "ta":
                src_count = len(sources[col_id])
                total_present_tamil += src_count
                missing = max(0, expected - src_count)
                total_missing += missing
                if missing == 0:
                    complete_datasets += 1
                else:
                    invalid_datasets += 1
                parts.append(f"{col_id}={src_count}/{expected} (ORIGINAL_TAMIL)")
            else:
                res = validate_file(code, col_id, sources[col_id], expected)
                total_present_non_tamil += res["records"]
                total_missing += res["missing"]
                total_needs_review += res["needs_review"]
                if res["status"] == "VALID_COMPLETE":
                    complete_datasets += 1
                elif res["status"] != "NOT_BUNDLED":
                    invalid_datasets += 1
                parts.append(
                    f"{col_id}={res['records']}/{expected} [{res['status']}]"
                    f" dup={res['duplicates']} empty={res['empty']}"
                    f" copied_ta={res['copied_tamil']} bad_script={res['wrong_script']}"
                    f" ta_leak={res['tamil_leak']} sec_err={res['section_mismatch']}"
                    f" meta_err={res['invalid_meta']} review={res['needs_review']}"
                )
        print(f"{code:4s} {name:10s} | " + " | ".join(parts))

    print("-" * 72)
    print(f"Complete valid datasets : {complete_datasets}/{total_datasets}")
    print(f"Original Tamil records  : {total_present_tamil}/{total_expected_tamil}")
    print(f"Non-Tamil records       : {total_present_non_tamil}/{total_expected_non_tamil}")
    print(f"Total present records   : {total_present_tamil + total_present_non_tamil}/{total_expected_all}")
    print(f"Missing offline records : {total_missing}")
    print(f"Records flagged review  : {total_needs_review}")
    print(f"Invalid partial files   : {invalid_datasets}")

    if args.strict and (complete_datasets != total_datasets or total_missing > 0 or invalid_datasets > 0):
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
