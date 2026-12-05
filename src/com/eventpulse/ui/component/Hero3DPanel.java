package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Interactive 3D-style hero built with pure Java 2D: a lit, rotating glass cube
 * with perspective, orbit rings, floating particles and a soft reflection.
 * Drag with the mouse to rotate it. No JavaFX or extra dependency is required.
 */
public class Hero3DPanel extends JPanel {

    private static final int[][] FACES = {
            {0, 1, 2, 3}, {4, 5, 6, 7}, {0, 1, 5, 4},
            {2, 3, 7, 6}, {1, 2, 6, 5}, {0, 3, 7, 4}
    };

    private static final double[][] VERTICES = {
            {-1, -1, -1}, {1, -1, -1}, {1, 1, -1}, {-1, 1, -1},
            {-1, -1, 1}, {1, -1, 1}, {1, 1, 1}, {-1, 1, 1}
    };

    private final Timer timer;
    private final List<Particle> particles = new ArrayList<>();
    private double rotationX = 0.48;
    private double rotationY = 0.65;
    private double phase;
    private double dragX;
    private double dragY;
    private double dragStartRotationX;
    private double dragStartRotationY;
    private boolean dragging;

    public Hero3DPanel() {
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        Random random = new Random(19);
        for (int i = 0; i < 22; i++) {
            particles.add(new Particle(
                    random.nextDouble() * Math.PI * 2,
                    random.nextDouble() * 1.4 - 0.2,
                    random.nextDouble() * 1.1 + 0.6,
                    random.nextDouble() * 4.2 + 1.4,
                    random.nextDouble() > 0.45 ? Theme.CYAN : Theme.VIOLET));
        }

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragging = true;
                dragX = e.getX();
                dragY = e.getY();
                dragStartRotationX = rotationX;
                dragStartRotationY = rotationY;
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!dragging) {
                    return;
                }
                rotationY = dragStartRotationY + (e.getX() - dragX) * 0.011;
                rotationX = clamp(dragStartRotationX + (e.getY() - dragY) * 0.009, -1.15, 1.15);
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragging = false;
                setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        timer = new Timer(33, e -> {
            phase += 0.028;
            if (!dragging) {
                rotationY += 0.006;
                rotationX += Math.sin(phase * 0.7) * 0.0011;
            }
            repaint();
        });
        timer.start();
    }

    public void stopAnimation() {
        timer.stop();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        g2.setPaint(new GradientPaint(0, 0, Theme.NAVY, getWidth(), getHeight(), Theme.INDIGO));
        g2.fillRect(0, 0, getWidth(), getHeight());
        paintGlow(g2, getWidth() * 0.2, getHeight() * 0.18, 260, Theme.VIOLET, 95);
        paintGlow(g2, getWidth() * 0.88, getHeight() * 0.84, 300, Theme.CYAN, 55);
        paintGrid(g2);

        double cx = getWidth() / 2.0;
        double cy = getHeight() / 2.0 + 8;
        double scale = Math.min(getWidth(), getHeight()) * 0.27;

        paintOrbits(g2, cx, cy, scale);
        paintParticles(g2, cx, cy, scale);
        paintCube(g2, cx, cy, scale);
        paintReflection(g2, cx, cy, scale);

        g2.dispose();
        super.paintComponent(g);
    }

    private void paintGlow(Graphics2D g2, double x, double y, double radius, Color color, int alpha) {
        float[] fractions = {0f, 1f};
        Color[] colors = {Theme.alpha(color, alpha), Theme.alpha(color, 0)};
        g2.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) radius,
                fractions, colors));
        g2.fill(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2));
    }

    private void paintGrid(Graphics2D g2) {
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(new Color(255, 255, 255, 12));
        int horizon = (int) (getHeight() * 0.62);
        for (int i = 0; i < 10; i++) {
            int y = horizon + (int) Math.pow(i, 1.55) * 8;
            if (y < getHeight()) {
                g2.drawLine(0, y, getWidth(), y);
            }
        }
        for (int i = -8; i <= 8; i++) {
            int x = getWidth() / 2 + i * 56;
            g2.drawLine(getWidth() / 2, horizon, x, getHeight());
        }
    }

    private void paintOrbits(Graphics2D g2, double cx, double cy, double scale) {
        g2.setStroke(new BasicStroke(1.4f));
        for (int i = 0; i < 3; i++) {
            double radius = scale * (1.55 + i * 0.22);
            double squash = 0.32 + i * 0.06;
            g2.setColor(i == 1 ? Theme.alpha(Theme.CYAN, 105) : Theme.alpha(Theme.VIOLET, 85));
            g2.draw(new Ellipse2D.Double(cx - radius, cy - radius * squash,
                    radius * 2, radius * 2 * squash));
        }

        // Small satellites travelling on the outer rings.
        for (int i = 0; i < 2; i++) {
            double angle = phase * (1.1 + i * 0.4) + i * Math.PI;
            double rx = scale * (1.55 + i * 0.22);
            double ry = rx * (0.32 + i * 0.06);
            double x = cx + Math.cos(angle) * rx;
            double y = cy + Math.sin(angle) * ry;
            paintGlow(g2, x, y, 26, i == 0 ? Theme.CYAN : Theme.VIOLET, 160);
            g2.setColor(i == 0 ? Theme.CYAN : Theme.VIOLET);
            g2.fill(new Ellipse2D.Double(x - 4, y - 4, 8, 8));
        }
    }

    private void paintParticles(Graphics2D g2, double cx, double cy, double scale) {
        for (Particle particle : particles) {
            double angle = particle.angle + phase * particle.speed;
            double x3 = Math.cos(angle) * particle.radius;
            double z3 = Math.sin(angle) * particle.radius;
            double y3 = particle.height + Math.sin(phase * 1.6 + particle.angle) * 0.16;
            Projected projected = project(x3, y3, z3, cx, cy, scale * 0.9);
            int alpha = (int) (60 + 110 * ((projected.z + 2) / 4));
            paintGlow(g2, projected.x, projected.y, 12, particle.color, Math.min(150, alpha));
            g2.setColor(Theme.alpha(particle.color, Math.min(220, alpha + 30)));
            double size = 2.2 + (projected.z + 2) * 0.7;
            g2.fill(new Ellipse2D.Double(projected.x - size / 2, projected.y - size / 2, size, size));
        }
    }

    private void paintCube(Graphics2D g2, double cx, double cy, double scale) {
        double[][] rotated = new double[8][3];
        for (int i = 0; i < 8; i++) {
            double[] point = rotate(VERTICES[i][0], VERTICES[i][1], VERTICES[i][2]);
            rotated[i] = point;
        }
        Projected[] projected = new Projected[8];
        for (int i = 0; i < 8; i++) {
            projected[i] = project(rotated[i][0], rotated[i][1], rotated[i][2], cx, cy, scale);
        }

        List<Face> faces = new ArrayList<>();
        for (int i = 0; i < FACES.length; i++) {
            int[] face = FACES[i];
            double depth = 0;
            for (int index : face) {
                depth += rotated[index][2];
            }
            faces.add(new Face(face, depth / face.length, i));
        }
        faces.sort(Comparator.comparingDouble(f -> f.depth));

        for (Face face : faces) {
            int[] indices = face.indices;
            int[] xs = new int[indices.length];
            int[] ys = new int[indices.length];
            for (int j = 0; j < indices.length; j++) {
                xs[j] = (int) Math.round(projected[indices[j]].x);
                ys[j] = (int) Math.round(projected[indices[j]].y);
            }
            int light = (int) Math.max(18, Math.min(90, 60 - face.depth * 26));
            Color tint = face.index % 2 == 0 ? Theme.VIOLET : Theme.CYAN;
            g2.setColor(Theme.alpha(tint, light));
            g2.fillPolygon(xs, ys, xs.length);
            g2.setColor(Theme.alpha(tint, 170));
            g2.setStroke(new BasicStroke(1.25f));
            g2.drawPolygon(xs, ys, xs.length);
        }

        for (Projected point : projected) {
            g2.setColor(new Color(255, 255, 255, 200));
            g2.fill(new Ellipse2D.Double(point.x - 2.2, point.y - 2.2, 4.4, 4.4));
        }
    }

    private void paintReflection(Graphics2D g2, double cx, double cy, double scale) {
        double y = cy + scale * 1.48;
        g2.setPaint(new GradientPaint((float) (cx - scale), (float) y, Theme.alpha(Theme.CYAN, 42),
                (float) (cx + scale), (float) y, Theme.alpha(Theme.VIOLET, 0)));
        g2.fill(new Ellipse2D.Double(cx - scale, y, scale * 2, scale * 0.34));
        g2.setColor(Theme.alpha(Theme.CYAN, 38));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new Ellipse2D.Double(cx - scale * 0.8, y + 4, scale * 1.6, scale * 0.22));
    }

    private double[] rotate(double x, double y, double z) {
        double cosY = Math.cos(rotationY);
        double sinY = Math.sin(rotationY);
        double x1 = x * cosY - z * sinY;
        double z1 = x * sinY + z * cosY;

        double cosX = Math.cos(rotationX);
        double sinX = Math.sin(rotationX);
        double y1 = y * cosX - z1 * sinX;
        double z2 = y * sinX + z1 * cosX;
        return new double[]{x1, y1, z2};
    }

    private Projected project(double x, double y, double z, double cx, double cy, double scale) {
        double perspective = 3.3 / (3.3 + z);
        return new Projected(cx + x * scale * perspective, cy + y * scale * perspective, z);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private record Particle(double angle, double height, double radius, double speed, Color color) {
    }

    private record Projected(double x, double y, double z) {
    }

    private record Face(int[] indices, double depth, int index) {
    }
}
