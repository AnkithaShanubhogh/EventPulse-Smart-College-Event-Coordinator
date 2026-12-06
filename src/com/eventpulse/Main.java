package com.eventpulse;

import com.eventpulse.ui.LoginFrame;
import com.eventpulse.ui.Theme;
import com.eventpulse.util.WebRuntime;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/** Application entry point. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            long started = System.currentTimeMillis();
            log(started, "main started");
            Theme.install();
            log(started, "theme installed");
            try {
                AppContext context = AppContext.bootstrap();
                log(started, "data ready at " + context.dataDir);
                LoginFrame frame = new LoginFrame(context);
                log(started, "login frame built");
                frame.setVisible(true);
                log(started, "login frame visible");
                String demo = WebRuntime.demoPortal();
                if (!demo.isEmpty()) {
                    frame.openDemoPortal(demo);
                }
            } catch (Throwable failure) {
                failure.printStackTrace();
                JOptionPane.showMessageDialog(null,
                        "EventPulse could not start.\n\n" + failure.getMessage(),
                        "Startup error", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }

    private static void log(long started, String message) {
        if (WebRuntime.isWeb()) {
            System.out.println("[web " + (System.currentTimeMillis() - started) + " ms] " + message);
            System.out.flush();
        }
    }
}
