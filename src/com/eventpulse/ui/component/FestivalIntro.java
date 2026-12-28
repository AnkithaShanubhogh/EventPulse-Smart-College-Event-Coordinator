package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * Cinematic, pure-Java festival intro shown as a blocking glass-pane overlay
 * after sign-in, inspired by premium event landing pages: an animated montage
 * of the bundled school-event scenes, kinetic typography, film letterboxing,
 * flowing light ribbons, floating sparks, a pulsing "TAP TO ENTER" ring and an
 * original looping soundtrack synthesised by {@link FestivalMusic}.
 *
 * <p>Everything is drawn live with Java2D at ~30 fps - no HTML, no browser, no
 * video codec dependency. Clicking anywhere, pressing Enter/Space/Escape or
 * letting the short auto-enter timer run performs a light-flash transition into
 * the workspace. Music can be toggled from the pill in the bottom bar (M key)
 * and the intro itself can be disabled in Settings or replayed from the command
 * palette. Reduce motion turns the intro into a still frame (and disables
 * auto-play after sign-in).</p>
 */
public final class FestivalIntro {

    private static final int SCENE_COUNT = 3;
    private static final long SCENE_MS = 3_900L;
    private static final long CROSSFADE_MS = 480L;
    private static final long AUTO_ENTER_MS = 12_200L;
    private static final long EXIT_MS = 420L;

    private static final BackgroundPreset[] PRESETS = {
            BackgroundPreset.FESTIVAL_STAGE,
            BackgroundPreset.CAMPUS_LIGHTS,
            BackgroundPreset.CULTURAL_NIGHT
    };
    private static final String[] KICKERS = {
            "MAIN STAGE  \u00b7  FRIDAY NIGHT",
            "CAMPUS PLAZA  \u00b7  FESTIVAL EVENING",
            "OPEN-AIR THEATRE  \u00b7  CULTURAL NIGHT"
    };
    private static final String[] TITLES = {
            "CAMPUS FEST",
            "LIGHTS & STALLS",
            "CULTURAL NIGHT"
    };
    private static final String[] SUBTITLES = {
            "LIVE MUSIC  \u00b7  STAGE BEAMS  \u00b7  CONFETTI",
            "FESTIVE STALLS  \u00b7  FERRIS WHEEL  \u00b7  FRIENDS",
            "LANTERNS  \u00b7  MARIGOLDS  \u00b7  RANGOLI  \u00b7  DANCE"
    };

    private static final Color CYAN = new Color(0x2CE5DC);
    private static final Color VIOLET = new Color(0x8B7CFF);
    private static final Color GOLD = new Color(0xFFC46B);
    private static final Color CORAL = new Color(0xFF8F6B);
    private static final Color PINK = new Color(0xFF7DA8);
    private static final Color INK = new Color(4, 7, 20);
    private static final Color WARM_WHITE = new Color(255, 246, 225);

    private static volatile boolean suppressed;
    private static volatile boolean musicSuppressed;

    private FestivalIntro() {
    }

    /** Disables the intro completely (used by automated screenshot helpers). */
    public static void setSuppressed(boolean value) {
        suppressed = value;
    }

    public static boolean isSuppressed() {
        return suppressed;
    }

    /** Silences the soundtrack for this JVM without touching saved preferences. */
    public static void setMusicSuppressed(boolean value) {
        musicSuppressed = value;
    }

    /**
     * Shows the intro after sign-in when enabled and motion is not reduced.
     * Returns true when the overlay was installed.
     */
    public static boolean maybeShow(JFrame frame) {
        return maybeShow(frame, null);
    }

    public static boolean maybeShow(JFrame frame, Runnable onFinished) {
        if (frame == null || suppressed || !IntroPreferences.isEnabled() || Motion.isReduced()) {
            return false;
        }
        install(frame, onFinished);
        return true;
    }

    /** Replays the intro on demand (command palette / welcome actions). */
    public static void replay(JFrame frame) {
        if (frame == null || suppressed) {
            return;
        }
        install(frame, null);
    }

    /** True while the intro overlay owns the frame's glass pane. */
    public static boolean isShowing(JFrame frame) {
        return frame != null && frame.getGlassPane() instanceof IntroPane
                && frame.getGlassPane().isVisible();
    }

    /** Skips straight to the exit transition (used by keyboard, clicks and tests). */
    public static void skip(JFrame frame) {
        if (frame != null && frame.getGlassPane() instanceof IntroPane pane && pane.isVisible()) {
            pane.beginExit();
        }
    }

    private static void install(JFrame frame, Runnable onFinished) {
        if (isShowing(frame)) {
            return;
        }
        IntroPane pane = new IntroPane(frame, onFinished);
        frame.setGlassPane(pane);
        pane.setVisible(true);
        pane.requestFocusInWindow();
    }

    /** Full-frame overlay that owns the glass pane while the intro is active. */
    private static final class IntroPane extends JPanel implements MouseListener, MouseMotionListener {

        private final JFrame frame;
        private Runnable onFinished;
        private final GifAnimation[] scenes = new GifAnimation[SCENE_COUNT];
        private final Timer timer = new Timer(33, e -> tick());
        private final long createdNanos = System.nanoTime();
        private final Map<KeyStroke, Object> previousBindings = new LinkedHashMap<>();
        private final Map<KeyStroke, String> installedBindings = new LinkedHashMap<>();

        private boolean loaded;
        private boolean finished;
        private boolean exiting;
        private long timelineStartNanos;
        private long exitStartNanos;
        private boolean hoverSkip;
        private boolean hoverMusic;
        private FestivalMusic music;
        private boolean musicOn;

        private final int[] moteX = new int[54];
        private final int[] moteY = new int[54];
        private final float[] motePhase = new float[54];
        private final float[] moteSpeed = new float[54];
        private final float[] moteSize = new float[54];
        private final int[] moteColor = new int[54];
        private final boolean[] moteRect = new boolean[54];

        private IntroPane(JFrame frame, Runnable onFinished) {
            this.frame = frame;
            this.onFinished = onFinished;
            setOpaque(true);
            setBackground(Theme.NAVY);
            setFocusable(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(this);
            addMouseMotionListener(this);
            seedMotes();
            registerKeyBindings();
            Thread loader = new Thread(this::loadScenes, "eventpulse-intro-loader");
            loader.setDaemon(true);
            loader.start();
        }

        private void seedMotes() {
            Random random = new Random(2026);
            for (int i = 0; i < moteX.length; i++) {
                moteX[i] = random.nextInt(1000);
                moteY[i] = random.nextInt(1000);
                motePhase[i] = random.nextFloat() * (float) (Math.PI * 2);
                moteSpeed[i] = 0.45f + random.nextFloat() * 1.25f;
                moteSize[i] = 1.6f + random.nextFloat() * 3.8f;
                moteColor[i] = random.nextInt(4);
                moteRect[i] = random.nextInt(5) == 0;
            }
        }

        private void registerKeyBindings() {
            JComponent root = frame.getRootPane();
            InputMap input = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
            ActionMap actions = root.getActionMap();
            KeyStroke enter = KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0);
            KeyStroke space = KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0);
            KeyStroke escape = KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0);
            KeyStroke musicKey = KeyStroke.getKeyStroke(KeyEvent.VK_M, 0);
            AbstractAction enterAction = new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (loaded) {
                        beginExit();
                    }
                }
            };
            AbstractAction musicAction = new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    toggleMusic();
                }
            };
            installBinding(input, actions, enter, "eventpulse.intro.enter", enterAction);
            installBinding(input, actions, space, "eventpulse.intro.enter", enterAction);
            installBinding(input, actions, escape, "eventpulse.intro.enter", enterAction);
            installBinding(input, actions, musicKey, "eventpulse.intro.music", musicAction);
        }

        private void installBinding(InputMap input, ActionMap actions, KeyStroke stroke,
                                    String actionKey, AbstractAction action) {
            previousBindings.put(stroke, input.get(stroke));
            installedBindings.put(stroke, actionKey);
            input.put(stroke, actionKey);
            actions.put(actionKey, action);
        }

        private void unregisterKeyBindings() {
            if (installedBindings.isEmpty()) {
                return;
            }
            try {
                JComponent root = frame.getRootPane();
                InputMap input = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
                ActionMap actions = root.getActionMap();
                for (Map.Entry<KeyStroke, String> entry : installedBindings.entrySet()) {
                    KeyStroke stroke = entry.getKey();
                    String actionKey = entry.getValue();
                    if (actionKey.equals(input.get(stroke))) {
                        Object previous = previousBindings.get(stroke);
                        if (previous == null) {
                            input.remove(stroke);
                        } else {
                            input.put(stroke, previous);
                        }
                    }
                    actions.remove(actionKey);
                }
            } catch (RuntimeException ignored) {
                // Frame may already be disposed.
            }
            previousBindings.clear();
            installedBindings.clear();
        }

        private void loadScenes() {
            for (int i = 0; i < SCENE_COUNT; i++) {
                if (finished) {
                    return;
                }
                GifAnimation animation = null;
                try {
                    animation = GifAnimation.load(BackgroundChoice.preset(PRESETS[i]));
                } catch (Exception ignored) {
                    // The montage still works with whichever scenes decoded.
                }
                final int index = i;
                final GifAnimation loadedAnimation = animation;
                SwingUtilities.invokeLater(() -> {
                    if (finished) {
                        return;
                    }
                    scenes[index] = loadedAnimation;
                    if (index == 0) {
                        onFirstSceneReady();
                    }
                    repaint();
                });
            }
        }

        private void onFirstSceneReady() {
            if (loaded) {
                return;
            }
            loaded = true;
            timelineStartNanos = System.nanoTime();
            if (IntroPreferences.isSoundEnabled()) {
                startMusic();
            }
            ensureTimer();
            repaint();
        }

        private void startMusic() {
            if (musicSuppressed) {
                musicOn = false;
                return;
            }
            if (music == null) {
                music = new FestivalMusic();
            }
            musicOn = music.start();
        }

        private void stopMusic() {
            if (music != null) {
                music.stop();
                music = null;
            }
            musicOn = false;
        }

        private void toggleMusic() {
            if (finished || exiting) {
                return;
            }
            if (musicOn) {
                stopMusic();
                IntroPreferences.setSoundEnabled(false);
            } else {
                IntroPreferences.setSoundEnabled(true);
                startMusic();
            }
            repaint();
        }

        private void ensureTimer() {
            if (finished || Motion.isReduced()) {
                timer.stop();
                return;
            }
            if (!timer.isRunning()) {
                timer.start();
            }
        }

        private long nowMs() {
            if (!loaded) {
                return 0L;
            }
            return Math.max(0L, (System.nanoTime() - timelineStartNanos) / 1_000_000L);
        }

        private void beginExit() {
            if (finished || exiting) {
                return;
            }
            exiting = true;
            exitStartNanos = System.nanoTime();
            if (Motion.isReduced()) {
                finish();
            } else {
                repaint();
            }
        }

        private void tick() {
            if (!isShowing() || finished) {
                timer.stop();
                return;
            }
            if (exiting) {
                long elapsed = (System.nanoTime() - exitStartNanos) / 1_000_000L;
                if (elapsed >= EXIT_MS) {
                    finish();
                    return;
                }
            } else if (loaded && Motion.isReduced()) {
                timer.stop();
                return;
            } else if (loaded && nowMs() >= AUTO_ENTER_MS) {
                beginExit();
                return;
            }
            repaint();
        }

        private void finish() {
            if (finished) {
                return;
            }
            finished = true;
            timer.stop();
            stopMusic();
            unregisterKeyBindings();
            for (int i = 0; i < scenes.length; i++) {
                scenes[i] = null;
            }
            setVisible(false);
            try {
                JPanel blank = new JPanel();
                blank.setOpaque(false);
                blank.setVisible(false);
                frame.setGlassPane(blank);
            } catch (RuntimeException ignored) {
                // Frame already disposed.
            }
            Runnable callback = onFinished;
            onFinished = null;
            SwingUtilities.invokeLater(() -> {
                try {
                    frame.getContentPane().requestFocusInWindow();
                } catch (RuntimeException ignored) {
                    // Best effort focus hand-back.
                }
                if (callback != null) {
                    callback.run();
                }
            });
        }

        @Override
        public void addNotify() {
            super.addNotify();
            requestFocusInWindow();
            ensureTimer();
        }

        @Override
        public void removeNotify() {
            timer.stop();
            stopMusic();
            unregisterKeyBindings();
            super.removeNotify();
        }

        // ------------------------------------------------------------- mouse

        @Override
        public void mouseClicked(MouseEvent e) {
            if (finished || exiting || !loaded) {
                return;
            }
            Point point = e.getPoint();
            int width = getWidth();
            int height = getHeight();
            int bar = letterbox(height);
            if (musicBounds(width, height, bar).contains(point)) {
                toggleMusic();
            } else {
                beginExit();
            }
        }

        @Override
        public void mousePressed(MouseEvent e) {
            requestFocusInWindow();
        }

        @Override
        public void mouseReleased(MouseEvent e) {
        }

        @Override
        public void mouseEntered(MouseEvent e) {
        }

        @Override
        public void mouseExited(MouseEvent e) {
            if (hoverSkip || hoverMusic) {
                hoverSkip = false;
                hoverMusic = false;
                repaint();
            }
        }

        @Override
        public void mouseMoved(MouseEvent e) {
            if (!loaded) {
                return;
            }
            int width = getWidth();
            int height = getHeight();
            int bar = letterbox(height);
            boolean overSkip = skipBounds(width, height, bar).contains(e.getPoint());
            boolean overMusic = musicBounds(width, height, bar).contains(e.getPoint());
            if (overSkip != hoverSkip || overMusic != hoverMusic) {
                hoverSkip = overSkip;
                hoverMusic = overMusic;
                repaint();
            }
        }

        @Override
        public void mouseDragged(MouseEvent e) {
        }

        // ------------------------------------------------------------ painting

        @Override
        protected void paintComponent(Graphics g) {
            int width = getWidth();
            int height = getHeight();
            if (width <= 0 || height <= 0) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                if (!loaded) {
                    paintLoading(g2, width, height);
                    return;
                }
                long ms = Motion.isReduced() ? 0L : nowMs();
                paintMontage(g2, width, height, ms);
                paintChrome(g2, width, height, ms);
                if (exiting) {
                    long exitElapsed = (System.nanoTime() - exitStartNanos) / 1_000_000L;
                    float t = Math.max(0f, Math.min(1f, exitElapsed / (float) EXIT_MS));
                    int alpha = Math.round(Motion.easeInOut(t) * 245f);
                    g2.setColor(new Color(WARM_WHITE.getRed(), WARM_WHITE.getGreen(),
                            WARM_WHITE.getBlue(), Math.max(0, Math.min(255, alpha))));
                    g2.fillRect(0, 0, width, height);
                }
            } finally {
                g2.dispose();
            }
        }

        private void paintLoading(Graphics2D g2, int width, int height) {
            g2.setPaint(new GradientPaint(0, 0, new Color(6, 9, 26), width, height,
                    new Color(24, 16, 58)));
            g2.fillRect(0, 0, width, height);

            double seconds = (System.nanoTime() - createdNanos) / 1_000_000_000.0;
            g2.setPaint(new RadialGradientPaint(new Point2D.Float(width * 0.5f, height * 0.42f),
                    Math.max(width, height) * 0.55f, new float[]{0f, 1f},
                    new Color[]{new Color(121, 102, 245, 70), new Color(121, 102, 245, 0)}));
            g2.fillRect(0, 0, width, height);

            int cx = width / 2;
            int cy = (int) (height * 0.42);
            paintOrb(g2, cx, cy, 76, seconds);

            int titleSize = Math.max(34, Math.min(58, width / 22));
            Font titleFont = Theme.font(Font.BOLD, titleSize);
            drawSpacedText(g2, "EventPulse", cx, cy + 96, titleFont, Color.WHITE, 1f, 0f, true);

            Font kickerFont = Theme.font(Font.BOLD, 11);
            int dots = (int) (seconds * 3) % 4;
            String label = "SETTING THE STAGE" + ".".repeat(Math.max(1, dots));
            drawTrackedText(g2, label, cx, cy + 132, kickerFont, new Color(0xD9E2FF), 0.85f, 3.6f);

            // Indeterminate progress rail.
            int railW = 240;
            int railX = cx - railW / 2;
            int railY = cy + 164;
            g2.setColor(new Color(255, 255, 255, 28));
            g2.fillRoundRect(railX, railY, railW, 4, 4, 4);
            float sweep = (float) ((seconds * 0.55) % 1.0);
            int highlightW = 86;
            int highlightX = railX + Math.round((railW + highlightW) * sweep) - highlightW;
            Shape oldClip = g2.getClip();
            g2.clipRect(railX, railY, railW, 4);
            g2.setPaint(new LinearGradientPaint(highlightX, 0, highlightX + highlightW, 0,
                    new float[]{0f, 0.5f, 1f}, new Color[]{new Color(44, 229, 220, 0),
                    new Color(139, 124, 255, 255), new Color(44, 229, 220, 0)}));
            g2.fillRect(highlightX, railY, highlightW, 4);
            g2.setClip(oldClip);

            drawTrackedText(g2, "PURE JAVA  \u00b7  NO HTML  \u00b7  NO BROWSER", cx,
                    height - 34, Theme.font(Font.BOLD, 8), new Color(255, 255, 255, 120),
                    0.9f, 2.2f);
        }

        private void paintOrb(Graphics2D g2, int cx, int cy, int diameter, double seconds) {
            paintOrb(g2, cx, cy, diameter, seconds, true);
        }

        private void paintOrb(Graphics2D g2, int cx, int cy, int diameter, double seconds,
                              boolean orbit) {
            int radius = diameter / 2;
            float pulse = (float) (0.5 + 0.5 * Math.sin(seconds * 3.4));
            g2.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), radius * 2.1f,
                    new float[]{0f, 0.55f, 1f},
                    new Color[]{new Color(44, 229, 220, 70), new Color(139, 124, 255, 38),
                            new Color(139, 124, 255, 0)}));
            g2.fill(new Ellipse2D.Float(cx - radius * 2.1f, cy - radius * 2.1f,
                    radius * 4.2f, radius * 4.2f));
            g2.setPaint(new RadialGradientPaint(new Point2D.Float(cx - radius * 0.3f, cy - radius * 0.35f),
                    radius * 1.25f, new float[]{0f, 0.55f, 1f},
                    new Color[]{new Color(0xC8C0FF), VIOLET, new Color(0x1B2250)}));
            g2.fillOval(cx - radius, cy - radius, diameter, diameter);
            g2.setColor(new Color(255, 255, 255, 70));
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawOval(cx - radius, cy - radius, diameter, diameter);
            if (orbit) {
                g2.setColor(new Color(255, 255, 255, (int) (60 + 70 * pulse)));
                g2.setStroke(new BasicStroke(2.2f));
                int orbitRadius = radius + 16 + Math.round(pulse * 8);
                g2.drawOval(cx - orbitRadius, cy - orbitRadius, orbitRadius * 2, orbitRadius * 2);
            }

            String glyph = "EP";
            Font font = Theme.font(Font.BOLD, Math.max(16, (int) (radius * 0.78)));
            FontMetrics fm = g2.getFontMetrics(font);
            g2.setFont(font);
            g2.setColor(Color.WHITE);
            int tx = cx - fm.stringWidth(glyph) / 2;
            int ty = cy + (fm.getAscent() - fm.getDescent()) / 2;
            g2.drawString(glyph, tx, ty);
        }

        private void paintMontage(Graphics2D g2, int width, int height, long ms) {
            int sceneIndex = (int) ((ms / SCENE_MS) % SCENE_COUNT);
            long into = ms % SCENE_MS;
            double progress = into / (double) SCENE_MS;
            double zoom = 1.035 + 0.028 * progress;

            GifAnimation current = sceneAt(sceneIndex);
            GifAnimation previous = sceneAt((sceneIndex + SCENE_COUNT - 1) % SCENE_COUNT);

            g2.setColor(new Color(6, 9, 24));
            g2.fillRect(0, 0, width, height);

            if (previous != null && current != null && previous != current && into < CROSSFADE_MS) {
                paintScene(g2, previous, ms, width, height, zoom + 0.02, 1f);
                float alpha = Math.min(1f, into / (float) CROSSFADE_MS);
                alpha = alpha * alpha * (3f - 2f * alpha);
                paintScene(g2, current, ms, width, height, zoom, alpha);
            } else if (current != null) {
                paintScene(g2, current, ms, width, height, zoom, 1f);
            } else {
                g2.setPaint(new GradientPaint(0, 0, new Color(10, 14, 44), width, height,
                        new Color(52, 28, 96)));
                g2.fillRect(0, 0, width, height);
            }

            // Cinematic scrims and vignette.
            g2.setColor(new Color(4, 7, 20, 42));
            g2.fillRect(0, 0, width, height);
            float vignetteRadius = Math.max(width, height) * 0.78f;
            g2.setPaint(new RadialGradientPaint(new Point2D.Float(width * 0.5f, height * 0.45f),
                    vignetteRadius, new float[]{0.32f, 0.72f, 1f},
                    new Color[]{new Color(3, 5, 16, 0), new Color(3, 5, 16, 96),
                            new Color(2, 4, 13, 205)}));
            g2.fillRect(0, 0, width, height);

            g2.setPaint(new GradientPaint(0, height * 0.24f, new Color(3, 5, 16, 0),
                    0, height * 0.52f, new Color(3, 5, 16, 120)));
            g2.fillRect(0, (int) (height * 0.24), width, (int) (height * 0.34));
            g2.setPaint(new GradientPaint(0, height * 0.52f, new Color(3, 5, 16, 120),
                    0, height * 0.78f, new Color(3, 5, 16, 15)));
            g2.fillRect(0, (int) (height * 0.52), width, (int) (height * 0.3));

            paintLightSweep(g2, width, height, ms);
            paintRibbons(g2, width, height, ms);
            paintMotes(g2, width, height, ms);
            paintSceneTitle(g2, width, height, sceneIndex, into);
            paintLetterbox(g2, width, height);
        }

        private GifAnimation sceneAt(int index) {
            if (scenes[index] != null) {
                return scenes[index];
            }
            for (int offset = 1; offset < SCENE_COUNT; offset++) {
                int candidate = (index - offset + SCENE_COUNT) % SCENE_COUNT;
                if (scenes[candidate] != null) {
                    return scenes[candidate];
                }
            }
            return null;
        }

        private void paintScene(Graphics2D g2, GifAnimation animation, long ms, int width, int height,
                                double zoom, float alpha) {
            if (animation == null || alpha <= 0f) {
                return;
            }
            BufferedImage frame = animation.frameAt(ms);
            int imageW = frame.getWidth();
            int imageH = frame.getHeight();
            if (imageW <= 0 || imageH <= 0) {
                return;
            }
            double scale = Math.max(width / (double) imageW, height / (double) imageH) * zoom;
            double drawW = imageW * scale;
            double drawH = imageH * scale;
            int x = (int) Math.round((width - drawW) / 2.0);
            int y = (int) Math.round((height - drawH) / 2.0);
            Composite old = g2.getComposite();
            if (alpha < 0.999f) {
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                        Math.max(0f, Math.min(1f, alpha))));
            }
            g2.drawImage(frame, x, y, (int) Math.round(drawW), (int) Math.round(drawH), null);
            g2.setComposite(old);
        }

        private void paintLightSweep(Graphics2D g2, int width, int height, long ms) {
            float cycle = (ms % 6200L) / 6200f;
            float sweepX = -0.25f * width + cycle * 1.5f * width;
            float band = Math.max(120f, width * 0.11f);
            LinearGradientPaint paint = new LinearGradientPaint(sweepX - band, 0, sweepX + band, height,
                    new float[]{0f, 0.5f, 1f}, new Color[]{new Color(255, 255, 255, 0),
                    new Color(190, 230, 255, 16), new Color(255, 255, 255, 0)});
            g2.setPaint(paint);
            Path2D path = new Path2D.Double();
            path.moveTo(sweepX - band, 0);
            path.lineTo(sweepX, 0);
            path.lineTo(sweepX + band * 1.4, height);
            path.lineTo(sweepX + band * 0.4, height);
            path.closePath();
            g2.fill(path);
        }

        private void paintRibbons(Graphics2D g2, int width, int height, long ms) {
            double t = ms / 1000.0;
            Color[] colors = {new Color(44, 229, 220), new Color(139, 124, 255),
                    new Color(255, 196, 107), new Color(255, 125, 168)};
            for (int ribbon = 0; ribbon < colors.length; ribbon++) {
                Path2D path = new Path2D.Double();
                double baseY = height * (0.705 + ribbon * 0.044);
                double amplitude = height * (0.022 + ribbon * 0.004);
                double phase = t * (0.55 + ribbon * 0.11) + ribbon * 1.3;
                int steps = 28;
                for (int i = 0; i <= steps; i++) {
                    double p = i / (double) steps;
                    double x = -40 + p * (width + 80);
                    double y = baseY
                            + Math.sin(p * Math.PI * 2.6 + phase) * amplitude
                            + Math.sin(p * Math.PI * 5.1 - phase * 0.6) * amplitude * 0.35;
                    if (i == 0) {
                        path.moveTo(x, y);
                    } else {
                        path.lineTo(x, y);
                    }
                }
                Color color = colors[ribbon];
                g2.setStroke(new BasicStroke(18f - ribbon * 2f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 16));
                g2.draw(path);
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 78));
                g2.draw(path);
            }
        }

        private void paintMotes(Graphics2D g2, int width, int height, long ms) {
            Color[] palette = {CYAN, VIOLET, GOLD, new Color(248, 250, 255)};
            double t = ms / 1000.0;
            for (int i = 0; i < moteX.length; i++) {
                double nx = moteX[i] / 1000.0;
                double ny = moteY[i] / 1000.0;
                double swayX = Math.sin(t * moteSpeed[i] + motePhase[i]) * 0.022;
                double swayY = Math.cos(t * moteSpeed[i] * 0.8 + motePhase[i] * 1.7) * 0.028;
                float x = (float) ((nx + swayX + 1.0) % 1.0 * width);
                float y = (float) ((ny + swayY + 1.0) % 1.0 * height);
                float twinkle = 0.30f + 0.70f * (0.5f + 0.5f * (float) Math.sin(
                        t * (1.5 + moteSpeed[i]) + motePhase[i] * 3.1));
                Color color = palette[moteColor[i] % palette.length];
                float size = moteSize[i];
                if (moteRect[i]) {
                    AffineTransform old = g2.getTransform();
                    g2.rotate(t * moteSpeed[i] * 0.9 + motePhase[i], x, y);
                    g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(),
                            Math.round(115 * twinkle)));
                    g2.fillRoundRect(Math.round(x - size), Math.round(y - size * 0.55f),
                            Math.round(size * 2.2f), Math.round(size * 1.1f),
                            Math.round(size), Math.round(size));
                    g2.setTransform(old);
                } else {
                    float radius = size * (0.8f + 0.5f * twinkle);
                    g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(),
                            Math.round(175 * twinkle)));
                    g2.fill(new Ellipse2D.Float(x - radius, y - radius, radius * 2, radius * 2));
                    g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(),
                            Math.round(45 * twinkle)));
                    g2.fill(new Ellipse2D.Float(x - radius * 2.2f, y - radius * 2.2f,
                            radius * 4.4f, radius * 4.4f));
                }
            }
        }

        private void paintSceneTitle(Graphics2D g2, int width, int height, int sceneIndex, long into) {
            float in = smooth(180f, 760f, into);
            float out = 1f - smooth(SCENE_MS - 560f, SCENE_MS - 70f, into);
            float alpha = in * out;
            if (alpha <= 0.01f) {
                return;
            }
            float rise = (1f - Motion.easeOutCubic(in)) * 28f;
            float centerX = width / 2f;
            Color accent = switch (sceneIndex) {
                case 1 -> GOLD;
                case 2 -> CORAL;
                default -> CYAN;
            };
            Color second = switch (sceneIndex) {
                case 1 -> CYAN;
                case 2 -> PINK;
                default -> VIOLET;
            };

            int kickerY = (int) (height * 0.355f + rise);
            Font kickerFont = Theme.font(Font.BOLD, 11);
            String kicker = KICKERS[sceneIndex];
            float kickerWidth = trackedWidth(g2, kicker, kickerFont, 3.8f);
            drawTrackedText(g2, kicker, centerX, kickerY, kickerFont,
                    mix(accent, Color.WHITE, 0.2f), alpha, 3.8f);
            float lineY = kickerY - 4;
            float lineGap = 16;
            float lineW = Math.max(30, Math.min(84, (width - kickerWidth) * 0.18f));
            paintFadingLine(g2, centerX - kickerWidth / 2f - lineGap - lineW, lineY, lineW,
                    mix(accent, Color.WHITE, 0.3f), alpha, true);
            paintFadingLine(g2, centerX + kickerWidth / 2f + lineGap, lineY, lineW,
                    mix(accent, Color.WHITE, 0.3f), alpha, false);

            int titleSize = Math.max(42, Math.min(104, (int) (width * 0.071f)));
            Font titleFont = Theme.font(Font.BOLD, titleSize);
            int titleY = (int) (height * 0.535f + rise);
            drawDisplayTitle(g2, TITLES[sceneIndex], centerX, titleY, titleFont,
                    mix(Color.WHITE, accent, 0.12f), accent, alpha, accent);

            int subtitleY = (int) (height * 0.605f + rise * 0.6f);
            drawTrackedText(g2, SUBTITLES[sceneIndex], centerX, subtitleY,
                    Theme.font(Font.BOLD, 12), new Color(245, 248, 255), alpha * 0.9f, 2.8f);

            // Intro brand tagline directly above the call to action.
            drawTrackedText(g2, "EVENTPULSE  \u00b7  COLLEGE EVENT COORDINATOR", centerX,
                    (int) (height * 0.665f + rise * 0.4f), Theme.font(Font.BOLD, 9),
                    mix(second, Color.WHITE, 0.55f), alpha * 0.85f, 2.4f);
        }

        private void paintLetterbox(Graphics2D g2, int width, int height) {
            int bar = letterbox(height);
            g2.setColor(new Color(4, 6, 16, 238));
            g2.fillRect(0, 0, width, bar);
            g2.fillRect(0, height - bar, width, bar);
            g2.setPaint(new LinearGradientPaint(0, 0, width, 0, new float[]{0f, 0.5f, 1f},
                    new Color[]{new Color(44, 229, 220, 70), new Color(139, 124, 255, 55),
                            new Color(255, 196, 107, 70)}));
            g2.fillRect(0, bar - 1, width, 1);
            g2.fillRect(0, height - bar, width, 1);
        }

        private void paintChrome(Graphics2D g2, int width, int height, long ms) {
            int bar = letterbox(height);
            int barCenterY = bar / 2;

            // Brand mark in the top bar (compact orb, no orbiting ring so it
            // never crowds the wordmark or clips the letterbox bar).
            int orbDiameter = 20;
            int orbX = 28;
            paintOrb(g2, orbX + orbDiameter / 2, barCenterY, orbDiameter, ms / 1000.0, false);
            Font brandFont = Theme.font(Font.BOLD, 15);
            g2.setFont(brandFont);
            FontMetrics brandMetrics = g2.getFontMetrics();
            int brandX = orbX + orbDiameter + 10;
            int brandY = barCenterY + (brandMetrics.getAscent() - brandMetrics.getDescent()) / 2;
            g2.setColor(new Color(4, 7, 20, 150));
            g2.drawString("EventPulse", brandX + 1, brandY + 1);
            g2.setColor(Color.WHITE);
            g2.drawString("EventPulse", brandX, brandY);
            Font tagFont = Theme.font(Font.BOLD, 8);
            String tag = "FESTIVAL INTRO";
            float tagTracking = 2.2f;
            float tagCenterX = brandX + brandMetrics.stringWidth("EventPulse") + 18
                    + trackedWidth(g2, tag, tagFont, tagTracking) / 2f;
            drawTrackedText(g2, tag, tagCenterX, brandY - 1, tagFont,
                    new Color(255, 255, 255, 150), 1f, tagTracking);

            // Skip pill, top-right.
            Rectangle skip = skipBounds(width, height, bar);
            paintPill(g2, skip, hoverSkip, "SKIP INTRO  \u203a\u203a", GOLD);

            // Scene chapter dots, bottom-right.
            int dotCenterY = height - bar / 2;
            int dotX = width - 32;
            int sceneIndex = (int) ((ms / SCENE_MS) % SCENE_COUNT);
            for (int i = SCENE_COUNT - 1; i >= 0; i--) {
                boolean active = i == sceneIndex;
                int dotW = active ? 24 : 7;
                int dotH = 7;
                int x = dotX - dotW;
                int y = dotCenterY - dotH / 2;
                g2.setColor(active ? CYAN : new Color(255, 255, 255, 70));
                g2.fillRoundRect(x, y, dotW, dotH, dotH, dotH);
                if (active) {
                    g2.setColor(new Color(44, 229, 220, 55));
                    g2.fillRoundRect(x - 3, y - 3, dotW + 6, dotH + 6, dotH + 6, dotH + 6);
                }
                dotX = x - 8;
            }

            // Music pill, bottom-left.
            Rectangle musicRect = musicBounds(width, height, bar);
            String musicLabel = musicOn ? "MUSIC ON" : "MUSIC OFF";
            paintMusicPill(g2, musicRect, hoverMusic, musicLabel, musicOn);

            // Call to action: pulsing ring + TAP TO ENTER.
            int cx = width / 2;
            int cy = height - bar - 132;
            double seconds = ms / 1000.0;
            float pulse = 0.5f + 0.5f * (float) Math.sin(seconds * 4.2);
            int baseRadius = 30;

            g2.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), 104,
                    new float[]{0f, 0.45f, 1f}, new Color[]{new Color(44, 229, 220, 70),
                    new Color(139, 124, 255, 36), new Color(139, 124, 255, 0)}));
            g2.fill(new Ellipse2D.Float(cx - 104, cy - 104, 208, 208));

            for (int ripple = 0; ripple < 2; ripple++) {
                float rippleT = (((ms % 1700L) / 1700f) + ripple * 0.5f) % 1f;
                float radius = baseRadius + rippleT * 46f;
                int rippleAlpha = Math.round((1f - rippleT) * 110f);
                g2.setColor(new Color(44, 229, 220, Math.max(0, rippleAlpha)));
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(new Ellipse2D.Float(cx - radius, cy - radius, radius * 2, radius * 2));
            }

            int radius = baseRadius + Math.round(pulse * 2.5f);
            g2.setColor(new Color(10, 15, 40, 150));
            g2.fill(new Ellipse2D.Float(cx - radius, cy - radius, radius * 2, radius * 2));
            g2.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), radius,
                    new float[]{0f, 1f}, new Color[]{new Color(44, 229, 220, 52),
                    new Color(139, 124, 255, 18)}));
            g2.fill(new Ellipse2D.Float(cx - radius, cy - radius, radius * 2, radius * 2));
            g2.setPaint(new LinearGradientPaint(cx - radius, cy - radius, cx + radius, cy + radius,
                    new float[]{0f, 0.5f, 1f}, new Color[]{CYAN, VIOLET, GOLD}));
            g2.setStroke(new BasicStroke(2.8f));
            g2.draw(new Ellipse2D.Float(cx - radius, cy - radius, radius * 2, radius * 2));

            // Play chevron inside the ring.
            Path2D chevron = new Path2D.Double();
            chevron.moveTo(cx - 6, cy - 10);
            chevron.lineTo(cx + 10, cy);
            chevron.lineTo(cx - 6, cy + 10);
            chevron.closePath();
            g2.setColor(new Color(255, 255, 255, 235));
            g2.fill(chevron);

            drawTrackedText(g2, "TAP TO ENTER", cx, cy + 76, Theme.font(Font.BOLD, 13),
                    Color.WHITE, 1f, 3.8f);
            drawTrackedText(g2, "CLICK ANYWHERE  \u00b7  PRESS ENTER  \u00b7  AUTO-ENTERS SOON", cx,
                    cy + 96, Theme.font(Font.BOLD, 8), new Color(230, 236, 255, 170), 0.9f, 1.8f);
        }

        private void paintPill(Graphics2D g2, Rectangle bounds, boolean hovered, String text,
                               Color accent) {
            Shape shape = new RoundRectangle2D.Float(bounds.x, bounds.y, bounds.width, bounds.height,
                    bounds.height, bounds.height);
            g2.setColor(new Color(255, 255, 255, hovered ? 46 : 20));
            g2.fill(shape);
            g2.setColor(hovered ? accent : new Color(255, 255, 255, 60));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(shape);
            g2.setFont(Theme.font(Font.BOLD, 9));
            FontMetrics fm = g2.getFontMetrics();
            int textW = fm.stringWidth(text);
            int tx = bounds.x + (bounds.width - textW) / 2;
            int ty = bounds.y + (bounds.height - fm.getHeight()) / 2 + fm.getAscent();
            g2.setColor(Color.WHITE);
            g2.drawString(text, tx, ty);
        }

        private void paintMusicPill(Graphics2D g2, Rectangle bounds, boolean hovered,
                                    String text, boolean playing) {
            Shape shape = new RoundRectangle2D.Float(bounds.x, bounds.y, bounds.width, bounds.height,
                    bounds.height, bounds.height);
            g2.setColor(new Color(255, 255, 255, hovered ? 44 : 18));
            g2.fill(shape);
            g2.setColor(hovered ? CYAN : new Color(255, 255, 255, 55));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(shape);

            int iconX = bounds.x + 14;
            int iconY = bounds.y + bounds.height / 2;
            drawNoteIcon(g2, iconX, iconY, playing);

            g2.setFont(Theme.font(Font.BOLD, 8));
            FontMetrics fm = g2.getFontMetrics();
            int tx = bounds.x + 32;
            int ty = bounds.y + (bounds.height - fm.getHeight()) / 2 + fm.getAscent();
            g2.setColor(new Color(255, 255, 255, playing ? 235 : 160));
            g2.drawString(text, tx, ty);
        }

        private static void drawNoteIcon(Graphics2D g2, int x, int y, boolean playing) {
            g2.setColor(playing ? CYAN : new Color(255, 255, 255, 140));
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            // Two stave lines / equaliser feel with note heads and stems.
            g2.fillOval(x - 5, y + 2, 6, 5);
            g2.fillOval(x + 3, y, 6, 5);
            g2.drawLine(x + 1, y + 3, x + 1, y - 8);
            g2.drawLine(x + 9, y + 1, x + 9, y - 10);
            g2.drawLine(x + 1, y - 8, x + 9, y - 10);
            if (!playing) {
                g2.setColor(new Color(255, 140, 150, 220));
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(x - 6, y - 11, x + 12, y + 8);
            }
        }

        private void paintFadingLine(Graphics2D g2, float startX, float y, float width,
                                     Color color, float alpha, boolean leftToRight) {
            float endX = startX + width;
            LinearGradientPaint paint = leftToRight
                    ? new LinearGradientPaint(startX, y, endX, y, new float[]{0f, 1f},
                    new Color[]{withAlpha(color, 0f), withAlpha(color, alpha * 0.8f)})
                    : new LinearGradientPaint(startX, y, endX, y, new float[]{0f, 1f},
                    new Color[]{withAlpha(color, alpha * 0.8f), withAlpha(color, 0f)});
            g2.setPaint(paint);
            g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new java.awt.geom.Line2D.Float(startX, y, endX, y));
        }

        // ------------------------------------------------------ text helpers

        private static float trackedWidth(Graphics2D g2, String text, Font font, float tracking) {
            g2.setFont(font);
            FontMetrics fm = g2.getFontMetrics();
            float width = 0;
            for (int i = 0; i < text.length(); i++) {
                width += fm.charWidth(text.charAt(i));
                if (i < text.length() - 1) {
                    width += tracking;
                }
            }
            return width;
        }

        private static void drawTrackedText(Graphics2D g2, String text, float centerX, float baselineY,
                                            Font font, Color color, float alpha, float tracking) {
            if (alpha <= 0.01f) {
                return;
            }
            g2.setFont(font);
            FontMetrics fm = g2.getFontMetrics();
            float width = trackedWidth(g2, text, font, tracking);
            float x = centerX - width / 2f;
            Color fill = withAlpha(color, alpha * (color.getAlpha() / 255f));
            // Soft drop shadow for legibility over busy artwork.
            g2.setColor(new Color(2, 4, 14, Math.round(130 * alpha)));
            float sx = x;
            for (int i = 0; i < text.length(); i++) {
                char ch = text.charAt(i);
                g2.drawString(String.valueOf(ch), sx + 1, baselineY + 2);
                sx += fm.charWidth(ch) + tracking;
            }
            g2.setColor(fill);
            float px = x;
            for (int i = 0; i < text.length(); i++) {
                char ch = text.charAt(i);
                g2.drawString(String.valueOf(ch), px, baselineY);
                px += fm.charWidth(ch) + tracking;
            }
        }

        private static void drawSpacedText(Graphics2D g2, String text, float centerX, float baselineY,
                                           Font font, Color color, float alpha, float tracking,
                                           boolean glow) {
            if (glow) {
                TextLayout layout = new TextLayout(text, font, g2.getFontRenderContext());
                Shape outline = layout.getOutline(null);
                java.awt.geom.Rectangle2D bounds = outline.getBounds();
                AffineTransform move = AffineTransform.getTranslateInstance(
                        centerX - bounds.getWidth() / 2f - bounds.getX(), baselineY);
                Shape placed = move.createTransformedShape(outline);
                g2.setColor(new Color(2, 4, 14, 150));
                g2.fill(AffineTransform.getTranslateInstance(0, 4).createTransformedShape(placed));
                g2.setColor(withAlpha(CYAN, 0.30f * alpha));
                g2.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(placed);
                g2.setPaint(new LinearGradientPaint(0, baselineY - font.getSize(), 0, baselineY,
                        new float[]{0f, 1f}, new Color[]{Color.WHITE, color}));
                g2.fill(placed);
            } else {
                drawTrackedText(g2, text, centerX, baselineY, font, color, alpha, tracking);
            }
        }

        private static void drawDisplayTitle(Graphics2D g2, String text, float centerX, float baselineY,
                                             Font font, Color from, Color to, float alpha,
                                             Color glowColor) {
            if (alpha <= 0.01f) {
                return;
            }
            FontRenderContext frc = g2.getFontRenderContext();
            TextLayout layout = new TextLayout(text, font, frc);
            java.awt.geom.Rectangle2D bounds = layout.getBounds();
            float x = centerX - (float) bounds.getWidth() / 2f - (float) bounds.getX();
            Shape placed = layout.getOutline(AffineTransform.getTranslateInstance(x, baselineY));

            Shape shadow = AffineTransform.getTranslateInstance(0, 7).createTransformedShape(placed);
            g2.setColor(new Color(2, 4, 14, Math.round(150 * alpha)));
            g2.fill(shadow);

            g2.setColor(withAlpha(glowColor, 0.26f * alpha));
            g2.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(placed);

            float left = (float) bounds.getMinX() + x;
            float width = Math.max(1f, (float) bounds.getWidth());
            g2.setPaint(new LinearGradientPaint(left, baselineY - font.getSize(), left + width,
                    baselineY + font.getSize() * 0.2f, new float[]{0f, 0.55f, 1f},
                    new Color[]{withAlpha(from, alpha), withAlpha(mix(from, to, 0.62f), alpha),
                            withAlpha(to, alpha)}));
            g2.fill(placed);

            // Crisp top highlight line for a polished marquee feel.
            g2.setColor(new Color(255, 255, 255, Math.round(70 * alpha)));
            g2.setStroke(new BasicStroke(1.1f));
            g2.draw(placed);
        }

        // ---------------------------------------------------------- geometry

        private static int letterbox(int height) {
            return Math.max(34, Math.round(height * 0.044f));
        }

        private static Rectangle skipBounds(int width, int height, int bar) {
            int pillW = 124;
            int pillH = 28;
            return new Rectangle(width - 26 - pillW, Math.max(3, (bar - pillH) / 2), pillW, pillH);
        }

        private static Rectangle musicBounds(int width, int height, int bar) {
            int pillW = 132;
            int pillH = 28;
            return new Rectangle(26, height - bar + Math.max(2, (bar - pillH) / 2), pillW, pillH);
        }
    }

    // -------------------------------------------------------------- utilities

    private static float smooth(float edge0, float edge1, float value) {
        if (edge1 <= edge0) {
            return value >= edge1 ? 1f : 0f;
        }
        float t = Math.max(0f, Math.min(1f, (value - edge0) / (edge1 - edge0)));
        return t * t * (3f - 2f * t);
    }

    private static Color mix(Color a, Color b, float amount) {
        float t = Math.max(0f, Math.min(1f, amount));
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    private static Color withAlpha(Color color, float alpha) {
        int a = Math.round(Math.max(0f, Math.min(1f, alpha)) * color.getAlpha());
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), a);
    }
}
