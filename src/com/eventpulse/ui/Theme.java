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
import com.eventpulse.util.PreferenceSupport;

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

    /** Curated dual-tone accent palette for brand highlights, charts and 3D effects. */
    public enum Accent {
        COSMIC("Cosmic Violet", new Color(0x7966F5), new Color(0x29D9D0),
                new Color(0x6151D9), new Color(0xA99BFF), new Color(0xEDEBFF), new Color(0x262142)),
        OCEAN("Ocean Pulse", new Color(0x2563EB), new Color(0x22D3EE),
                new Color(0x1D4ED8), new Color(0x60A5FA), new Color(0xE8F1FF), new Color(0x162544)),
        INDIGO_GOLD("Indigo Gold", new Color(0x4F46E5), new Color(0xF59E0B),
                new Color(0x3730A3), new Color(0xC7D2FE), new Color(0xEEF2FF), new Color(0x231C42)),
        SKY_BLUE("Sky Blue", new Color(0x0284C7), new Color(0x38BDF8),
                new Color(0x075985), new Color(0x7DD3FC), new Color(0xE0F2FE), new Color(0x0C4A6E),
                new Color(0xEAF7FF)),
        LIGHT_PURPLE("Light Purple", new Color(0x7C3AED), new Color(0xA78BFA),
                new Color(0x5B21B6), new Color(0xC4B5FD), new Color(0xF3E8FF), new Color(0x2E1065),
                new Color(0xF5F0FF)),
        EMERALD("Emerald Aurora", new Color(0x10B981), new Color(0x38BDF8),
                new Color(0x059669), new Color(0x34D399), new Color(0xE4FAF2), new Color(0x11332B)),
        CORAL("Sunset Coral", new Color(0xF43F5E), new Color(0xFB923C),
                new Color(0xE11D48), new Color(0xFB7185), new Color(0xFFE9EE), new Color(0x3A1824)),
        GOLD("Royal Gold", new Color(0xD97706), new Color(0xFBBF24),
                new Color(0xB45309), new Color(0xF59E0B), new Color(0xFEF3C7), new Color(0x362811));

        private final String label;
        private final Color primary;
        private final Color secondary;
        private final Color lightDark;
        private final Color darkAccent;
        private final Color lightBg;
        private final Color darkBg;
        private final Color lightCanvas;

        Accent(String label, Color primary, Color secondary, Color lightDark,
               Color darkAccent, Color lightBg, Color darkBg) {
            this(label, primary, secondary, lightDark, darkAccent, lightBg, darkBg, new Color(0xF5F7FB));
        }

        Accent(String label, Color primary, Color secondary, Color lightDark,
               Color darkAccent, Color lightBg, Color darkBg, Color lightCanvas) {
            this.label = label;
            this.primary = primary;
            this.secondary = secondary;
            this.lightDark = lightDark;
            this.darkAccent = darkAccent;
            this.lightBg = lightBg;
            this.darkBg = darkBg;
            this.lightCanvas = lightCanvas;
        }

        public String label() {
            return label;
        }

        public Color primary() {
            return primary;
        }

        public Color secondary() {
            return secondary;
        }

        /** Page canvas behind the white cards in light mode. */
        public Color lightCanvas() {
            return lightCanvas;
        }

        public static Accent parse(String value) {
            if (value == null || value.isBlank()) {
                return COSMIC;
            }
            try {
                return valueOf(value.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                return COSMIC;
            }
        }
    }

    private static final Preferences PREFS = PreferenceSupport.node("com/eventpulse/appearance");
    private static final String MODE_KEY = "mode";
    private static final String ACCENT_KEY = "accent";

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
    /** Translucent glass card surface: lets the workspace artwork show through. */
    public static Color CARD = new Color(255, 255, 255, 214);
    /** Opaque card tone for popups, dialogs and toasts that sit above the app. */
    public static Color CARD_SOLID = Color.WHITE;
    /** Subtle translucent inner strip used for rows and tiles on a glass card. */
    public static Color CARD_INNER = new Color(255, 255, 255, 96);
    /** Slightly stronger translucent fill for hovered rows and tiles. */
    public static Color CARD_HOVER = new Color(255, 255, 255, 140);
    public static Color CARD_ALT = new Color(0xFAFBFF);
    public static Color BORDER = new Color(0xE4E9F2);
    public static Color BORDER_STRONG = new Color(0xD3DAE8);
    public static Color TEXT = NAVY;
    public static Color MUTED = new Color(0x4B5A70);
    public static Color FAINT = new Color(0x607086);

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
    private static Accent currentAccent = loadAccent();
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

    public static Accent accent() {
        return currentAccent;
    }

    public static void setAccent(Accent accent) {
        currentAccent = accent == null ? Accent.COSMIC : accent;
        if (PREFS != null) {
            try {
                PREFS.put(ACCENT_KEY, currentAccent.name());
            } catch (RuntimeException ignored) {
                // In-memory choice still applies when preferences cannot be saved.
            }
        }
        install(currentMode);
    }

    public static Accent nextAccent() {
        Accent[] all = Accent.values();
        return all[(currentAccent.ordinal() + 1) % all.length];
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
        if (PREFS != null) {
            try {
                PREFS.put(MODE_KEY, currentMode.name());
            } catch (RuntimeException ignored) {
                // The in-memory choice still applies when storage is unavailable.
            }
        }
    }

    public static Font font(int style, int size) {
        return new Font(FONT_FAMILY, style, size);
    }

    public static Color alpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    /** Linear RGB mix, used to derive tinted surfaces from the light canvas. */
    public static Color mix(Color a, Color b, float amount) {
        float t = Math.max(0f, Math.min(1f, amount));
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    /** A readable foreground for a filled status chip. */
    public static Color on(Color background) {
        return new Color(
                Math.max(0, Math.min(255, background.getRed() - 70)),
                Math.max(0, Math.min(255, background.getGreen() - 70)),
                Math.max(0, Math.min(255, background.getBlue() - 70)));
    }

    private static void applyPalette(boolean dark) {
        Accent palette = currentAccent == null ? Accent.COSMIC : currentAccent;
        VIOLET = palette.primary();
        CYAN = palette.secondary();
        NAVY = new Color(0x101827);
        INDIGO = new Color(0x20213D);

        if (dark) {
            SOFT_WHITE = new Color(0x0B1020);
            SLATE = new Color(0x94A3B8);

            BACKGROUND = new Color(0x0B1020);
            CARD = new Color(21, 28, 46, 212);
            CARD_SOLID = new Color(0x151C2E);
            CARD_INNER = new Color(255, 255, 255, 20);
            CARD_HOVER = new Color(255, 255, 255, 34);
            CARD_ALT = new Color(0x1A2233);
            BORDER = new Color(0x26314A);
            BORDER_STRONG = new Color(0x33405C);
            TEXT = new Color(0xEDF1F9);
            MUTED = new Color(0x94A3B8);
            FAINT = new Color(0x6B7A90);

            ACCENT = VIOLET;
            ACCENT_DARK = palette.darkAccent;
            ACCENT_LIGHT = palette.darkBg;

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
            Color canvas = palette.lightCanvas();
            SOFT_WHITE = canvas;
            SLATE = new Color(0x4B5A70);

            BACKGROUND = canvas;
            CARD = new Color(255, 255, 255, 214);
            CARD_SOLID = Color.WHITE;
            CARD_INNER = new Color(255, 255, 255, 96);
            CARD_HOVER = new Color(255, 255, 255, 140);
            CARD_ALT = mix(canvas, Color.WHITE, 0.55f);
            BORDER = new Color(0xE4E9F2);
            BORDER_STRONG = new Color(0xD3DAE8);
            TEXT = NAVY;
            MUTED = new Color(0x4B5A70);
            FAINT = new Color(0x607086);

            ACCENT = VIOLET;
            ACCENT_DARK = palette.lightDark;
            ACCENT_LIGHT = palette.lightBg;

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
        Color alternate = dark ? new Color(255, 255, 255, 10) : new Color(255, 255, 255, 46);
        Color header = dark ? new Color(27, 36, 54, 232) : new Color(248, 250, 254, 232);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.gridColor", grid);
        UIManager.put("Table.alternateRowColor", alternate);
        UIManager.put("Table.background", CARD_SOLID);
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
        UIManager.put("ScrollPane.background", CARD_SOLID);
        UIManager.put("Viewport.background", CARD_SOLID);

        UIManager.put("TextField.placeholderForeground", FAINT);
        UIManager.put("PasswordField.showRevealButton", false);
        UIManager.put("OptionPane.messageFont", font(Font.PLAIN, 14));
        UIManager.put("OptionPane.buttonFont", font(Font.PLAIN, 13));
        UIManager.put("OptionPane.background", BACKGROUND);
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("TitlePane.unifiedBackground", true);
        UIManager.put("ToolTip.background", dark ? new Color(0x020617) : NAVY);
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("List.background", CARD_SOLID);
        UIManager.put("List.foreground", TEXT);
        UIManager.put("List.selectionBackground", ACCENT_LIGHT);
        UIManager.put("List.selectionForeground", TEXT);
    }

    private static Mode loadMode() {
        if (PREFS == null) {
            return Mode.SYSTEM;
        }
        try {
            return Mode.parse(PREFS.get(MODE_KEY, Mode.SYSTEM.name()));
        } catch (Exception ex) {
            return Mode.SYSTEM;
        }
    }

    private static Accent loadAccent() {
        if (PREFS == null) {
            return Accent.COSMIC;
        }
        try {
            return Accent.parse(PREFS.get(ACCENT_KEY, Accent.COSMIC.name()));
        } catch (Exception ex) {
            return Accent.COSMIC;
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
