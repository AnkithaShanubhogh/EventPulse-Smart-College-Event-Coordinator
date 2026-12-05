package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;

/** A white rounded card with a soft shadow and an optional bold heading. */
public class CardPanel extends RoundedPanel {

    public CardPanel() {
        this(null);
    }

    public CardPanel(String title) {
        super(new BorderLayout(0, 14));
        setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        setShadow(true);
        if (title != null && !title.isBlank()) {
            add(header(title), BorderLayout.NORTH);
        }
    }

    private JPanel header(String title) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);

        RoundedPanel marker = new RoundedPanel();
        marker.setGradient(Theme.VIOLET, Theme.CYAN);
        marker.setOutlineColor(null);
        marker.setArc(6);
        marker.setPreferredSize(new Dimension(5, 18));
        marker.setMaximumSize(new Dimension(5, 18));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel heading = Ui.label(title, 15, Font.BOLD, Theme.TEXT);
        text.add(heading);
        text.add(Box.createVerticalStrut(1));

        row.add(marker, BorderLayout.WEST);
        row.add(text, BorderLayout.CENTER);
        return row;
    }
}
