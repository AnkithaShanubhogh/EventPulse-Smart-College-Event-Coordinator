package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;

import javax.swing.JPanel;
import javax.swing.ToolTipManager;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.Arrays;

/** Animated area/line chart used for registration activity. */
public class ActivityChart extends JPanel {

    private int[] data = new int[]{0, 0, 0, 0, 0, 0, 0};
    private String[] labels = new String[]{"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
    private float progress = 1f;
    private Timer animator;
    private Color lineColor = Theme.VIOLET;
    private int hoverIndex = -1;

    public ActivityChart() {
        setOpaque(false);
        setPreferredSize(new Dimension(320, 180));
        ToolTipManager.sharedInstance().registerComponent(this);
        MouseAdapter hover = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int index = pointAt(e.getX(), e.getY());
                if (index != hoverIndex) {
                    hoverIndex = index;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (hoverIndex != -1) {
                    hoverIndex = -1;
                    repaint();
                }
            }
        };
        addMouseMotionListener(hover);
        addMouseListener(hover);
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        int index = pointAt(event.getX(), event.getY());
        if (index < 0) {
            return null;
        }
        String label = index < labels.length && labels[index] != null ? labels[index] : "Day " + (index + 1);
        return label + " \u2014 " + data[index] + " registration(s)";
    }

    private int pointAt(int px, int py) {
        if (data.length == 0 || getWidth() <= 0 || getHeight() <= 0) {
            return -1;
        }
        int left = 14;
        int right = getWidth() - 16;
        int top = 16;
        int bottom = getHeight() - 30;
        if (right <= left || bottom <= top) {
            return -1;
        }
        int max = Math.max(1, Arrays.stream(data).max().orElse(1));
        double step = data.length <= 1 ? 0 : (right - left) / (double) (data.length - 1);
        for (int i = 0; i < data.length; i++) {
            double x = left + step * i;
            double y = bottom - (data[i] / (double) max) * (bottom - top - 12);
            if (Math.hypot(px - x, py - y) <= 16) {
                return i;
            }
        }
        return -1;
    }

    public void setLineColor(Color color) {
        this.lineColor = color;
        repaint();
    }

    public void setData(int[] counts, String[] dayLabels) {
        this.data = counts == null || counts.length == 0 ? new int[]{0} : counts.clone();
        if (dayLabels != null && dayLabels.length == data.length) {
            this.labels = dayLabels.clone();
        } else {
            this.labels = new String[data.length];
            Arrays.fill(this.labels, "");
        }
        animate();
    }

    private void animate() {
        if (animator != null && animator.isRunning()) {
            animator.stop();
        }
        progress = 0f;
        animator = new Timer(18, e -> {
            progress = Math.min(1f, progress + 0.055f);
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

        int left = 14;
        int right = getWidth() - 16;
        int top = 16;
        int bottom = getHeight() - 30;
        if (right <= left || bottom <= top) {
            g2.dispose();
            return;
        }

        int max = Math.max(1, Arrays.stream(data).max().orElse(1));
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(Theme.alpha(Theme.BORDER, 140));
        for (int i = 0; i <= 3; i++) {
            int y = top + (bottom - top) * i / 3;
            g2.drawLine(left, y, right, y);
        }

        double step = data.length <= 1 ? 0 : (right - left) / (double) (data.length - 1);
        Path2D line = new Path2D.Double();
        Path2D area = new Path2D.Double();
        area.moveTo(left, bottom);

        double[] xs = new double[data.length];
        double[] ys = new double[data.length];
        for (int i = 0; i < data.length; i++) {
            double x = left + step * i;
            double ratio = (data[i] / (double) max) * progress;
            double y = bottom - ratio * (bottom - top - 12);
            xs[i] = x;
            ys[i] = y;
            if (i == 0) {
                line.moveTo(x, y);
            } else {
                line.lineTo(x, y);
            }
            area.lineTo(x, y);
        }
        area.lineTo(xs[xs.length - 1], bottom);
        area.closePath();

        g2.setPaint(new GradientPaint(0, top, Theme.alpha(lineColor, 65),
                0, bottom, Theme.alpha(lineColor, 4)));
        g2.fill(area);

        g2.setColor(lineColor);
        g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(line);

        for (int i = 0; i < data.length; i++) {
            if (i == hoverIndex) {
                g2.setColor(Theme.alpha(lineColor, 70));
                g2.fill(new Ellipse2D.Double(xs[i] - 12, ys[i] - 12, 24, 24));
            }
            g2.setColor(Theme.alpha(lineColor, 55));
            g2.fill(new Ellipse2D.Double(xs[i] - 8, ys[i] - 8, 16, 16));
            g2.setColor(Theme.CARD_SOLID);
            g2.fill(new Ellipse2D.Double(xs[i] - 4.5, ys[i] - 4.5, 9, 9));
            g2.setColor(lineColor);
            g2.setStroke(new BasicStroke(2f));
            g2.draw(new Ellipse2D.Double(xs[i] - 4.5, ys[i] - 4.5, 9, 9));

            if (i < labels.length && labels[i] != null && !labels[i].isBlank()) {
                g2.setFont(Theme.font(java.awt.Font.PLAIN, 10));
                g2.setColor(Theme.MUTED);
                int width = g2.getFontMetrics().stringWidth(labels[i]);
                g2.drawString(labels[i], (float) (xs[i] - width / 2.0), bottom + 17);
            }
        }
        g2.dispose();
    }
}
