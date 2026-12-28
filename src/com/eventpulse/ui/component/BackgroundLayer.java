package com.eventpulse.ui.component;

import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.function.Consumer;

/**
 * Workspace backdrop that paints the chosen school-event GIF/image full-bleed
 * behind the header and content cards. A layered cinematic scrim keeps header
 * copy and tables readable on top of bright festival artwork.
 *
 * <p>When no artwork is selected (or loading fails) it falls back to the live
 * {@link AuroraPanel} backdrop. Animated GIFs only repaint when the active
 * frame changes, pause when hidden or when {@link Motion#isReduced()} is on,
 * and redraw the first frame for reduce-motion users.</p>
 */
public class BackgroundLayer extends AuroraPanel {

    private static final int TICK_MS = 60;
    private static final Color VEIL = new Color(6, 10, 28, 74);
    private static final Color EDGE_DARK = new Color(5, 8, 24);

    private final Timer timer = new Timer(TICK_MS, e -> tick());
    private final Runnable settingsListener = () -> {
        if (SwingUtilities.isEventDispatchThread()) {
            applyChoice(BackgroundSettings.current());
        } else {
            SwingUtilities.invokeLater(() -> applyChoice(BackgroundSettings.current()));
        }
    };
    private final Consumer<Boolean> motionListener = reduced -> {
        Runnable update = this::onMotionPreferenceChanged;
        if (SwingUtilities.isEventDispatchThread()) {
            update.run();
        } else {
            SwingUtilities.invokeLater(update);
        }
    };

    private BackgroundChoice choice = BackgroundChoice.none();
    private GifAnimation animation;
    private String loadError;
    private boolean initialized;
    private boolean attached;
    private int paintedFrameIndex = -1;
    private long cycleStartNanos = System.nanoTime();

    public BackgroundLayer() {
        this(null);
    }

    public BackgroundLayer(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                cycleStartNanos = System.nanoTime();
                paintedFrameIndex = -1;
                updateTimer();
            }

            @Override
            public void componentHidden(ComponentEvent e) {
                timer.stop();
            }
        });
        applyChoice(BackgroundSettings.current());
    }

    public BackgroundChoice choice() {
        return choice;
    }

    /** True when artwork is loaded and will be painted instead of the aurora. */
    public boolean hasArtwork() {
        return animation != null;
    }

    public boolean isAnimated() {
        return animation != null && animation.isAnimated() && !Motion.isReduced();
    }

    /** Decode/validation error for the current choice, or null when healthy. */
    public String loadError() {
        return loadError;
    }

    /**
     * Switches the painted artwork. Called automatically when preferences
     * change; also useful for previews and tests.
     */
    public void applyChoice(BackgroundChoice next) {
        BackgroundChoice safe = next == null ? BackgroundChoice.none() : next;
        if (initialized && safe.equals(choice)) {
            return;
        }
        initialized = true;
        choice = safe;
        animation = null;
        loadError = null;
        if (!safe.isNone()) {
            try {
                animation = GifAnimation.load(safe);
            } catch (IOException ex) {
                loadError = ex.getMessage();
            }
        }
        cycleStartNanos = System.nanoTime();
        paintedFrameIndex = -1;
        updateTimer();
        repaint();
    }

    @Override
    protected boolean driftEnabled() {
        return animation == null;
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (!attached) {
            BackgroundSettings.addListener(settingsListener);
            Motion.addListener(motionListener);
            attached = true;
        }
        cycleStartNanos = System.nanoTime();
        paintedFrameIndex = -1;
        updateTimer();
        // isShowing() can flip to true one event-queue turn after addNotify.
        SwingUtilities.invokeLater(this::updateTimer);
    }

    @Override
    public void removeNotify() {
        timer.stop();
        if (attached) {
            BackgroundSettings.removeListener(settingsListener);
            Motion.removeListener(motionListener);
            attached = false;
        }
        super.removeNotify();
    }

    private void updateTimer() {
        boolean shouldRun = isShowing()
                && animation != null
                && animation.isAnimated()
                && !Motion.isReduced();
        if (shouldRun) {
            if (!timer.isRunning()) {
                timer.start();
            }
        } else if (timer.isRunning()) {
            timer.stop();
        }
    }

    private void onMotionPreferenceChanged() {
        cycleStartNanos = System.nanoTime();
        paintedFrameIndex = -1;
        updateTimer();
        repaint();
    }

    private long elapsedMs() {
        return Math.max(0L, (System.nanoTime() - cycleStartNanos) / 1_000_000L);
    }

    private void tick() {
        if (!isShowing() || animation == null || !animation.isAnimated() || Motion.isReduced()) {
            timer.stop();
            return;
        }
        int index = animation.frameIndexAt(elapsedMs());
        if (index != paintedFrameIndex) {
            paintedFrameIndex = index;
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (animation == null || getWidth() <= 0 || getHeight() <= 0) {
            super.paintComponent(g);
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            int width = getWidth();
            int height = getHeight();
            BufferedImage frame = (animation.isAnimated() && !Motion.isReduced())
                    ? animation.frameAt(elapsedMs())
                    : animation.firstFrame();
            paintCover(g2, frame, width, height);
            paintScrim(g2, width, height);
        } finally {
            g2.dispose();
        }
    }

    /** Draws the image aspect-filled ("cover") and centred, cropping overflow. */
    static void paintCover(Graphics2D g2, BufferedImage image, int width, int height) {
        int imageW = image.getWidth();
        int imageH = image.getHeight();
        if (imageW <= 0 || imageH <= 0 || width <= 0 || height <= 0) {
            return;
        }
        double scale = Math.max(width / (double) imageW, height / (double) imageH);
        double drawW = imageW * scale;
        double drawH = imageH * scale;
        int x = (int) Math.round((width - drawW) / 2.0);
        int y = (int) Math.round((height - drawH) / 2.0);
        g2.drawImage(image, x, y, (int) Math.round(drawW), (int) Math.round(drawH), null);
    }

    private static void paintScrim(Graphics2D g2, int width, int height) {
        g2.setColor(VEIL);
        g2.fillRect(0, 0, width, height);

        int topHeight = Math.min(290, Math.max(130, (int) (height * 0.36)));
        g2.setPaint(new GradientPaint(0, 0, new Color(5, 8, 24, 205),
                0, topHeight, new Color(5, 8, 24, 18)));
        g2.fillRect(0, 0, width, topHeight);

        int bottomHeight = Math.min(250, Math.max(130, (int) (height * 0.28)));
        g2.setPaint(new GradientPaint(0, height - bottomHeight, new Color(5, 8, 24, 0),
                0, height, new Color(5, 8, 24, 175)));
        g2.fillRect(0, height - bottomHeight, width, bottomHeight);

        // Soft shade where the dark sidebar meets the artwork.
        g2.setPaint(new GradientPaint(0, 0, new Color(5, 8, 24, 90),
                78, 0, new Color(5, 8, 24, 0)));
        g2.fillRect(0, 0, 78, height);

        // Vignette on the far edge keeps chips and buttons readable.
        g2.setPaint(new GradientPaint(width - 120, 0, new Color(5, 8, 24, 0),
                width, 0, new Color(5, 8, 24, 80)));
        g2.fillRect(Math.max(0, width - 120), 0, Math.min(120, width), height);
    }
}
