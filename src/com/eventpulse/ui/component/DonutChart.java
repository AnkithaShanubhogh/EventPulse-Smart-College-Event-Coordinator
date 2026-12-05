package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;

import javax.swing.JPanel;
import javax.swing.ToolTipManager;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;

/** Animated donut chart for attendance and participation splits. */
public class DonutChart extends JPanel {

    private int[] values = new int[]{0, 0, 0};
    private Color[] colors = {Theme.SUCCESS, Theme.DANGER, Theme.WARNING};
    private String[] labels = {"Present", "Absent", "Unmarked"};
    private String centerValue = "0%";
    private String centerCaption = "attendance";
    private float progress = 1f;
    private Timer animator;
    private int hoverSegment = -1;

    public DonutChart() {
        setOpaque(false);
        setPreferredSize(new Dimension(190, 190));
        ToolTipManager.sharedInstance().registerComponent(this);
        MouseAdapter hover = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int segment = segmentAt(e.getX(), e.getY());
                if (segment != hoverSegment) {
                    hoverSegment = segment;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (hoverSegment != -1) {
                    hoverSegment = -1;
                    repaint();
                }
            }
        };
        addMouseMotionListener(hover);
        addMouseListener(hover);
    }

    /** Optional names for the segments; defaults to Present / Absent / Unmarked. */
    public void setLabels(String[] labels) {
        if (labels != null) {
            this.labels = labels.clone();
        }
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        int segment = segmentAt(event.getX(), event.getY());
        int total = total();
        if (segment < 0 || total <= 0) {
            return null;
        }
        String label = segment < labels.length ? labels[segment] : "Segment " + (segment + 1);
        int percent = (int) Math.round(100.0 * values[segment] / total);
        return label + " \u2014 " + values[segment] + " (" + percent + "%)";
    }

    private int total() {
        int total = 0;
        for (int value : values) {
            total += Math.max(0, value);
        }
        return total;
    }

    /** Maps a point to the ring segment under it, or -1 when outside the ring. */
    private int segmentAt(int px, int py) {
        int total = total();
        if (total <= 0 || getWidth() <= 0 || getHeight() <= 0) {
            return -1;
        }
        int size = Math.min(getWidth(), getHeight()) - 32;
        double cx = (getWidth() - size) / 2.0 + size / 2.0;
        double cy = (getHeight() - size) / 2.0 + size / 2.0;
        double dx = px - cx;
        double dy = py - cy;
        double distance = Math.hypot(dx, dy);
        double radius = size / 2.0;
        if (distance < radius - 16 || distance > radius + 16) {
            return -1;
        }
        double angle = Math.toDegrees(Math.atan2(dx, -dy));
        if (angle < 0) {
            angle += 360;
        }
        double cursor = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i] <= 0) {
                continue;
            }
            double extent = 360.0 * values[i] / total;
            if (angle >= cursor && angle < cursor + extent) {
                return i;
            }
            cursor += extent;
        }
        return -1;
    }

    public void setData(int[] values, Color[] colors, String centerValue, String centerCaption) {
        this.values = values == null ? new int[]{0} : values.clone();
        if (colors != null && colors.length == this.values.length) {
            this.colors = colors.clone();
        }
        this.centerValue = centerValue == null ? "" : centerValue;
        this.centerCaption = centerCaption == null ? "" : centerCaption;
        animate();
    }

    private void animate() {
        if (animator != null && animator.isRunning()) {
            animator.stop();
        }
        progress = 0f;
        animator = new Timer(18, e -> {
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

        int size = Math.min(getWidth(), getHeight()) - 32;
        int x = (getWidth() - size) / 2;
        int y = (getHeight() - size) / 2;
        int total = 0;
        for (int value : values) {
            total += Math.max(0, value);
        }

        g2.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(Theme.alpha(Theme.BORDER, 170));
        g2.draw(new Ellipse2D.Double(x, y, size, size));

        if (total > 0) {
            double start = 90;
            for (int i = 0; i < values.length; i++) {
                if (values[i] <= 0) {
                    continue;
                }
                double extent = 360.0 * values[i] / total * progress;
                g2.setStroke(new BasicStroke(i == hoverSegment ? 18f : 14f,
                        BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(colors[Math.min(i, colors.length - 1)]);
                g2.draw(new Arc2D.Double(x, y, size, size, start, -extent, Arc2D.OPEN));
                start -= extent;
            }
        }

        g2.setFont(Theme.font(Font.BOLD, 25));
        g2.setColor(Theme.TEXT);
        int valueWidth = g2.getFontMetrics().stringWidth(centerValue);
        g2.drawString(centerValue, (getWidth() - valueWidth) / 2, getHeight() / 2 + 2);

        g2.setFont(Theme.font(Font.PLAIN, 10));
        g2.setColor(Theme.MUTED);
        String caption = centerCaption.toUpperCase(java.util.Locale.ROOT);
        int captionWidth = g2.getFontMetrics().stringWidth(caption);
        g2.drawString(caption, (getWidth() - captionWidth) / 2, getHeight() / 2 + 19);
        g2.dispose();
    }
}
