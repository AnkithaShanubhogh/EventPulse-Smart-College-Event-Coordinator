package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;

/**
 * Workspace backdrop: the theme background with two very soft aurora glows and
 * a faint grid. The glows drift almost imperceptibly, which keeps the workspace
 * feeling alive without competing with tables and charts.
 */
public class AuroraPanel extends JPanel {

    private final Timer drift;
    private double phase;

    public AuroraPanel() {
        setOpaque(false);
        drift = new Timer(70, e -> tick());
    }

    public AuroraPanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        drift = new Timer(70, e -> tick());
    }

    /** Subclasses can pause the aurora drift when they paint their own artwork. */
    protected boolean driftEnabled() {
        return true;
    }

    private void tick() {
        if (!driftEnabled() || !isShowing() || Motion.isReduced()) {
            return;
        }
        phase += 0.018;
        repaint();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (!Motion.isReduced()) {
            phase = 0;
            drift.start();
        }
    }

    @Override
    public void removeNotify() {
        drift.stop();
        super.removeNotify();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setPaint(new GradientPaint(0, 0, Theme.BACKGROUND, getWidth(), getHeight(),
                Theme.isDark() ? new Color(0x0D1428) : new Color(0xF7F9FE)));
        g2.fillRect(0, 0, getWidth(), getHeight());

        double firstX = getWidth() * (0.12 + 0.022 * Math.sin(phase * 0.7));
        double firstY = getHeight() * (0.04 + 0.018 * Math.cos(phase * 0.55));
        double secondX = getWidth() * (0.94 + 0.02 * Math.cos(phase * 0.62));
        double secondY = getHeight() * (0.92 + 0.018 * Math.sin(phase * 0.48));

        glow(g2, firstX, firstY, getWidth() * 0.52,
                Theme.VIOLET, Theme.isDark() ? 44 : 20);
        glow(g2, secondX, secondY, getWidth() * 0.58,
                Theme.CYAN, Theme.isDark() ? 30 : 16);

        g2.setColor(Theme.alpha(Theme.SLATE, Theme.isDark() ? 16 : 9));
        for (int x = 0; x < getWidth(); x += 52) {
            g2.drawLine(x, 0, x, getHeight());
        }
        for (int y = 0; y < getHeight(); y += 52) {
            g2.drawLine(0, y, getWidth(), y);
        }
        g2.dispose();
        super.paintComponent(g);
    }

    private static void glow(Graphics2D g2, double x, double y, double radius,
                             Color color, int alpha) {
        g2.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) radius,
                new float[]{0f, 1f},
                new Color[]{Theme.alpha(color, alpha), Theme.alpha(color, 0)}));
        g2.fill(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2));
    }
}
