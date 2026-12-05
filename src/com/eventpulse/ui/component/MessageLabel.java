package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import java.awt.Font;

/** Inline feedback line that turns green for success and red for errors. */
public class MessageLabel extends JLabel {

    public MessageLabel() {
        setFont(Theme.font(Font.PLAIN, 12));
        setForeground(Theme.MUTED);
        setText(" ");
        setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
    }

    public void info(String message) {
        setForeground(Theme.MUTED);
        apply(message);
    }

    public void success(String message) {
        setForeground(Theme.SUCCESS);
        apply(message);
    }

    public void error(String message) {
        setForeground(Theme.DANGER);
        apply(message);
    }

    public void clear() {
        setText(" ");
        setToolTipText(null);
    }

    private void apply(String message) {
        String text = message == null || message.isBlank() ? " " : message;
        setText(text);
        setToolTipText(text);
    }
}
