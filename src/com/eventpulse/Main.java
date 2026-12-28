package com.eventpulse;

import com.eventpulse.ui.LoginFrame;
import com.eventpulse.ui.Theme;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/** Application entry point. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            try {
                AppContext context = AppContext.bootstrap();
                LoginFrame frame = new LoginFrame(context);
                frame.setVisible(true);
            } catch (Throwable failure) {
                failure.printStackTrace();
                JOptionPane.showMessageDialog(null,
                        "EventPulse could not start.\n\n" + failure.getMessage(),
                        "Startup error", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}
