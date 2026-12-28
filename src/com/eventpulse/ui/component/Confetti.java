package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A short Java2D confetti burst used to celebrate a successful registration,
 * attendance save or account creation. It installs itself as the frame glass
 * pane, never blocks clicks and removes itself when the particles settle.
 */
public final class Confetti {

    private Confetti() {
    }

    /** Fires a burst above the given component. Safe to call from any screen. */
    public static void burst(Component anchor) {
        if (anchor == null || Motion.isReduced()) {
            return;
        }
        Window window = SwingUtilities.getWindowAncestor(anchor);
        if (!(window instanceof RootPaneContainer container)) {
            return;
        }
        ConfettiLayer layer;
        Component glass = container.getGlassPane();
        if (glass instanceof ConfettiLayer existing) {
            layer = existing;
        } else if (glass != null && glass.isVisible()) {
            // Another overlay (such as the festival intro) owns the glass pane
            // right now; never replace it or the intro would disappear.
            return;
        } else {
            layer = new ConfettiLayer();
            container.setGlassPane(layer);
        }
        Point origin = new Point(0, 0);
        try {
            origin = SwingUtilities.convertPoint(anchor, anchor.getWidth() / 2,
                    anchor.getHeight() / 3, layer);
        } catch (RuntimeException ignored) {
            // Fall back to the layer centre below.
        }
        layer.setVisible(true);
        layer.burst(origin.x, origin.y);
    }

    /** Transparent overlay that paints and animates the particles. */
    public static final class ConfettiLayer extends JPanel {

        private final List<Particle> particles = new ArrayList<>();
        private final Random random = new Random();
        private final Timer timer;

        public ConfettiLayer() {
            setOpaque(false);
            setFocusable(false);
            setVisible(false);
            timer = new Timer(16, e -> tick());
        }

        @Override
        public boolean contains(int x, int y) {
            // Let every mouse event pass through to the real workspace.
            return false;
        }

        public void burst(int originX, int originY) {
            particles.clear();
            int width = Math.max(getWidth(), 600);
            int height = Math.max(getHeight(), 500);
            int x = originX > 0 ? originX : width / 2;
            int y = originY > 0 ? originY : (int) (height * 0.35);
            Color[] palette = {
                    Theme.VIOLET, Theme.CYAN, Theme.SUCCESS, Theme.WARNING,
                    new Color(0xF472B6), Color.WHITE
            };
            for (int i = 0; i < 150; i++) {
                double angle = random.nextDouble() * Math.PI * 2;
                double speed = 3.4 + random.nextDouble() * 8.2;
                particles.add(new Particle(
                        x + random.nextGaussian() * 24,
                        y + random.nextGaussian() * 12,
                        Math.cos(angle) * speed,
                        Math.sin(angle) * speed - 3.2,
                        4 + random.nextDouble() * 5,
                        70 + random.nextInt(50),
                        random.nextDouble() * Math.PI,
                        (random.nextDouble() - 0.5) * 0.34,
                        palette[random.nextInt(palette.length)]));
            }
            if (!timer.isRunning()) {
                timer.start();
            }
        }

        private void tick() {
            int height = getHeight();
            particles.removeIf(p -> {
                p.vy += 0.19;
                p.vx *= 0.995;
                p.x += p.vx;
                p.y += p.vy;
                p.rotation += p.spin;
                p.life--;
                return p.life <= 0 || p.y > height + 40;
            });
            if (particles.isEmpty()) {
                timer.stop();
                setVisible(false);
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (particles.isEmpty()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            for (Particle p : particles) {
                float alpha = Math.min(1f, p.life / 28f);
                g2.setColor(new Color(p.color.getRed(), p.color.getGreen(), p.color.getBlue(),
                        (int) (255 * alpha)));
                double cos = Math.cos(p.rotation);
                double sin = Math.sin(p.rotation);
                int w = (int) p.size;
                int h = (int) Math.max(2, p.size * 0.55);
                int[] xs = {
                        (int) (p.x + cos * w / 2), (int) (p.x - sin * h / 2),
                        (int) (p.x - cos * w / 2), (int) (p.x + sin * h / 2)
                };
                int[] ys = {
                        (int) (p.y + sin * w / 2), (int) (p.y + cos * h / 2),
                        (int) (p.y - sin * w / 2), (int) (p.y - cos * h / 2)
                };
                g2.fillPolygon(xs, ys, 4);
            }
            g2.dispose();
        }

        private static final class Particle {
            private double x;
            private double y;
            private double vx;
            private double vy;
            private final double size;
            private int life;
            private double rotation;
            private final double spin;
            private final Color color;

            private Particle(double x, double y, double vx, double vy, double size, int life,
                             double rotation, double spin, Color color) {
                this.x = x;
                this.y = y;
                this.vx = vx;
                this.vy = vy;
                this.size = size;
                this.life = life;
                this.rotation = rotation;
                this.spin = spin;
                this.color = color;
            }
        }
    }
}
