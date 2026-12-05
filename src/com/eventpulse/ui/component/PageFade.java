package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;

import javax.swing.JComponent;
import javax.swing.JLayer;
import javax.swing.Timer;
import javax.swing.plaf.LayerUI;
import java.awt.AlphaComposite;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * A very short fade between workspace pages. It is applied as a {@link JLayer}
 * around the content card layout rather than the frame glass pane, so it never
 * clashes with the confetti overlay. The new page washes in from the theme
 * background over a fraction of a second, which makes navigation feel smooth
 * without delaying the user.
 */
public final class PageFade {

    private PageFade() {
    }

    /** Wraps a view in a fade-capable layer. */
    public static JLayer<JComponent> wrap(JComponent view) {
        JLayer<JComponent> layer = new JLayer<>(view, new FadeUI());
        layer.setOpaque(false);
        return layer;
    }

    /** Plays the fade once; safe to call on the event dispatch thread. */
    public static void play(JLayer<?> layer) {
        if (Motion.isReduced()) {
            return;
        }
        if (layer != null && layer.getUI() instanceof FadeUI ui) {
            ui.start(layer);
        }
    }

    private static final class FadeUI extends LayerUI<JComponent> {

        private static final int DURATION = 200;
        private static final float PEAK = 0.92f;

        private Timer timer;
        private long startedAt;
        private float alpha;

        private void start(JLayer<?> layer) {
            if (timer != null && timer.isRunning()) {
                timer.stop();
            }
            startedAt = System.currentTimeMillis();
            alpha = PEAK;
            timer = new Timer(16, e -> {
                float progress = (System.currentTimeMillis() - startedAt) / (float) DURATION;
                if (progress >= 1f) {
                    timer.stop();
                    alpha = 0f;
                } else {
                    float eased = 1f - (1f - progress) * (1f - progress);
                    alpha = PEAK * (1f - eased);
                }
                layer.repaint();
            });
            timer.start();
            layer.repaint();
        }

        @Override
        public void paint(Graphics g, JComponent c) {
            super.paint(g, c);
            if (alpha <= 0.002f || c.getWidth() <= 0 || c.getHeight() <= 0) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setComposite(AlphaComposite.SrcOver.derive(Math.min(1f, alpha)));
            g2.setColor(Theme.BACKGROUND);
            g2.fillRect(0, 0, c.getWidth(), c.getHeight());
            g2.dispose();
        }
    }
}
