package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;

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
import java.awt.Font;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Locale;

/** Compact dashboard tile: caption, large value, accent orb, footnote and optional click action. */
public class StatCard extends RoundedPanel {

    private final Color accent;
    private final JLabel valueLabel;
    private final JLabel footLabel;
    private Timer counter;
    private int countedValue;
    private int countedTarget;
    private String countedPrefix = "";
    private String countedSuffix = "";
    private boolean countedGrouping;
    private Runnable onClick;

    public StatCard(String title, Color accent) {
        super();
        this.accent = accent;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        setShadow(true);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

        JLabel caption = Ui.label(title.toUpperCase(Locale.ROOT), 10, Font.BOLD, Theme.MUTED);
        top.add(caption, BorderLayout.WEST);

        RoundedPanel orb = new RoundedPanel() {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                super.paintComponent(g);
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                int cx = getWidth() / 2;
                int cy = getHeight() / 2;
                int r = 4;
                java.awt.Polygon diamond = new java.awt.Polygon(
                        new int[]{cx, cx + r, cx, cx - r},
                        new int[]{cy - r, cy, cy + r, cy}, 4);
                g2.setColor(Color.WHITE);
                g2.fill(diamond);
                g2.dispose();
            }
        };
        orb.setGradient(accent, Theme.alpha(accent, 150));
        orb.setOutlineColor(null);
        orb.setArc(999);
        orb.setPreferredSize(new Dimension(26, 26));
        orb.setMaximumSize(new Dimension(26, 26));
        top.add(orb, BorderLayout.EAST);

        valueLabel = Ui.label("0", 30, Font.BOLD, Theme.TEXT);
        valueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        footLabel = Ui.label(" ", 12, Font.PLAIN, Theme.MUTED);
        footLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        add(top);
        add(Box.createVerticalStrut(8));
        add(valueLabel);
        add(Box.createVerticalStrut(2));
        add(footLabel);

        MouseAdapter hover = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                setOutlineColor(Theme.alpha(StatCard.this.accent, onClick != null ? 185 : 110));
                setShadowSize(onClick != null ? 14 : 11);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                Point point = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), StatCard.this);
                if (!contains(point)) {
                    setOutlineColor(Theme.BORDER);
                    setShadowSize(8);
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (onClick != null) {
                    onClick.run();
                }
            }
        };
        addMouseListener(hover);
        for (Component child : getComponents()) {
            child.addMouseListener(hover);
        }
    }

    /** Attaches an optional click action so this KPI tile navigates on click. */
    public void setOnClick(Runnable onClick) {
        this.onClick = onClick;
        Cursor cursor = onClick == null
                ? Cursor.getDefaultCursor()
                : Cursor.getPredefinedCursor(Cursor.HAND_CURSOR);
        setCursor(cursor);
        for (Component child : getComponents()) {
            child.setCursor(cursor);
        }
    }

    public void setValue(String value) {
        String text = value == null ? "" : value;
        int start = -1;
        int end = -1;
        for (int i = 0; i < text.length(); i++) {
            if (Character.isDigit(text.charAt(i))) {
                if (start < 0) {
                    start = i;
                }
                end = i;
            }
        }
        if (start < 0 || Motion.isReduced()) {
            stopCounter();
            valueLabel.setText(text);
            return;
        }

        String token = text.substring(start, end + 1);
        String numeric = token.replace(",", "");
        int target;
        try {
            target = (int) Math.round(Double.parseDouble(numeric));
        } catch (NumberFormatException ex) {
            stopCounter();
            valueLabel.setText(text);
            return;
        }
        if (target == countedTarget && text.equals(valueLabel.getText())) {
            return;
        }

        countedPrefix = text.substring(0, start);
        countedSuffix = text.substring(end + 1);
        countedGrouping = token.contains(",");
        countedTarget = target;
        int from = countedValue;
        stopCounter();
        long startedAt = System.currentTimeMillis();
        int duration = 520;
        counter = new Timer(16, e -> {
            float progress = (System.currentTimeMillis() - startedAt) / (float) duration;
            if (progress >= 1f) {
                countedValue = target;
                renderCounter();
                ((Timer) e.getSource()).stop();
            } else {
                countedValue = Math.round(from + (target - from) * Motion.easeOutCubic(progress));
                renderCounter();
            }
        });
        counter.start();
    }

    private void renderCounter() {
        String number = countedGrouping
                ? String.format(Locale.ROOT, "%,d", countedValue)
                : String.valueOf(countedValue);
        valueLabel.setText(countedPrefix + number + countedSuffix);
    }

    private void stopCounter() {
        if (counter != null && counter.isRunning()) {
            counter.stop();
        }
    }

    public void setFootnote(String text) {
        footLabel.setText(text == null || text.isBlank() ? " " : text);
    }
}
