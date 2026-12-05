package com.eventpulse;

import com.eventpulse.security.AccessControl;
import com.eventpulse.ui.LoginFrame;
import com.eventpulse.ui.MainFrame;
import com.eventpulse.ui.StudentMainFrame;
import com.eventpulse.ui.Theme;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

/**
 * Optional helper that renders every admin and student screen to PNG files
 * under docs/screenshots. It runs against a throw-away seeded data directory so
 * real workspace data is never touched.
 *
 * <p>Run with: {@code java -cp "bin;lib/*" com.eventpulse.ScreenshotRunner}</p>
 */
public final class ScreenshotRunner {

    private ScreenshotRunner() {
    }

    public static void main(String[] args) throws Exception {
        // Optional: pass LIGHT/DARK/SYSTEM and an output folder to render a
        // specific appearance without changing the saved user preference.
        Theme.Mode mode = args.length > 0 ? Theme.Mode.parse(args[0]) : Theme.Mode.SYSTEM;
        Theme.install(mode);
        Path dataDir = Files.createTempDirectory("eventpulse-screenshots-");
        AppContext context = new AppContext(dataDir);
        SeedData.ensureSeeded(context);

        Path output = args.length > 1 ? Path.of(args[1]) : Path.of("docs", "screenshots");
        Files.createDirectories(output);
        clearOldScreenshots(output);

        LoginFrame login = new LoginFrame(context);
        login.setVisible(true);
        settle();
        capture(login, output.resolve("01-login-admin.png"));
        SwingUtilities.invokeAndWait(() -> login.selectPortal(LoginFrame.Portal.STUDENT));
        settle();
        capture(login, output.resolve("02-login-student.png"));
        login.dispose();

        context.authService.loginAdmin(SeedData.DEFAULT_USERNAME, SeedData.DEFAULT_PASSWORD.toCharArray());
        MainFrame main = new MainFrame(context);
        main.setVisible(true);
        settle();

        captureAdmin(main, output, "03-dashboard", "dashboard");
        captureAdmin(main, output, "03b-admin-calendar", "calendar");
        captureAdmin(main, output, "04-events", "events");
        captureAdmin(main, output, "05-registration", "register");
        captureAdmin(main, output, "06-participants", "participants");
        captureAdmin(main, output, "07-attendance", "attendance");
        captureAdmin(main, output, "08-reports", "reports");
        captureAdmin(main, output, "09-settings", "settings");
        main.dispose();

        context.authService.logout();
        context.authService.loginStudent(SeedData.DEFAULT_STUDENT_USN,
                SeedData.DEFAULT_STUDENT_PASSWORD.toCharArray());
        StudentMainFrame student = new StudentMainFrame(context);
        student.setVisible(true);
        settle();

        captureStudent(student, output, "10-student-dashboard", "dashboard");
        captureStudent(student, output, "10b-student-calendar", "calendar");
        captureStudent(student, output, "11-student-explore", "explore");
        captureStudent(student, output, "12-student-registrations", "registrations");
        captureStudent(student, output, "13-student-attendance", "attendance");
        captureStudent(student, output, "14-student-profile", "profile");
        student.dispose();

        AccessControl.clear();
        System.out.println("Screenshots written to " + output.toAbsolutePath());
        System.exit(0);
    }

    private static void captureAdmin(MainFrame frame, Path output, String name, String page) throws Exception {
        SwingUtilities.invokeAndWait(() -> frame.showCard(page));
        settle();
        capture(frame, output.resolve(name + ".png"));
    }

    private static void captureStudent(StudentMainFrame frame, Path output, String name, String page) throws Exception {
        SwingUtilities.invokeAndWait(() -> frame.showCard(page));
        settle();
        capture(frame, output.resolve(name + ".png"));
    }

    private static void clearOldScreenshots(Path output) throws Exception {
        try (Stream<Path> files = Files.list(output)) {
            files.filter(path -> path.getFileName().toString().toLowerCase().endsWith(".png"))
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (Exception ignored) {
                            // Best effort cleanup only.
                        }
                    });
        }
    }

    private static void settle() throws Exception {
        Thread.sleep(600);
        SwingUtilities.invokeAndWait(() -> {
        });
    }

    private static void capture(Window window, Path file) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                BufferedImage image = new BufferedImage(window.getWidth(), window.getHeight(),
                        BufferedImage.TYPE_INT_ARGB);
                Graphics2D graphics = image.createGraphics();
                window.paint(graphics);
                graphics.dispose();
                ImageIO.write(image, "png", file.toFile());
            } catch (Exception e) {
                throw new IllegalStateException("Could not capture " + file, e);
            }
        });
    }
}
