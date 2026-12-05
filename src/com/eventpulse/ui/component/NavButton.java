package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Sidebar navigation button with an active highlight and neon accent bar. */
public class NavButton extends JButton {

    private boolean active;
    private float hover;
    private Timer hoverAnimator;

    public NavButton(String text, Runnable action) {
        super(text);
        setHorizontalAlignment(LEFT);
        setBorder(BorderFactory.createEmptyBorder(11, 26, 11, 16));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        setContentAreaFilled(false);
        setFocusPainted(false);
        setOpaque(false);
        setForeground(Theme.SIDEBAR_TEXT);
        setFont(Theme.font(Font.PLAIN, 14));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addActionListener(e -> action.run());
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                animateTo(1f);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                animateTo(0f);
            }
        });
    }

    private void animateTo(float target) {
        if (Motion.isReduced()) {
            hover = target;
            repaint();
            return;
        }
        if (hoverAnimator != null && hoverAnimator.isRunning()) {
            hoverAnimator.stop();
        }
        hoverAnimator = new Timer(15, e -> {
            float delta = target - hover;
            hover += delta * 0.3f;
            if (Math.abs(delta) < 0.02f) {
                hover = target;
                ((Timer) e.getSource()).stop();
            }
            repaint();
        });
        hoverAnimator.start();
    }

    public void setActive(boolean active) {
        this.active = active;
        setForeground(active ? Color.WHITE : Theme.SIDEBAR_TEXT);
        setFont(Theme.font(active ? Font.BOLD : Font.PLAIN, 14));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (active) {
            g2.setPaint(new GradientPaint(12, 0, Theme.alpha(Theme.VIOLET, 60),
                    getWidth() - 12, 0, Theme.alpha(Theme.CYAN, 26)));
            g2.fillRoundRect(12, 2, getWidth() - 24, getHeight() - 4, 12, 12);
            g2.setColor(Theme.CYAN);
            g2.fillRoundRect(3, 11, 4, getHeight() - 22, 4, 4);
        } else if (hover > 0.01f) {
            g2.setColor(new Color(255, 255, 255, (int) (14 * hover)));
            g2.fillRoundRect(12, 2, getWidth() - 24, getHeight() - 4, 12, 12);
            int barHeight = (int) ((getHeight() - 22) * hover);
            g2.setColor(Theme.alpha(Theme.CYAN, (int) (170 * hover)));
            g2.fillRoundRect(3, (getHeight() - barHeight) / 2, 4, Math.max(2, barHeight), 4, 4);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
