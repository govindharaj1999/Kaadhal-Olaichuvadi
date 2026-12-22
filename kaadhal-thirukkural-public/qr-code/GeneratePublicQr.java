import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.EncodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.Result;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Generates and round-trip-verifies the official public QR code files for
 * Kaadhal Thirukkural using ZXing core (zero extra dependencies).
 *
 * Usage:
 *   javac -cp /path/to/zxing-core-3.5.4.jar GeneratePublicQr.java
 *   java  -cp .:/path/to/zxing-core-3.5.4.jar GeneratePublicQr https://your-live-domain.example/ [output-dir]
 *
 * Intentionally rejects http://, localhost, private IPs, and placeholder URLs.
 */
public final class GeneratePublicQr {

    private static final int QR_PNG_SIZE = 1024;
    private static final int PRINT_WIDTH = 1600;
    private static final int PRINT_HEIGHT = 2000;
    private static final int QUIET_ZONE_MODULES = 4;

    private static final List<String> BLOCKED_HOST_TOKENS = Arrays.asList(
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
            "aistudio.google.com"
    );

    private GeneratePublicQr() {
    }

    public static void main(String[] args) {
        if (args.length < 1 || args.length > 2) {
            System.err.println("Usage: java GeneratePublicQr <verified-https-url> [output-dir]");
            System.exit(1);
        }

        String rawUrl = args[0].trim();
        Path outputDir = args.length == 2
                ? Paths.get(args[1]).toAbsolutePath().normalize()
                : Paths.get(".").toAbsolutePath().normalize();

        try {
            String validUrl = validatePublicHttpsUrl(rawUrl);
            Files.createDirectories(outputDir);

            BitMatrix matrix = encodeQrMatrix(validUrl);

            Path pngPath = outputDir.resolve("kaadhal-thirukkural-qr.png");
            Path svgPath = outputDir.resolve("kaadhal-thirukkural-qr.svg");
            Path printPath = outputDir.resolve("kaadhal-thirukkural-qr-print.png");

            BufferedImage qrImage = renderQrPng(matrix, QR_PNG_SIZE);
            ImageIO.write(qrImage, "PNG", pngPath.toFile());

            String svg = renderQrSvg(matrix, validUrl);
            Files.write(svgPath, svg.getBytes(StandardCharsets.UTF_8));

            BufferedImage printImage = renderPrintCard(matrix, validUrl, outputDir);
            ImageIO.write(printImage, "PNG", printPath.toFile());

            // Immediately decode both PNG outputs back to confirm exact URL match.
            String decodedPng = decodeImage(ImageIO.read(pngPath.toFile()));
            String decodedPrint = decodeImage(ImageIO.read(printPath.toFile()));

            if (!validUrl.equals(decodedPng)) {
                throw new IllegalStateException("PNG round-trip mismatch. Expected: " + validUrl + " Actual: " + decodedPng);
            }
            if (!validUrl.equals(decodedPrint)) {
                throw new IllegalStateException("Print PNG round-trip mismatch. Expected: " + validUrl + " Actual: " + decodedPrint);
            }

            System.out.println("VERIFIED QR GENERATION SUCCESS");
            System.out.println("URL:   " + validUrl);
            System.out.println("PNG:   " + pngPath + " (" + Files.size(pngPath) + " bytes) [decoded OK]");
            System.out.println("SVG:   " + svgPath + " (" + Files.size(svgPath) + " bytes)");
            System.out.println("PRINT: " + printPath + " (" + Files.size(printPath) + " bytes) [decoded OK]");
        } catch (Exception e) {
            System.err.println("ERROR: " + e.getMessage());
            System.exit(2);
        }
    }

    private static String validatePublicHttpsUrl(String url) {
        if (url.isEmpty()) {
            throw new IllegalArgumentException("URL cannot be empty.");
        }
        if (url.contains("<") || url.contains(">") || url.contains("{") || url.contains("}")) {
            throw new IllegalArgumentException("URL contains placeholder brackets.");
        }

        final URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Invalid URI syntax: " + e.getMessage(), e);
        }

        String scheme = uri.getScheme();
        if (scheme == null || !"https".equals(scheme.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Only public https:// URLs are allowed (got: " + scheme + ").");
        }

        String host = uri.getHost();
        if (host == null || host.trim().isEmpty()) {
            throw new IllegalArgumentException("URL must include a valid domain host.");
        }

        String lowerHost = host.toLowerCase(Locale.ROOT);
        String lowerFull = url.toLowerCase(Locale.ROOT);

        for (String token : BLOCKED_HOST_TOKENS) {
            if (lowerHost.contains(token) || lowerFull.contains(token)) {
                throw new IllegalArgumentException("Rejected non-public or placeholder URL token: " + token);
            }
        }

        if (lowerHost.endsWith(".local") || lowerHost.endsWith(".test") || lowerHost.endsWith(".invalid")) {
            throw new IllegalArgumentException("Rejected local/test domain: " + host);
        }

        if (isPrivateOrLoopbackLiteral(host)) {
            throw new IllegalArgumentException("Rejected loopback or private IP address: " + host);
        }

        return uri.toASCIIString();
    }

    private static boolean isPrivateOrLoopbackLiteral(String host) {
        String cleaned = host.replace("[", "").replace("]", "");
        boolean looksLikeIp = cleaned.matches("\\d{1,3}(\\.\\d{1,3}){3}") || cleaned.contains(":");
        if (!looksLikeIp) {
            return false;
        }
        try {
            InetAddress addr = InetAddress.getByName(cleaned);
            return addr.isAnyLocalAddress()
                    || addr.isLoopbackAddress()
                    || addr.isSiteLocalAddress()
                    || addr.isLinkLocalAddress();
        } catch (Exception ignored) {
            return true;
        }
    }

    private static BitMatrix encodeQrMatrix(String url) throws WriterException {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H);
        hints.put(EncodeHintType.MARGIN, QUIET_ZONE_MODULES);
        hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());
        return new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 1, 1, hints);
    }

    private static BufferedImage renderQrPng(BitMatrix matrix, int targetSize) {
        int moduleCount = matrix.getWidth();
        int scale = Math.max(1, targetSize / moduleCount);
        int drawnSize = moduleCount * scale;
        int offset = (targetSize - drawnSize) / 2;

        BufferedImage image = new BufferedImage(targetSize, targetSize, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, targetSize, targetSize);

        g.setColor(Color.BLACK);
        for (int y = 0; y < moduleCount; y++) {
            for (int x = 0; x < moduleCount; x++) {
                if (matrix.get(x, y)) {
                    g.fillRect(offset + x * scale, offset + y * scale, scale, scale);
                }
            }
        }
        g.dispose();
        return image;
    }

    private static String renderQrSvg(BitMatrix matrix, String url) {
        int size = matrix.getWidth();
        StringBuilder sb = new StringBuilder(size * size * 8);
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 ")
                .append(size).append(' ').append(size)
                .append("\" width=\"1024\" height=\"1024\" shape-rendering=\"crispEdges\" role=\"img\" aria-labelledby=\"qrTitle qrDesc\">\n");
        sb.append("  <title id=\"qrTitle\">Kaadhal Thirukkural Public Digital Edition QR Code</title>\n");
        sb.append("  <desc id=\"qrDesc\">").append(escapeXml(url)).append("</desc>\n");
        sb.append("  <rect width=\"").append(size).append("\" height=\"").append(size).append("\" fill=\"#FFFFFF\"/>\n");
        sb.append("  <path fill=\"#000000\" d=\"");
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if (matrix.get(x, y)) {
                    sb.append('M').append(x).append(',').append(y).append("h1v1h-1z");
                }
            }
        }
        sb.append("\"/>\n</svg>\n");
        return sb.toString();
    }

    private static BufferedImage renderPrintCard(BitMatrix matrix, String url, Path outputDir) {
        BufferedImage canvas = new BufferedImage(PRINT_WIDTH, PRINT_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = canvas.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Palm-leaf manuscript palette matching Android Color.kt
        Color parchment = new Color(0xF9, 0xF1, 0xDD);
        Color cardSurface = new Color(0xFD, 0xF8, 0xEC);
        Color borderGold = new Color(0xD5, 0xBE, 0x8E);
        Color burgundy = new Color(0x82, 0x1E, 0x18);
        Color inkDark = new Color(0x23, 0x15, 0x0B);
        Color inkMuted = new Color(0x5D, 0x46, 0x32);
        Color antiqueGold = new Color(0x9E, 0x68, 0x16);

        g.setColor(parchment);
        g.fillRect(0, 0, PRINT_WIDTH, PRINT_HEIGHT);

        // Outer ornamental border
        g.setColor(burgundy);
        g.setStroke(new BasicStroke(14f));
        g.draw(new RoundRectangle2D.Double(48, 48, PRINT_WIDTH - 96, PRINT_HEIGHT - 96, 40, 40));

        g.setColor(borderGold);
        g.setStroke(new BasicStroke(4f));
        g.draw(new RoundRectangle2D.Double(74, 74, PRINT_WIDTH - 148, PRINT_HEIGHT - 148, 28, 28));

        Font titleFont = loadFont(outputDir, "noto_serif_tamil.ttf", Font.SERIF, Font.BOLD, 66f);
        Font subtitleFont = loadFont(outputDir, "noto_sans_tamil.ttf", Font.SANS_SERIF, Font.BOLD, 34f);
        Font bodyFont = loadFont(outputDir, "noto_sans_tamil.ttf", Font.SANS_SERIF, Font.PLAIN, 30f);
        Font urlFont = new Font(Font.MONOSPACED, Font.BOLD, 24);

        g.setColor(burgundy);
        drawCenteredText(g, "Kaadhal Thirukkural", titleFont, PRINT_WIDTH, 200);

        g.setColor(antiqueGold);
        drawCenteredText(g, "Public Digital Edition  |  1,330 Original Kurals", subtitleFont, PRINT_WIDTH, 266);

        // Decorative divider
        g.setColor(borderGold);
        g.setStroke(new BasicStroke(3f));
        g.drawLine(320, 308, PRINT_WIDTH - 320, 308);

        // White QR container for maximum scan contrast
        int qrCardSize = 1040;
        int qrCardX = (PRINT_WIDTH - qrCardSize) / 2;
        int qrCardY = 365;
        g.setColor(Color.WHITE);
        g.fill(new RoundRectangle2D.Double(qrCardX, qrCardY, qrCardSize, qrCardSize, 36, 36));
        g.setColor(borderGold);
        g.setStroke(new BasicStroke(4f));
        g.draw(new RoundRectangle2D.Double(qrCardX, qrCardY, qrCardSize, qrCardSize, 36, 36));

        int innerQrSize = 960;
        BufferedImage qrImage = renderQrPng(matrix, innerQrSize);
        g.drawImage(qrImage, qrCardX + (qrCardSize - innerQrSize) / 2, qrCardY + (qrCardSize - innerQrSize) / 2, null);

        // Footer card
        int footerY = 1465;
        g.setColor(cardSurface);
        g.fill(new RoundRectangle2D.Double(150, footerY, PRINT_WIDTH - 300, 385, 28, 28));
        g.setColor(borderGold);
        g.setStroke(new BasicStroke(3f));
        g.draw(new RoundRectangle2D.Double(150, footerY, PRINT_WIDTH - 300, 385, 28, 28));

        g.setColor(inkDark);
        drawCenteredText(g, "Scan with phone camera or Google Lens", subtitleFont, PRINT_WIDTH, footerY + 78);

        g.setColor(inkMuted);
        drawCenteredText(g, "Read all 1,330 original Tamil couplets free — no login required", bodyFont, PRINT_WIDTH, footerY + 132);

        g.setColor(burgundy);
        drawCenteredText(g, "Creator: Govindharaj (S. Govindharajan)", subtitleFont, PRINT_WIDTH, footerY + 210);

        g.setColor(inkMuted);
        drawCenteredText(g, "Dharmapuri, Tamil Nadu, India", bodyFont, PRINT_WIDTH, footerY + 258);

        g.setColor(inkDark);
        drawWrappedUrl(g, url, urlFont, PRINT_WIDTH, PRINT_WIDTH - 380, footerY + 322);

        g.dispose();
        return canvas;
    }

    private static Font loadFont(Path outputDir, String fileName, String fallbackFamily, int style, float size) {
        Path[] candidates = new Path[]{
                outputDir.resolve("../assets/fonts/" + fileName).normalize(),
                outputDir.resolve("assets/fonts/" + fileName).normalize(),
                Paths.get("kaadhal-thirukkural-public/assets/fonts/" + fileName).toAbsolutePath().normalize()
        };
        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate)) {
                try {
                    Font base = Font.createFont(Font.TRUETYPE_FONT, candidate.toFile());
                    return base.deriveFont(style, size);
                } catch (Exception ignored) {
                    // Fall back to system font below.
                }
            }
        }
        return new Font(fallbackFamily, style, Math.round(size));
    }

    private static void drawCenteredText(Graphics2D g, String text, Font font, int canvasWidth, int y) {
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        int x = (canvasWidth - fm.stringWidth(text)) / 2;
        g.drawString(text, x, y);
    }

    private static void drawWrappedUrl(Graphics2D g, String url, Font font, int canvasWidth, int maxWidth, int startY) {
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        if (fm.stringWidth(url) <= maxWidth) {
            drawCenteredText(g, url, font, canvasWidth, startY);
            return;
        }
        int mid = url.length() / 2;
        String line1 = url.substring(0, mid);
        String line2 = url.substring(mid);
        drawCenteredText(g, line1, font, canvasWidth, startY - 12);
        drawCenteredText(g, line2, font, canvasWidth, startY + 22);
    }

    private static String decodeImage(BufferedImage image) throws NotFoundException {
        if (image == null) {
            throw new IllegalArgumentException("Failed to read generated PNG for verification.");
        }
        int width = image.getWidth();
        int height = image.getHeight();
        int[] pixels = new int[width * height];
        image.getRGB(0, 0, width, height, pixels, 0, width);

        byte[] luminance = new byte[width * height];
        for (int i = 0; i < pixels.length; i++) {
            int p = pixels[i];
            int r = (p >> 16) & 0xFF;
            int g = (p >> 8) & 0xFF;
            int b = p & 0xFF;
            luminance[i] = (byte) ((r * 299 + g * 587 + b * 114) / 1000);
        }

        LuminanceSource source = new LuminanceSource(width, height) {
            @Override
            public byte[] getRow(int y, byte[] row) {
                byte[] dest = (row == null || row.length < width) ? new byte[width] : row;
                System.arraycopy(luminance, y * width, dest, 0, width);
                return dest;
            }

            @Override
            public byte[] getMatrix() {
                return luminance;
            }
        };

        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));
        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        hints.put(DecodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());

        Result result = new MultiFormatReader().decode(bitmap, hints);
        return result.getText();
    }

    private static String escapeXml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
