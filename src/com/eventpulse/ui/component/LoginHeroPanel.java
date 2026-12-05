package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * The living login hero.
 *
 * <p>By default the artwork fills the component as a full-bleed cinematic shot
 * with the brand copy and the form floating above it. A framed-poster mode is
 * also available for narrow hosts. The offline GIF uses the same full-bleed
 * cinematic motion and loops seamlessly.</p>
 *
 * <p>Both modes add drifting aurora glows, twinkling bokeh, a passing light
 * sweep, cursor parallax, click sparkles and a soft vignette. Everything is
 * pure Java 2D - no HTML, no image sequence, no extra dependency.</p>
 */
public class LoginHeroPanel extends JPanel {

    public static final String ART_PATH = "assets/login-hero.png";

    private static final int STAR_COUNT = 60;

    private static final double[] STAR_X = new double[STAR_COUNT];
    private static final double[] STAR_Y = new double[STAR_COUNT];
    private static final double[] STAR_SPEED = new double[STAR_COUNT];
    private static final double[] STAR_PHASE = new double[STAR_COUNT];
    private static final double[] STAR_SIZE = new double[STAR_COUNT];

    static {
        Random random = new Random(23);
        for (int i = 0; i < STAR_COUNT; i++) {
            STAR_X[i] = random.nextDouble();
            STAR_Y[i] = random.nextDouble();
            STAR_SPEED[i] = random.nextDouble() * 0.7 + 0.25;
            STAR_PHASE[i] = random.nextDouble() * Math.PI * 2;
            STAR_SIZE[i] = random.nextDouble() * 2.4 + 1.0;
        }
    }

    private final BufferedImage art;
    private final BufferedImage ambient;
    private final List<Mote> motes = new ArrayList<>();
    private final Random spark = new Random();
    private final Timer timer;

    private boolean fullBleed;

    private double phase;
    private float parallaxX;
    private float parallaxY;
    private float targetX;
    private float targetY;
    private long lastTick;

    public LoginHeroPanel() {
        this(false);
    }

    /**
     * @param fullBleed when true the artwork fills the whole component with a
     *                  full-bleed cinematic shot instead of a framed poster
     */
    public LoginHeroPanel(boolean fullBleed) {
        this.fullBleed = fullBleed;
        this.art = AssetLoader.load(ART_PATH);
        this.ambient = buildAmbient(art);
        setOpaque(true);
        setBackground(Theme.NAVY);
        setPreferredSize(new Dimension(580, 720));

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                if (Motion.isReduced() || getWidth() <= 0 || getHeight() <= 0) {
                    return;
                }
                float nx = (e.getX() / (float) getWidth()) * 2f - 1f;
                float ny = (e.getY() / (float) getHeight()) * 2f - 1f;
                targetX = -nx * 12f;
                targetY = -ny * 9f;
            }

            @Override
            public void mouseExited(MouseEvent e) {
                targetX = 0f;
                targetY = 0f;
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (Motion.isReduced()) {
                    return;
                }
                spawnSparkles(e.getX(), e.getY());
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        timer = new Timer(33, e -> tick());
    }

    public BufferedImage art() {
        return art;
    }

    public void setFullBleed(boolean fullBleed) {
        this.fullBleed = fullBleed;
        repaint();
    }

    public void stopAnimation() {
        timer.stop();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (!Motion.isReduced()) {
            lastTick = 0L;
            timer.start();
        }
    }

    @Override
    public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }

    private void tick() {
        if (Motion.isReduced()) {
            timer.stop();
            repaint();
            return;
        }
        long now = System.currentTimeMillis();
        double dt = lastTick == 0L ? 0.033 : Math.min(0.06, (now - lastTick) / 1000.0);
        lastTick = now;
        phase += dt;
        parallaxX += (targetX - parallaxX) * 0.08f;
        parallaxY += (targetY - parallaxY) * 0.08f;
        updateMotes(dt);
        repaint();
    }

    private void spawnSparkles(int x, int y) {
        Color[] palette = {Theme.CYAN, Theme.VIOLET, Color.WHITE, new Color(0xFFE7A3)};
        for (int i = 0; i < 16; i++) {
            double angle = spark.nextDouble() * Math.PI * 2;
            double speed = 40 + spark.nextDouble() * 130;
            Mote mote = new Mote();
            mote.x = x;
            mote.y = y;
            mote.vx = Math.cos(angle) * speed;
            mote.vy = Math.sin(angle) * speed - 40;
            mote.maxLife = 0.55 + spark.nextDouble() * 0.7;
            mote.life = mote.maxLife;
            mote.size = 2 + spark.nextDouble() * 3;
            mote.color = palette[spark.nextInt(palette.length)];
            motes.add(mote);
        }
        repaint();
    }

    private void updateMotes(double dt) {
        if (motes.isEmpty()) {
            return;
        }
        Iterator<Mote> iterator = motes.iterator();
        while (iterator.hasNext()) {
            Mote mote = iterator.next();
            mote.life -= dt;
            if (mote.life <= 0) {
                iterator.remove();
                continue;
            }
            mote.x += mote.vx * dt;
            mote.y += mote.vy * dt;
            mote.vy += 170 * dt;
            mote.vx *= 0.99;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        if (fullBleed) {
            paintCinematic(g2, getWidth(), getHeight(), phase, art, parallaxX, parallaxY);
            paintFullBleedScrims(g2, getWidth(), getHeight());
        } else if (isPosterMode()) {
            paintPosterScene(g2, getWidth(), getHeight(), phase);
        } else {
            paintCinematic(g2, getWidth(), getHeight(), phase, art, parallaxX, parallaxY);
            paintTextScrim(g2, getWidth(), getHeight(), 0.55);
        }
        paintMotes(g2);
        g2.dispose();
    }

    private boolean isPosterMode() {
        return getHeight() > 0 && getWidth() / (double) getHeight() < 1.45;
    }

    /** Area between the brand block at the top and the marketing copy at the bottom. */
    private Rectangle contentBand() {
        int width = getWidth();
        int height = getHeight();
        int top = (int) (height * 0.15);
        int bottom = (int) (height * 0.65);
        LayoutManager manager = getLayout();
        if (manager instanceof BorderLayout border) {
            Component north = border.getLayoutComponent(BorderLayout.NORTH);
            Component south = border.getLayoutComponent(BorderLayout.SOUTH);
            if (north != null && north.getHeight() > 0) {
                top = north.getY() + north.getHeight() + 24;
            }
            if (south != null && south.getHeight() > 0) {
                bottom = south.getY() - 34;
            }
        }
        if (bottom - top < height * 0.24) {
            top = (int) (height * 0.15);
            bottom = (int) (height * 0.65);
        }
        return new Rectangle(0, Math.max(0, top), width, Math.max(0, bottom - top));
    }

    private void paintPosterScene(Graphics2D g2, int w, int h, double t) {
        paintAmbient(g2, w, h, t);
        paintGlows(g2, w, h, t);
        paintStars(g2, w, h, t, 0.006);

        if (art != null) {
            paintPoster(g2, w, h, t);
        }

        paintSweep(g2, w, h, t);
        paintVignette(g2, w, h);
        paintTextScrim(g2, w, h, 0.64);
    }

    private void paintPoster(Graphics2D g2, int w, int h, double t) {
        Rectangle band = contentBand();
        double padding = Math.max(18, Math.min(w, h) * 0.045);
        double maxW = Math.max(80, w - padding * 2);
        double maxH = Math.max(80, band.height);
        double scale = Math.min(maxW / art.getWidth(), maxH / art.getHeight());

        double posterW = art.getWidth() * scale;
        double posterH = art.getHeight() * scale;
        double bob = Motion.isReduced() ? 0 : Math.sin(t * 0.55) * 4.0;
        double cx = w / 2.0 + parallaxX * 0.55;
        double cy = band.y + band.height / 2.0 + parallaxY * 0.45 + bob;
        double x = cx - posterW / 2.0;
        double y = cy - posterH / 2.0;

        float arc = (float) Math.max(14, Math.min(posterW, posterH) * 0.055);
        Shape frame = new RoundRectangle2D.Double(x, y, posterW, posterH, arc, arc);

        // Coloured bloom behind the poster.
        double bloomRadius = Math.max(posterW, posterH) * 0.62;
        g2.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cy), (float) bloomRadius,
                new float[]{0.45f, 1f},
                new Color[]{Theme.alpha(Theme.VIOLET, 118), Theme.alpha(Theme.VIOLET, 0)}));
        g2.fill(new Ellipse2D.Double(cx - bloomRadius, cy - bloomRadius,
                bloomRadius * 2, bloomRadius * 2));

        // Soft drop shadow.
        for (int i = 10; i >= 1; i--) {
            double grow = i * 2.4;
            g2.setColor(new Color(2, 5, 14, 12));
            g2.fill(new RoundRectangle2D.Double(x - grow, y - grow + 12, posterW + grow * 2,
                    posterH + grow * 2, arc + grow, arc + grow));
        }

        // The artwork itself, gently breathing inside the frame.
        Shape oldClip = g2.getClip();
        g2.clip(frame);
        double zoom = 1.0 + 0.012 * (0.5 + 0.5 * Math.sin(t * 0.22));
        double drawnW = posterW * zoom;
        double drawnH = posterH * zoom;
        g2.drawImage(art, (int) Math.round(x - (drawnW - posterW) / 2.0),
                (int) Math.round(y - (drawnH - posterH) / 2.0),
                (int) Math.round(drawnW), (int) Math.round(drawnH), null);

        // Glass highlight + moving sheen.
        g2.setPaint(new LinearGradientPaint(0f, (float) y, 0f, (float) (y + posterH * 0.55),
                new float[]{0f, 1f},
                new Color[]{new Color(255, 255, 255, 46), new Color(255, 255, 255, 0)}));
        g2.fillRect((int) Math.floor(x), (int) Math.floor(y),
                (int) Math.ceil(posterW), (int) Math.ceil(posterH * 0.55));
        paintPosterSheen(g2, x, y, posterW, posterH, t);
        g2.setClip(oldClip);

        // Luminous gradient border.
        g2.setPaint(new LinearGradientPaint((float) x, (float) y,
                (float) (x + posterW), (float) (y + posterH),
                new float[]{0f, 0.5f, 1f},
                new Color[]{Theme.alpha(Theme.CYAN, 190), Theme.alpha(Color.WHITE, 120),
                        Theme.alpha(Theme.VIOLET, 200)}));
        g2.setStroke(new BasicStroke(1.6f));
        g2.draw(frame);
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(new Color(255, 255, 255, 34));
        g2.draw(new RoundRectangle2D.Double(x + 3, y + 3, posterW - 6, posterH - 6,
                arc - 3, arc - 3));
    }

    private static void paintPosterSheen(Graphics2D g2, double x, double y,
                                         double width, double height, double t) {
        double cycle = (t * 0.11) % 1.6;
        double progress = cycle - 0.3;
        if (progress < -0.2 || progress > 1.3) {
            return;
        }
        float band = (float) (width * 0.26);
        double position = x - band + progress * (width + band * 2);
        AffineTransform old = g2.getTransform();
        g2.translate(position, y);
        g2.rotate(Math.toRadians(18));
        g2.setPaint(new LinearGradientPaint(new Point2D.Float(-band / 2f, 0f),
                new Point2D.Float(band / 2f, 0f),
                new float[]{0f, 0.5f, 1f},
                new Color[]{new Color(255, 255, 255, 0), new Color(255, 255, 255, 30),
                        new Color(255, 255, 255, 0)}));
        g2.fillRect((int) (-band / 2f), (int) (-height * 0.2),
                (int) band, (int) (height * 1.6));
        g2.setTransform(old);
    }

    private void paintAmbient(Graphics2D g2, int w, int h, double t) {
        g2.setPaint(new GradientPaint(0, 0, new Color(0x080C18), w, h, new Color(0x151A33)));
        g2.fillRect(0, 0, w, h);

        if (ambient != null) {
            double zoom = 1.18 + 0.08 * Math.sin(t * 0.06);
            double panX = Math.sin(t * 0.05) * 0.03 * w + parallaxX * 1.4;
            double panY = Math.cos(t * 0.04) * 0.025 * h + parallaxY * 1.2;
            drawCover(g2, ambient, w, h, zoom, panX, panY);
        }

        // Darken the blurred bed so the sharp poster and copy stay dominant.
        g2.setPaint(new GradientPaint(0, 0, new Color(7, 11, 22, 168),
                0, h, new Color(5, 8, 18, 226)));
        g2.fillRect(0, 0, w, h);
        g2.setColor(new Color(6, 10, 20, 96));
        g2.fillRect(0, 0, w, h);
    }

    private static void paintCinematic(Graphics2D g2, int w, int h, double t,
                                       BufferedImage art, float parX, float parY) {
        g2.setPaint(new GradientPaint(0, 0, new Color(0x080C18), w, h, new Color(0x18203C)));
        g2.fillRect(0, 0, w, h);

        if (art != null) {
            double zoom = 1.05 + 0.025 * Math.sin(t * 0.16);
            double panX = Math.sin(t * 0.07) * 0.02 * w + parX;
            double panY = Math.cos(t * 0.055) * 0.016 * h + parY;
            drawCover(g2, art, w, h, zoom, panX, panY);
        }

        paintGlows(g2, w, h, t);
        paintStars(g2, w, h, t, 0.006);
        paintSweep(g2, w, h, t);
        paintVignette(g2, w, h);
    }

    /** Full-bleed scrims keep the brand copy readable without hiding the art. */
    private static void paintFullBleedScrims(Graphics2D g2, int w, int h) {
        g2.setPaint(new LinearGradientPaint(0f, 0f, (float) (w * 0.66), 0f,
                new float[]{0f, 0.55f, 1f},
                new Color[]{new Color(5, 8, 18, 194), new Color(5, 8, 18, 96),
                        new Color(5, 8, 18, 0)}));
        g2.fillRect(0, 0, (int) (w * 0.66), h);

        g2.setPaint(new GradientPaint(0, (float) (h * 0.64), new Color(5, 8, 18, 0),
                0, h, new Color(5, 8, 18, 170)));
        g2.fillRect(0, (int) (h * 0.64), w, h);

        g2.setColor(new Color(5, 8, 18, 62));
        g2.fillRect(0, 0, w, (int) (h * 0.10));
    }

    private static void paintGlows(Graphics2D g2, int w, int h, double t) {
        paintGlow(g2, w * (0.20 + 0.05 * Math.sin(t * 0.16)),
                h * (0.18 + 0.04 * Math.cos(t * 0.12)),
                Math.min(w, h) * 0.62, Theme.VIOLET, 104);
        paintGlow(g2, w * (0.86 + 0.04 * Math.cos(t * 0.11)),
                h * (0.82 + 0.03 * Math.sin(t * 0.19)),
                Math.min(w, h) * 0.7, Theme.CYAN, 64);
    }

    private static void drawCover(Graphics2D g2, BufferedImage art, int w, int h,
                                  double zoom, double panX, double panY) {
        double scale = Math.max(w / (double) art.getWidth(), h / (double) art.getHeight()) * zoom;
        double drawW = art.getWidth() * scale;
        double drawH = art.getHeight() * scale;
        double x = (w - drawW) / 2.0 + panX;
        double y = (h - drawH) / 2.0 + panY;
        Shape oldClip = g2.getClip();
        g2.clipRect(0, 0, w, h);
        g2.drawImage(art, (int) Math.round(x), (int) Math.round(y),
                (int) Math.round(drawW), (int) Math.round(drawH), null);
        g2.setClip(oldClip);
    }

    private static void paintGlow(Graphics2D g2, double x, double y, double radius,
                                  Color color, int alpha) {
        g2.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) Math.max(1, radius),
                new float[]{0f, 1f},
                new Color[]{Theme.alpha(color, alpha), Theme.alpha(color, 0)}));
        g2.fill(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2));
    }

    private static void paintStars(Graphics2D g2, int w, int h, double t, double drift) {
        for (int i = 0; i < STAR_COUNT; i++) {
            double x = STAR_X[i] * w + Math.sin(t * STAR_SPEED[i] + STAR_PHASE[i]) * 8;
            double y = ((STAR_Y[i] - t * drift * STAR_SPEED[i]) % 1.0 + 1.0) % 1.0 * h;
            float twinkle = (float) (0.45 + 0.55 * (0.5 + 0.5 * Math.sin(t * 2.4 + STAR_PHASE[i])));
            int alpha = (int) (155 * twinkle);
            Color color = i % 3 == 0 ? Theme.CYAN : Color.WHITE;
            g2.setColor(Theme.alpha(color, Math.max(0, Math.min(255, alpha))));
            double size = STAR_SIZE[i] * (0.7 + 0.5 * twinkle);
            g2.fill(new Ellipse2D.Double(x, y, size, size));
            if (i % 11 == 0) {
                g2.setStroke(new BasicStroke(0.7f));
                g2.draw(new Ellipse2D.Double(x - size * 1.8, y - size * 1.8,
                        size * 4.4, size * 4.4));
            }
        }
    }

    private static void paintSweep(Graphics2D g2, int w, int h, double t) {
        double cycle = (t * 0.085) % 1.7;
        double progress = cycle - 0.35;
        if (progress < -0.15 || progress > 1.25) {
            return;
        }
        float band = Math.max(60f, h * 0.42f);
        float x = (float) (progress * (w + band * 1.4) - band * 0.7);
        AffineTransform old = g2.getTransform();
        g2.translate(x, 0);
        g2.rotate(Math.toRadians(17));
        g2.setPaint(new LinearGradientPaint(
                new Point2D.Float(-band / 2f, 0f), new Point2D.Float(band / 2f, 0f),
                new float[]{0f, 0.5f, 1f},
                new Color[]{new Color(255, 255, 255, 0),
                        new Color(255, 255, 255, 18),
                        new Color(255, 255, 255, 0)}));
        g2.fillRect((int) (-band / 2f), -h, (int) band, h * 3);
        g2.setTransform(old);
    }

    private static void paintVignette(Graphics2D g2, int w, int h) {
        float radius = Math.max(w, h) * 0.78f;
        g2.setPaint(new RadialGradientPaint(new Point2D.Float(w / 2f, h / 2f), radius,
                new float[]{0.5f, 1f},
                new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, 150)}));
        g2.fillRect(0, 0, w, h);
    }

    private static void paintTextScrim(Graphics2D g2, int w, int h, double startFraction) {
        int startY = (int) (h * startFraction);
        g2.setPaint(new GradientPaint(0, startY, new Color(6, 10, 20, 0),
                0, h, new Color(5, 8, 18, 214)));
        g2.fillRect(0, startY, w, h - startY);
        g2.setColor(new Color(5, 8, 18, 52));
        g2.fillRect(0, 0, w, (int) (h * 0.13));
    }

    private void paintMotes(Graphics2D g2) {
        if (motes.isEmpty()) {
            return;
        }
        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (Mote mote : motes) {
            float life = Math.max(0f, Math.min(1f, (float) (mote.life / mote.maxLife)));
            int alpha = (int) (220 * life);
            g2.setColor(Theme.alpha(mote.color, alpha));
            double size = mote.size * (0.6 + 0.4 * life);
            g2.draw(new Ellipse2D.Double(mote.x - size, mote.y - size, size * 2, size * 2));
            g2.fill(new Ellipse2D.Double(mote.x - 1.2, mote.y - 1.2, 2.4, 2.4));
        }
    }

    /** Builds a tiny copy of the artwork that can be smoothly upscaled as a blur bed. */
    private static BufferedImage buildAmbient(BufferedImage source) {
        if (source == null) {
            return null;
        }
        int thumbW = 96;
        int thumbH = Math.max(8, Math.round(thumbW * source.getHeight() / (float) source.getWidth()));
        BufferedImage small = new BufferedImage(thumbW, thumbH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = small.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(source, 0, 0, thumbW, thumbH, null);
        g2.dispose();
        return small;
    }

    /**
     * Paints one frame of the exported GIF loop. {@code u} runs from 0 to 1 so
     * every animation completes a whole number of cycles and the loop is
     * seamless.
     */
    public static void renderGifFrame(Graphics2D g2, int w, int h, double u, BufferedImage art) {
        if (w <= 0 || h <= 0) {
            return;
        }
        double tau = Math.PI * 2;
        double t = u * tau;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        g2.setPaint(new GradientPaint(0, 0, new Color(0x080C18), w, h, new Color(0x18203C)));
        g2.fillRect(0, 0, w, h);

        if (art != null) {
            // One slow push-in and drift per loop, always back where it started.
            double zoom = 1.05 + 0.03 * Math.sin(t);
            double panX = Math.sin(t) * 0.022 * w;
            double panY = Math.cos(t) * 0.016 * h;
            drawCover(g2, art, w, h, zoom, panX, panY);
        }

        paintGlow(g2, w * (0.2 + 0.06 * Math.sin(t + 0.4)),
                h * (0.18 + 0.05 * Math.cos(t)), Math.min(w, h) * 0.66, Theme.VIOLET, 112);
        paintGlow(g2, w * (0.86 + 0.05 * Math.cos(t + 1.1)),
                h * (0.82 + 0.04 * Math.sin(t)), Math.min(w, h) * 0.72, Theme.CYAN, 74);

        for (int i = 0; i < STAR_COUNT; i++) {
            double x = STAR_X[i] * w + Math.sin(t * (1 + i % 3) + STAR_PHASE[i]) * 9;
            double y = ((STAR_Y[i] + u * (1 + i % 2)) % 1.0 + 1.0) % 1.0 * h;
            float twinkle = (float) (0.5 + 0.5 * Math.sin(t * 3 + STAR_PHASE[i]));
            int alpha = (int) (150 * (0.4 + 0.6 * twinkle));
            g2.setColor(Theme.alpha(i % 3 == 0 ? Theme.CYAN : Color.WHITE,
                    Math.max(0, Math.min(255, alpha))));
            double size = STAR_SIZE[i] * (0.7 + 0.6 * twinkle);
            g2.fill(new Ellipse2D.Double(x, y, size, size));
        }

        // Two diagonal light sweeps per loop.
        double local = (u * 2) % 1.0;
        double progress = -0.25 + local * 1.5;
        float band = Math.max(70f, h * 0.34f);
        float sweepX = (float) (progress * (w + band * 1.4) - band * 0.7);
        AffineTransform old = g2.getTransform();
        g2.translate(sweepX, 0);
        g2.rotate(Math.toRadians(17));
        g2.setPaint(new LinearGradientPaint(new Point2D.Float(-band / 2f, 0f),
                new Point2D.Float(band / 2f, 0f),
                new float[]{0f, 0.5f, 1f},
                new Color[]{new Color(255, 255, 255, 0), new Color(255, 255, 255, 26),
                        new Color(255, 255, 255, 0)}));
        g2.fillRect((int) (-band / 2f), -h, (int) band, h * 3);
        g2.setTransform(old);

        paintVignette(g2, w, h);
        g2.setPaint(new GradientPaint(0, h * 0.6f, new Color(5, 9, 20, 0),
                0, h, new Color(5, 9, 20, 116)));
        g2.fillRect(0, (int) (h * 0.6), w, h);
    }

    private static final class Mote {
        private double x;
        private double y;
        private double vx;
        private double vy;
        private double life;
        private double maxLife;
        private double size;
        private Color color;
    }
}
