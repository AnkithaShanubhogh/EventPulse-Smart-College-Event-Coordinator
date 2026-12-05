package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.Locale;

/** Compact dashboard tile: caption, large value, accent orb and a footnote. */
public class StatCard extends RoundedPanel {

    private final JLabel valueLabel;
    private final JLabel footLabel;
    private Timer counter;
    private int countedValue;
    private int countedTarget;
    private String countedPrefix = "";
    private String countedSuffix = "";
    private boolean countedGrouping;

    public StatCard(String title, Color accent) {
        super();
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        setShadow(true);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

        JLabel caption = Ui.label(title.toUpperCase(Locale.ROOT), 10, Font.BOLD, Theme.MUTED);
        top.add(caption, BorderLayout.WEST);

        RoundedPanel orb = new RoundedPanel();
        orb.setGradient(accent, Theme.alpha(accent, 150));
        orb.setOutlineColor(null);
        orb.setArc(999);
        orb.setPreferredSize(new Dimension(26, 26));
        orb.setMaximumSize(new Dimension(26, 26));
        JLabel glyph = Ui.label("\u25C6", 10, Font.BOLD, Color.WHITE);
        glyph.setHorizontalAlignment(JLabel.CENTER);
        orb.add(glyph);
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
