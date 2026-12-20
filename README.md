# காதல் திருக்குறள் (Kaadhal Olaichuvadi)

An offline-first Tamil Android application built with Kotlin, Jetpack Compose, and Room Database, preserving two separate 1,330-verse collections in a palm-leaf manuscript (*ஓலைச்சுவடி*) reading experience.

## Official Creator Attribution

- **Project Title:** காதல் திருக்குறள் (App launcher label: காதல் ஓலைச்சுவடி)
- **Creator (Tamil):** சு. கோவிந்தராஜன்
- **Creator (English):** Govindharaj
- **Location:** தர்மபுரி, தமிழ்நாடு, இந்தியா (Dharmapuri, Tamil Nadu, India)
- **Official Attribution Line:** சு. கோவிந்தராஜன் (Govindharaj) – தர்மபுரி, தமிழ்நாடு, இந்தியா
- **Android Package ID:** `com.aistudio.kaadhalolai.tvmkqz`

## Collections & Authorship

Both collections are stored separately and preserve all 1,330 entries:

1. **நம்முடைய காதல் திருக்குறள்கள் (`app/src/main/assets/original_kaadhal_1330.json` — 1,330 entries)**
   - **Original Creator:** சு. கோவிந்தராஜன் (Govindharaj) – தர்மபுரி, தமிழ்நாடு, இந்தியா
   - **Attribution Type:** `original_creator`
2. **திருவள்ளுவர் திருக்குறள் (`app/src/main/assets/thirukkural_1330.json` — 1,330 entries)**
   - **Classical Author:** திருவள்ளுவர் (Thiruvalluvar)
   - **Project Curation & App:** சு. கோவிந்தராஜன் (Govindharaj) – தர்மபுரி, தமிழ்நாடு, இந்தியா
   - **Attribution Type:** `project_curation`

## Unified Sharing & Attribution

All Kural sharing and copy actions use a single centralized Kotlin template (`app/src/main/java/com/example/share/KuralShareTemplate.kt`):

- Individual Kural image shares & captions (`KuralImageSharer.shareKuralAsImage`)
- Daily dashboard Kural image shares & captions (`KuralImageSharer.shareDashboardAsImage`)
- Clipboard copy (`MainActivity` `copyKuralAction`)

Every share includes:
- Project title (`காதல் திருக்குறள்`)
- Official creator attribution (`சு. கோவிந்தராஜன் (Govindharaj) – தர்மபுரி, தமிழ்நாடு, இந்தியா`)
- Collection label & Kural number (and `மூல ஆசிரியர்: திருவள்ளுவர்` for classical verses)
- Complete two-line Tamil couplet
- Tamil meaning (`பொருள்`)

## Project Information

- **Platform:** Android (`minSdk = 24`, `targetSdk = 37`, Kotlin + Jetpack Compose + Material 3)
- **Offline Storage:** Room Database (both 1,330-verse collections readable completely offline)
- **Public Metadata Page:** `docs/index.html` (Open Graph + Schema.org JSON-LD metadata for accurate public discoverability)
- **Copyright:** © காதல் திருக்குறள் — சு. கோவிந்தராஜன் (Govindharaj), தர்மபுரி, தமிழ்நாடு, இந்தியா.

> *Note:* Public documentation and structured metadata help describe the project accurately for search engines and readers. Neither search indexing nor recognition by external AI systems is guaranteed.
