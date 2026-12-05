package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/** Flat card surface with rounded corners, optional soft shadow and gradient. */
public class RoundedPanel extends JPanel {

    private Color fillColor = Theme.CARD;
    private Color gradientEnd;
    private Color outlineColor = Theme.BORDER;
    private int arc = 18;
    private boolean shadow;
    private int shadowSize = 8;

    public RoundedPanel() {
        setOpaque(false);
    }

    public RoundedPanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    public void setFillColor(Color fillColor) {
        this.fillColor = fillColor;
        repaint();
    }

    public void setGradient(Color start, Color end) {
        this.fillColor = start;
        this.gradientEnd = end;
        repaint();
    }

    public void setOutlineColor(Color outlineColor) {
        this.outlineColor = outlineColor;
        repaint();
    }

    public void setArc(int arc) {
        this.arc = arc;
        repaint();
    }

    public void setShadow(boolean shadow) {
        this.shadow = shadow;
        repaint();
    }

    public void setShadowSize(int shadowSize) {
        this.shadowSize = Math.max(2, shadowSize);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (shadow) {
            for (int i = shadowSize; i > 0; i--) {
                g2.setColor(Theme.alpha(Theme.NAVY, 3));
                g2.fillRoundRect(i / 2, 3 + i / 2, getWidth() - i, getHeight() - i,
                        arc + i, arc + i);
            }
        }
        if (gradientEnd == null) {
            g2.setColor(fillColor);
        } else {
            g2.setPaint(new GradientPaint(0, 0, fillColor, getWidth(), getHeight(), gradientEnd));
        }
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        if (outlineColor != null) {
            g2.setColor(outlineColor);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
