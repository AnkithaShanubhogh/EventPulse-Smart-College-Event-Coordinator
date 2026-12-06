package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Small rounded status pill, e.g. "Present 12", optionally clickable as a filter. */
public class Chip extends RoundedPanel {

    private final JLabel label;
    private final Color foreground;
    private Runnable onClick;
    private boolean hovered;
    private boolean selected;

    public Chip(String text, Color foreground, Color background) {
        super(new FlowLayout(FlowLayout.CENTER, 0, 0));
        this.foreground = foreground;
        setFillColor(background);
        setOutlineColor(null);
        setArc(999);
        setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
        label = Ui.label(text, 12, Font.BOLD, foreground);
        add(label);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (onClick != null) {
                    hovered = true;
                    updateOutline();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (hovered) {
                    hovered = false;
                    updateOutline();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (onClick != null) {
                    onClick.run();
                }
            }
        };
        addMouseListener(mouse);
        label.addMouseListener(mouse);
    }

    public void setText(String text) {
        label.setText(text);
    }

    /** Makes this chip act as a clickable filter/action pill with hover feedback. */
    public void setOnClick(Runnable onClick) {
        this.onClick = onClick;
        Cursor cursor = onClick == null
                ? Cursor.getDefaultCursor()
                : Cursor.getPredefinedCursor(Cursor.HAND_CURSOR);
        setCursor(cursor);
        label.setCursor(cursor);
        updateOutline();
    }

    /** Highlights the chip when it represents the currently active filter. */
    public void setSelected(boolean selected) {
        if (this.selected != selected) {
            this.selected = selected;
            updateOutline();
        }
    }

    private void updateOutline() {
        if (selected) {
            setOutlineColor(foreground);
        } else if (hovered && onClick != null) {
            setOutlineColor(Theme.alpha(foreground, 140));
        } else {
            setOutlineColor(null);
        }
    }
}
