package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Premium rounded button with a soft shadow, gradient fill and animated hover
 * glow. Used by {@code Ui.primary/secondary/danger} so every screen upgrades at
 * once.
 */
public class GlowButton extends JButton {

    public enum Style {
        PRIMARY, SECONDARY, DANGER, CYAN, GHOST
    }

    private final Style style;
    private float hover;
    private Timer animator;
    private float ripple = -1f;
    private int rippleX;
    private int rippleY;
    private Timer rippleAnimator;

    public GlowButton(String text, Style style) {
        super(text);
        this.style = style;
        setFont(Theme.font(Font.BOLD, 13));
        setForeground(foregroundFor(style));
        setContentAreaFilled(false);
        setFocusPainted(false);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(9, 17, 9, 17));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setRolloverEnabled(true);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                animateTo(1f);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                animateTo(0f);
            }

            @Override
            public void mousePressed(MouseEvent e) {
                startRipple(e.getX(), e.getY());
            }
        });
    }

    public GlowButton(String text) {
        this(text, Style.PRIMARY);
    }

    private static Color foregroundFor(Style style) {
        return switch (style) {
            case PRIMARY, DANGER, CYAN -> Color.WHITE;
            case SECONDARY, GHOST -> Theme.TEXT;
        };
    }

    private void animateTo(float target) {
        if (!isEnabled() || Motion.isReduced()) {
            hover = isEnabled() ? target : 0f;
            repaint();
            return;
        }
        if (animator != null && animator.isRunning()) {
            animator.stop();
        }
        animator = new Timer(15, e -> {
            float delta = target - hover;
            hover += delta * 0.32f;
            if (Math.abs(delta) < 0.03f) {
                hover = target;
                ((Timer) e.getSource()).stop();
            }
            repaint();
        });
        animator.start();
    }

    private void startRipple(int x, int y) {
        if (Motion.isReduced()) {
            return;
        }
        rippleX = x;
        rippleY = y;
        ripple = 0f;
        if (rippleAnimator != null && rippleAnimator.isRunning()) {
            rippleAnimator.stop();
        }
        rippleAnimator = new Timer(16, e -> {
            ripple += 0.06f;
            if (ripple >= 1f) {
                ripple = -1f;
                ((Timer) e.getSource()).stop();
            }
            repaint();
        });
        rippleAnimator.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        int arc = 14;

        Color start = Theme.VIOLET;
        Color end = Theme.ACCENT_DARK;
        Color outline = null;
        switch (style) {
            case PRIMARY -> {
                start = blend(Theme.VIOLET, Theme.CYAN, hover * 0.18f);
                end = blend(deepen(Theme.VIOLET, 0.22f), Theme.VIOLET, hover);
                outline = Theme.alpha(Theme.VIOLET, 60);
            }
            case DANGER -> {
                start = blend(Theme.DANGER, new Color(0xF36B6F), hover);
                end = blend(new Color(0xC93A40), Theme.DANGER, hover);
                outline = Theme.alpha(Theme.DANGER, 70);
            }
            case CYAN -> {
                // Keep white labels readable on every accent, including pastel ones.
                Color deepCyan = deepen(Theme.CYAN, 0.40f);
                start = blend(deepen(Theme.CYAN, 0.58f), deepen(Theme.CYAN, 0.46f), hover);
                end = blend(deepCyan, deepen(Theme.CYAN, 0.30f), hover);
                outline = Theme.alpha(deepCyan, 110);
            }
            case SECONDARY -> {
                start = blend(Theme.CARD, Theme.ACCENT_LIGHT, hover * 0.8f);
                end = blend(Theme.CARD_ALT, Theme.ACCENT_LIGHT, hover);
                outline = Theme.BORDER_STRONG;
            }
            case GHOST -> {
                start = blend(new Color(0, 0, 0, 0), Theme.alpha(Theme.VIOLET, 22), hover);
                end = start;
            }
        }

        if (!isEnabled()) {
            start = Theme.CARD_ALT;
            end = Theme.CARD;
            outline = Theme.BORDER;
            setForeground(Theme.MUTED);
        }

        boolean filled = style != Style.GHOST;
        if (filled) {
            g2.setColor(Theme.alpha(Theme.NAVY, 20));
            g2.fillRoundRect(1, 3, w - 2, h - 4, arc, arc);
        }
        if (start.getAlpha() > 0) {
            g2.setPaint(new GradientPaint(0, 0, start, w, h, end));
            g2.fillRoundRect(0, 0, w - 1, h - 3, arc, arc);
        }
        if (outline != null) {
            g2.setColor(outline);
            g2.drawRoundRect(0, 0, w - 1, h - 3, arc, arc);
        }
        if (hover > 0.2f && isEnabled() && style != Style.SECONDARY) {
            g2.setColor(new Color(255, 255, 255, (int) (26 * hover)));
            g2.fillRoundRect(1, 1, w - 3, (h - 3) / 2, arc, arc);
        }
        if (hover > 0.02f && isEnabled()) {
            Color glow = switch (style) {
                case DANGER -> Theme.DANGER;
                case CYAN -> Theme.CYAN;
                case SECONDARY -> Theme.VIOLET;
                case GHOST -> Theme.CYAN;
                default -> Theme.VIOLET;
            };
            g2.setColor(Theme.alpha(glow, (int) (70 * hover)));
            g2.setStroke(new BasicStroke(2.4f));
            g2.drawRoundRect(-1, -1, w + 1, h - 1, arc + 2, arc + 2);
        }
        if (ripple >= 0f && style != Style.GHOST) {
            java.awt.Shape oldClip = g2.getClip();
            g2.clip(new RoundRectangle2D.Float(0, 0, w - 1, h - 3, arc, arc));
            float radius = (float) Math.hypot(w, h) * (0.15f + ripple * 0.85f);
            int alpha = (int) (70 * (1f - ripple));
            g2.setColor(new Color(255, 255, 255, Math.max(0, alpha)));
            g2.fill(new Ellipse2D.Float(rippleX - radius, rippleY - radius, radius * 2, radius * 2));
            g2.setClip(oldClip);
        }
        g2.dispose();
        super.paintComponent(g);
    }

    private static Color blend(Color a, Color b, float amount) {
        float t = Math.max(0f, Math.min(1f, amount));
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t),
                Math.round(a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
    }

    /** Darkens a colour while keeping its hue, so gradient buttons stay readable in every palette. */
    private static Color deepen(Color color, float amount) {
        float keep = 1f - Math.max(0f, Math.min(0.8f, amount));
        return new Color(
                Math.round(color.getRed() * keep),
                Math.round(color.getGreen() * keep),
                Math.round(color.getBlue() * keep),
                color.getAlpha());
    }
}
