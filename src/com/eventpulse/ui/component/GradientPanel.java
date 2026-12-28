package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;

/** Brand surface: midnight navy to deep indigo with cyan/violet glows. */
public class GradientPanel extends JPanel {

    private final Color start;
    private final Color end;

    public GradientPanel(Color start, Color end) {
        this.start = start;
        this.end = end;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setPaint(new GradientPaint(0, 0, start, getWidth(), getHeight(), end));
        g2.fillRect(0, 0, getWidth(), getHeight());

        g2.setPaint(new GradientPaint(getWidth() - 320, -160, Theme.alpha(Theme.VIOLET, 110),
                getWidth(), 220, Theme.alpha(Theme.VIOLET, 0)));
        g2.fill(new Ellipse2D.Double(getWidth() - 330, -170, 480, 480));
        g2.setPaint(new GradientPaint(-160, getHeight() - 260, Theme.alpha(Theme.CYAN, 75),
                260, getHeight(), Theme.alpha(Theme.CYAN, 0)));
        g2.fill(new Ellipse2D.Double(-170, getHeight() - 290, 420, 420));

        g2.setStroke(new BasicStroke(1f));
        g2.setColor(new Color(255, 255, 255, 10));
        for (int x = 0; x < getWidth(); x += 44) {
            g2.drawLine(x, 0, x, getHeight());
        }
        for (int y = 0; y < getHeight(); y += 44) {
            g2.drawLine(0, y, getWidth(), y);
        }
        g2.dispose();
        super.paintComponent(g);
    }

    public static GradientPanel brand() {
        return new GradientPanel(Theme.NAVY, Theme.INDIGO);
    }
}
