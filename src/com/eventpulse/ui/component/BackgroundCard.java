package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

/**
 * Settings / profile card that embeds the live {@link BackgroundGallery} plus
 * the festival intro and music switches. Shared by the administrator Settings
 * screen and the student profile so both roles can personalise the workspace.
 */
public final class BackgroundCard extends CardPanel {

    public BackgroundCard(Component dialogParent) {
        super("Workspace background");
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 540));
        setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel hint = Ui.label(
                "Click a tile to apply instantly. Your choice is remembered on this computer.",
                11, Font.PLAIN, Theme.MUTED);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);

        // 500px lets three tiles sit comfortably inside the right-hand column
        // of Settings and Profile without horizontal clipping; in the modal
        // picker the BorderLayout stretches it to the full dialog width.
        BackgroundGallery gallery = new BackgroundGallery(dialogParent);
        gallery.setAlignmentX(Component.LEFT_ALIGNMENT);
        gallery.setPreferredSize(new Dimension(500, 296));
        gallery.setMaximumSize(new Dimension(Integer.MAX_VALUE, 340));

        JCheckBox introToggle = option("Play festival intro after sign-in", IntroPreferences.isEnabled());
        introToggle.setToolTipText(
                "Shows a short animated montage with music after sign-in. Click or press Enter to enter the workspace.");
        introToggle.addActionListener(e -> IntroPreferences.setEnabled(introToggle.isSelected()));

        JCheckBox soundToggle = option("Festival intro music (synthesised live)", IntroPreferences.isSoundEnabled());
        soundToggle.setToolTipText(
                "Original 126 BPM festival loop composed in Java and played with javax.sound.midi - no audio files needed.");
        soundToggle.addActionListener(e -> IntroPreferences.setSoundEnabled(soundToggle.isSelected()));

        JLabel note1 = Ui.label(
                "Built-in scenes are original animated GIFs drawn in Java2D.",
                10, Font.PLAIN, Theme.FAINT);
        note1.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel note2 = Ui.label(
                "Custom files are copied to data/backgrounds/. Reduce motion stills all motion.",
                10, Font.PLAIN, Theme.FAINT);
        note2.setAlignmentX(Component.LEFT_ALIGNMENT);

        content.add(hint);
        content.add(Box.createVerticalStrut(10));
        content.add(gallery);
        content.add(Box.createVerticalStrut(10));
        content.add(introToggle);
        content.add(Box.createVerticalStrut(2));
        content.add(soundToggle);
        content.add(Box.createVerticalStrut(6));
        content.add(note1);
        content.add(Box.createVerticalStrut(1));
        content.add(note2);
        add(content, BorderLayout.CENTER);
    }

    private static JCheckBox option(String text, boolean selected) {
        JCheckBox box = new JCheckBox(text, selected);
        box.setOpaque(false);
        box.setFont(Theme.font(Font.PLAIN, 12));
        box.setForeground(Theme.TEXT);
        box.setFocusPainted(false);
        box.setAlignmentX(Component.LEFT_ALIGNMENT);
        return box;
    }
}
