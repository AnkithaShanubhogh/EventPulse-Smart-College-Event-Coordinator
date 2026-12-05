package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JToggleButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Segmented Light / Dark / System appearance control. It works on light and
 * dark surfaces so it can sit in the app header, the login hero or Settings.
 */
public class ThemeSwitcher extends RoundedPanel {

    private final boolean onDark;
    private final Consumer<Theme.Mode> onChange;
    private final Map<Theme.Mode, ModeButton> buttons = new LinkedHashMap<>();

    public ThemeSwitcher(boolean onDark, Consumer<Theme.Mode> onChange) {
        super(new FlowLayout(FlowLayout.CENTER, 2, 2));
        this.onDark = onDark;
        this.onChange = onChange;

        setArc(999);
        setFillColor(onDark ? new Color(255, 255, 255, 18) : Theme.CARD_ALT);
        setOutlineColor(onDark ? new Color(255, 255, 255, 30) : Theme.BORDER);
        setBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3));

        ButtonGroup group = new ButtonGroup();
        for (Theme.Mode mode : Theme.Mode.values()) {
            ModeButton button = new ModeButton(mode);
            button.addActionListener(e -> {
                if (onChange != null) {
                    onChange.accept(mode);
                }
            });
            group.add(button);
            buttons.put(mode, button);
            add(button);
        }
        setMode(Theme.mode());
    }

    public void setMode(Theme.Mode mode) {
        buttons.forEach((key, button) -> button.setSelected(key == mode));
    }

    private final class ModeButton extends JToggleButton {

        private ModeButton(Theme.Mode mode) {
            super(mode.label());
            setFont(Theme.font(Font.BOLD, 10));
            setBorder(BorderFactory.createEmptyBorder(6, 11, 6, 11));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(mode.description());
            setForeground(onDark ? Theme.SIDEBAR_TEXT : Theme.MUTED);
            addItemListener(e -> repaint());
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int arc = getHeight();
            if (isSelected()) {
                g2.setPaint(new GradientPaint(0, 0, Theme.VIOLET, getWidth(), getHeight(),
                        Theme.ACCENT_DARK));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
                g2.setColor(new Color(255, 255, 255, 55));
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            } else if (getModel().isRollover()) {
                g2.setColor(onDark ? new Color(255, 255, 255, 26)
                        : Theme.alpha(Theme.VIOLET, 16));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            }
            g2.dispose();
            setForeground(isSelected() ? Color.WHITE : (onDark ? Theme.SIDEBAR_TEXT : Theme.MUTED));
            super.paintComponent(g);
        }
    }
}
