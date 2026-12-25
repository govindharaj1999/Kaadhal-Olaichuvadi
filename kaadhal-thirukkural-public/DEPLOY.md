# Kaadhal Thirukkural — Complete Public Reader Deployment Guide

This folder (`kaadhal-thirukkural-public/`) is the **complete, login-free static web reader** containing **both** full 1,330-verse collections (**2,660 total verses**):

- `data/original_kaadhal_1330.json` — **நம்முடைய காதல் திருக்குறள் (1,330 verses)**
- `data/thirukkural_1330.json` — **திருவள்ளுவர் திருக்குறள் (1,330 verses)**

It contains **no** Firebase keys, **no** credentials, and **no** Android build dependencies.

---

## Option A — Cloudflare Workers Static Assets (Official Live URL: `ancient-mountain-5bb4`)

Deploy directly to your existing Worker (`https://ancient-mountain-5bb4.govindharaj716.workers.dev/`):

1. Log in to Cloudflare CLI:
   ```bash
   npx wrangler login
   ```
2. Deploy `kaadhal-thirukkural-public/`:
   ```bash
   npx wrangler deploy --config kaadhal-thirukkural-public/wrangler.jsonc
   ```
3. Or upload the extracted contents of **`Kaadhal-Thirukkural-Updated-Website.zip`** (with `index.html` at the root) directly in the Cloudflare Dashboard for Worker **`ancient-mountain-5bb4`**.

*(Important: Deploy the updated `public/` contents inside `Kaadhal-Thirukkural-Updated-Website.zip` to serve the full 2,660-verse reader with social sharing and Invite Friends.)*

---

## Option B — Firebase Hosting (Separate Site)

1. `firebase login`
2. Copy `.firebaserc.example` to `.firebaserc` inside `kaadhal-thirukkural-public/` and fill in your project ID.
3. `firebase hosting:sites:create kaadhal-thirukkural-public --project YOUR_FIREBASE_PROJECT_ID`
4. `firebase deploy --only hosting:kaadhal-thirukkural-public --config kaadhal-thirukkural-public/firebase.json`

---

## Option C — Netlify / Cloudflare Pages

Upload the extracted contents of **`Kaadhal-Thirukkural-Public-Website.zip`** (or point the publish directory to `kaadhal-thirukkural-public/`) with no build command. `_headers` is applied automatically.

---

## Post-Deployment Verification

1. Open `https://ancient-mountain-5bb4.govindharaj716.workers.dev/` in an **incognito / private browser window** (no login).
2. Confirm both tabs show and load **1,330** verses each (`2,660` total):
   - **நம்முடைய காதல் திருக்குறள்** (`1–1330`, 10 sections, meaning + explanation + real-life example + life lesson)
   - **திருவள்ளுவர் திருக்குறள்** (`1–1330`, 3 paals, 133 chapters, meaning + explanation + `மூல ஆசிரியர்: திருவள்ளுவர்`)
3. Test chapter dropdown, search by number/chapter/Tamil word, verse reading modal, Prev/Next buttons, fresh page reload (`?col=thiruvalluvar`), and the **Copy Link** button.
4. Confirm creator attribution is visible: `கோவிந்தராஜ் – தர்மபுரி, தமிழ்நாடு.`
