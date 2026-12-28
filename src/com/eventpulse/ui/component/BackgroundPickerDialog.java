package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.KeyEvent;

/**
 * Modal gallery opened from the workspace header's Background chip and the
 * command palette. It wraps the same live-applying {@link BackgroundGallery}
 * used in Settings and the student profile.
 */
public final class BackgroundPickerDialog {

    private BackgroundPickerDialog() {
    }

    /** Opens the picker centred over the component's window. */
    public static void show(Component parent) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, "Workspace background", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 16, 24));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel kicker = Ui.label("APPEARANCE", 10, Font.BOLD, Theme.accent().primary());
        JLabel title = Ui.label("School-event workspace backgrounds", 21, Font.BOLD, Theme.TEXT);
        JLabel line1 = Ui.label("Pick an animated festival scene, return to the clean aurora backdrop, or insert your own GIF, PNG or JPG.",
                12, Font.PLAIN, Theme.MUTED);
        JLabel line2 = Ui.label("Click a tile to apply it instantly - every choice is remembered on this computer.",
                12, Font.PLAIN, Theme.MUTED);
        kicker.setAlignmentX(Component.LEFT_ALIGNMENT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        line1.setAlignmentX(Component.LEFT_ALIGNMENT);
        line2.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(kicker);
        header.add(Box.createVerticalStrut(4));
        header.add(title);
        header.add(Box.createVerticalStrut(6));
        header.add(line1);
        header.add(Box.createVerticalStrut(2));
        header.add(line2);
        root.add(header, BorderLayout.NORTH);

        BackgroundGallery gallery = new BackgroundGallery(dialog);
        root.add(gallery, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setOpaque(false);
        JLabel hint = Ui.label("Tip: turn on Reduce motion in Settings to keep animated backgrounds on a still frame.",
                11, Font.PLAIN, Theme.MUTED);
        JButton close = Ui.secondary("Close");
        close.addActionListener(e -> dialog.dispose());
        footer.add(hint, BorderLayout.CENTER);
        footer.add(close, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setSize(880, 512);
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(parent);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.setVisible(true);
    }
}
