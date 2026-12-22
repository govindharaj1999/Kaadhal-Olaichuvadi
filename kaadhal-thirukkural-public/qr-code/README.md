# Official Public QR Code Assets

Final QR code images (`kaadhal-thirukkural-qr.png`, `kaadhal-thirukkural-qr.svg`, and `kaadhal-thirukkural-qr-print.png`) are **intentionally NOT pre-generated yet**.

Why:
- No live public HTTPS URL has been deployed or verified yet.
- Generating official QR codes against `localhost`, preview links, temporary tunnels, or placeholder domains would produce unusable codes.

Once `kaadhal-thirukkural-public/` is deployed to a live HTTPS host and confirmed accessible in an incognito browser, run **one** of the two scripts below using the **real live HTTPS URL**:

## Option 1 — Java + ZXing (zero pip packages, includes automatic decode round-trip check)

```bash
ZXING_JAR="/path/to/zxing-core-3.5.4.jar"
javac -cp "$ZXING_JAR" kaadhal-thirukkural-public/qr-code/GeneratePublicQr.java
java -cp "kaadhal-thirukkural-public/qr-code:$ZXING_JAR" \
  GeneratePublicQr "https://YOUR-LIVE-HTTPS-URL/" \
  "kaadhal-thirukkural-public/qr-code"
```

This creates and verifies:
1. `kaadhal-thirukkural-qr.png` (1024×1024 high-resolution PNG)
2. `kaadhal-thirukkural-qr.svg` (scalable vector SVG)
3. `kaadhal-thirukkural-qr-print.png` (1600×2000 print-ready card with branding and creator attribution)

Both PNG outputs are immediately decoded back with ZXing `MultiFormatReader` to confirm an exact character-for-character URL match.

## Option 2 — Python (`qrcode[pil]`)

```bash
pip install "qrcode[pil]"
python3 kaadhal-thirukkural-public/qr-code/generate_qr.py \
  "https://YOUR-LIVE-HTTPS-URL/" \
  "kaadhal-thirukkural-public/qr-code"
```

Both scripts strictly reject `http://`, `localhost`, `127.0.0.1`, private IPs, and placeholder domains.

## Post-Generation Checklist
1. Scan `kaadhal-thirukkural-qr.png` and `kaadhal-thirukkural-qr-print.png` using your phone camera or Google Lens (not a UPI-only payment scanner).
2. Confirm the browser opens the live public site directly with zero login prompt.
3. Confirm Tamil couplets, search, and creator attribution load properly.
