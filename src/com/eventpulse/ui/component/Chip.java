package com.eventpulse.ui.component;

import com.eventpulse.ui.Ui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;

/** Small rounded status pill, e.g. "Present 12". */
public class Chip extends RoundedPanel {

    private final JLabel label;

    public Chip(String text, Color foreground, Color background) {
        super(new FlowLayout(FlowLayout.CENTER, 0, 0));
        setFillColor(background);
        setOutlineColor(null);
        setArc(999);
        setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
        label = Ui.label(text, 12, Font.BOLD, foreground);
        add(label);
    }

    public void setText(String text) {
        label.setText(text);
    }
}
