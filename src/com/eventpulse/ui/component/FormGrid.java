package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;

import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Two-column label/field grid shared by the event and registration forms. */
public class FormGrid extends JPanel {

    private static final int LABEL_WIDTH = 108;

    private final GridBagConstraints gbc = new GridBagConstraints();
    private int row;

    public FormGrid() {
        setOpaque(false);
        setLayout(new GridBagLayout());
        gbc.insets = new Insets(4, 0, 4, 10);
        gbc.anchor = GridBagConstraints.WEST;
    }

    public void addRow(String labelText, JComponent field) {
        JLabel label = Ui.label(labelText, 13, Font.PLAIN, Theme.MUTED);
        label.setPreferredSize(new Dimension(LABEL_WIDTH, 30));

        gbc.gridy = row++;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.NONE;
        add(label, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        add(field, gbc);
    }

    public void addFull(JComponent component) {
        gbc.gridy = row++;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        gbc.weightx = 1;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        add(component, gbc);
        gbc.gridwidth = 1;
    }

    public void addGap(int height) {
        gbc.gridy = row++;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        add(Box.createVerticalStrut(height), gbc);
        gbc.gridwidth = 1;
    }
}
