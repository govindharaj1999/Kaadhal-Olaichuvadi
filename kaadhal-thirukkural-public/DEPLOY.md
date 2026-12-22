# Kaadhal Thirukkural — Isolated Public Deployment Guide

This folder (`kaadhal-thirukkural-public/`) is a standalone, login-free static web edition containing all **1,330 original Kaadhal Thirukkural couplets**. It contains **no** Firebase keys, **no** credentials, and **no** Android build dependencies.

Deploying this folder will **not** modify the existing Android application, Firestore rules, Storage rules, or existing attribution/privacy pages.

---

## Option A — Firebase Hosting (Separate Site, Recommended)

Using a separate Hosting site (`kaadhal-thirukkural-public`) ensures your root project's Firestore/Storage rules and any existing privacy or attribution site remain untouched.

1. Log in to Firebase CLI:
   ```bash
   firebase login
   ```
2. Copy `.firebaserc.example` to `.firebaserc` inside `kaadhal-thirukkural-public/` and replace `YOUR_FIREBASE_PROJECT_ID` with your Firebase project ID.
3. Create the separate Hosting site (one-time):
   ```bash
   firebase hosting:sites:create kaadhal-thirukkural-public --project YOUR_FIREBASE_PROJECT_ID
   ```
4. Deploy **only** this folder:
   ```bash
   firebase deploy --only hosting:kaadhal-thirukkural-public --config kaadhal-thirukkural-public/firebase.json
   ```
5. Expected live URL:
   `https://kaadhal-thirukkural-public.web.app/`

---

## Option B — Cloudflare Pages (Zero Config)

1. Push or upload the contents of `kaadhal-thirukkural-public/` directly to Cloudflare Pages (**Direct Upload** or connected repo with build output directory `kaadhal-thirukkural-public`).
2. Leave build command blank.
3. `_headers` is applied automatically.

---

## Option C — Netlify

1. Drag and drop the `kaadhal-thirukkural-public/` folder into Netlify Drop, or run:
   ```bash
   netlify deploy --prod --dir=kaadhal-thirukkural-public
   ```
2. `_headers` is applied automatically.

---

## Option D — GitHub Pages (Dedicated Repo or Branch)

To avoid overwriting any existing `docs/` attribution page, deploy `kaadhal-thirukkural-public/` to a **separate repository** (or a dedicated `gh-pages` branch) with `.nojekyll` included.

---

## Post-Deployment Verification & Official QR Generation

1. Open the deployed `https://` URL in an **incognito / private browser window** (no login).
2. Confirm:
   - All 1,330 Kurals load cleanly (try jumping to `#1`, `#665`, `#1330`).
   - Tamil search, 10 section pills, and 150-chapter dropdown work smoothly.
   - Creator attribution is visible:
     - `கோவிந்தராஜ் – தர்மபுரி, தமிழ்நாடு`
     - `சு. கோவிந்தராஜன் (Govindharaj) – தர்மபுரி, தமிழ்நாடு, இந்தியா`
   - Mobile and desktop layouts render properly with zero console errors.
3. Generate the official QR code files using **that verified live HTTPS URL**:
   See `qr-code/README.md`.
4. Scan both `kaadhal-thirukkural-qr.png` and `kaadhal-thirukkural-qr-print.png` with your phone camera or Google Lens to verify live scanning before sharing or printing.
