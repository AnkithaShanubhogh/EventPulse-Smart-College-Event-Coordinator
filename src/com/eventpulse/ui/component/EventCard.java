package com.eventpulse.ui.component;

import com.eventpulse.model.Event;
import com.eventpulse.model.EventStatus;
import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;
import com.eventpulse.util.DateUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.function.Consumer;

/**
 * Visual event card with status, a live countdown, a segmented seat heatmap and
 * a cursor-tracking glass sheen. It reacts to the pointer so the catalogue feels
 * alive without any external animation library.
 */
public class EventCard extends RoundedPanel {

    private static final int ARC = 18;

    private final Event event;
    private final int registered;
    private final JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
    private boolean selected;
    private Consumer<Event> onSelect;

    private boolean hoverActive;
    private int hoverX;
    private int hoverY;
    private float tiltX;
    private float tiltY;
    private float targetTiltX;
    private float targetTiltY;
    private float hoverLift;
    private Timer tiltAnimator;
    private float ripple = -1f;
    private int rippleX;
    private int rippleY;

    public EventCard(Event event, int registered) {
        this.event = event;
        this.registered = Math.max(0, registered);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 15, 18));
        setShadow(true);
        setPreferredSize(new Dimension(300, 250));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JPanel chips = new JPanel(new BorderLayout(8, 0));
        chips.setOpaque(false);
        chips.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel chipRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        chipRow.setOpaque(false);
        chipRow.add(new Chip(event.getCategory(), Theme.ACCENT_DARK, Theme.ACCENT_LIGHT));
        chipRow.add(statusChip(event.getStatus()));
        chips.add(chipRow, BorderLayout.WEST);
        RoundedPanel countdown = countdownPill(event);
        if (countdown != null) {
            chips.add(countdown, BorderLayout.EAST);
        }

        JLabel name = Ui.label(event.getEventName(), 17, Font.BOLD, Theme.TEXT);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        name.setToolTipText(event.getEventName());

        JLabel meta = Ui.label(DateUtil.display(event.getEventDate()) + "   \u2022   " + event.getVenue(),
                11, Font.PLAIN, Theme.MUTED);
        meta.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel description = Ui.label(shorten(event.getDescription(), 92), 11, Font.PLAIN, Theme.MUTED);
        description.setAlignmentX(Component.LEFT_ALIGNMENT);

        SeatHeatmap heatmap = new SeatHeatmap(registered, Math.max(1, event.getCapacity()));
        heatmap.setAlignmentX(Component.LEFT_ALIGNMENT);

        int seatsLeft = Math.max(0, event.getCapacity() - registered);
        String seatText = event.getStatus() == EventStatus.UPCOMING
                ? seatsLeft + " seat(s) left"
                : registered + " / " + event.getCapacity() + " registered";
        Color seatColor = seatColour(event, seatsLeft);
        JLabel capacity = Ui.label(seatText, 10, Font.BOLD, seatColor);
        capacity.setAlignmentX(Component.LEFT_ALIGNMENT);

        actionRow.setOpaque(false);
        actionRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        add(chips);
        add(Box.createVerticalStrut(9));
        add(name);
        add(Box.createVerticalStrut(4));
        add(meta);
        add(Box.createVerticalStrut(4));
        add(description);
        add(Box.createVerticalGlue());
        add(heatmap);
        add(Box.createVerticalStrut(5));
        add(capacity);
        add(Box.createVerticalStrut(9));
        add(actionRow);

        MouseAdapter hover = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!selected) {
                    setOutlineColor(Theme.alpha(Theme.VIOLET, 160));
                }
                setShadowSize(14);
                hoverActive = true;
                updateHover(e, EventCard.this);
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                updateHover(e, EventCard.this);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                Point point = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), EventCard.this);
                if (!contains(point)) {
                    if (!selected) {
                        setOutlineColor(Theme.BORDER);
                    }
                    setShadowSize(8);
                    hoverActive = false;
                    targetTiltX = 0f;
                    targetTiltY = 0f;
                    ensureTiltAnimation();
                    repaint();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (onSelect != null) {
                    onSelect.accept(event);
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                startRipple(e.getX(), e.getY());
            }
        };
        addMouseListener(hover);
        addMouseMotionListener(hover);

        MouseMotionAdapter childMotion = new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                hoverActive = true;
                updateHover(e, EventCard.this);
            }
        };
        MouseAdapter childExit = new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                Point point = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), EventCard.this);
                if (!contains(point)) {
                    if (!selected) {
                        setOutlineColor(Theme.BORDER);
                    }
                    setShadowSize(8);
                    hoverActive = false;
                    targetTiltX = 0f;
                    targetTiltY = 0f;
                    ensureTiltAnimation();
                    repaint();
                }
            }
        };
        for (Component child : getComponents()) {
            child.addMouseListener(hover);
            child.addMouseMotionListener(childMotion);
            child.addMouseListener(childExit);
        }
    }

    public Event event() {
        return event;
    }

    public void setOnSelect(Consumer<Event> onSelect) {
        this.onSelect = onSelect;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        setOutlineColor(selected ? Theme.VIOLET : Theme.BORDER);
        setFillColor(selected
                ? (Theme.isDark()
                        ? Theme.alpha(Theme.mix(Theme.CARD_SOLID, Theme.VIOLET, 0.24f), 214)
                        : Theme.CARD_ALT)
                : Theme.CARD);
    }

    public void setAction(String text, GlowButton.Style style, Runnable action) {
        GlowButton button = new GlowButton(text, style);
        button.setFont(Theme.font(Font.BOLD, 11));
        button.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        button.addActionListener(e -> action.run());
        actionRow.removeAll();
        actionRow.add(button);
        actionRow.revalidate();
    }

    @Override
    public void paint(Graphics g) {
        if (!Motion.isReduced() && (hoverLift > 0.005f
                || Math.abs(tiltX) > 0.002f || Math.abs(tiltY) > 0.002f)) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double cx = getWidth() / 2.0;
            double cy = getHeight() / 2.0;
            double scale = 1.0 + hoverLift * 0.014;
            g2.translate(cx, cy - hoverLift * 2.0);
            g2.scale(scale - Math.abs(tiltX) * 0.018, scale - Math.abs(tiltY) * 0.018);
            g2.shear(tiltY * 0.014, -tiltX * 0.014);
            g2.translate(-cx, -cy);
            super.paint(g2);
            g2.dispose();
            return;
        }
        super.paint(g);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.clip(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC));

        // Poster-like accent ribbon along the top edge.
        g2.setPaint(new GradientPaint(0, 0, Theme.VIOLET, getWidth(), 0, Theme.CYAN));
        g2.fillRoundRect(0, 0, getWidth(), 4, 4, 4);

        if (hoverActive || hoverLift > 0.02f) {
            float radius = Math.max(getWidth(), getHeight()) * 0.72f;
            Point2D centre = new Point2D.Float(hoverX, hoverY);
            g2.setPaint(new RadialGradientPaint(centre, radius,
                    new float[]{0f, 0.55f, 1f},
                    new Color[]{Theme.alpha(Color.WHITE, Theme.isDark() ? 38 : 64),
                            Theme.alpha(Theme.VIOLET, 18), Theme.alpha(Theme.VIOLET, 0)}));
            g2.fillRect(0, 0, getWidth(), getHeight());
        }
        if (ripple >= 0f) {
            float radius = (float) Math.hypot(getWidth(), getHeight()) * (0.12f + ripple * 0.9f);
            int alpha = (int) (58 * (1f - ripple));
            g2.setColor(new Color(255, 255, 255, Math.max(0, alpha)));
            g2.fill(new Ellipse2D.Float(rippleX - radius, rippleY - radius, radius * 2, radius * 2));
        }
        g2.dispose();
    }

    private void ensureTiltAnimation() {
        if (Motion.isReduced()) {
            tiltX = 0f;
            tiltY = 0f;
            hoverLift = 0f;
            return;
        }
        if (tiltAnimator != null && tiltAnimator.isRunning()) {
            return;
        }
        tiltAnimator = new Timer(16, e -> {
            float targetLift = hoverActive ? 1f : 0f;
            tiltX += (targetTiltX - tiltX) * 0.24f;
            tiltY += (targetTiltY - tiltY) * 0.24f;
            hoverLift += (targetLift - hoverLift) * 0.24f;
            if (!hoverActive && Math.abs(tiltX) < 0.01f && Math.abs(tiltY) < 0.01f && hoverLift < 0.01f) {
                tiltX = 0f;
                tiltY = 0f;
                hoverLift = 0f;
                ((Timer) e.getSource()).stop();
            }
            repaint();
        });
        tiltAnimator.start();
    }

    private void startRipple(int x, int y) {
        if (Motion.isReduced()) {
            return;
        }
        rippleX = x;
        rippleY = y;
        ripple = 0f;
        Timer timer = new Timer(16, null);
        timer.addActionListener(e -> {
            ripple += 0.055f;
            if (ripple >= 1f) {
                ripple = -1f;
                ((Timer) e.getSource()).stop();
            }
            repaint();
        });
        timer.start();
    }

    private void updateHover(MouseEvent e, Component target) {
        Point point = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), target);
        hoverX = point.x;
        hoverY = point.y;
        hoverActive = true;
        if (getWidth() > 0 && getHeight() > 0 && !Motion.isReduced()) {
            targetTiltX = ((hoverX / (float) getWidth()) - 0.5f) * 2f;
            targetTiltY = ((hoverY / (float) getHeight()) - 0.5f) * 2f;
            ensureTiltAnimation();
        }
        repaint();
    }

    private static RoundedPanel countdownPill(Event event) {
        if (event.getStatus() != EventStatus.UPCOMING) {
            return null;
        }
        long days = ChronoUnit.DAYS.between(LocalDate.now(), event.getEventDate());
        String text;
        Color color;
        if (days < 0) {
            text = "Past";
            color = Theme.MUTED;
        } else if (days == 0) {
            text = "Today";
            color = Theme.WARNING;
        } else if (days == 1) {
            text = "Tomorrow";
            color = Theme.WARNING;
        } else if (days <= 7) {
            text = "In " + days + " days";
            color = Theme.VIOLET;
        } else {
            text = "In " + days + " days";
            color = Theme.MUTED;
        }
        RoundedPanel pill = new RoundedPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        pill.setArc(999);
        pill.setOutlineColor(null);
        pill.setFillColor(Theme.alpha(color, Theme.isDark() ? 46 : 22));
        pill.setBorder(BorderFactory.createEmptyBorder(4, 9, 4, 9));
        pill.add(Ui.label("\u25CF " + text, 9, Font.BOLD, color));
        return pill;
    }

    private static Color seatColour(Event event, int seatsLeft) {
        if (event.getStatus() != EventStatus.UPCOMING) {
            return Theme.MUTED;
        }
        if (seatsLeft <= 0) {
            return Theme.DANGER;
        }
        int capacity = Math.max(1, event.getCapacity());
        double used = (capacity - seatsLeft) / (double) capacity;
        if (seatsLeft <= 5 || used >= 0.85) {
            return Theme.WARNING;
        }
        return Theme.MUTED;
    }

    private static Chip statusChip(EventStatus status) {
        return switch (status) {
            case UPCOMING -> new Chip("Upcoming", Theme.SUCCESS, Theme.SUCCESS_BG);
            case COMPLETED -> new Chip("Completed", Theme.NEUTRAL, Theme.NEUTRAL_BG);
            case CANCELLED -> new Chip("Cancelled", Theme.DANGER, Theme.DANGER_BG);
        };
    }

    private static String shorten(String text, int max) {
        String value = text == null ? "" : text.trim();
        return value.length() <= max ? value : value.substring(0, Math.max(0, max - 1)) + "\u2026";
    }

    /** Segmented capacity strip that reads like a seat map at a glance. */
    private static final class SeatHeatmap extends JPanel {
        private static final int SEGMENTS = 18;

        private final int filled;
        private final int capacity;

        private SeatHeatmap(int filled, int capacity) {
            this.filled = Math.max(0, filled);
            this.capacity = capacity;
            setOpaque(false);
            setPreferredSize(new Dimension(100, 9));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 9));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            int gap = 3;
            int segmentWidth = Math.max(2, (width - gap * (SEGMENTS - 1)) / SEGMENTS);
            double ratio = Math.min(1.0, filled / (double) capacity);
            int lit = (int) Math.round(ratio * SEGMENTS);
            boolean full = filled >= capacity;
            for (int i = 0; i < SEGMENTS; i++) {
                int x = i * (segmentWidth + gap);
                if (x + segmentWidth > width) {
                    break;
                }
                if (i < lit) {
                    float position = lit <= 1 ? 0f : i / (float) (lit - 1);
                    Color start = full ? Theme.DANGER : Theme.VIOLET;
                    Color end = full ? new Color(0xF58B8F) : Theme.CYAN;
                    g2.setPaint(new GradientPaint(x, 0, blend(start, end, position),
                            x + segmentWidth, 0, blend(start, end, Math.min(1f, position + 0.18f))));
                } else {
                    g2.setColor(Theme.alpha(Theme.BORDER, Theme.isDark() ? 190 : 210));
                }
                g2.fillRoundRect(x, 0, segmentWidth, height, height, height);
            }
            g2.dispose();
        }

        private static Color blend(Color a, Color b, float t) {
            float clamped = Math.max(0f, Math.min(1f, t));
            return new Color(
                    Math.round(a.getRed() + (b.getRed() - a.getRed()) * clamped),
                    Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * clamped),
                    Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * clamped));
        }
    }
}
