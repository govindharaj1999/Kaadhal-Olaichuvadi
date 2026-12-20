# Downloads — காதல் திருக்குறள் (Kaadhal Olaichuvadi)

## Official Creator Attribution

- **Project Title:** காதல் திருக்குறள்
- **Creator (Tamil):** சு. கோவிந்தராஜன்
- **Creator (English):** Govindharaj
- **Location:** தர்மபுரி, தமிழ்நாடு, இந்தியா (Dharmapuri, Tamil Nadu, India)
- **Official Attribution Line:** சு. கோவிந்தராஜன் (Govindharaj) – தர்மபுரி, தமிழ்நாடு, இந்தியா
- **Classical Collection Author:** திருவள்ளுவர் (for `thirukkural_1330.json` — project curation by சு. கோவிந்தராஜன் / Govindharaj)
- **Copyright:** © காதல் திருக்குறள் — சு. கோவிந்தராஜன் (Govindharaj), தர்மபுரி, தமிழ்நாடு, இந்தியா.

## Verified Final Deliverables

| Artifact | Workspace Path | Exact Bytes | KB (Decimal) | MB (Decimal) | MiB (Binary) | SHA-256 |
| --- | --- | ---: | ---: | ---: | ---: | --- |
| **Latest Debug APK** | `Kaadhal-Thirukkural-Latest.apk` | `35,972,369` | `35,972.37 KB` | `35.97 MB` | `34.31 MiB` | `735060316f4ba7dae5489371bdff36c0240fb1152676d95b74c7c53daf8c216d` |
| **Complete Project ZIP** | `Kaadhal-Thirukkural-Complete-Project.zip` | `38,007,754` | `38,007.75 KB` | `38.01 MB` | `36.25 MiB` | `e533bfaab9aa6b83c0bb47aaea6bcaeb318338f8272e41dbdc3438f2f1b59c92` |

> **4-Way Byte-for-Byte APK Match Verified:** `app/build/outputs/apk/debug/app-debug.apk`, `.build-outputs/app-debug.apk`, `Kaadhal-Thirukkural-Latest.apk`, and `prebuilt-apk/Kaadhal-Thirukkural-Latest.apk` (inside `Kaadhal-Thirukkural-Complete-Project.zip`) are all identical (`35,972,369 bytes`, SHA-256 `735060316f4ba7dae5489371bdff36c0240fb1152676d95b74c7c53daf8c216d`).
>
> **Note on `DOWNLOADS.md`:** Excluded from `Kaadhal-Thirukkural-Complete-Project.zip` so it records the ZIP's exact final SHA-256 checksum without a circular reference.

## Build & Verification Summary

- **Build Timestamp (UTC):** `2026-12-20 20:40:33 UTC`
- **Build Variant:** `debug` only (signed with `debugConfig`; no release APK built)
- **Package ID (`applicationId`):** `com.aistudio.kaadhalolai.tvmkqz`
- **Version:** `versionName = 1.0` (`versionCode = 1`), `minSdk = 24`, `targetSdk = 37`
- **Firebase Project ID:** `gen-lang-client-0552737714` (Spark plan unchanged; no billing enabled)
- **Room Database Schema:** Unchanged (`version = 3`)
- **Unit & Robolectric Tests (`:app:testDebugUnitTest`):** **`32 / 32` passed** (`0` failures, `0` errors, `0` skipped)
- **Verified in Compiled APK (`classes*.dex` & `assets/`):**
  - `KuralShareTemplate` present; unified attribution header used across individual Kural shares, dashboard shares, and clipboard copies
  - Primary model: `gemini-3.8-flash` (`LOW`) — **Present**
  - Fallback model: `gemini-3.5-flash-lite` (`MINIMAL`) — **Present**
  - Legacy model: `gemini-4-carbon` — **Absent**
  - APK Signature Block v2 magic present; `12` DEX files; `testzip() = None`
  - `assets/original_kaadhal_1330.json`: `1,330 / 1,330` entries attributed (`original_creator`)
  - `assets/thirukkural_1330.json`: `1,330 / 1,330` entries attributed (`project_curation`, `originalAuthor: "திருவள்ளுவர்"` preserved)
- **Verified in Complete Project ZIP (`Kaadhal-Thirukkural-Complete-Project.zip`):**
  - `104` entries, `testzip() = None`, `0` forbidden files
  - Includes updated `.gitignore` (excluding `debug.keystore` and `debug.keystore.base64`), `README.md`, `docs/index.html` (Schema.org JSON-LD), `docs/sitemap.xml`, `docs/robots.txt`, `docs/.nojekyll`, `.github/workflows/deploy-pages.yml` (SnakeYAML 2.4 validated), complete updated Android source, both `1,330`-verse JSON datasets, Firebase config/rules, Gradle scripts, and `prebuilt-apk/Kaadhal-Thirukkural-Latest.apk`
  - Excludes `.git/`, `.gradle/`, `.aistudio/`, `.kotlin/`, `.build-outputs/`, `app/build/`, `build/`, `backups/`, `public/`, `scripts/`, `debug.keystore`, `debug.keystore.base64`, `.env`, `local.properties`, `*-debug.log`, `DOWNLOADS.md`, stale root `*.apk`/`*.zip`

## Download & Installation Notes

- Google AI Studio does not provide a direct external download URL API for workspace-root APK/ZIP binaries, and its external **Export → Download as .zip** bundler omits large 35–38 MB APK/ZIP files.
- **How to obtain the APK:** Use **Google AI Studio → Settings → Generate APK/AAB** (and compare SHA-256 against `735060316f4ba7dae5489371bdff36c0240fb1152676d95b74c7c53daf8c216d`), download `Kaadhal-Thirukkural-Latest.apk` or `Kaadhal-Thirukkural-Complete-Project.zip` from the Code Editor File Explorer (if your browser supports binary downloads), or build locally from the exported source tree using `./gradlew :app:assembleDebug`.
- **Install on Android (Android 7.0+):** Open `Kaadhal-Thirukkural-Latest.apk` from **Files** / **Downloads**, enable **Install unknown apps** if prompted, and tap **Install** or **Update**.
