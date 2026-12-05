package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;

import javax.swing.JPanel;
import javax.swing.ToolTipManager;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** Animated horizontal bars for event-wise participation. */
public class BarChart extends JPanel {

    public record Bar(String label, int value, Color color) {
    }

    private List<Bar> bars = new ArrayList<>();
    private float progress = 1f;
    private Timer animator;
    private int hoverRow = -1;

    public BarChart() {
        setOpaque(false);
        setPreferredSize(new Dimension(360, 190));
        ToolTipManager.sharedInstance().registerComponent(this);
        MouseAdapter hover = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = rowAt(e.getY());
                if (row != hoverRow) {
                    hoverRow = row;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (hoverRow != -1) {
                    hoverRow = -1;
                    repaint();
                }
            }
        };
        addMouseMotionListener(hover);
        addMouseListener(hover);
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        int row = rowAt(event.getY());
        if (row < 0 || row >= bars.size()) {
            return null;
        }
        Bar bar = bars.get(row);
        return bar.label() + " \u2014 " + bar.value() + " participant(s)";
    }

    private int rowAt(int y) {
        if (bars.isEmpty() || getHeight() <= 0) {
            return -1;
        }
        int rowHeight = Math.min(30, (getHeight() - 8) / Math.max(1, bars.size()));
        if (rowHeight <= 0 || y < 6) {
            return -1;
        }
        int index = (y - 6) / rowHeight;
        return index >= 0 && index < bars.size() ? index : -1;
    }

    public void setBars(List<Bar> bars) {
        this.bars = bars == null ? new ArrayList<>() : new ArrayList<>(bars);
        int height = Math.max(120, this.bars.size() * 30 + 20);
        setPreferredSize(new Dimension(getPreferredSize().width, height));
        animate();
    }

    private void animate() {
        if (animator != null && animator.isRunning()) {
            animator.stop();
        }
        progress = 0f;
        animator = new Timer(16, e -> {
            progress = Math.min(1f, progress + 0.06f);
            if (progress >= 1f) {
                ((Timer) e.getSource()).stop();
            }
            repaint();
        });
        animator.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (bars.isEmpty()) {
            g2.setColor(Theme.MUTED);
            g2.setFont(Theme.font(Font.PLAIN, 12));
            g2.drawString("No participation data yet.", 8, 28);
            g2.dispose();
            return;
        }

        int labelWidth = Math.min(150, Math.max(90, getWidth() / 3));
        int valueWidth = 34;
        int left = 6;
        int right = getWidth() - valueWidth - 8;
        int rowHeight = Math.min(30, (getHeight() - 8) / Math.max(1, bars.size()));
        int barHeight = Math.max(8, rowHeight - 12);
        int max = Math.max(1, bars.stream().mapToInt(Bar::value).max().orElse(1));

        for (int i = 0; i < bars.size(); i++) {
            Bar bar = bars.get(i);
            int y = 6 + i * rowHeight;
            if (i == hoverRow) {
                g2.setColor(Theme.alpha(Theme.VIOLET, Theme.isDark() ? 32 : 18));
                g2.fillRoundRect(0, y - 3, getWidth(), rowHeight, 10, 10);
            }
            g2.setFont(Theme.font(Font.PLAIN, 11));
            g2.setColor(Theme.MUTED);
            String label = ellipsize(g2, bar.label(), labelWidth - 12);
            g2.drawString(label, left, y + barHeight - 1);

            int barX = left + labelWidth;
            int barWidth = Math.max(0, right - barX);
            g2.setColor(Theme.alpha(Theme.BORDER, 140));
            g2.setStroke(new BasicStroke(1f));
            g2.fillRoundRect(barX, y, barWidth, barHeight, barHeight, barHeight);

            int fill = (int) Math.round(barWidth * (bar.value() / (double) max) * progress);
            if (fill > 0) {
                g2.setPaint(new GradientPaint(barX, y, bar.color(),
                        barX + Math.max(fill, barHeight), y, Theme.alpha(bar.color(), 150)));
                g2.fillRoundRect(barX, y, Math.max(fill, barHeight), barHeight, barHeight, barHeight);
            }

            g2.setFont(Theme.font(Font.BOLD, 11));
            g2.setColor(Theme.TEXT);
            g2.drawString(String.valueOf(bar.value()), right + 8, y + barHeight - 1);
        }
        g2.dispose();
    }

    private static String ellipsize(Graphics2D g2, String text, int width) {
        if (g2.getFontMetrics().stringWidth(text) <= width) {
            return text;
        }
        String value = text;
        while (value.length() > 3 && g2.getFontMetrics().stringWidth(value + "...") > width) {
            value = value.substring(0, value.length() - 1);
        }
        return value + "...";
    }
}
