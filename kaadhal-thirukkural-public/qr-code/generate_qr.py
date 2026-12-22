#!/usr/bin/env python3
"""
Generate official public QR code assets for Kaadhal Thirukkural.

Requires: pip install "qrcode[pil]"
Usage:
    python3 generate_qr.py https://your-live-domain.example/ [output-dir]

Intentionally rejects http://, localhost, private IPs, and placeholder URLs.
"""

from __future__ import annotations

import ipaddress
import pathlib
import sys
from urllib.parse import urlparse

try:
    import qrcode
    import qrcode.image.svg
    from PIL import Image, ImageDraw, ImageFont
except ImportError as exc:
    print(
        f"Missing dependency: {exc}\n"
        'Install with: pip install "qrcode[pil]"\n'
        "Or use GeneratePublicQr.java with zxing-core-3.5.4.jar (no pip needed).",
        file=sys.stderr,
    )
    sys.exit(1)

BLOCKED_TOKENS = (
    "localhost",
    "github_username",
    "your-username",
    "your-domain",
    "your-project",
    "placeholder",
    "example.com",
    "example.org",
    "example.net",
    "ngrok",
    "trycloudflare",
    "loca.lt",
    "aistudio.google.com",
)


def validate_public_https_url(raw_url: str) -> str:
    url = raw_url.strip()
    if not url:
        raise ValueError("URL cannot be empty.")
    if any(ch in url for ch in ("<", ">", "{", "}")):
        raise ValueError("URL contains placeholder brackets.")

    parsed = urlparse(url)
    if parsed.scheme.lower() != "https":
        raise ValueError(f"Only public https:// URLs are allowed (got: {parsed.scheme!r}).")
    if not parsed.hostname:
        raise ValueError("URL must include a valid domain host.")

    host = parsed.hostname.lower()
    lower_full = url.lower()
    for token in BLOCKED_TOKENS:
        if token in host or token in lower_full:
            raise ValueError(f"Rejected non-public or placeholder URL token: {token}")
    if host.endswith((".local", ".test", ".invalid")):
        raise ValueError(f"Rejected local/test domain: {host}")

    try:
        ip = ipaddress.ip_address(host)
        if ip.is_private or ip.is_loopback or ip.is_link_local or ip.is_unspecified:
            raise ValueError(f"Rejected private/loopback IP address: {host}")
    except ValueError as err:
        if "Rejected" in str(err):
            raise

    return url


def load_font(output_dir: pathlib.Path, filename: str, size: int) -> ImageFont.ImageFont:
    candidates = [
        output_dir.parent / "assets" / "fonts" / filename,
        output_dir / "assets" / "fonts" / filename,
        pathlib.Path("kaadhal-thirukkural-public/assets/fonts") / filename,
    ]
    for path in candidates:
        if path.is_file():
            try:
                return ImageFont.truetype(str(path), size=size)
            except OSError:
                pass
    return ImageFont.load_default()


def generate_all(url: str, output_dir: pathlib.Path) -> None:
    output_dir.mkdir(parents=True, exist_ok=True)

    # 1. High-resolution PNG (1024x1024)
    qr = qrcode.QRCode(
        version=None,
        error_correction=qrcode.constants.ERROR_CORRECT_H,
        box_size=24,
        border=4,
    )
    qr.add_data(url)
    qr.make(fit=True)
    png_img = qr.make_image(fill_color="black", back_color="white").convert("RGB")
    png_img = png_img.resize((1024, 1024), Image.Resampling.NEAREST)
    png_path = output_dir / "kaadhal-thirukkural-qr.png"
    png_img.save(png_path, format="PNG")

    # 2. Vector SVG
    svg_factory = qrcode.image.svg.SvgPathImage
    svg_img = qrcode.make(
        url,
        image_factory=svg_factory,
        error_correction=qrcode.constants.ERROR_CORRECT_H,
        border=4,
    )
    svg_path = output_dir / "kaadhal-thirukkural-qr.svg"
    svg_img.save(str(svg_path))

    # 3. Print-ready branded poster (1600x2000)
    print_w, print_h = 1600, 2000
    poster = Image.new("RGB", (print_w, print_h), "#F9F1DD")
    draw = ImageDraw.Draw(poster)

    draw.rounded_rectangle([48, 48, print_w - 48, print_h - 48], radius=40, outline="#821E18", width=14)
    draw.rounded_rectangle([74, 74, print_w - 74, print_h - 74], radius=28, outline="#D5BE8E", width=4)

    title_font = load_font(output_dir, "noto_serif_tamil.ttf", 64)
    sub_font = load_font(output_dir, "noto_sans_tamil.ttf", 34)
    body_font = load_font(output_dir, "noto_sans_tamil.ttf", 28)

    def draw_centered(text: str, font: ImageFont.ImageFont, y: int, color: str) -> None:
        bbox = draw.textbbox((0, 0), text, font=font)
        tw = bbox[2] - bbox[0]
        draw.text(((print_w - tw) / 2, y), text, font=font, fill=color)

    draw_centered("Kaadhal Thirukkural", title_font, 145, "#821E18")
    draw_centered("Public Digital Edition  |  1,330 Original Kurals", sub_font, 232, "#9E6816")
    draw.line([320, 308, print_w - 320, 308], fill="#D5BE8E", width=3)

    qr_card_size = 1040
    qr_x = (print_w - qr_card_size) // 2
    qr_y = 365
    draw.rounded_rectangle(
        [qr_x, qr_y, qr_x + qr_card_size, qr_y + qr_card_size],
        radius=36,
        fill="#FFFFFF",
        outline="#D5BE8E",
        width=4,
    )
    qr_resized = png_img.resize((960, 960), Image.Resampling.NEAREST)
    poster.paste(qr_resized, (qr_x + 40, qr_y + 40))

    footer_y = 1465
    draw.rounded_rectangle(
        [150, footer_y, print_w - 150, footer_y + 385],
        radius=28,
        fill="#FDF8EC",
        outline="#D5BE8E",
        width=3,
    )
    draw_centered("Scan with phone camera or Google Lens", sub_font, footer_y + 45, "#23150B")
    draw_centered("Read all 1,330 original Tamil couplets free — no login required", body_font, footer_y + 102, "#5D4632")
    draw_centered("Creator: Govindharaj (S. Govindharajan)", sub_font, footer_y + 178, "#821E18")
    draw_centered("Dharmapuri, Tamil Nadu, India", body_font, footer_y + 232, "#5D4632")
    draw_centered(url, body_font, footer_y + 298, "#23150B")

    print_path = output_dir / "kaadhal-thirukkural-qr-print.png"
    poster.save(print_path, format="PNG")

    print("QR GENERATION COMPLETE (verify by scanning with phone camera or ZXing)")
    print(f"URL:   {url}")
    print(f"PNG:   {png_path} ({png_path.stat().st_size} bytes)")
    print(f"SVG:   {svg_path} ({svg_path.stat().st_size} bytes)")
    print(f"PRINT: {print_path} ({print_path.stat().st_size} bytes)")


def main() -> int:
    if len(sys.argv) < 2 or len(sys.argv) > 3:
        print("Usage: python3 generate_qr.py <verified-https-url> [output-dir]", file=sys.stderr)
        return 1
    try:
        valid_url = validate_public_https_url(sys.argv[1])
        out_dir = pathlib.Path(sys.argv[2]).resolve() if len(sys.argv) == 3 else pathlib.Path(".").resolve()
        generate_all(valid_url, out_dir)
        return 0
    except Exception as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    raise SystemExit(main())
