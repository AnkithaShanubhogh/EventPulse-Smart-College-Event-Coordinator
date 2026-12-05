package com.eventpulse.ui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.prefs.Preferences;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * EventPulse design tokens: Midnight Navy, Deep Indigo, Electric Violet,
 * Neon Cyan, Soft White and Slate Grey. Every screen reads these values so the
 * whole product stays consistent.
 *
 * <p>The palette is switchable at runtime between a light theme, a dark theme
 * and the operating system preference. Because every component reads these
 * tokens while it is built, switching a theme rebuilds the active window; that
 * keeps the code simple and guarantees that custom-painted cards, chips and
 * charts pick up the new colours.</p>
 */
public final class Theme {

    /** Appearance preference for the whole application. */
    public enum Mode {
        LIGHT("Light", "Always use the light workspace"),
        DARK("Dark", "Always use the dark workspace"),
        SYSTEM("System", "Follow the operating system appearance");

        private final String label;
        private final String description;

        Mode(String label, String description) {
            this.label = label;
            this.description = description;
        }

        public String label() {
            return label;
        }

        public String description() {
            return description;
        }

        public static Mode parse(String value) {
            if (value == null || value.isBlank()) {
                return SYSTEM;
            }
            try {
                return valueOf(value.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                return SYSTEM;
            }
        }
    }

    private static final Preferences PREFS = Preferences.userRoot().node("com/eventpulse/appearance");
    private static final String MODE_KEY = "mode";

    // Core brand palette (accent colours are shared by both themes).
    public static Color NAVY = new Color(0x101827);
    public static Color INDIGO = new Color(0x20213D);
    public static Color VIOLET = new Color(0x7966F5);
    public static Color CYAN = new Color(0x29D9D0);
    public static Color SOFT_WHITE = new Color(0xF5F7FB);
    public static Color SLATE = new Color(0x8491A5);

    // Semantic names used by the screens.
    public static Color ACCENT = VIOLET;
    public static Color ACCENT_DARK = new Color(0x6151D9);
    public static Color ACCENT_LIGHT = new Color(0xEDEBFF);
    public static Color BACKGROUND = SOFT_WHITE;
    public static Color CARD = Color.WHITE;
    public static Color CARD_ALT = new Color(0xFAFBFF);
    public static Color BORDER = new Color(0xE4E9F2);
    public static Color BORDER_STRONG = new Color(0xD3DAE8);
    public static Color TEXT = NAVY;
    public static Color MUTED = SLATE;
    public static Color FAINT = new Color(0xAAB5C6);

    public static Color NEUTRAL = new Color(0x8491A5);
    public static Color NEUTRAL_BG = new Color(0xEFF2F7);

    public static Color SUCCESS = new Color(0x0F9F7A);
    public static Color SUCCESS_BG = new Color(0xDDF8EF);
    public static Color DANGER = new Color(0xE5484D);
    public static Color DANGER_BG = new Color(0xFDE7E8);
    public static Color WARNING = new Color(0xD9820B);
    public static Color WARNING_BG = new Color(0xFFF1D6);
    public static Color INFO = new Color(0x2788F6);
    public static Color INFO_BG = new Color(0xE3F0FF);

    public static Color SIDEBAR = NAVY;
    public static Color SIDEBAR_ACTIVE = new Color(0x232A4A);
    public static Color SIDEBAR_TEXT = new Color(0xCBD5E1);
    public static Color SIDEBAR_MUTED = new Color(0x6E7A91);

    public static Color SHADOW = NAVY;

    private static final String FONT_FAMILY = chooseFont();

    private static Mode currentMode = loadMode();
    private static boolean darkActive;

    static {
        applyPalette(false);
    }

    private Theme() {
    }

    /** Installs the persisted (or system) appearance; safe to call once at startup. */
    public static void install() {
        install(currentMode);
    }

    /** Installs a specific appearance and updates every UIManager default. */
    public static void install(Mode requested) {
        Mode effective = requested == null ? Mode.SYSTEM : requested;
        boolean dark = effective == Mode.DARK
                || (effective == Mode.SYSTEM && systemPrefersDark());
        currentMode = effective;
        darkActive = dark;
        applyPalette(dark);

        if (dark) {
            FlatDarkLaf.setup();
        } else {
            FlatLightLaf.setup();
        }
        configureDefaults(dark);
    }

    public static Mode mode() {
        return currentMode;
    }

    /** The appearance actually in use after resolving {@link Mode#SYSTEM}. */
    public static boolean isDark() {
        return darkActive;
    }

    /** Reads the desktop preference right now (may spawn a short-lived OS probe). */
    public static boolean prefersDarkNow() {
        return systemPrefersDark();
    }

    /** Cycles Light to Dark to System and back, for keyboard shortcuts. */
    public static Mode nextMode() {
        return switch (currentMode) {
            case LIGHT -> Mode.DARK;
            case DARK -> Mode.SYSTEM;
            case SYSTEM -> Mode.LIGHT;
        };
    }

    /** Persists the preference without re-installing it. */
    public static void setMode(Mode mode) {
        currentMode = mode == null ? Mode.SYSTEM : mode;
        PREFS.put(MODE_KEY, currentMode.name());
    }

    public static Font font(int style, int size) {
        return new Font(FONT_FAMILY, style, size);
    }

    public static Color alpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    /** A readable foreground for a filled status chip. */
    public static Color on(Color background) {
        return new Color(
                Math.max(0, Math.min(255, background.getRed() - 70)),
                Math.max(0, Math.min(255, background.getGreen() - 70)),
                Math.max(0, Math.min(255, background.getBlue() - 70)));
    }

    private static void applyPalette(boolean dark) {
        VIOLET = new Color(0x7966F5);
        CYAN = new Color(0x29D9D0);
        NAVY = new Color(0x101827);
        INDIGO = new Color(0x20213D);

        if (dark) {
            SOFT_WHITE = new Color(0x0B1020);
            SLATE = new Color(0x94A3B8);

            BACKGROUND = new Color(0x0B1020);
            CARD = new Color(0x151C2E);
            CARD_ALT = new Color(0x1A2233);
            BORDER = new Color(0x26314A);
            BORDER_STRONG = new Color(0x33405C);
            TEXT = new Color(0xEDF1F9);
            MUTED = new Color(0x94A3B8);
            FAINT = new Color(0x6B7A90);

            ACCENT = VIOLET;
            ACCENT_DARK = new Color(0xA99BFF);
            ACCENT_LIGHT = new Color(0x262142);

            NEUTRAL = new Color(0x94A3B8);
            NEUTRAL_BG = new Color(0x26314A);

            SUCCESS = new Color(0x2AD9A8);
            SUCCESS_BG = new Color(0x123B32);
            DANGER = new Color(0xFF6B6F);
            DANGER_BG = new Color(0x3A1C1F);
            WARNING = new Color(0xF0A73A);
            WARNING_BG = new Color(0x3A2C12);
            INFO = new Color(0x4FA3FF);
            INFO_BG = new Color(0x12283F);

            SIDEBAR = new Color(0x0A0F1C);
            SIDEBAR_ACTIVE = new Color(0x1A2340);
            SIDEBAR_TEXT = new Color(0xC7D2E3);
            SIDEBAR_MUTED = new Color(0x6B7790);
            SHADOW = Color.BLACK;
        } else {
            SOFT_WHITE = new Color(0xF5F7FB);
            SLATE = new Color(0x8491A5);

            BACKGROUND = SOFT_WHITE;
            CARD = Color.WHITE;
            CARD_ALT = new Color(0xFAFBFF);
            BORDER = new Color(0xE4E9F2);
            BORDER_STRONG = new Color(0xD3DAE8);
            TEXT = NAVY;
            MUTED = SLATE;
            FAINT = new Color(0xAAB5C6);

            ACCENT = VIOLET;
            ACCENT_DARK = new Color(0x6151D9);
            ACCENT_LIGHT = new Color(0xEDEBFF);

            NEUTRAL = new Color(0x8491A5);
            NEUTRAL_BG = new Color(0xEFF2F7);

            SUCCESS = new Color(0x0F9F7A);
            SUCCESS_BG = new Color(0xDDF8EF);
            DANGER = new Color(0xE5484D);
            DANGER_BG = new Color(0xFDE7E8);
            WARNING = new Color(0xD9820B);
            WARNING_BG = new Color(0xFFF1D6);
            INFO = new Color(0x2788F6);
            INFO_BG = new Color(0xE3F0FF);

            SIDEBAR = NAVY;
            SIDEBAR_ACTIVE = new Color(0x232A4A);
            SIDEBAR_TEXT = new Color(0xCBD5E1);
            SIDEBAR_MUTED = new Color(0x6E7A91);
            SHADOW = NAVY;
        }
    }

    private static void configureDefaults(boolean dark) {
        UIManager.put("defaultFont", font(Font.PLAIN, 14));
        UIManager.put("Component.arc", 14);
        UIManager.put("Button.arc", 14);
        UIManager.put("TextComponent.arc", 12);
        UIManager.put("ProgressBar.arc", 10);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.innerFocusWidth", 1);
        UIManager.put("Component.focusColor", VIOLET);
        UIManager.put("Component.borderColor", BORDER_STRONG);
        UIManager.put("Component.disabledBorderColor", BORDER);
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("TextField.margin", new java.awt.Insets(6, 10, 6, 10));
        UIManager.put("PasswordField.margin", new java.awt.Insets(6, 10, 6, 10));
        UIManager.put("ComboBox.padding", new java.awt.Insets(5, 9, 5, 7));

        Color grid = dark ? new Color(0x222C42) : new Color(0xEDF0F7);
        Color alternate = dark ? new Color(0x172032) : new Color(0xFBFCFE);
        Color header = dark ? new Color(0x1B2436) : new Color(0xF8FAFE);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.gridColor", grid);
        UIManager.put("Table.alternateRowColor", alternate);
        UIManager.put("Table.background", CARD);
        UIManager.put("Table.foreground", TEXT);
        UIManager.put("Table.selectionBackground", ACCENT_LIGHT);
        UIManager.put("Table.selectionForeground", TEXT);
        UIManager.put("TableHeader.background", header);
        UIManager.put("TableHeader.foreground", MUTED);
        UIManager.put("TableHeader.separatorColor", BORDER);
        UIManager.put("TableHeader.bottomSeparatorColor", BORDER);
        UIManager.put("TableHeader.font", font(Font.BOLD, 12));

        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new java.awt.Insets(2, 2, 2, 2));
        UIManager.put("ScrollPane.background", CARD);
        UIManager.put("Viewport.background", CARD);

        UIManager.put("TextField.placeholderForeground", FAINT);
        UIManager.put("PasswordField.showRevealButton", false);
        UIManager.put("OptionPane.messageFont", font(Font.PLAIN, 14));
        UIManager.put("OptionPane.buttonFont", font(Font.PLAIN, 13));
        UIManager.put("OptionPane.background", BACKGROUND);
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("TitlePane.unifiedBackground", true);
        UIManager.put("ToolTip.background", dark ? new Color(0x020617) : NAVY);
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("List.background", CARD);
        UIManager.put("List.foreground", TEXT);
        UIManager.put("List.selectionBackground", ACCENT_LIGHT);
        UIManager.put("List.selectionForeground", TEXT);
    }

    private static Mode loadMode() {
        try {
            return Mode.parse(PREFS.get(MODE_KEY, Mode.SYSTEM.name()));
        } catch (Exception ex) {
            return Mode.SYSTEM;
        }
    }

    /**
     * Best-effort operating-system dark-mode detection without extra
     * dependencies. Falls back to the light theme when it cannot be read.
     */
    public static boolean systemPrefersDark() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        try {
            if (os.contains("win")) {
                Process process = new ProcessBuilder("reg", "query",
                        "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                        "/v", "AppsUseLightTheme")
                        .redirectErrorStream(true)
                        .start();
                String output = new String(process.getInputStream().readAllBytes());
                process.waitFor(2, TimeUnit.SECONDS);
                Matcher matcher = Pattern.compile("AppsUseLightTheme\\s+REG_DWORD\\s+0x([0-9a-fA-F]+)")
                        .matcher(output);
                if (matcher.find()) {
                    return Integer.parseInt(matcher.group(1), 16) == 0;
                }
                return false;
            }
            if (os.contains("mac")) {
                Process process = new ProcessBuilder("defaults", "read", "-g", "AppleInterfaceStyle")
                        .redirectErrorStream(true)
                        .start();
                String output = new String(process.getInputStream().readAllBytes()).trim();
                process.waitFor(2, TimeUnit.SECONDS);
                return output.toLowerCase(Locale.ROOT).contains("dark");
            }
            if (os.contains("linux")) {
                Process process = new ProcessBuilder("gsettings", "get",
                        "org.gnome.desktop.interface", "color-scheme")
                        .redirectErrorStream(true)
                        .start();
                String output = new String(process.getInputStream().readAllBytes()).trim();
                process.waitFor(2, TimeUnit.SECONDS);
                return output.toLowerCase(Locale.ROOT).contains("dark");
            }
        } catch (Exception ignored) {
            // Detection is optional; light mode is a safe fallback.
        }
        return false;
    }

    private static String chooseFont() {
        List<String> preferred = Arrays.asList("Segoe UI Variable", "Segoe UI", "Inter",
                "Nunito Sans", "Calibri");
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getAvailableFontFamilyNames();
        for (String candidate : preferred) {
            for (String family : available) {
                if (family.equalsIgnoreCase(candidate)) {
                    return family;
                }
            }
        }
        return Font.SANS_SERIF;
    }
}
