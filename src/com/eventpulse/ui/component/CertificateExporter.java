package com.eventpulse.ui.component;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Renders a participation certificate to a high-resolution PNG using Java2D.
 * The artwork is intentionally theme-independent: a printed keepsake should look
 * the same on every machine, so it uses a warm cream stock with violet, cyan and
 * gold detailing rather than the live workspace palette.
 */
public final class CertificateExporter {

    private static final int WIDTH = 1600;
    private static final int HEIGHT = 1130;

    private static final Color CREAM = new Color(0xFCF9F2);
    private static final Color INK = new Color(0x1B2140);
    private static final Color MUTED = new Color(0x6B7190);
    private static final Color VIOLET = new Color(0x7966F5);
    private static final Color CYAN = new Color(0x29D9D0);
    private static final Color GOLD = new Color(0xC9A24B);

    private CertificateExporter() {
    }

    /** Writes a certificate PNG for a student's confirmed, attended event. */
    public static void export(Path target, String studentName, String department,
                              String eventName, String venue, LocalDate eventDate,
                              String certificateId) throws IOException {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            // Paper.
            g2.setColor(CREAM);
            g2.fillRect(0, 0, WIDTH, HEIGHT);

            // Soft corner glows for depth.
            g2.setPaint(new GradientPaint(0, 0, new Color(VIOLET.getRed(), VIOLET.getGreen(),
                    VIOLET.getBlue(), 26), WIDTH * 0.5f, HEIGHT * 0.5f,
                    new Color(VIOLET.getRed(), VIOLET.getGreen(), VIOLET.getBlue(), 0)));
            g2.fillRect(0, 0, WIDTH, HEIGHT);
            g2.setPaint(new GradientPaint(WIDTH, HEIGHT, new Color(CYAN.getRed(), CYAN.getGreen(),
                    CYAN.getBlue(), 26), WIDTH * 0.5f, HEIGHT * 0.45f,
                    new Color(CYAN.getRed(), CYAN.getGreen(), CYAN.getBlue(), 0)));
            g2.fillRect(0, 0, WIDTH, HEIGHT);

            // Gradient frame.
            int inset = 46;
            g2.setPaint(new GradientPaint(inset, inset, VIOLET, WIDTH - inset, HEIGHT - inset, CYAN));
            g2.setStroke(new BasicStroke(10f));
            g2.draw(new RoundRectangle2D.Double(inset, inset, WIDTH - inset * 2,
                    HEIGHT - inset * 2, 34, 34));

            // Inner gold hairline.
            g2.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), 150));
            g2.setStroke(new BasicStroke(1.6f));
            g2.draw(new RoundRectangle2D.Double(inset + 22, inset + 22,
                    WIDTH - (inset + 22) * 2, HEIGHT - (inset + 22) * 2, 22, 22));

            int centreX = WIDTH / 2;

            // Ornament line.
            g2.setColor(GOLD);
            g2.setStroke(new BasicStroke(2f));
            g2.drawLine(centreX - 190, 214, centreX - 40, 214);
            g2.drawLine(centreX + 40, 214, centreX + 190, 214);
            g2.fill(new Ellipse2D.Double(centreX - 8, 206, 16, 16));

            // Masthead.
            g2.setColor(VIOLET);
            g2.setFont(font(Font.BOLD, 30));
            drawCentered(g2, "EVENTPULSE  \u00b7  SMART COLLEGE EVENT COORDINATOR", centreX, 186);

            g2.setColor(INK);
            g2.setFont(font(Font.BOLD, 74));
            drawCentered(g2, "Certificate", centreX, 330);

            g2.setColor(MUTED);
            g2.setFont(font(Font.PLAIN, 26));
            drawCentered(g2, "OF PARTICIPATION", centreX, 372);

            g2.setColor(MUTED);
            g2.setFont(font(Font.PLAIN, 26));
            drawCentered(g2, "This certificate is proudly presented to", centreX, 470);

            // Recipient.
            String recipient = studentName == null || studentName.isBlank() ? "Student" : studentName.trim();
            g2.setColor(INK);
            g2.setFont(font(Font.BOLD, 68));
            drawCentered(g2, recipient, centreX, 566);

            g2.setColor(GOLD);
            g2.setStroke(new BasicStroke(1.4f));
            int nameWidth = Math.min(820, Math.max(420,
                    g2.getFontMetrics(font(Font.BOLD, 68)).stringWidth(recipient) + 80));
            g2.drawLine(centreX - nameWidth / 2, 596, centreX + nameWidth / 2, 596);

            if (department != null && !department.isBlank()) {
                g2.setColor(MUTED);
                g2.setFont(font(Font.PLAIN, 22));
                drawCentered(g2, department.trim(), centreX, 638);
            }

            g2.setColor(MUTED);
            g2.setFont(font(Font.PLAIN, 24));
            drawCentered(g2, "for successfully participating in", centreX, 700);

            // Event.
            String event = eventName == null || eventName.isBlank() ? "Campus Event" : eventName.trim();
            g2.setColor(VIOLET);
            g2.setFont(font(Font.BOLD, 46));
            drawCentered(g2, event, centreX, 762);

            String when = eventDate == null ? ""
                    : eventDate.format(DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.ENGLISH));
            String place = venue == null ? "" : venue.trim();
            String detail = when + (place.isEmpty() ? "" : "   \u00b7   " + place);
            g2.setColor(MUTED);
            g2.setFont(font(Font.PLAIN, 23));
            drawCentered(g2, detail, centreX, 806);

            // Seal.
            int sealX = centreX - 58;
            int sealY = 852;
            g2.setPaint(new GradientPaint(sealX, sealY, VIOLET, sealX + 116, sealY + 116, CYAN));
            g2.fill(new Ellipse2D.Double(sealX, sealY, 116, 116));
            g2.setColor(new Color(255, 255, 255, 60));
            g2.setStroke(new BasicStroke(3f));
            g2.draw(new Ellipse2D.Double(sealX + 9, sealY + 9, 98, 98));
            g2.setColor(Color.WHITE);
            g2.setFont(font(Font.BOLD, 40));
            drawCentered(g2, "\u2605", centreX, sealY + 74);

            // Signature and id.
            g2.setColor(new Color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), 190));
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawLine(210, 1010, 540, 1010);
            g2.drawLine(WIDTH - 540, 1010, WIDTH - 210, 1010);

            g2.setColor(INK);
            g2.setFont(font(Font.PLAIN, 22));
            g2.drawString("Event Coordinator", 212, 1044);
            String rightLabel = "EventPulse Office";
            int rightWidth = g2.getFontMetrics().stringWidth(rightLabel);
            g2.drawString(rightLabel, WIDTH - 210 - rightWidth, 1044);

            g2.setColor(MUTED);
            g2.setFont(font(Font.PLAIN, 17));
            String id = "Certificate ID: " + (certificateId == null ? "-" : certificateId);
            g2.drawString(id, 212, 1078);
            String issued = "Issued " + LocalDate.now()
                    .format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH));
            int issuedWidth = g2.getFontMetrics().stringWidth(issued);
            g2.drawString(issued, WIDTH - 210 - issuedWidth, 1078);
        } finally {
            g2.dispose();
        }
        ImageIO.write(image, "png", target.toFile());
    }

    private static Font font(int style, int size) {
        return new Font("Serif", style, size);
    }

    private static void drawCentered(Graphics2D g2, String text, int centreX, int baseline) {
        if (text == null || text.isEmpty()) {
            return;
        }
        int width = g2.getFontMetrics().stringWidth(text);
        g2.drawString(text, centreX - width / 2, baseline);
    }
}
