#!/usr/bin/env python3
"""
Resumable, checkpointed batch translator and on-device cache importer for
Kaadhal Olaichuvadi's 21 non-Tamil Eighth Schedule Indian languages.

Zero third-party Python dependencies (uses Python stdlib urllib only).

Modes:
1. Gemini REST API batch generation (requires GEMINI_API_KEY env var):
   python3 scripts/generate_translations.py --languages hi,te --collections thiruvalluvar

2. Import & validate exported on-device Firebase AI Logic cache JSONs:
   python3 scripts/generate_translations.py --import-cache-dir path/to/exported_translations

Safety guarantees:
- Never modifies the two immutable original Tamil datasets.
- Never writes placeholder, filler, or copied-Tamil translations.
- Validates every entry using validate_translations.py rules (script, Tamil leakage,
  required fields, collectionId, sectionId, ID range).
- Marks all AI-generated records with needsReview=true and explicit provenance.
"""
import argparse
import json
import os
import sys
import time
import urllib.error
import urllib.request

SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
if SCRIPT_DIR not in sys.path:
    sys.path.insert(0, SCRIPT_DIR)

import validate_translations as vt

NON_TAMIL_LANGUAGES = [(code, name) for code, name in vt.LANGUAGES if code != "ta"]

SCRIPT_GUIDANCE = {
    "as": "Assamese (Bengali-Assamese Unicode script, U+0980-U+09FF).",
    "bn": "Bengali Unicode script (U+0980-U+09FF).",
    "brx": "Devanagari Unicode script for standard Bodo (U+0900-U+097F).",
    "doi": "Devanagari Unicode script for Dogri (U+0900-U+097F).",
    "en": "Standard English (Latin script), poetic and faithful to the Tamil original.",
    "gu": "Gujarati Unicode script (U+0A80-U+0AFF).",
    "hi": "Devanagari Unicode script for Hindi (U+0900-U+097F).",
    "kn": "Kannada Unicode script (U+0C80-U+0CFF).",
    "ks": "Perso-Arabic Kashmiri Unicode script (RTL, U+0600-U+06FF).",
    "kok": "Devanagari Unicode script for Konkani (U+0900-U+097F).",
    "mai": "Devanagari Unicode script for Maithili (U+0900-U+097F).",
    "ml": "Malayalam Unicode script (U+0D00-U+0D7F).",
    "mni": "Bengali or Meitei Mayek standard literary Unicode script for Manipuri.",
    "mr": "Devanagari Unicode script for Marathi (U+0900-U+097F).",
    "ne": "Devanagari Unicode script for Nepali (U+0900-U+097F).",
    "or": "Odia Unicode script (U+0B00-U+0B7F).",
    "pa": "Gurmukhi Unicode script for Punjabi (U+0A00-U+0A7F).",
    "sa": "Devanagari Unicode script for Sanskrit (U+0900-U+097F).",
    "sat": "Ol Chiki Unicode script for Santali (U+1C50-U+1C7F).",
    "sd": "Consistent Devanagari or Perso-Arabic Sindhi Unicode script.",
    "te": "Telugu Unicode script (U+0C00-U+0C7F).",
    "ur": "Perso-Arabic Urdu Unicode script (RTL, U+0600-U+06FF).",
}

CHECKPOINT_DIR = os.path.join("scripts", ".translation_checkpoints")
RETRYABLE_HTTP_CODES = {429, 500, 502, 503, 504}


def output_filename(col_id):
    return "original_kaadhal_1330.json" if col_id == "original_kaadhal" else "thirukkural_1330.json"


def atomic_write_json(path, payload):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    tmp_path = f"{path}.tmp"
    with open(tmp_path, "w", encoding="utf-8") as f:
        json.dump(payload, f, ensure_ascii=False, indent=2)
        f.flush()
        os.fsync(f.fileno())
    os.replace(tmp_path, path)


def load_existing_map(path):
    if not os.path.isfile(path):
        return {}
    try:
        with open(path, "r", encoding="utf-8") as f:
            raw = json.load(f)
        arr = raw if isinstance(raw, list) else raw.get("translations", [])
        result = {}
        for obj in arr:
            if isinstance(obj, dict):
                num = obj.get("kuralNumber", obj.get("id"))
                if isinstance(num, int):
                    result[num] = obj
        return result
    except (OSError, UnicodeDecodeError, json.JSONDecodeError):
        return {}


def build_prompt(lang_code, lang_name, col_id, batch):
    lines = [
        f"You are a scholarly literary translator specializing in classical and modern Tamil Thirukkural poetry.",
        f"Translate ALL {len(batch)} entries below into {lang_name} (code={lang_code}).",
        f"Script requirement: {SCRIPT_GUIDANCE[lang_code]}",
        f"Collection: {col_id}",
        "Rules:",
        "- Preserve exact integer kuralNumber for every entry.",
        "- Translate line1, line2, meaning, explanation, chapterName (and realLifeExample/lifeLesson if non-empty).",
        "- Never copy or leave Tamil script text untranslated.",
        "- Return ONLY valid JSON with top-level key 'translations' containing an array of objects.",
        "- Required keys per object: kuralNumber, chapterName, line1, line2, meaning, explanation, realLifeExample, lifeLesson.",
        "",
    ]
    for src in batch:
        num = src.get("kuralNumber") or src.get("id")
        lines.append("---")
        lines.append(f"kuralNumber: {num}")
        lines.append(f"chapterName: {src.get('chapterName', '')}")
        lines.append(f"line1: {src.get('line1', '')}")
        lines.append(f"line2: {src.get('line2', '')}")
        lines.append(f"meaning: {src.get('meaning', '')}")
        lines.append(f"explanation: {src.get('explanation', '')}")
        if str(src.get("realLifeExample", "")).strip():
            lines.append(f"realLifeExample: {src['realLifeExample']}")
        if str(src.get("lifeLesson", "")).strip():
            lines.append(f"lifeLesson: {src['lifeLesson']}")
    return "\n".join(lines)


def call_gemini_rest(api_key, model, prompt, timeout_sec=60, max_retries=3):
    url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={api_key}"
    body = {
        "contents": [{"parts": [{"text": prompt}]}],
        "generationConfig": {
            "responseMimeType": "application/json",
            "temperature": 0.2,
        },
    }
    data = json.dumps(body).encode("utf-8")
    for attempt in range(max_retries + 1):
        req = urllib.request.Request(
            url,
            data=data,
            headers={"Content-Type": "application/json"},
            method="POST",
        )
        try:
            with urllib.request.urlopen(req, timeout=timeout_sec) as resp:
                return json.loads(resp.read().decode("utf-8"))
        except urllib.error.HTTPError as e:
            if e.code in RETRYABLE_HTTP_CODES and attempt < max_retries:
                wait = min(30, 2 ** (attempt + 1))
                print(f"  HTTP {e.code}, retrying in {wait}s (attempt {attempt + 1}/{max_retries})...")
                time.sleep(wait)
                continue
            detail = e.read().decode("utf-8", errors="replace")[:300]
            raise RuntimeError(f"Gemini API HTTP {e.code}: {detail}") from e
        except urllib.error.URLError as e:
            if attempt < max_retries:
                wait = min(30, 2 ** (attempt + 1))
                print(f"  Network error ({e.reason}), retrying in {wait}s...")
                time.sleep(wait)
                continue
            raise RuntimeError(f"Network error: {e.reason}") from e


def extract_json_payload(api_response):
    candidates = api_response.get("candidates", [])
    if not candidates:
        raise ValueError("No candidates in Gemini API response.")
    parts = candidates[0].get("content", {}).get("parts", [])
    text = "".join(p.get("text", "") for p in parts).strip()
    if not text:
        raise ValueError("Empty text payload in Gemini API response.")
    return json.loads(text)


def normalize_and_validate_record(raw_obj, lang_code, col_id, src, expected_count, provenance):
    num = src.get("kuralNumber") or src.get("id")
    now_ms = int(time.time() * 1000)
    record = {
        "id": int(num),
        "kuralNumber": int(num),
        "sectionId": str(src.get("sectionId", "")).strip(),
        "collectionId": col_id,
        "languageCode": lang_code,
        "chapterName": str(raw_obj.get("chapterName", "")).strip(),
        "line1": str(raw_obj.get("line1", "")).strip(),
        "line2": str(raw_obj.get("line2", "")).strip(),
        "meaning": str(raw_obj.get("meaning", "")).strip(),
        "explanation": str(raw_obj.get("explanation", "")).strip(),
        "realLifeExample": str(raw_obj.get("realLifeExample", "")).strip()
        if str(src.get("realLifeExample", "")).strip()
        else "",
        "lifeLesson": str(raw_obj.get("lifeLesson", "")).strip()
        if str(src.get("lifeLesson", "")).strip()
        else "",
        "provenance": provenance,
        "needsReview": True,
        "updatedAtMillis": int(raw_obj.get("updatedAtMillis", 0) or now_ms),
    }
    issues = vt.validate_entry(record, lang_code, col_id, {int(num): src}, expected_count)
    return record, issues


def write_dataset_if_complete(lang_code, col_id, records_map, expected_count, provenance):
    ordered = [records_map[i] for i in sorted(records_map.keys())]
    payload = {
        "languageCode": lang_code,
        "collectionId": col_id,
        "schemaVersion": 1,
        "expectedCount": expected_count,
        "recordCount": len(ordered),
        "provenance": provenance,
        "needsReview": True,
        "translations": ordered,
    }
    out_path = os.path.join(vt.TRANSLATIONS_DIR, lang_code, output_filename(col_id))
    if len(ordered) == expected_count:
        atomic_write_json(out_path, payload)
        print(f"  WROTE COMPLETE DATASET: {out_path} ({len(ordered)}/{expected_count})")
    else:
        ckpt_path = os.path.join(CHECKPOINT_DIR, lang_code, output_filename(col_id))
        atomic_write_json(ckpt_path, payload)
        print(f"  CHECKPOINT SAVED: {ckpt_path} ({len(ordered)}/{expected_count})")


def import_cache_dir(cache_dir, selected_langs, selected_cols, sources):
    if not os.path.isdir(cache_dir):
        print(f"ERROR: Import directory not found: {cache_dir}", file=sys.stderr)
        return 1

    imported_total = 0
    rejected_total = 0
    for lang_code, lang_name in selected_langs:
        for col_id, _, expected in selected_cols:
            candidates = [
                os.path.join(cache_dir, lang_code, output_filename(col_id)),
                os.path.join(cache_dir, lang_code, f"{col_id}.json"),
            ]
            src_file = next((p for p in candidates if os.path.isfile(p)), None)
            if not src_file:
                continue
            incoming = load_existing_map(src_file)
            ckpt_path = os.path.join(CHECKPOINT_DIR, lang_code, output_filename(col_id))
            out_path = os.path.join(vt.TRANSLATIONS_DIR, lang_code, output_filename(col_id))
            merged = load_existing_map(out_path) or load_existing_map(ckpt_path)

            accepted = 0
            rejected = 0
            for num, raw_obj in incoming.items():
                src = sources[col_id].get(num)
                if not src:
                    rejected += 1
                    continue
                prov = str(raw_obj.get("provenance", "firebase_ai_import")).strip() or "firebase_ai_import"
                rec, issues = normalize_and_validate_record(raw_obj, lang_code, col_id, src, expected, prov)
                if issues:
                    rejected += 1
                    continue
                merged[num] = rec
                accepted += 1

            imported_total += accepted
            rejected_total += rejected
            print(f"{lang_code} ({lang_name}) / {col_id}: accepted={accepted}, rejected={rejected}, total={len(merged)}/{expected}")
            if merged:
                write_dataset_if_complete(lang_code, col_id, merged, expected, "firebase_ai_import")

    print(f"Import finished: accepted={imported_total}, rejected={rejected_total}")
    return 0


def main():
    parser = argparse.ArgumentParser(
        description="Generate or import validated 22-language Kural translation datasets."
    )
    parser.add_argument("--languages", help="Comma-separated non-Tamil language codes (default: all 21).")
    parser.add_argument("--collections", help="Comma-separated collection IDs (default: both).")
    parser.add_argument("--batch-size", type=int, default=5, help="Verses per API request (default: 5).")
    parser.add_argument("--max-retries", type=int, default=3, help="Retries on HTTP 429/503/504 (default: 3).")
    parser.add_argument("--model", default="gemini-2.5-flash", help="Gemini REST model ID.")
    parser.add_argument("--import-cache-dir", help="Import/validate exported on-device Firebase AI cache JSONs.")
    parser.add_argument("--dry-run", action="store_true", help="Show pending counts without calling any API.")
    args = parser.parse_args()

    lang_filter = set(x.strip() for x in args.languages.split(",") if x.strip()) if args.languages else None
    col_filter = set(x.strip() for x in args.collections.split(",") if x.strip()) if args.collections else None

    selected_langs = [(c, n) for c, n in NON_TAMIL_LANGUAGES if not lang_filter or c in lang_filter]
    selected_cols = [(cid, fn, exp) for cid, fn, exp in vt.COLLECTIONS if not col_filter or cid in col_filter]
    sources = {cid: vt.load_source(fn) for cid, fn, _ in selected_cols}

    if args.import_cache_dir:
        return import_cache_dir(args.import_cache_dir, selected_langs, selected_cols, sources)

    if args.dry_run:
        for lang_code, lang_name in selected_langs:
            for col_id, _, expected in selected_cols:
                out_path = os.path.join(vt.TRANSLATIONS_DIR, lang_code, output_filename(col_id))
                ckpt_path = os.path.join(CHECKPOINT_DIR, lang_code, output_filename(col_id))
                existing = load_existing_map(out_path) or load_existing_map(ckpt_path)
                print(f"{lang_code:4s} {lang_name:10s} | {col_id:16s} | existing={len(existing)}/{expected} pending={expected - len(existing)}")
        return 0

    api_key = os.environ.get("GEMINI_API_KEY", "").strip()
    if not api_key:
        print(
            "ERROR: GEMINI_API_KEY is not set in the environment.\n"
            "This script never fabricates placeholder or copied-Tamil translations.\n"
            "Options:\n"
            "  1. Export GEMINI_API_KEY and re-run:\n"
            "     GEMINI_API_KEY=... python3 scripts/generate_translations.py --languages hi --collections thiruvalluvar\n"
            "  2. Export on-device Firebase AI Logic cache JSONs from the app and import them:\n"
            "     python3 scripts/generate_translations.py --import-cache-dir path/to/translations",
            file=sys.stderr,
        )
        return 2

    batch_size = max(1, min(10, args.batch_size))
    provenance = f"gemini_api_batch:{args.model}"

    for lang_code, lang_name in selected_langs:
        for col_id, _, expected in selected_cols:
            try:
                out_path = os.path.join(vt.TRANSLATIONS_DIR, lang_code, output_filename(col_id))
                ckpt_path = os.path.join(CHECKPOINT_DIR, lang_code, output_filename(col_id))
                records = load_existing_map(out_path)
                records.update(load_existing_map(ckpt_path))

                pending_nums = [i for i in range(1, expected + 1) if i not in records]
                print(f"[{lang_code} {lang_name} | {col_id}] existing={len(records)}/{expected}, pending={len(pending_nums)}")
                if not pending_nums:
                    continue

                for start in range(0, len(pending_nums), batch_size):
                    chunk_nums = pending_nums[start : start + batch_size]
                    batch = [sources[col_id][n] for n in chunk_nums if n in sources[col_id]]
                    prompt = build_prompt(lang_code, lang_name, col_id, batch)
                    resp = call_gemini_rest(api_key, args.model, prompt, max_retries=args.max_retries)
                    payload = extract_json_payload(resp)
                    items = payload.get("translations", []) if isinstance(payload, dict) else []
                    by_num = {}
                    for item in items:
                        if isinstance(item, dict) and isinstance(item.get("kuralNumber"), int):
                            by_num[item["kuralNumber"]] = item

                    saved_in_batch = 0
                    rejected_in_batch = 0
                    for src in batch:
                        num = int(src.get("kuralNumber") or src.get("id"))
                        raw_obj = by_num.get(num)
                        if not raw_obj:
                            rejected_in_batch += 1
                            continue
                        rec, issues = normalize_and_validate_record(raw_obj, lang_code, col_id, src, expected, provenance)
                        if issues:
                            rejected_in_batch += 1
                            print(f"    REJECTED kural {num}: {','.join(issues)}")
                            continue
                        records[num] = rec
                        saved_in_batch += 1

                    write_dataset_if_complete(lang_code, col_id, records, expected, provenance)
                    print(f"  Batch {start + 1}-{start + len(batch)}: saved={saved_in_batch}, rejected={rejected_in_batch}")
            except Exception as exc:
                print(f"ERROR in [{lang_code} | {col_id}]: {exc} (continuing to next target)", file=sys.stderr)
                continue

    return 0


if __name__ == "__main__":
    sys.exit(main())
