package com.eventpulse.tools;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Iterator;
import java.util.Random;

/**
 * Procedurally renders the three bundled, seamlessly looping school-event
 * background GIFs with pure Java2D (no external images, no libraries, no
 * network). Each scene is an original illustration:
 *
 * <ul>
 *   <li>{@code festival-stage.gif} - concert beams, LED wall, crowd and confetti</li>
 *   <li>{@code campus-lights.gif} - festoon lights, stalls and a Ferris wheel</li>
 *   <li>{@code cultural-night.gif} - sky lanterns, marigold garlands and rangoli</li>
 * </ul>
 *
 * <p>Usage: {@code BackgroundGifGenerator [outputDir] [previewDir]} - defaults
 * to {@code assets/backgrounds}. When a preview directory is supplied the
 * first/middle frames are also written as PNGs for quick visual inspection.</p>
 */
public final class BackgroundGifGenerator {

    public static final int WIDTH = 800;
    public static final int HEIGHT = 450;
    public static final int FRAMES = 20;
    public static final int DELAY_CENTIS = 12; // 2.4 second seamless loop

    private static final double TAU = Math.PI * 2.0;

    private BackgroundGifGenerator() {
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        File outDir = new File(args.length > 0 ? args[0] : "assets/backgrounds");
        File previewDir = args.length > 1 && !args[1].isBlank() ? new File(args[1]) : null;
        if (!outDir.exists() && !outDir.mkdirs()) {
            throw new IllegalStateException("Could not create " + outDir);
        }
        if (previewDir != null && !previewDir.exists() && !previewDir.mkdirs()) {
            throw new IllegalStateException("Could not create " + previewDir);
        }

        generate(outDir, previewDir, "festival-stage.gif", BackgroundGifGenerator::renderFestivalStage);
        generate(outDir, previewDir, "campus-lights.gif", BackgroundGifGenerator::renderCampusLights);
        generate(outDir, previewDir, "cultural-night.gif", BackgroundGifGenerator::renderCulturalNight);
    }

    @FunctionalInterface
    private interface Scene {
        void render(Graphics2D g2, double t);
    }

    private static void generate(File outDir, File previewDir, String fileName, Scene scene)
            throws Exception {
        BufferedImage[] images = new BufferedImage[FRAMES];
        for (int i = 0; i < FRAMES; i++) {
            BufferedImage frame = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = frame.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            scene.render(g2, i / (double) FRAMES);
            g2.dispose();
            images[i] = frame;
        }
        File out = new File(outDir, fileName);
        writeGif(images, out, DELAY_CENTIS);
        System.out.println("Wrote " + out.getPath() + "  (" + FRAMES + " frames, "
                + WIDTH + "x" + HEIGHT + ", " + out.length() + " bytes)");
        if (previewDir != null) {
            String stem = fileName.replace(".gif", "");
            ImageIO.write(images[0], "png", new File(previewDir, stem + "-0.png"));
            ImageIO.write(images[FRAMES / 3], "png", new File(previewDir, stem + "-1.png"));
            ImageIO.write(images[(FRAMES * 2) / 3], "png", new File(previewDir, stem + "-2.png"));
        }
    }

    // ================================================================ scene 1

    private static void renderFestivalStage(Graphics2D g2, double t) {
        // Night sky.
        g2.setPaint(new GradientPaint(0, 0, new Color(0x050818), 0, HEIGHT, new Color(0x180B32)));
        g2.fillRect(0, 0, WIDTH, HEIGHT);
        glow(g2, 150, 70, 300, new Color(121, 60, 240, 70), new Color(121, 60, 240, 0));
        glow(g2, 660, 100, 280, new Color(40, 190, 230, 58), new Color(40, 190, 230, 0));
        stars(g2, 180, 70, 1, 260, t);

        // Distant campus skyline behind the stage.
        drawSkyline(g2, 262, 70, new Color(0x0A0C26), new Color(0xFFC46B), t, 7);

        // Stage LED wall.
        RoundRectangle2D screen = new RoundRectangle2D.Float(242, 148, 316, 152, 10, 10);
        g2.setColor(new Color(0x0D0A22));
        g2.fillRoundRect(232, 138, 336, 172, 14, 14);
        Shape oldClip = g2.getClip();
        g2.clip(screen);
        g2.setPaint(new LinearGradientPaint(242, 148, 558, 300, new float[]{0f, 0.5f, 1f},
                new Color[]{new Color(0x4A187E), new Color(0x8E1F86), new Color(0x1C3D92)}));
        g2.fillRect(242, 148, 316, 152);
        // Moving colour wash on the screens.
        double wash = (t * 2.0) % 1.0;
        g2.setPaint(new LinearGradientPaint(242 + (float) (wash * 460) - 180, 148,
                242 + (float) (wash * 460) + 40, 300, new float[]{0f, 1f},
                new Color[]{new Color(44, 229, 220, 0), new Color(44, 229, 220, 46)}));
        g2.fillRect(242, 148, 316, 152);

        // Equalizer bars along the bottom of the LED wall.
        int bars = 18;
        float barW = 316f / bars;
        for (int i = 0; i < bars; i++) {
            double energy = 0.35 + 0.65 * Math.abs(Math.sin(TAU * t + i * 0.55) * 0.6
                    + Math.sin(TAU * 2 * t + i * 1.13) * 0.4);
            float bh = (float) (10 + energy * 44);
            Color barColor = Color.getHSBColor((i / (float) bars) * 0.55f + 0.48f, 0.75f, 1f);
            g2.setColor(new Color(barColor.getRed(), barColor.getGreen(), barColor.getBlue(), 150));
            g2.fill(new RoundRectangle2D.Float(242 + i * barW + 2, 300 - bh, barW - 4, bh, 3, 3));
        }

        // Wordmark on the screen.
        String mark = "CAMPUS FEST";
        Font markFont = new Font("Segoe UI", Font.BOLD, 36);
        g2.setFont(markFont);
        FontMetrics fm = g2.getFontMetrics();
        float textW = spacedWidth(fm, mark, 4f);
        float tx = 400 - textW / 2f;
        float ty = 212;
        for (int pass = 0; pass < 2; pass++) {
            float px = tx;
            for (int i = 0; i < mark.length(); i++) {
                char ch = mark.charAt(i);
                if (pass == 0) {
                    g2.setColor(new Color(255, 140, 220, 90));
                    g2.drawString(String.valueOf(ch), px + 1, ty + 2);
                } else {
                    g2.setColor(new Color(255, 250, 255, 245));
                    g2.drawString(String.valueOf(ch), px, ty);
                }
                px += fm.charWidth(ch) + 4f;
            }
        }
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g2.setColor(new Color(220, 235, 255, 205));
        drawSpacedCentered(g2, "MAIN STAGE  \u00b7  LIVE TONIGHT", 400, 238, 3.2f);

        // Diagonal scan line sweeping the screen.
        float scanX = 242 + (float) (((t * 1.0 + 0.15) % 1.0) * 400) - 60;
        g2.setPaint(new LinearGradientPaint(scanX - 30, 0, scanX + 30, 0, new float[]{0f, 0.5f, 1f},
                new Color[]{new Color(255, 255, 255, 0), new Color(255, 255, 255, 46),
                        new Color(255, 255, 255, 0)}));
        g2.fillRect(Math.round(scanX) - 30, 148, 60, 152);
        g2.setClip(oldClip);

        // Screen glow spilling onto the stage.
        glow(g2, 400, 290, 230, new Color(200, 90, 240, 55), new Color(200, 90, 240, 0));

        // Truss beam and towers.
        drawTruss(g2);

        // Spotlight beams (under the truss, above the crowd).
        Color[] beamColors = {
                new Color(44, 229, 220), new Color(255, 92, 200), new Color(255, 196, 107),
                new Color(139, 124, 255), new Color(44, 229, 220), new Color(255, 92, 200),
                new Color(255, 196, 107)
        };
        float[] origins = {196, 264, 332, 400, 468, 536, 604};
        for (int i = 0; i < origins.length; i++) {
            double sweep = Math.sin(TAU * t + i * 0.85);
            double lean = (origins[i] - 400) / 260.0 * 0.20 + sweep * 0.34;
            drawBeam(g2, origins[i], 128, lean, 430, 0.085f, beamColors[i], 92);
            drawBeam(g2, origins[i], 128, lean, 430, 0.036f, beamColors[i], 70);
        }

        // Stage deck.
        g2.setPaint(new GradientPaint(0, 326, new Color(0x2A1748), 0, 352, new Color(0x110B24)));
        g2.fillRoundRect(186, 326, 428, 26, 8, 8);
        g2.setColor(new Color(255, 120, 220, 150));
        g2.fillRect(196, 326, 408, 2);
        glow(g2, 400, 326, 170, new Color(255, 120, 220, 55), new Color(255, 120, 220, 0));

        // Speaker stacks either side of the stage.
        drawSpeaker(g2, 204, 262, 34, 66);
        drawSpeaker(g2, 562, 262, 34, 66);

        // Crowd silhouettes.
        drawFestivalCrowd(g2, t);

        // Confetti drifting over the whole scene.
        drawConfetti(g2, t);

        // Soft bokeh in the upper corners.
        bokeh(g2, t);
    }

    private static void drawTruss(Graphics2D g2) {
        Color metal = new Color(0x2A3050);
        Color light = new Color(0x7783AC);
        // Top beam.
        g2.setPaint(new GradientPaint(0, 106, light, 0, 132, metal));
        g2.fillRoundRect(148, 106, 504, 22, 6, 6);
        g2.setColor(new Color(9, 12, 30, 200));
        for (int x = 156; x < 644; x += 28) {
            g2.drawLine(x, 108, x + 14, 126);
            g2.drawLine(x + 14, 108, x, 126);
        }
        // Hanging stage lights under the beam.
        for (int i = 0; i < 7; i++) {
            float x = 196 + i * 68;
            g2.setColor(new Color(0x11152E));
            g2.fillRoundRect((int) x - 9, 126, 18, 12, 4, 4);
            g2.setColor(new Color(255, 244, 214, 220));
            g2.fillOval((int) x - 4, 134, 8, 4);
        }
        // Towers.
        for (int side = 0; side < 2; side++) {
            int x = side == 0 ? 160 : 618;
            g2.setPaint(new GradientPaint(x, 0, light, x + 22, 0, metal));
            g2.fillRect(x, 124, 22, 220);
            g2.setColor(new Color(9, 12, 30, 190));
            for (int y = 132; y < 336; y += 26) {
                g2.drawLine(x, y, x + 22, y + 13);
                g2.drawLine(x + 22, y, x, y + 13);
                g2.drawLine(x, y, x + 22, y);
            }
        }
    }

    private static void drawBeam(Graphics2D g2, float ox, float oy, double lean, int length,
                                 float halfAngle, Color color, int alpha) {
        double center = Math.PI / 2 + lean;
        double a1 = center - halfAngle;
        double a2 = center + halfAngle;
        float x1 = (float) (ox + Math.cos(a1) * length);
        float y1 = (float) (oy + Math.sin(a1) * length);
        float x2 = (float) (ox + Math.cos(a2) * length);
        float y2 = (float) (oy + Math.sin(a2) * length);
        float ex = (float) (ox + Math.cos(center) * length);
        float ey = (float) (oy + Math.sin(center) * length);
        Path2D beam = new Path2D.Float();
        beam.moveTo(ox, oy);
        beam.lineTo(x1, y1);
        beam.lineTo(x2, y2);
        beam.closePath();
        g2.setPaint(new LinearGradientPaint(ox, oy, ex, ey, new float[]{0f, 0.55f, 1f},
                new Color[]{new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha),
                        new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha / 3),
                        new Color(color.getRed(), color.getGreen(), color.getBlue(), 0)}));
        g2.fill(beam);
    }

    private static void drawSpeaker(Graphics2D g2, int x, int y, int w, int h) {
        g2.setPaint(new GradientPaint(x, y, new Color(0x232745), x + w, y + h, new Color(0x0A0C1E)));
        g2.fillRoundRect(x, y, w, h, 6, 6);
        g2.setColor(new Color(0x3C4268));
        g2.drawRoundRect(x, y, w, h, 6, 6);
        g2.setColor(new Color(0x060814));
        g2.fillOval(x + 6, y + 9, w - 12, 18);
        g2.fillOval(x + 4, y + 30, w - 8, 28);
        g2.setColor(new Color(0x5A6290));
        g2.drawOval(x + 6, y + 9, w - 12, 18);
        g2.drawOval(x + 4, y + 30, w - 8, 28);
    }

    private static void drawFestivalCrowd(Graphics2D g2, double t) {
        // Two rows of silhouettes: back row lighter, front row pure dark.
        drawCrowdRow(g2, t, 14, 396, 30, 9, new Color(0x0E1030), 0.55, 1);
        drawCrowdRow(g2, t, 11, 442, 38, 11, new Color(0x040612), 0.85, 2);
        g2.setColor(new Color(0x040612));
        g2.fillRect(0, 430, WIDTH, 20);
    }

    private static void drawCrowdRow(Graphics2D g2, double t, int count, float baseY, int step,
                                     int radius, Color color, double armChance, int bobCycles) {
        double rowPhase = step * 0.37;
        for (int i = 0; i < count; i++) {
            double seed = i * 1.732 + rowPhase;
            float x = (float) (10 + i * (WIDTH - 20) / (double) (count - 1) + Math.sin(seed * 3.1) * 12);
            double bob = Math.sin(TAU * t + seed * 2.3) * 5.0 * bobCycles * 0.5;
            float y = baseY + (float) bob;
            boolean armsUp = Math.abs(Math.sin(seed * 7.7)) < armChance;
            float headR = radius * (0.85f + (float) (Math.abs(Math.sin(seed)) * 0.3f));
            // Shoulders / torso.
            g2.setColor(color);
            g2.fill(new Ellipse2D.Float(x - headR * 2.2f, y + headR * 0.25f,
                    headR * 4.4f, headR * 4.6f));
            // Head.
            g2.fill(new Ellipse2D.Float(x - headR, y - headR, headR * 2, headR * 2));
            // Rim light along the top of the head.
            g2.setColor(new Color(180, 150, 255, 38));
            g2.setStroke(new BasicStroke(1.6f));
            g2.draw(new Ellipse2D.Float(x - headR, y - headR, headR * 2, headR * 2));
            if (armsUp) {
                double side = Math.sin(seed * 5.3) >= 0 ? 1 : -1;
                double sway = Math.sin(TAU * t + seed * 1.9) * 0.22;
                float sx = (float) (x + side * headR * 1.7);
                float sy = (float) (y + headR * 1.1);
                double armAngle = -Math.PI / 2 + side * (0.38 + sway);
                float handX = (float) (sx + Math.cos(armAngle) * headR * 3.1);
                float handY = (float) (sy + Math.sin(armAngle) * headR * 3.1);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(headR * 0.72f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                g2.draw(new java.awt.geom.Line2D.Float(sx, sy, handX, handY));
                // Glowstick in the hand.
                if (Math.abs(Math.sin(seed * 3.9)) > 0.25) {
                    Color stick = switch ((int) Math.abs(seed * 11) % 4) {
                        case 0 -> new Color(44, 229, 220);
                        case 1 -> new Color(255, 105, 190);
                        case 2 -> new Color(255, 208, 96);
                        default -> new Color(166, 130, 255);
                    };
                    double stickAngle = armAngle + side * 0.45;
                    float ex = (float) (handX + Math.cos(stickAngle) * headR * 2.4);
                    float ey = (float) (handY + Math.sin(stickAngle) * headR * 2.4);
                    glow(g2, handX, handY, headR * 2.4f,
                            new Color(stick.getRed(), stick.getGreen(), stick.getBlue(), 95),
                            new Color(stick.getRed(), stick.getGreen(), stick.getBlue(), 0));
                    g2.setColor(stick);
                    g2.setStroke(new BasicStroke(Math.max(2.2f, headR * 0.34f),
                            BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(new java.awt.geom.Line2D.Float(handX, handY, ex, ey));
                    g2.setColor(new Color(255, 255, 255, 220));
                    g2.fillOval((int) handX - 2, (int) handY - 2, 4, 4);
                }
            }
        }
    }

    private static void drawConfetti(Graphics2D g2, double t) {
        Random rnd = new Random(41);
        Color[] colors = {new Color(44, 229, 220), new Color(255, 105, 190),
                new Color(255, 208, 96), new Color(166, 130, 255), new Color(255, 140, 100),
                new Color(255, 255, 255)};
        for (int i = 0; i < 78; i++) {
            float x0 = rnd.nextFloat() * WIDTH;
            float y0 = rnd.nextFloat();
            float sway = 10 + rnd.nextFloat() * 26;
            double phase = rnd.nextDouble() * TAU;
            int fallCycles = 1 + rnd.nextInt(2);
            double spin = rnd.nextDouble() * TAU;
            int spinDir = rnd.nextBoolean() ? 1 : -1;
            float size = 3.5f + rnd.nextFloat() * 5f;
            boolean strip = rnd.nextBoolean();
            Color color = colors[rnd.nextInt(colors.length)];

            float y = (float) (((y0 + t * fallCycles) % 1.08) * (HEIGHT + 40)) - 20;
            float x = (float) (x0 + Math.sin(TAU * t * fallCycles + phase) * sway);
            double angle = spin + spinDir * TAU * t * (1 + spinDir * 0.5);
            // Only some pieces are in front of the crowd.
            if (y > 330 && i % 3 != 0) {
                continue;
            }
            AffineTransform old = g2.getTransform();
            g2.translate(x, y);
            g2.rotate(angle);
            float flutter = (float) Math.abs(Math.cos(TAU * t * fallCycles + phase));
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 225));
            if (strip) {
                g2.fill(new RoundRectangle2D.Float(-size * 1.3f, -size * 0.32f * flutter - 0.6f,
                        size * 2.6f, Math.max(1.4f, size * 0.64f * flutter), 1.5f, 1.5f));
            } else {
                g2.fill(new RoundRectangle2D.Float(-size * 0.6f, -size * 0.6f * flutter - 0.6f,
                        size * 1.2f, Math.max(1.4f, size * 1.2f * flutter), 1.5f, 1.5f));
            }
            g2.setTransform(old);
        }
    }

    private static void bokeh(Graphics2D g2, double t) {
        Random rnd = new Random(77);
        for (int i = 0; i < 14; i++) {
            float bx = rnd.nextFloat() * WIDTH;
            float by = 30 + rnd.nextFloat() * 250;
            float radius = 14 + rnd.nextFloat() * 34;
            double phase = rnd.nextDouble() * TAU;
            Color tint = new Color[]{
                    new Color(44, 229, 220), new Color(255, 110, 200),
                    new Color(255, 200, 110), new Color(150, 130, 255)
            }[rnd.nextInt(4)];
            float pulse = (float) (0.45 + 0.55 * (0.5 + 0.5 * Math.sin(TAU * t + phase)));
            float x = (float) (bx + Math.sin(TAU * t + phase) * 16);
            glow(g2, x, by, radius, new Color(tint.getRed(), tint.getGreen(), tint.getBlue(),
                    Math.round(30 * pulse)), new Color(tint.getRed(), tint.getGreen(),
                    tint.getBlue(), 0));
        }
    }

    // ================================================================ scene 2

    private static void renderCampusLights(Graphics2D g2, double t) {
        // Dusk sky.
        g2.setPaint(new LinearGradientPaint(0, 0, 0, HEIGHT, new float[]{0f, 0.38f, 0.66f, 0.84f, 1f},
                new Color[]{new Color(0x070B26), new Color(0x1A1750), new Color(0x4A2160),
                        new Color(0x8E3A5C), new Color(0x2A1338)}));
        g2.fillRect(0, 0, WIDTH, HEIGHT);
        glow(g2, 640, 230, 270, new Color(255, 150, 90, 55), new Color(255, 150, 90, 0));
        stars(g2, 170, 60, 1, 215, t);

        // Crescent moon.
        drawMoon(g2, 676, 70, 26);

        // Soft clouds near the horizon.
        drawCloudBand(g2, 278, 0.35f, 0.88f, new Color(255, 160, 150, 26), 0.8);
        drawCloudBand(g2, 296, 0.12f, 0.62f, new Color(255, 190, 150, 20), 0.6);

        // Distant campus buildings.
        drawSkyline(g2, 258, 72, new Color(0x121238), new Color(0xFFD27A), t, 19);

        // Ferris wheel.
        drawFerrisWheel(g2, 632, 200, 98, t);

        // Fairground plaza.
        g2.setPaint(new LinearGradientPaint(0, 318, 0, HEIGHT, new float[]{0f, 1f},
                new Color[]{new Color(0x231344), new Color(0x0A0718)}));
        g2.fillRect(0, 318, WIDTH, HEIGHT - 318);
        g2.setColor(new Color(255, 170, 110, 42));
        g2.fillRect(0, 318, WIDTH, 2);

        // Ground light reflections.
        Random reflectRnd = new Random(9);
        for (int i = 0; i < 9; i++) {
            float rx = 60 + reflectRnd.nextFloat() * 680;
            float rw = 14 + reflectRnd.nextFloat() * 24;
            Color tint = new Color[]{
                    new Color(255, 190, 100), new Color(44, 220, 220),
                    new Color(255, 110, 180), new Color(160, 130, 255)
            }[reflectRnd.nextInt(4)];
            float pulse = (float) (0.55 + 0.45 * Math.sin(TAU * t + i));
            g2.setPaint(new LinearGradientPaint(rx, 322, rx, 432, new float[]{0f, 1f},
                    new Color[]{new Color(tint.getRed(), tint.getGreen(), tint.getBlue(),
                            Math.round(42 * pulse)), new Color(tint.getRed(), tint.getGreen(),
                            tint.getBlue(), 0)}));
            g2.fillRect((int) rx, 322, (int) rw, 110);
        }

        // Stalls with striped canopies and warm lights.
        drawStall(g2, 96, 236, 138, new Color(0xE84A5F), "CHAI", t, 0.0);
        drawStall(g2, 262, 248, 132, new Color(0x2FB8B0), "SNACKS", t, 1.3);
        drawStall(g2, 424, 240, 136, new Color(0xF2A23C), "GAMES", t, 2.1);
        String[] labels = {"CHAI", "SNACKS", "GAMES"};
        // Re-draw labels above the stall roofs after everything else looks right.
        // (Drawn inside drawStall below.)

        // Bunting between the stalls.
        drawBunting(g2, -10, 182, 420, 170, 34, t, 0);
        drawBunting(g2, 380, 170, 810, 190, 30, t, 1);

        // Festoon lights strung across the plaza.
        drawFestoon(g2, -10, 52, 412, 34, 58, 34, t, 0, 0.12f);
        drawFestoon(g2, 388, 34, 810, 86, 66, 34, t, 1, 0.14f);
        drawFestoon(g2, -10, 122, 320, 96, 40, 40, t, 2, 0.10f);

        // Students strolling and chatting in silhouette.
        drawStudentSilhouette(g2, 78, 392, 1.0f, t, 0.4, true);
        drawStudentSilhouette(g2, 126, 398, 1.08f, t, 1.6, false);
        drawStudentSilhouette(g2, 214, 380, 0.78f, t, 2.2, false);
        drawStudentSilhouette(g2, 356, 384, 0.80f, t, 0.9, true);
        drawStudentSilhouette(g2, 404, 388, 0.86f, t, 3.1, false);
        drawStudentSilhouette(g2, 530, 398, 1.02f, t, 1.1, false);
        drawStudentSilhouette(g2, 584, 392, 0.94f, t, 2.7, true);

        // Foreground vignette.
        g2.setPaint(new LinearGradientPaint(0, 380, 0, HEIGHT, new float[]{0f, 1f},
                new Color[]{new Color(6, 5, 18, 0), new Color(6, 5, 18, 150)}));
        g2.fillRect(0, 380, WIDTH, 70);
        bokeh(g2, t);
    }

    private static void drawMoon(Graphics2D g2, int cx, int cy, int radius) {
        glow(g2, cx, cy, radius * 3.2f, new Color(255, 232, 180, 80), new Color(255, 232, 180, 0));
        g2.setColor(new Color(0xFFF0C4));
        g2.fillOval(cx - radius, cy - radius, radius * 2, radius * 2);
        // Carve a crescent by overpainting with the local sky tone.
        g2.setColor(new Color(0x18174E));
        g2.fillOval(cx - radius + 13, cy - radius - 5, radius * 2, radius * 2);
    }

    private static void drawCloudBand(Graphics2D g2, int y, float from, float to, Color color,
                                      double scale) {
        g2.setColor(color);
        Random rnd = new Random(y * 31L);
        for (int i = 0; i < 16; i++) {
            float cx = (from + rnd.nextFloat() * (to - from)) * WIDTH;
            float cy = y + (rnd.nextFloat() - 0.5f) * 24;
            float rw = (float) ((70 + rnd.nextFloat() * 120) * scale);
            float rh = 12 + rnd.nextFloat() * 14;
            g2.fill(new Ellipse2D.Float(cx - rw / 2, cy - rh / 2, rw, rh));
        }
    }

    private static void drawFerrisWheel(Graphics2D g2, int cx, int cy, int radius, double t) {
        glow(g2, cx, cy, radius * 1.55f, new Color(140, 120, 255, 48), new Color(140, 120, 255, 0));
        // Support legs.
        java.awt.geom.Line2D.Float legL = new java.awt.geom.Line2D.Float(cx, cy,
                cx - radius * 0.55f, 322);
        java.awt.geom.Line2D.Float legR = new java.awt.geom.Line2D.Float(cx, cy,
                cx + radius * 0.55f, 322);
        g2.setColor(new Color(0x1D1E46));
        g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(legL);
        g2.draw(legR);
        g2.setStroke(new BasicStroke(3f));
        g2.draw(new java.awt.geom.Line2D.Float(cx - radius * 0.3f, 262,
                cx + radius * 0.3f, 262));
        g2.setColor(new Color(0x3B3E7A));
        g2.setStroke(new BasicStroke(2.2f));
        g2.draw(legL);
        g2.draw(legR);

        // Half a turn per loop is seamless because the spoke and colour pattern
        // repeats every six spokes.
        double rotation = Math.PI * t;
        int spokes = 12;
        Color[] gondolaColors = {
                new Color(0xFF8F6B), new Color(0xFFC46B), new Color(44, 229, 220),
                new Color(255, 125, 168), new Color(150, 130, 255), new Color(70, 210, 180)
        };
        // Rim.
        g2.setColor(new Color(154, 164, 232, 160));
        g2.setStroke(new BasicStroke(2.6f));
        g2.drawOval(cx - radius, cy - radius, radius * 2, radius * 2);
        g2.setColor(new Color(154, 164, 232, 90));
        g2.setStroke(new BasicStroke(1.4f));
        g2.drawOval(cx - radius + 11, cy - radius + 11, (radius - 11) * 2, (radius - 11) * 2);

        // Spokes and rim bulbs.
        for (int i = 0; i < spokes; i++) {
            double angle = rotation + i * TAU / spokes - Math.PI / 2;
            float ex = (float) (cx + Math.cos(angle) * radius);
            float ey = (float) (cy + Math.sin(angle) * radius);
            g2.setColor(new Color(154, 164, 232, 120));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawLine(cx, cy, (int) ex, (int) ey);

            Color bulb = i % 2 == 0 ? new Color(255, 214, 120) : new Color(44, 229, 220);
            float twinkle = (float) (0.55 + 0.45 * Math.sin(TAU * t * 2 + i * 1.1));
            glow(g2, ex, ey, 12,
                    new Color(bulb.getRed(), bulb.getGreen(), bulb.getBlue(),
                            Math.round(120 * twinkle)),
                    new Color(bulb.getRed(), bulb.getGreen(), bulb.getBlue(), 0));
            g2.setColor(new Color(255, 250, 230, 235));
            g2.fillOval((int) ex - 2, (int) ey - 2, 4, 4);

            // Gondola hanging from the rim.
            Color cabin = gondolaColors[i % gondolaColors.length];
            float gx = ex;
            float gy = ey + 9;
            g2.setColor(new Color(20, 22, 54));
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawLine((int) ex, (int) ey, (int) gx, (int) (gy - 5));
            glow(g2, gx, gy + 2, 16,
                    new Color(cabin.getRed(), cabin.getGreen(), cabin.getBlue(), 70),
                    new Color(cabin.getRed(), cabin.getGreen(), cabin.getBlue(), 0));
            g2.setColor(cabin);
            g2.fill(new RoundRectangle2D.Float(gx - 8, gy - 5, 16, 12, 5, 5));
            g2.setColor(new Color(255, 246, 220, 190));
            g2.fill(new RoundRectangle2D.Float(gx - 5, gy - 2, 10, 4, 2, 2));
            g2.setColor(new Color(10, 12, 34, 200));
            g2.fillRect((int) gx - 9, (int) (gy + 6), 18, 2);
        }

        // Hub.
        g2.setColor(new Color(232, 236, 255));
        g2.fillOval(cx - 8, cy - 8, 16, 16);
        g2.setColor(new Color(60, 66, 130));
        g2.fillOval(cx - 4, cy - 4, 8, 8);
    }

    private static void drawStall(Graphics2D g2, int x, int y, int width, Color accent,
                                  String label, double t, double phase) {
        int counterY = y + 84;
        int bottom = 354;
        // Warm interior light.
        glow(g2, x + width / 2f, y + 48, width * 0.85f,
                new Color(255, 190, 100, 105), new Color(255, 190, 100, 0));
        g2.setColor(new Color(26, 14, 48, 235));
        g2.fillRoundRect(x + 6, y + 20, width - 12, counterY - y - 10, 8, 8);
        g2.setPaint(new LinearGradientPaint(x, y + 28, x, counterY, new float[]{0f, 1f},
                new Color[]{new Color(255, 180, 96, 170), new Color(120, 56, 70, 110)}));
        g2.fillRect(x + 12, y + 28, width - 24, counterY - y - 34);

        // Counter and front panel.
        g2.setPaint(new GradientPaint(x, counterY, new Color(0x3B1D56), x, bottom,
                new Color(0x180C2C)));
        g2.fillRoundRect(x, counterY, width, bottom - counterY, 8, 8);
        g2.setColor(accent);
        g2.fillRect(x + 2, counterY, width - 4, 4);
        g2.setColor(new Color(255, 255, 255, 26));
        for (int i = 0; i < 4; i++) {
            g2.fillRoundRect(x + 12 + i * (width - 24) / 4, counterY + 14, 16, bottom - counterY - 30,
                    4, 4);
        }
        // Posts.
        g2.setColor(new Color(0x2A1A48));
        g2.fillRect(x + 4, y + 24, 6, counterY - y - 20);
        g2.fillRect(x + width - 10, y + 24, 6, counterY - y - 20);

        // Striped scalloped canopy.
        int roofTop = y;
        int roofBottom = y + 30;
        int stripes = 8;
        float stripeW = width / (float) stripes;
        for (int i = 0; i < stripes; i++) {
            g2.setColor(i % 2 == 0 ? accent : new Color(0xFFF1DC));
            float sx = x + i * stripeW;
            Path2D stripe = new Path2D.Float();
            stripe.moveTo(sx + 8, roofTop);
            stripe.lineTo(sx + stripeW + 8, roofTop);
            stripe.lineTo(sx + stripeW, roofBottom);
            stripe.lineTo(sx, roofBottom);
            stripe.closePath();
            g2.fill(stripe);
            // Scalloped edge.
            g2.fill(new Ellipse2D.Float(sx, roofBottom - 7, stripeW, 14));
        }
        g2.setColor(new Color(10, 6, 26, 150));
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawLine(x + 8, roofTop, x + width + 8, roofTop);

        // Small bulbs along the canopy edge.
        for (int i = 0; i < stripes; i++) {
            float bx = x + (i + 0.5f) * stripeW;
            float by = roofBottom + 8;
            float twinkle = (float) (0.5 + 0.5 * Math.sin(TAU * t * 2 + i * 0.9 + phase));
            glow(g2, bx, by, 11, new Color(255, 220, 130, Math.round(60 + 90 * twinkle)),
                    new Color(255, 220, 130, 0));
            g2.setColor(new Color(255, 248, 220, 235));
            g2.fillOval((int) bx - 2, (int) by - 2, 4, 4);
        }

        // Label board.
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        FontMetrics fm = g2.getFontMetrics();
        int labelW = fm.stringWidth(label) + 20;
        int labelX = x + (width - labelW) / 2;
        g2.setColor(new Color(12, 8, 30, 210));
        g2.fill(new RoundRectangle2D.Float(labelX, roofTop - 6, labelW, 18, 12, 12));
        g2.setColor(new Color(255, 240, 214));
        g2.drawString(label, labelX + 10, roofTop + 8);

        // Counter clutter: steaming kettle / cups as tiny silhouettes.
        g2.setColor(new Color(30, 14, 44, 220));
        g2.fillRoundRect(x + width / 2 - 16, counterY - 16, 14, 16, 4, 4);
        g2.fillRoundRect(x + width / 2 + 4, counterY - 11, 9, 11, 3, 3);
        g2.fillRoundRect(x + width / 2 - 36, counterY - 10, 9, 10, 3, 3);
        // Steam wisps.
        g2.setColor(new Color(255, 245, 230, 70));
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int s = 0; s < 2; s++) {
            Path2D steam = new Path2D.Float();
            double p = (t + s * 0.5 + phase * 0.1) % 1.0;
            float baseX = x + width / 2f - 9 + s * 5;
            for (int k = 0; k <= 8; k++) {
                double q = k / 8.0;
                float sx = (float) (baseX + Math.sin(q * 6.0 + p * TAU) * 4);
                float sy = (float) (counterY - 18 - q * 26 - p * 8);
                if (k == 0) {
                    steam.moveTo(sx, sy);
                } else {
                    steam.lineTo(sx, sy);
                }
            }
            g2.draw(steam);
        }
    }

    private static void drawBunting(Graphics2D g2, float x0, float y0, float x1, float y1,
                                    float sag, double t, int seed) {
        QuadCurve2D curve = new QuadCurve2D.Float(x0, y0,
                (x0 + x1) / 2f, Math.max(y0, y1) + sag * 2, x1, y1);
        g2.setColor(new Color(12, 10, 34, 200));
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(curve);
        Color[] palette = {new Color(255, 120, 140), new Color(44, 220, 210),
                new Color(255, 205, 100), new Color(150, 130, 255)};
        int flags = 11;
        java.awt.geom.Point2D.Float prev = new java.awt.geom.Point2D.Float();
        java.awt.geom.Point2D.Float cur = new java.awt.geom.Point2D.Float();
        for (int i = 0; i <= flags; i++) {
            double p = i / (double) flags;
            evalQuad(curve, p, cur);
            if (i > 0) {
                double mid = (i - 0.5) / flags;
                java.awt.geom.Point2D.Float m = new java.awt.geom.Point2D.Float();
                evalQuad(curve, mid, m);
                double dx = cur.x - prev.x;
                double dy = cur.y - prev.y;
                double len = Math.max(1e-3, Math.hypot(dx, dy));
                double nx = -dy / len;
                double ny = dx / len;
                float size = 10f;
                double sway = Math.sin(TAU * t + i * 0.7 + seed) * 2.0;
                Path2D flag = new Path2D.Float();
                flag.moveTo(m.x - dx / len * 5, m.y - dy / len * 5);
                flag.lineTo(m.x + dx / len * 5, m.y + dy / len * 5);
                flag.lineTo(m.x + nx * size + sway, m.y + ny * size + Math.abs(sway) * 0.4 + 6);
                flag.closePath();
                Color c = palette[(i + seed) % palette.length];
                g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 215));
                g2.fill(flag);
            }
            prev.setLocation(cur.x, cur.y);
        }
    }

    private static void drawFestoon(Graphics2D g2, float x0, float y0, float x1, float y1,
                                     float sag, int bulbs, double t, int seed, float bulbSize) {
        QuadCurve2D curve = new QuadCurve2D.Float(x0, y0,
                (x0 + x1) / 2f, Math.max(y0, y1) + sag * 2f, x1, y1);
        g2.setColor(new Color(16, 14, 40, 230));
        g2.setStroke(new BasicStroke(1.8f));
        g2.draw(curve);
        Color[] palette = {
                new Color(255, 208, 110), new Color(255, 135, 120), new Color(60, 225, 220),
                new Color(255, 125, 185), new Color(170, 145, 255)
        };
        java.awt.geom.Point2D.Float point = new java.awt.geom.Point2D.Float();
        for (int i = 1; i < bulbs; i++) {
            double p = i / (double) bulbs;
            evalQuad(curve, p, point);
            Color color = palette[(i + seed) % palette.length];
            float twinkle = (float) (0.55 + 0.45 * Math.sin(TAU * t * 2 + i * 0.8 + seed * 1.7));
            float glowR = 12 + bulbSize * 46;
            glow(g2, point.x, point.y + 4, glowR,
                    new Color(color.getRed(), color.getGreen(), color.getBlue(),
                            Math.round((70 + 90 * twinkle))),
                    new Color(color.getRed(), color.getGreen(), color.getBlue(), 0));
            g2.setColor(new Color(20, 16, 42));
            g2.fillOval((int) point.x - 3, (int) point.y - 1, 6, 5);
            g2.setColor(new Color(255, 250, 232, 240));
            g2.fill(new Ellipse2D.Float(point.x - 4 * (bulbSize / 0.12f), point.y + 2,
                    8 * (bulbSize / 0.12f), 10 * (bulbSize / 0.12f)));
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 150));
            g2.fill(new Ellipse2D.Float(point.x - 3 * (bulbSize / 0.12f), point.y + 3,
                    6 * (bulbSize / 0.12f), 8 * (bulbSize / 0.12f)));
        }
    }

    private static void drawStudentSilhouette(Graphics2D g2, float x, float baseY, float scale,
                                              double t, double phase, boolean gesture) {
        float sway = (float) (Math.sin(TAU * t + phase) * 1.6) * scale;
        Color body = new Color(5, 6, 18, 240);
        g2.setColor(body);
        float headR = 8.5f * scale;
        float headY = baseY - 62 * scale + sway * 0.4f;
        // Legs / body.
        g2.fill(new RoundRectangle2D.Float(x - 10 * scale + sway, baseY - 46 * scale,
                20 * scale, 46 * scale, 12 * scale, 12 * scale));
        g2.fill(new RoundRectangle2D.Float(x - 7 * scale + sway * 0.4f, headY + headR * 0.4f,
                15 * scale, 26 * scale, 10 * scale, 10 * scale));
        g2.fill(new Ellipse2D.Float(x - headR + sway * 0.4f, headY - headR,
                headR * 2, headR * 2));
        // Hair/ponytail accent.
        g2.fill(new Ellipse2D.Float(x - headR * 1.3f + sway * 0.4f, headY - headR * 0.7f,
                headR * 0.9f, headR * 1.6f));
        // Rim light.
        g2.setColor(new Color(255, 190, 130, 46));
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(new Ellipse2D.Float(x - headR + sway * 0.4f, headY - headR,
                headR * 2, headR * 2));
        if (gesture) {
            // Raised arm holding a cup / phone with a little glow.
            double wave = Math.sin(TAU * t + phase * 1.7) * 0.18;
            float sx = x + 5 * scale + sway;
            float sy = baseY - 40 * scale;
            double angle = -Math.PI / 2 + 0.75 + wave;
            float ex = (float) (sx + Math.cos(angle) * 22 * scale);
            float ey = (float) (sy + Math.sin(angle) * 22 * scale);
            g2.setColor(body);
            g2.setStroke(new BasicStroke(6.5f * scale, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g2.draw(new java.awt.geom.Line2D.Float(sx, sy, ex, ey));
            float twinkle = (float) (0.6 + 0.4 * Math.sin(TAU * t * 2 + phase));
            glow(g2, ex, ey - 4, 11 * scale, new Color(255, 220, 140,
                    Math.round(100 * twinkle)), new Color(255, 220, 140, 0));
            g2.setColor(new Color(255, 246, 214));
            g2.fill(new RoundRectangle2D.Float(ex - 2.5f * scale, ey - 8 * scale,
                    5 * scale, 8 * scale, 2, 2));
        }
    }

    // ================================================================ scene 3

    private static void renderCulturalNight(Graphics2D g2, double t) {
        // Plum night sky.
        g2.setPaint(new LinearGradientPaint(0, 0, 0, HEIGHT, new float[]{0f, 0.42f, 0.72f, 1f},
                new Color[]{new Color(0x100725), new Color(0x2C0E3F), new Color(0x5E1B4A),
                        new Color(0x1B0A22)}));
        g2.fillRect(0, 0, WIDTH, HEIGHT);
        glow(g2, 400, 250, 380, new Color(255, 130, 80, 46), new Color(255, 130, 80, 0));
        stars(g2, 150, 50, 1, 190, t);

        // Distant temple / palace silhouette on the horizon.
        drawPalaceSkyline(g2, 268);

        // Stage backlight.
        glow(g2, 400, 292, 230, new Color(255, 150, 120, 95), new Color(255, 150, 120, 0));

        // Floating sky lanterns rising through the sky.
        drawSkyLanterns(g2, t);

        // Hanging lanterns from the top edge.
        drawHangingLantern(g2, 86, 34, 26, new Color(0xFF6B6B), t, 0.4);
        drawHangingLantern(g2, 232, 22, 19, new Color(0xFFB347), t, 1.9);
        drawHangingLantern(g2, 566, 20, 21, new Color(0xE86AA6), t, 2.8);
        drawHangingLantern(g2, 714, 38, 29, new Color(0xFF8A4C), t, 4.1);

        // Marigold garlands (torans) festooned across the top.
        drawMarigoldGarland(g2, -12, 38, 392, 18, 68, 26, t, 0);
        drawMarigoldGarland(g2, 388, 18, 824, 46, 76, 28, t, 1);
        drawMarigoldGarland(g2, 250, 8, 560, 8, 42, 18, t, 2);

        // Cultural stage deck and dancers.
        g2.setPaint(new GradientPaint(0, 296, new Color(0x34123F), 0, 336, new Color(0x180A28)));
        g2.fillRoundRect(238, 300, 324, 22, 10, 10);
        g2.setColor(new Color(255, 180, 120, 120));
        g2.fillRect(248, 300, 304, 2);
        drawDancer(g2, 336, 302, 1.0f, t, 0.0, false);
        drawDancer(g2, 462, 302, 1.0f, t, Math.PI, true);

        // Plaza floor.
        g2.setPaint(new LinearGradientPaint(0, 322, 0, HEIGHT, new float[]{0f, 1f},
                new Color[]{new Color(0x2A1034), new Color(0x090410)}));
        g2.fillRect(0, 322, WIDTH, HEIGHT - 322);

        // Rangoli with diyas on the floor.
        drawRangoli(g2, 400, 390, 172, t);

        // Seated audience silhouettes in the lower corners.
        drawSeatedAudience(g2, t);

        // Drifting golden sparkles / petals.
        drawSparkles(g2, t);

        // Foreground vignette.
        g2.setPaint(new LinearGradientPaint(0, 398, 0, HEIGHT, new float[]{0f, 1f},
                new Color[]{new Color(8, 3, 14, 0), new Color(8, 3, 14, 150)}));
        g2.fillRect(0, 398, WIDTH, 52);
    }

    private static void drawPalaceSkyline(Graphics2D g2, int baseY) {
        g2.setColor(new Color(0x130A2A));
        g2.fillRect(0, baseY, WIDTH, 70);
        // Central dome and arches.
        g2.fill(new Ellipse2D.Float(366, baseY - 30, 68, 68));
        g2.fillRect(392, baseY - 52, 16, 12);
        g2.fillRect(366, baseY + 4, 68, 32);
        // Side minarets / pillars.
        for (int x : new int[]{296, 344, 456, 504, 180, 620}) {
            int h = x == 180 || x == 620 ? 34 : 48;
            g2.fillRect(x, baseY - h, 14, h + 10);
            g2.fill(new Ellipse2D.Float(x - 3, baseY - h - 12, 20, 20));
        }
        // Warm lit arches.
        g2.setColor(new Color(255, 180, 110, 130));
        for (int i = 0; i < 5; i++) {
            float ax = 256 + i * 62;
            if (Math.abs(ax - 400) < 30) {
                continue;
            }
            g2.fill(new RoundRectangle2D.Float(ax, baseY + 2, 20, 32, 18, 18));
        }
        g2.fill(new RoundRectangle2D.Float(390, baseY - 22, 20, 40, 20, 20));
    }

    private static void drawSkyLanterns(Graphics2D g2, double t) {
        Random rnd = new Random(2026);
        for (int i = 0; i < 16; i++) {
            float x0 = 30 + rnd.nextFloat() * 740;
            float y0 = rnd.nextFloat();
            float size = 9 + rnd.nextFloat() * 15;
            double phase = rnd.nextDouble() * TAU;
            boolean magenta = i % 6 == 3;
            boolean deep = i % 7 == 5;
            // Rise once per loop with a seamless wrap.
            float y = (float) (((y0 - t + 1.0) % 1.0) * (HEIGHT + 60)) - 30;
            float x = (float) (x0 + Math.sin(TAU * t + phase) * 14);
            // Skip lanterns in the lower stage area so the rank doesn't clutter.
            if (y > 300) {
                continue;
            }
            float pulse = (float) (0.75 + 0.25 * Math.sin(TAU * 2 * t + phase));
            Color bodyTop = magenta ? new Color(0xFF9CC2) : new Color(0xFFE2A0);
            Color bodyBottom = magenta ? new Color(0xFF5A8A) : new Color(0xFF8A3C);
            float glowR = size * 3.6f;
            glow(g2, x, y, glowR,
                    new Color(255, 170, 90, Math.round(80 * pulse)),
                    new Color(255, 170, 90, 0));
            // Body: rounded paper bag / sky lantern shape.
            Shape lantern = new RoundRectangle2D.Float(x - size * 0.72f, y - size,
                    size * 1.44f, size * 2.1f, size * 0.85f, size * 0.85f);
            g2.setPaint(new LinearGradientPaint(x, y - size, x, y + size * 1.1f,
                    new float[]{0f, 0.6f, 1f}, new Color[]{
                    new Color(bodyTop.getRed(), bodyTop.getGreen(), bodyTop.getBlue(), 235),
                    new Color(bodyBottom.getRed(), bodyBottom.getGreen(), bodyBottom.getBlue(), 235),
                    new Color(255, 220, 140, 200)}));
            g2.fill(lantern);
            // Bright core near the opening.
            glow(g2, x, y + size * 0.55f, size * 0.85f,
                    new Color(255, 244, 190, Math.round(200 * pulse)),
                    new Color(255, 200, 110, 0));
            // Rib arcs.
            g2.setColor(new Color(120, 50, 30, 58));
            g2.setStroke(new BasicStroke(Math.max(1f, size * 0.07f)));
            g2.draw(new Ellipse2D.Float(x - size * 0.42f, y - size, size * 0.84f, size * 2.1f));
            g2.drawLine((int) (x - size * 0.7f), (int) (y + size * 0.95f),
                    (int) (x + size * 0.7f), (int) (y + size * 0.95f));
            if (!deep) {
                g2.setColor(new Color(255, 240, 210, 90));
                g2.setStroke(new BasicStroke(1.1f));
                g2.draw(new Ellipse2D.Float(x - size * 0.5f, y - size * 0.6f,
                        size, size * 1.2f));
            }
        }
    }

    private static void drawHangingLantern(Graphics2D g2, float x, float topY, float size,
                                           Color color, double t, double phase) {
        float sway = (float) (Math.sin(TAU * t + phase) * 5.0);
        float cx = x + sway;
        float cy = topY + size * 1.75f;
        // Hanging cord.
        g2.setColor(new Color(30, 18, 44, 220));
        g2.setStroke(new BasicStroke(1.6f));
        g2.drawLine((int) x, 0, (int) cx, (int) (cy - size));
        float pulse = (float) (0.7 + 0.3 * Math.sin(TAU * 2 * t + phase));
        glow(g2, cx, cy, size * 3.2f,
                new Color(color.getRed(), color.getGreen(), color.getBlue(),
                        Math.round(90 * pulse)),
                new Color(color.getRed(), color.getGreen(), color.getBlue(), 0));
        // Lantern body.
        g2.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), size * 1.1f,
                new float[]{0f, 0.6f, 1f}, new Color[]{
                new Color(255, 244, 206, 250),
                new Color(Math.min(255, color.getRed() + 30),
                        Math.min(255, color.getGreen() + 30),
                        Math.min(255, color.getBlue() + 30), 245),
                new Color(color.getRed(), color.getGreen(), color.getBlue(), 240)}));
        g2.fill(new Ellipse2D.Float(cx - size, cy - size * 1.05f, size * 2, size * 2.1f));
        // Caps.
        g2.setColor(new Color(0x3A1A2E));
        g2.fill(new RoundRectangle2D.Float(cx - size * 0.38f, cy - size * 1.12f,
                size * 0.76f, size * 0.24f, 4, 4));
        g2.fill(new RoundRectangle2D.Float(cx - size * 0.32f, cy + size * 0.9f,
                size * 0.64f, size * 0.2f, 4, 4));
        // Ribs.
        g2.setColor(new Color(90, 30, 30, 64));
        g2.setStroke(new BasicStroke(1.1f));
        for (int i = -1; i <= 1; i++) {
            g2.draw(new Ellipse2D.Float(cx + i * size * 0.42f - size * 0.2f, cy - size * 1.02f,
                    size * 0.4f, size * 2.04f));
        }
        // Tassel.
        float tasselSwing = (float) (Math.sin(TAU * t + phase + 0.8) * 4.0);
        g2.setColor(new Color(0xD9405A));
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine((int) cx, (int) (cy + size * 1.08f),
                (int) (cx + tasselSwing), (int) (cy + size * 1.08f + size * 0.7f));
        g2.fillOval((int) (cx + tasselSwing) - 3, (int) (cy + size * 1.08f + size * 0.7f) - 2, 6, 9);
    }

    private static void drawMarigoldGarland(Graphics2D g2, float x0, float y0, float x1, float y1,
                                            float sag, int clusters, double t, int seed) {
        QuadCurve2D curve = new QuadCurve2D.Float(x0, y0,
                (x0 + x1) / 2f, Math.max(y0, y1) + sag * 2f, x1, y1);
        g2.setColor(new Color(60, 90, 40, 200));
        g2.setStroke(new BasicStroke(1.6f));
        g2.draw(curve);
        java.awt.geom.Point2D.Float point = new java.awt.geom.Point2D.Float();
        Color orange = new Color(0xFF9A2E);
        Color yellow = new Color(0xFFCB45);
        Color leaf = new Color(0x4E8B3A);
        for (int i = 0; i <= clusters; i++) {
            double p = i / (double) clusters;
            evalQuad(curve, p, point);
            float sway = (float) (Math.sin(TAU * t + i * 0.6 + seed) * 1.4);
            float cx = point.x + sway;
            float cy = point.y + 5;
            // Leaves poking out between flowers.
            g2.setColor(leaf);
            g2.fill(new Ellipse2D.Float(cx - 9, cy + 2, 8, 4));
            g2.fill(new Ellipse2D.Float(cx + 2, cy + 2, 8, 4));
            // Flower cluster: four overlapping petals.
            Color main = i % 2 == 0 ? orange : yellow;
            Color inner = i % 2 == 0 ? yellow : orange;
            float shimmer = (float) (0.82 + 0.18 * Math.sin(TAU * 2 * t + i * 0.9 + seed));
            for (int petal = 0; petal < 6; petal++) {
                double ang = petal * TAU / 6 + i * 0.4;
                float px = (float) (cx + Math.cos(ang) * 4.2);
                float py = (float) (cy + Math.sin(ang) * 4.2);
                g2.setColor(new Color(main.getRed(), main.getGreen(), main.getBlue(),
                        Math.round(240 * shimmer)));
                g2.fill(new Ellipse2D.Float(px - 3.6f, py - 3.6f, 7.2f, 7.2f));
            }
            g2.setColor(new Color(inner.getRed(), inner.getGreen(), inner.getBlue(), 235));
            g2.fill(new Ellipse2D.Float(cx - 3.2f, cy - 3.2f, 6.4f, 6.4f));
            g2.setColor(new Color(160, 60, 20, 140));
            g2.fill(new Ellipse2D.Float(cx - 1.2f, cy - 1.2f, 2.4f, 2.4f));
        }
    }

    private static void drawDancer(Graphics2D g2, float x, float floorY, float scale, double t,
                                   double phase, boolean mirror) {
        double sway = Math.sin(TAU * t + phase) * 0.045;
        float bob = (float) (Math.sin(TAU * 2 * t + phase) * 1.5);
        Color body = new Color(12, 5, 22, 242);
        g2.setColor(body);
        // Cross-legged / bent-knee stance base.
        Path2D legs = new Path2D.Float();
        legs.moveTo(x - 22 * scale, floorY);
        legs.lineTo(x - 10 * scale, floorY - 18 * scale + bob);
        legs.lineTo(x - 2 * scale, floorY);
        legs.lineTo(x + 2 * scale, floorY);
        legs.lineTo(x + 10 * scale, floorY - 18 * scale + bob);
        legs.lineTo(x + 22 * scale, floorY);
        legs.closePath();
        g2.fill(legs);
        // Flared skirt.
        Path2D skirt = new Path2D.Float();
        float sx = (float) (x + Math.sin(sway) * 30 * scale);
        skirt.moveTo(x - 8 * scale, floorY - 42 * scale + bob);
        skirt.lineTo(x + 8 * scale, floorY - 42 * scale + bob);
        skirt.lineTo(sx + 24 * scale, floorY - 12 * scale + bob);
        skirt.lineTo(sx - 24 * scale, floorY - 12 * scale + bob);
        skirt.closePath();
        g2.fill(skirt);
        // Torso.
        g2.fill(new RoundRectangle2D.Float(x - 8 * scale, floorY - 80 * scale + bob,
                16 * scale, 42 * scale, 12 * scale, 12 * scale));
        // Head with bun.
        float headR = 8.5f * scale;
        float headY = floorY - 90 * scale + bob;
        g2.fill(new Ellipse2D.Float(x - headR, headY - headR, headR * 2, headR * 2));
        g2.fill(new Ellipse2D.Float(x - headR * 0.6f, headY - headR * 1.55f,
                headR, headR * 0.9f));
        // Arms in a graceful natyarambha pose, mirrored for the second dancer.
        double dir = mirror ? -1 : 1;
        float shoulderY = floorY - 74 * scale + bob;
        double swing = Math.sin(TAU * t + phase + 0.7) * 0.10;
        float elbowX = (float) (x + dir * 24 * scale);
        float elbowY = (float) (shoulderY + 6 * scale);
        float handX = (float) (x + dir * (44 + Math.sin(swing) * 5) * scale);
        float handY = (float) (shoulderY - 6 * scale + Math.cos(swing * 3) * 2);
        g2.setStroke(new BasicStroke(6f * scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D arm = new Path2D.Float();
        arm.moveTo(x + dir * 4 * scale, shoulderY);
        arm.lineTo(elbowX, elbowY);
        arm.lineTo(handX, handY);
        g2.draw(arm);
        // Other arm raised overhead.
        float upElbowX = (float) (x - dir * 18 * scale);
        float upElbowY = (float) (floorY - 90 * scale + bob);
        float upHandX = (float) (x - dir * (10 - Math.sin(TAU * t + phase) * 6) * scale);
        float upHandY = (float) (floorY - 112 * scale + bob);
        Path2D arm2 = new Path2D.Float();
        arm2.moveTo(x - dir * 4 * scale, shoulderY);
        arm2.lineTo(upElbowX, upElbowY);
        arm2.lineTo(upHandX, upHandY);
        g2.draw(arm2);
        // Anklet / waist rim light.
        g2.setColor(new Color(255, 200, 130, 78));
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(new java.awt.geom.Line2D.Float(x - 8 * scale, floorY - 42 * scale + bob,
                x + 8 * scale, floorY - 42 * scale + bob));
        // Subtle bell glow at hands.
        glow(g2, handX, handY, 10, new Color(255, 210, 140, 60), new Color(255, 210, 140, 0));
    }

    private static void drawRangoli(Graphics2D g2, int cx, int cy, int radius, double t) {
        float shimmer = (float) (0.86 + 0.14 * Math.sin(TAU * t));
        glow(g2, cx, cy, radius * 1.15f, new Color(255, 160, 90, Math.round(70 * shimmer)),
                new Color(255, 160, 90, 0));
        AffineTransform old = g2.getTransform();
        // Perspective squash of the floor artwork.
        g2.translate(cx, cy);
        g2.scale(1.0, 0.44);

        // Outer glow disc.
        g2.setPaint(new RadialGradientPaint(0, 0, radius, new float[]{0f, 0.55f, 1f},
                new Color[]{new Color(255, 190, 120, 80), new Color(255, 120, 80, 36),
                        new Color(255, 100, 80, 0)}));
        g2.fill(new Ellipse2D.Float(-radius, -radius, radius * 2, radius * 2));

        // Rings.
        g2.setStroke(new BasicStroke(3.2f));
        g2.setColor(new Color(255, 190, 90, Math.round(200 * shimmer)));
        g2.draw(new Ellipse2D.Float(-radius * 0.95f, -radius * 0.95f, radius * 1.9f, radius * 1.9f));
        g2.setColor(new Color(255, 230, 170, Math.round(160 * shimmer)));
        g2.setStroke(new BasicStroke(1.6f));
        g2.draw(new Ellipse2D.Float(-radius * 0.86f, -radius * 0.86f, radius * 1.72f, radius * 1.72f));

        // Outer petal ring (12 petals).
        int outerPetals = 12;
        for (int i = 0; i < outerPetals; i++) {
            double ang = i * TAU / outerPetals;
            double wave = 0.5 + 0.5 * Math.sin(TAU * 2 * t + i * 0.9);
            Color c1 = i % 2 == 0 ? new Color(0xE63950) : new Color(0xFF8C32);
            Color c2 = i % 2 == 0 ? new Color(0xFF8C32) : new Color(0xFFC857);
            Shape petal = petalShape(radius * 0.42, radius * 0.58, radius * 0.62, radius * 0.95, ang, false);
            g2.setColor(rgba(c1.getRed(), c1.getGreen(), c1.getBlue(),
                    (190 + 55 * wave) * shimmer));
            g2.fill(petal);
            g2.setColor(new Color(c2.getRed(), c2.getGreen(), c2.getBlue(), 150));
            g2.setStroke(new BasicStroke(1.6f));
            g2.draw(petal);
        }

        // Second ring of teal / green petals (12, offset half step).
        for (int i = 0; i < outerPetals; i++) {
            double ang = (i + 0.5) * TAU / outerPetals;
            Shape petal = petalShape(radius * 0.34, radius * 0.46, radius * 0.50, radius * 0.74, ang, false);
            g2.setColor(new Color(30, 190, 170, 180));
            g2.fill(petal);
            g2.setColor(new Color(160, 245, 230, 120));
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(petal);
        }

        // Inner golden petals (8).
        for (int i = 0; i < 8; i++) {
            double ang = i * TAU / 8 + 0.2;
            Shape petal = petalShape(radius * 0.22, radius * 0.32, radius * 0.34, radius * 0.52, ang, false);
            g2.setColor(new Color(255, 200, 80, 215));
            g2.fill(petal);
            g2.setColor(new Color(255, 245, 200, 180));
            g2.setStroke(new BasicStroke(1.3f));
            g2.draw(petal);
        }

        // Concentric inner rings and dot border.
        g2.setColor(new Color(255, 230, 190, 225));
        g2.fill(new Ellipse2D.Float(-radius * 0.26f, -radius * 0.26f, radius * 0.52f, radius * 0.52f));
        g2.setColor(new Color(179, 56, 106, 230));
        g2.fill(new Ellipse2D.Float(-radius * 0.20f, -radius * 0.20f, radius * 0.40f, radius * 0.40f));
        g2.setColor(new Color(255, 200, 80, 235));
        g2.fill(new Ellipse2D.Float(-radius * 0.12f, -radius * 0.12f, radius * 0.24f, radius * 0.24f));
        g2.setColor(new Color(255, 246, 214, 245));
        g2.fill(new Ellipse2D.Float(-radius * 0.05f, -radius * 0.05f, radius * 0.10f, radius * 0.10f));
        for (int i = 0; i < 24; i++) {
            double ang = i * TAU / 24;
            float r = radius * 0.90f;
            g2.setColor(new Color(255, 240, 200, 200));
            g2.fill(new Ellipse2D.Float((float) Math.cos(ang) * r - 3.4f,
                    (float) Math.sin(ang) * r - 3.4f, 6.8f, 6.8f));
        }
        g2.setTransform(old);

        // Diyas around the rangoli (ellipse-perspective positions).
        for (int i = 0; i < 8; i++) {
            double ang = i * TAU / 8 + 0.39;
            float dx = cx + (float) Math.cos(ang) * (radius + 16);
            float dy = cy + (float) Math.sin(ang) * (radius + 16) * 0.44f + 6;
            drawDiya(g2, dx, dy, t, i * 0.8);
        }
    }

    private static Shape petalShape(double innerR, double midR, double outerR, double centerR,
                                    double angle, boolean curved) {
        // Teardrop petal oriented along the given angle, built from two
        // quadratic curves per side so it stays smooth at every rotation.
        Path2D.Float path = new Path2D.Float();
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        double halfW = Math.max(4.0, (outerR - midR) * 0.42 + (midR - innerR) * 0.34);
        double[] along = {innerR, midR, centerR, outerR};
        double[] widthFactor = {0.18, 0.85, 1.0, 0.0};
        double[][] px = new double[4][2];
        double[][] py = new double[4][2];
        for (int i = 0; i < 4; i++) {
            px[i][0] = along[i] * cos;
            px[i][1] = along[i] * sin;
            double w = halfW * widthFactor[i];
            py[i][0] = px[i][0] - sin * w;
            py[i][1] = px[i][1] + cos * w;
        }
        double[][] left = new double[4][2];
        double[][] right = new double[4][2];
        for (int i = 0; i < 4; i++) {
            double w = halfW * widthFactor[i];
            left[i][0] = px[i][0] - sin * w;
            left[i][1] = px[i][1] + cos * w;
            right[i][0] = px[i][0] + sin * w;
            right[i][1] = px[i][1] - cos * w;
        }
        path.moveTo(left[0][0], left[0][1]);
        path.quadTo(left[1][0], left[1][1], left[2][0], left[2][1]);
        path.quadTo(left[3][0], left[3][1], px[3][0], px[3][1]);
        path.quadTo(right[3][0], right[3][1], right[2][0], right[2][1]);
        path.quadTo(right[1][0], right[1][1], right[0][0], right[0][1]);
        path.closePath();
        return path;
    }

    private static void drawDiya(Graphics2D g2, float x, float y, double t, double phase) {
        // Clay bowl.
        g2.setColor(new Color(0x8A4A2E));
        g2.fill(new Ellipse2D.Float(x - 11, y - 4, 22, 9));
        g2.setColor(new Color(0xC77A48));
        g2.fill(new Ellipse2D.Float(x - 9, y - 5, 18, 5));
        // Flame flicker (two cycles per loop keeps it seamless).
        double flicker = 0.78 + 0.22 * Math.sin(TAU * 3 * t + phase);
        double sway = Math.sin(TAU * 2 * t + phase * 1.7) * 1.6;
        float flameH = (float) (14 * flicker);
        float pulse = (float) (0.72 + 0.28 * Math.sin(TAU * 2 * t + phase));
        glow(g2, x, y - 10, 34, new Color(255, 190, 90, Math.round(110 * pulse)),
                new Color(255, 190, 90, 0));
        Path2D flame = new Path2D.Float();
        flame.moveTo(x, y - 4);
        flame.quadTo(x - 6, y - 4 - flameH * 0.45, x + sway, y - 4 - flameH);
        flame.quadTo(x + 6, y - 4 - flameH * 0.45, x, y - 4);
        flame.closePath();
        g2.setPaint(new LinearGradientPaint(x, y - 4 - flameH, x, y - 4, new float[]{0f, 0.6f, 1f},
                new Color[]{new Color(255, 240, 170, 245), new Color(255, 170, 60, 240),
                        new Color(255, 120, 40, 230)}));
        g2.fill(flame);
        g2.setColor(new Color(255, 252, 226, 235));
        g2.fill(new Ellipse2D.Float(x - 1.7f + (float) (sway * 0.4), y - 1 - flameH * 0.34f, 3.4f,
                flameH * 0.34f));
    }

    private static void drawSeatedAudience(Graphics2D g2, double t) {
        // Left trio.
        drawSeatedPerson(g2, 42, 438, 1.15f, t, 0.3, true);
        drawSeatedPerson(g2, 102, 448, 1.28f, t, 1.4, false);
        drawSeatedPerson(g2, 164, 440, 1.05f, t, 2.4, false);
        // Right trio.
        drawSeatedPerson(g2, 636, 440, 1.05f, t, 3.0, false);
        drawSeatedPerson(g2, 696, 448, 1.28f, t, 4.2, true);
        drawSeatedPerson(g2, 756, 438, 1.15f, t, 5.1, false);
    }

    private static void drawSeatedPerson(Graphics2D g2, float x, float baseY, float scale, double t,
                                         double phase, boolean clapping) {
        Color body = new Color(6, 2, 12, 248);
        float headR = 12 * scale;
        double bob = Math.sin(TAU * 2 * t + phase) * 1.6;
        float headY = (float) (baseY - 46 * scale + bob);
        // Shoulders / back.
        g2.setColor(body);
        g2.fill(new RoundRectangle2D.Float(x - 27 * scale, baseY - 34 * scale,
                54 * scale, 40 * scale, 30 * scale, 30 * scale));
        // Head + hair bun.
        g2.fill(new Ellipse2D.Float(x - headR, headY - headR, headR * 2, headR * 2));
        g2.fill(new Ellipse2D.Float(x - headR * 0.5f, headY - headR * 1.5f,
                headR * 1.0f, headR * 0.9f));
        // Rim light from the rangoli / stage.
        g2.setColor(new Color(255, 170, 110, 42));
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(new Ellipse2D.Float(x - headR, headY - headR, headR * 2, headR * 2));
        if (clapping) {
            // Two forearms raised together, clapping in rhythm.
            double clap = 0.5 + 0.5 * Math.sin(TAU * 4 * t + phase);
            float gap = 4 + (float) clap * 9;
            float baseX = x + 6 * scale;
            float baseY2 = baseY - 24 * scale;
            g2.setColor(body);
            g2.setStroke(new BasicStroke(6.5f * scale, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            g2.draw(new java.awt.geom.Line2D.Float(baseX - 8 * scale, baseY2,
                    x - gap, baseY - 52 * scale));
            g2.draw(new java.awt.geom.Line2D.Float(baseX + 8 * scale, baseY2,
                    x + gap, baseY - 52 * scale));
            g2.setColor(new Color(255, 200, 130, 55));
            g2.fillOval((int) (x - gap) - 4, (int) (baseY - 54 * scale), 6, 6);
            g2.fillOval((int) (x + gap) - 2, (int) (baseY - 54 * scale), 6, 6);
        }
    }

    private static void drawSparkles(Graphics2D g2, double t) {
        Random rnd = new Random(303);
        for (int i = 0; i < 46; i++) {
            float x0 = rnd.nextFloat() * WIDTH;
            float y0 = rnd.nextFloat();
            float rise = 0.25f + rnd.nextFloat() * 0.5f;
            double phase = rnd.nextDouble() * TAU;
            float size = 1.5f + rnd.nextFloat() * 2.8f;
            Color color = i % 3 == 0 ? new Color(255, 214, 120)
                    : (i % 3 == 1 ? new Color(255, 150, 90) : new Color(255, 170, 200));
            float y = (float) (((y0 - t * rise + 1.0) % 1.0) * (HEIGHT + 20)) - 10;
            float x = (float) (x0 + Math.sin(TAU * t + phase) * 18);
            float twinkle = (float) (0.35 + 0.65 * (0.5 + 0.5 * Math.sin(TAU * t * 2 + phase)));
            glow(g2, x, y, size * 4.5f,
                    new Color(color.getRed(), color.getGreen(), color.getBlue(),
                            Math.round(120 * twinkle)),
                    new Color(color.getRed(), color.getGreen(), color.getBlue(), 0));
            g2.setColor(new Color(255, 246, 220, Math.round(230 * twinkle)));
            g2.fill(new Ellipse2D.Float(x - size * 0.5f, y - size * 0.5f, size, size));
        }
    }

    // ================================================================ helpers

    private static int clampByte(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private static Color rgba(int r, int g, int b, double alpha) {
        int a = (int) Math.round(Math.max(0.0, Math.min(255.0, alpha)));
        return new Color(clampByte(r), clampByte(g), clampByte(b), a);
    }

    private static void evalQuad(QuadCurve2D curve, double p, java.awt.geom.Point2D.Float out) {
        double u = 1.0 - p;
        double x = u * u * curve.getX1() + 2 * u * p * curve.getCtrlX() + p * p * curve.getX2();
        double y = u * u * curve.getY1() + 2 * u * p * curve.getCtrlY() + p * p * curve.getY2();
        out.setLocation(x, y);
    }

    private static void stars(Graphics2D g2, int count, int seed, int cycles, int maxY, double t) {
        Random rnd = new Random(seed);
        for (int i = 0; i < count; i++) {
            float x = rnd.nextFloat() * WIDTH;
            float y = rnd.nextFloat() * maxY;
            float r = 0.6f + rnd.nextFloat() * 1.5f;
            double phase = rnd.nextDouble() * TAU;
            int starCycles = 1 + rnd.nextInt(2);
            float twinkle = (float) (0.30 + 0.70 * (0.5 + 0.5 * Math.sin(TAU * starCycles * t + phase)));
            Color tint = i % 5 == 0 ? new Color(255, 224, 190)
                    : (i % 5 == 1 ? new Color(200, 224, 255) : new Color(255, 255, 255));
            g2.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(),
                    Math.round(210 * twinkle)));
            g2.fill(new Ellipse2D.Float(x - r, y - r, r * 2, r * 2));
            if (r > 1.7f) {
                g2.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(),
                        Math.round(40 * twinkle)));
                g2.fill(new Ellipse2D.Float(x - r * 3, y - r * 3, r * 6, r * 6));
            }
        }
    }

    private static void drawSkyline(Graphics2D g2, int baseY, int height, Color color,
                                    Color window, double t, int seed) {
        Random rnd = new Random(seed * 131L);
        float x = -10;
        int index = 0;
        while (x < WIDTH) {
            float bw = 28 + rnd.nextFloat() * 52;
            float bh = height * (0.35f + rnd.nextFloat() * 0.65f);
            float top = baseY - bh;
            g2.setColor(color);
            g2.fill(new RoundRectangle2D.Float(x, top, bw, bh + 80, 4, 4));
            // Roof block on some buildings.
            if (index % 3 == 0) {
                g2.fillRect((int) (x + bw * 0.3f), (int) (top - 10), (int) (bw * 0.3f), 12);
            }
            // Warm lit windows with gentle flicker.
            int cols = Math.max(1, (int) (bw / 13));
            int rows = Math.max(1, (int) (bh / 15));
            for (int c = 0; c < cols; c++) {
                for (int r = 0; r < rows; r++) {
                    if (rnd.nextDouble() > 0.42) {
                        continue;
                    }
                    double phase = rnd.nextDouble() * TAU;
                    float glow = (float) (0.55 + 0.45 * Math.sin(TAU * t + phase + index));
                    int wx = (int) (x + 6 + c * 12);
                    int wy = (int) (top + 8 + r * 14);
                    if (wy > baseY - 8) {
                        continue;
                    }
                    g2.setColor(new Color(window.getRed(), window.getGreen(), window.getBlue(),
                            Math.round(185 * glow)));
                    g2.fill(new RoundRectangle2D.Float(wx, wy, 5.5f, 7f, 2, 2));
                }
            }
            x += bw + 4 + rnd.nextFloat() * 10;
            index++;
        }
    }

    private static void glow(Graphics2D g2, float cx, float cy, float radius, Color inner, Color outer) {
        if (radius <= 0.5f) {
            return;
        }
        Shape oldClip = g2.getClip();
        g2.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), radius,
                new float[]{0f, 1f}, new Color[]{inner, outer}));
        g2.fill(new Ellipse2D.Float(cx - radius, cy - radius, radius * 2, radius * 2));
        g2.setClip(oldClip);
    }

    private static float spacedWidth(FontMetrics fm, String text, float tracking) {
        float width = 0;
        for (int i = 0; i < text.length(); i++) {
            width += fm.charWidth(text.charAt(i));
            if (i < text.length() - 1) {
                width += tracking;
            }
        }
        return width;
    }

    private static void drawSpacedCentered(Graphics2D g2, String text, float centerX, float baseline,
                                           float tracking) {
        FontMetrics fm = g2.getFontMetrics();
        float x = centerX - spacedWidth(fm, text, tracking) / 2f;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            g2.drawString(String.valueOf(ch), x, baseline);
            x += fm.charWidth(ch) + tracking;
        }
    }

    private static void writeGif(BufferedImage[] frames, File out, int delayCentis) throws Exception {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("gif");
        if (!writers.hasNext()) {
            throw new IllegalStateException("No GIF writer available in this JRE.");
        }
        ImageWriter writer = writers.next();
        try (ImageOutputStream stream = ImageIO.createImageOutputStream(out)) {
            writer.setOutput(stream);
            ImageWriteParam param = writer.getDefaultWriteParam();
            writer.prepareWriteSequence(null);
            for (int i = 0; i < frames.length; i++) {
                BufferedImage frame = frames[i];
                ImageTypeSpecifier type = ImageTypeSpecifier.createFromRenderedImage(frame);
                IIOMetadata meta = writer.getDefaultImageMetadata(type, param);
                String format = meta.getNativeMetadataFormatName();
                IIOMetadataNode root = (IIOMetadataNode) meta.getAsTree(format);
                IIOMetadataNode gce = child(root, "GraphicControlExtension");
                if (gce == null) {
                    gce = new IIOMetadataNode("GraphicControlExtension");
                    root.appendChild(gce);
                }
                gce.setAttribute("disposalMethod", "none");
                gce.setAttribute("userInputFlag", "FALSE");
                gce.setAttribute("transparentColorFlag", "FALSE");
                gce.setAttribute("delayTime", String.valueOf(delayCentis));
                gce.setAttribute("transparentColorIndex", "0");
                if (i == 0) {
                    IIOMetadataNode extensions = child(root, "ApplicationExtensions");
                    if (extensions == null) {
                        extensions = new IIOMetadataNode("ApplicationExtensions");
                        root.appendChild(extensions);
                    }
                    IIOMetadataNode app = new IIOMetadataNode("ApplicationExtension");
                    app.setAttribute("applicationID", "NETSCAPE");
                    app.setAttribute("authenticationCode", "2.0");
                    app.setUserObject(new byte[]{0x1, 0x0, 0x0});
                    extensions.appendChild(app);
                }
                meta.setFromTree(format, root);
                writer.writeToSequence(new IIOImage(frame, null, meta), param);
            }
            writer.endWriteSequence();
        } finally {
            writer.dispose();
        }
    }

    private static IIOMetadataNode child(IIOMetadataNode root, String name) {
        for (org.w3c.dom.Node node = root.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof IIOMetadataNode meta && name.equals(meta.getNodeName())) {
                return meta;
            }
        }
        return null;
    }
}
