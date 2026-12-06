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
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Interactive 3D hologram core built with pure Java 2D: a faceted outer 3D
 * octahedron, a counter-rotating inner cube, true 3D tilted orbital rings with
 * depth-sorted satellites, momentum drag physics and click shockwaves.
 */
public class Hero3DPanel extends JPanel {

    private static final int[][] CUBE_FACES = {
            {0, 1, 2, 3}, {4, 5, 6, 7}, {0, 1, 5, 4},
            {2, 3, 7, 6}, {1, 2, 6, 5}, {0, 3, 7, 4}
    };

    private static final double[][] CUBE_VERTICES = {
            {-0.62, -0.62, -0.62}, {0.62, -0.62, -0.62}, {0.62, 0.62, -0.62}, {-0.62, 0.62, -0.62},
            {-0.62, -0.62, 0.62}, {0.62, -0.62, 0.62}, {0.62, 0.62, 0.62}, {-0.62, 0.62, 0.62}
    };

    private static final double[][] OCTA_VERTICES = {
            {0, -1.32, 0}, {1.25, 0, 0}, {0, 0, 1.25},
            {-1.25, 0, 0}, {0, 0, -1.25}, {0, 1.32, 0}
    };

    private static final int[][] OCTA_FACES = {
            {0, 1, 2}, {0, 2, 3}, {0, 3, 4}, {0, 4, 1},
            {5, 2, 1}, {5, 3, 2}, {5, 4, 3}, {5, 1, 4}
    };

    private final boolean embedded;
    private final Timer timer;
    private final List<Particle> particles = new ArrayList<>();

    private double rotationX = 0.44;
    private double rotationY = 0.62;
    private double innerRotationY = -0.35;
    private double innerRotationZ = 0.25;
    private double velocityX;
    private double velocityY;
    private double phase;
    private double shockwave = -1.0;

    private double dragX;
    private double dragY;
    private double dragStartRotationX;
    private double dragStartRotationY;
    private double lastDragX;
    private double lastDragY;
    private boolean dragging;
    private boolean hovered;

    public Hero3DPanel() {
        this(false);
    }

    /**
     * @param embedded when true the backdrop is transparent so the 3D hologram
     *                 floats directly inside dark hero cards or dashboards
     */
    public Hero3DPanel(boolean embedded) {
        this.embedded = embedded;
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText("Drag to spin 3D core \u2022 Click for pulse wave");

        Random random = new Random(19);
        for (int i = 0; i < (embedded ? 16 : 24); i++) {
            particles.add(new Particle(
                    random.nextDouble() * Math.PI * 2,
                    random.nextDouble() * 1.4 - 0.7,
                    random.nextDouble() * 1.05 + 1.15,
                    random.nextDouble() * 0.9 + 0.5,
                    i % 2 == 0));
        }

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                dragging = true;
                dragX = e.getX();
                dragY = e.getY();
                lastDragX = dragX;
                lastDragY = dragY;
                dragStartRotationX = rotationX;
                dragStartRotationY = rotationY;
                velocityX = 0;
                velocityY = 0;
                setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!dragging) {
                    return;
                }
                rotationY = dragStartRotationY + (e.getX() - dragX) * 0.013;
                rotationX = clamp(dragStartRotationX + (e.getY() - dragY) * 0.010, -1.25, 1.25);
                velocityY = (e.getX() - lastDragX) * 0.008;
                velocityX = (e.getY() - lastDragY) * 0.006;
                lastDragX = e.getX();
                lastDragY = e.getY();
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (dragging && Math.hypot(e.getX() - dragX, e.getY() - dragY) < 5) {
                    triggerPulse();
                }
                dragging = false;
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        timer = new Timer(24, e -> tick());
        if (!Motion.isReduced()) {
            timer.start();
        }
    }

    public void triggerPulse() {
        if (!Motion.isReduced()) {
            shockwave = 0.0;
            velocityY += 0.06;
            repaint();
        }
    }

    public void stopAnimation() {
        timer.stop();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (!Motion.isReduced() && !timer.isRunning()) {
            timer.start();
        }
    }

    @Override
    public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }

    private void tick() {
        if (!isShowing() || Motion.isReduced()) {
            return;
        }
        phase += 0.032;
        if (!dragging) {
            rotationY += 0.009 + velocityY;
            rotationX = clamp(rotationX + velocityX + Math.sin(phase * 0.65) * 0.0014, -1.25, 1.25);
            velocityX *= 0.93;
            velocityY *= 0.94;
        }
        innerRotationY -= 0.014;
        innerRotationZ += 0.008;
        if (shockwave >= 0.0) {
            shockwave += 0.038;
            if (shockwave >= 1.0) {
                shockwave = -1.0;
            }
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        if (!embedded) {
            g2.setPaint(new GradientPaint(0, 0, Theme.NAVY, getWidth(), getHeight(), Theme.INDIGO));
            g2.fillRect(0, 0, getWidth(), getHeight());
            paintGlow(g2, getWidth() * 0.22, getHeight() * 0.2, 240, Theme.VIOLET, 95);
            paintGlow(g2, getWidth() * 0.85, getHeight() * 0.82, 260, Theme.CYAN, 60);
            paintGrid(g2);
        }

        double cx = getWidth() / 2.0;
        double cy = getHeight() / 2.0 + (embedded ? 0 : 6);
        double scale = Math.min(getWidth(), getHeight()) * (embedded ? 0.26 : 0.24);

        paintGlow(g2, cx, cy, scale * (hovered ? 1.85 : 1.55), Theme.VIOLET, hovered ? 75 : 52);
        paintGlow(g2, cx, cy, scale * 1.15, Theme.CYAN, hovered ? 60 : 38);

        if (shockwave >= 0.0) {
            double ringR = scale * (0.8 + shockwave * 1.65);
            int alpha = (int) (190 * (1.0 - shockwave));
            g2.setColor(Theme.alpha(Theme.CYAN, Math.max(0, alpha)));
            g2.setStroke(new BasicStroke((float) (3.2 * (1.0 - shockwave * 0.6))));
            g2.draw(new Ellipse2D.Double(cx - ringR, cy - ringR * 0.72, ringR * 2, ringR * 1.44));
        }

        paintTiltedOrbits(g2, cx, cy, scale, false);
        paintParticles(g2, cx, cy, scale, false);
        paintPolyhedron(g2, cx, cy, scale, OCTA_VERTICES, OCTA_FACES, rotationX, rotationY, true);
        paintPolyhedron(g2, cx, cy, scale, CUBE_VERTICES, CUBE_FACES,
                -rotationX * 0.75 + innerRotationZ * 0.4, innerRotationY, false);
        paintTiltedOrbits(g2, cx, cy, scale, true);
        paintParticles(g2, cx, cy, scale, true);

        if (!embedded) {
            paintReflection(g2, cx, cy, scale);
        }

        g2.dispose();
        super.paintComponent(g);
    }

    private void paintGlow(Graphics2D g2, double x, double y, double radius, Color color, int alpha) {
        if (radius <= 0 || alpha <= 0) {
            return;
        }
        float[] fractions = {0f, 1f};
        Color[] colors = {Theme.alpha(color, alpha), Theme.alpha(color, 0)};
        g2.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) radius, fractions, colors));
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

    private void paintTiltedOrbits(Graphics2D g2, double cx, double cy, double scale, boolean frontPass) {
        double[][] tilts = {
                {0.42, 0.28, 1.62, 1.0},
                {-0.48, -0.34, 1.78, -1.25},
                {0.18, 0.65, 1.92, 0.8}
        };
        for (int r = 0; r < tilts.length; r++) {
            double tiltX = tilts[r][0];
            double tiltZ = tilts[r][1];
            double radius = tilts[r][2];
            double speed = tilts[r][3];
            Color color = r % 2 == 0 ? Theme.CYAN : Theme.VIOLET;

            int segments = 48;
            Projected prev = null;
            for (int s = 0; s <= segments; s++) {
                double theta = (s / (double) segments) * Math.PI * 2;
                double[] p = orbitPoint(theta, radius, tiltX, tiltZ);
                Projected curr = project(p[0], p[1], p[2], cx, cy, scale);
                if (prev != null) {
                    double avgZ = (prev.z + curr.z) * 0.5;
                    boolean isFront = avgZ < 0;
                    if (isFront == frontPass) {
                        int alpha = isFront ? 135 : 42;
                        g2.setColor(Theme.alpha(color, alpha));
                        g2.setStroke(new BasicStroke(isFront ? 1.5f : 1.0f));
                        g2.draw(new java.awt.geom.Line2D.Double(prev.x, prev.y, curr.x, curr.y));
                    }
                }
                prev = curr;
            }

            double satAngle = phase * speed + r * 2.1;
            double[] sat = orbitPoint(satAngle, radius, tiltX, tiltZ);
            Projected satProj = project(sat[0], sat[1], sat[2], cx, cy, scale);
            boolean satFront = satProj.z < 0;
            if (satFront == frontPass) {
                double size = satFront ? 6.5 : 4.2;
                paintGlow(g2, satProj.x, satProj.y, satFront ? 18 : 10, color, satFront ? 175 : 80);
                g2.setColor(Color.WHITE);
                g2.fill(new Ellipse2D.Double(satProj.x - size / 2, satProj.y - size / 2, size, size));
            }
        }
    }

    private double[] orbitPoint(double theta, double radius, double tiltX, double tiltZ) {
        double x = Math.cos(theta) * radius;
        double y = 0;
        double z = Math.sin(theta) * radius;
        double y1 = y * Math.cos(tiltX) - z * Math.sin(tiltX);
        double z1 = y * Math.sin(tiltX) + z * Math.cos(tiltX);
        double x2 = x * Math.cos(tiltZ) - y1 * Math.sin(tiltZ);
        double y2 = x * Math.sin(tiltZ) + y1 * Math.cos(tiltZ);
        return rotate(x2, y2, z1, rotationX * 0.4, rotationY * 0.4);
    }

    private void paintParticles(Graphics2D g2, double cx, double cy, double scale, boolean frontPass) {
        for (Particle particle : particles) {
            double angle = particle.angle + phase * particle.speed;
            double x3 = Math.cos(angle) * particle.radius;
            double z3 = Math.sin(angle) * particle.radius;
            double y3 = particle.height + Math.sin(phase * 1.5 + particle.angle) * 0.18;
            Projected projected = project(x3, y3, z3, cx, cy, scale * 0.92);
            boolean isFront = projected.z < 0;
            if (isFront != frontPass) {
                continue;
            }
            Color color = particle.usePrimary ? Theme.VIOLET : Theme.CYAN;
            int alpha = (int) clamp(70 + (-projected.z + 1.8) * 52, 40, 220);
            paintGlow(g2, projected.x, projected.y, 10, color, Math.min(140, alpha));
            g2.setColor(Theme.alpha(color, alpha));
            double size = clamp(2.0 + (-projected.z + 1.8) * 0.85, 1.8, 4.5);
            g2.fill(new Ellipse2D.Double(projected.x - size / 2, projected.y - size / 2, size, size));
        }
    }

    private void paintPolyhedron(Graphics2D g2, double cx, double cy, double scale,
                                 double[][] vertices, int[][] faces,
                                 double rx, double ry, boolean outerCrystal) {
        double[][] rotated = new double[vertices.length][3];
        Projected[] projected = new Projected[vertices.length];
        for (int i = 0; i < vertices.length; i++) {
            rotated[i] = rotate(vertices[i][0], vertices[i][1], vertices[i][2], rx, ry);
            projected[i] = project(rotated[i][0], rotated[i][1], rotated[i][2], cx, cy, scale);
        }

        List<Face> sorted = new ArrayList<>();
        for (int i = 0; i < faces.length; i++) {
            int[] face = faces[i];
            double depth = 0;
            for (int index : face) {
                depth += rotated[index][2];
            }
            sorted.add(new Face(face, depth / face.length, i));
        }
        sorted.sort(Comparator.comparingDouble((Face f) -> f.depth).reversed());

        for (Face face : sorted) {
            int[] indices = face.indices;
            Path2D poly = new Path2D.Double();
            poly.moveTo(projected[indices[0]].x, projected[indices[0]].y);
            for (int j = 1; j < indices.length; j++) {
                poly.lineTo(projected[indices[j]].x, projected[indices[j]].y);
            }
            poly.closePath();

            Color tint = face.index % 2 == 0 ? Theme.VIOLET : Theme.CYAN;
            int fillAlpha = outerCrystal
                    ? (int) clamp(58 - face.depth * 22, 16, 105)
                    : (int) clamp(92 - face.depth * 30, 32, 135);
            int edgeAlpha = outerCrystal
                    ? (int) clamp(190 - face.depth * 45, 70, 235)
                    : (int) clamp(210 - face.depth * 35, 95, 245);

            g2.setColor(Theme.alpha(tint, fillAlpha));
            g2.fill(poly);
            g2.setColor(Theme.alpha(outerCrystal ? Color.WHITE : tint, edgeAlpha));
            g2.setStroke(new BasicStroke(outerCrystal ? 1.25f : 1.55f));
            g2.draw(poly);
        }

        if (outerCrystal) {
            for (Projected point : projected) {
                paintGlow(g2, point.x, point.y, 9, Theme.CYAN, 110);
                g2.setColor(new Color(255, 255, 255, 225));
                g2.fill(new Ellipse2D.Double(point.x - 2.2, point.y - 2.2, 4.4, 4.4));
            }
        }
    }

    private void paintReflection(Graphics2D g2, double cx, double cy, double scale) {
        double y = cy + scale * 1.55;
        g2.setPaint(new GradientPaint((float) (cx - scale), (float) y, Theme.alpha(Theme.CYAN, 42),
                (float) (cx + scale), (float) y, Theme.alpha(Theme.VIOLET, 0)));
        g2.fill(new Ellipse2D.Double(cx - scale, y, scale * 2, scale * 0.34));
        g2.setColor(Theme.alpha(Theme.CYAN, 38));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new Ellipse2D.Double(cx - scale * 0.8, y + 4, scale * 1.6, scale * 0.22));
    }

    private static double[] rotate(double x, double y, double z, double rx, double ry) {
        double cosY = Math.cos(ry);
        double sinY = Math.sin(ry);
        double x1 = x * cosY - z * sinY;
        double z1 = x * sinY + z * cosY;

        double cosX = Math.cos(rx);
        double sinX = Math.sin(rx);
        double y1 = y * cosX - z1 * sinX;
        double z2 = y * sinX + z1 * cosX;
        return new double[]{x1, y1, z2};
    }

    private static Projected project(double x, double y, double z, double cx, double cy, double scale) {
        double perspective = 3.4 / (3.4 + z);
        return new Projected(cx + x * scale * perspective, cy + y * scale * perspective, z);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private record Particle(double angle, double height, double radius, double speed, boolean usePrimary) {
    }

    private record Projected(double x, double y, double z) {
    }

    private record Face(int[] indices, double depth, int index) {
    }
}
