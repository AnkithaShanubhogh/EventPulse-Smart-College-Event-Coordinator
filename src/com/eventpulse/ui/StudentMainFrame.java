package com.eventpulse.ui;

import com.eventpulse.AppContext;
import com.eventpulse.security.AccessControl;
import com.eventpulse.security.Session;
import com.eventpulse.ui.component.BackgroundChoice;
import com.eventpulse.ui.component.BackgroundLayer;
import com.eventpulse.ui.component.BackgroundPickerDialog;
import com.eventpulse.ui.component.BackgroundPreset;
import com.eventpulse.ui.component.BackgroundSettings;
import com.eventpulse.ui.component.Chip;
import com.eventpulse.ui.component.CommandPalette;
import com.eventpulse.ui.component.FestivalIntro;
import com.eventpulse.ui.component.GradientPanel;
import com.eventpulse.ui.component.NavButton;
import com.eventpulse.ui.component.PageFade;
import com.eventpulse.ui.component.RoundedPanel;
import com.eventpulse.ui.component.ThemeSwitcher;
import com.eventpulse.ui.panel.EventCalendarPanel;
import com.eventpulse.ui.panel.ExploreEventsPanel;
import com.eventpulse.ui.panel.MyAttendancePanel;
import com.eventpulse.ui.panel.MyRegistrationsPanel;
import com.eventpulse.ui.panel.StudentDashboardPanel;
import com.eventpulse.ui.panel.StudentProfilePanel;

import javax.swing.BorderFactory;
import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayer;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Student workspace. It deliberately exposes only student pages; every service
 * it calls enforces the signed-in student's role and ownership.
 *
 * <p>Pages are built lazily on first visit so the workspace opens quickly.</p>
 */
public class StudentMainFrame extends JFrame {

    private static final Map<String, String[]> PAGES = new LinkedHashMap<>();

    static {
        PAGES.put("dashboard", new String[]{"My dashboard",
                "Your events, registrations and participation at a glance"});
        PAGES.put("explore", new String[]{"Explore events",
                "Discover upcoming campus events and reserve your seat"});
        PAGES.put("calendar", new String[]{"Calendar",
                "See the whole campus event calendar a month at a time"});
        PAGES.put("registrations", new String[]{"My registrations",
                "Every event you have registered for"});
        PAGES.put("attendance", new String[]{"My attendance",
                "Participation and attendance history across your events"});
        PAGES.put("profile", new String[]{"My profile",
                "Personal details, account security and password"});
    }

    private final AppContext context;
    private final Session session = AccessControl.current();
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardPanel = new JPanel(cardLayout);
    private final Map<String, NavButton> navButtons = new LinkedHashMap<>();
    private final Map<String, Refreshable> refreshables = new LinkedHashMap<>();
    private final Map<String, Supplier<JComponent>> cardFactories = new LinkedHashMap<>();
    private final Map<String, JComponent> cards = new LinkedHashMap<>();

    private JLabel titleLabel;
    private JLabel subtitleLabel;
    private JLabel dateLabel;
    private Chip searchChip;
    private Chip backgroundChip;
    private RoundedPanel dateChipPanel;
    private BackgroundLayer backgroundLayer;
    private String currentCard = "dashboard";
    private JLayer<JComponent> pageLayer;
    private long lastSystemCheck;
    private final Runnable backgroundListener =
            () -> SwingUtilities.invokeLater(this::applyHeaderChrome);

    public StudentMainFrame(AppContext context) {
        this.context = context;

        setTitle("EventPulse - Student");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1400, 880);
        setMinimumSize(new Dimension(1120, 740));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(buildSidebar(), BorderLayout.WEST);
        add(buildContent(), BorderLayout.CENTER);

        installShortcuts();
        installSystemWatcher();
        BackgroundSettings.addListener(backgroundListener);
        applyHeaderChrome();
        showCard("dashboard");
    }

    private JPanel buildSidebar() {
        GradientPanel sidebar = new GradientPanel(Theme.NAVY, Theme.INDIGO);
        sidebar.setLayout(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(252, 0));

        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.setBorder(BorderFactory.createEmptyBorder(26, 24, 20, 22));

        JLabel name = Ui.label("EventPulse", 23, Font.BOLD, Color.WHITE);
        JLabel tag = Ui.label("STUDENT WORKSPACE", 10, Font.BOLD, Theme.SIDEBAR_MUTED);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        tag.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedPanel badge = new RoundedPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        badge.setGradient(Theme.CYAN, Theme.VIOLET);
        badge.setOutlineColor(null);
        badge.setArc(999);
        badge.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        badge.setMaximumSize(new Dimension(120, 24));
        badge.setAlignmentX(Component.LEFT_ALIGNMENT);
        badge.add(Ui.label("STUDENT", 9, Font.BOLD, Color.WHITE));

        brand.add(name);
        brand.add(Box.createVerticalStrut(2));
        brand.add(tag);
        brand.add(Box.createVerticalStrut(12));
        brand.add(badge);
        sidebar.add(brand, BorderLayout.NORTH);

        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));

        JLabel section = Ui.label("MY CAMPUS", 10, Font.BOLD, Theme.SIDEBAR_MUTED);
        section.setBorder(BorderFactory.createEmptyBorder(0, 26, 8, 0));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        nav.add(section);

        addNav(nav, "dashboard", "Dashboard");
        addNav(nav, "explore", "Explore events");
        addNav(nav, "calendar", "Calendar");
        addNav(nav, "registrations", "My registrations");
        addNav(nav, "attendance", "My attendance");
        addNav(nav, "profile", "My profile");

        nav.add(Box.createVerticalStrut(18));
        JLabel accountSection = Ui.label("ACCOUNT", 10, Font.BOLD, Theme.SIDEBAR_MUTED);
        accountSection.setBorder(BorderFactory.createEmptyBorder(0, 26, 8, 0));
        accountSection.setAlignmentX(Component.LEFT_ALIGNMENT);
        nav.add(accountSection);
        NavButton logout = new NavButton("Log out", this::logout);
        logout.setForeground(new Color(0xF87171));
        navButtons.put("logout", logout);
        nav.add(logout);
        nav.add(Box.createVerticalGlue());

        sidebar.add(nav, BorderLayout.CENTER);
        sidebar.add(buildSidebarFooter(), BorderLayout.SOUTH);
        return sidebar;
    }

    private void addNav(JPanel nav, String key, String label) {
        NavButton button = new NavButton(label, () -> showCard(key));
        navButtons.put(key, button);
        nav.add(button);
        nav.add(Box.createVerticalStrut(2));
    }

    private JPanel buildSidebarFooter() {
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBorder(BorderFactory.createEmptyBorder(12, 18, 18, 18));

        JPanel userRow = new JPanel(new BorderLayout(10, 0));
        userRow.setOpaque(false);
        userRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        userRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        RoundedPanel avatar = new RoundedPanel(new BorderLayout());
        avatar.setGradient(Theme.CYAN, Theme.VIOLET);
        avatar.setOutlineColor(null);
        avatar.setArc(36);
        avatar.setPreferredSize(new Dimension(38, 38));
        avatar.setMaximumSize(new Dimension(38, 38));
        JLabel initial = Ui.label(session.initial(), 15, Font.BOLD, Color.WHITE);
        initial.setHorizontalAlignment(JLabel.CENTER);
        avatar.add(initial, BorderLayout.CENTER);

        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        names.add(Ui.label(session.displayName(), 13, Font.BOLD, Color.WHITE));
        names.add(Ui.label(session.loginName(), 11, Font.PLAIN, Theme.SIDEBAR_MUTED));

        userRow.add(avatar, BorderLayout.WEST);
        userRow.add(names, BorderLayout.CENTER);

        JLabel storage = Ui.label("Student portal  |  " + context.storage.label(), 10,
                Font.PLAIN, Theme.SIDEBAR_MUTED);
        storage.setAlignmentX(Component.LEFT_ALIGNMENT);
        storage.setBorder(BorderFactory.createEmptyBorder(10, 2, 0, 2));

        JLabel shortcut = Ui.label("Ctrl K  \u00b7  quick switch", 9, Font.PLAIN,
                Theme.SIDEBAR_MUTED);
        shortcut.setAlignmentX(Component.LEFT_ALIGNMENT);
        shortcut.setBorder(BorderFactory.createEmptyBorder(4, 2, 0, 2));

        footer.add(userRow);
        footer.add(storage);
        footer.add(shortcut);
        return footer;
    }

    private JPanel buildContent() {
        backgroundLayer = new BackgroundLayer(new BorderLayout());
        JPanel main = backgroundLayer;

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(22, 28, 14, 28));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titleLabel = Ui.label("My dashboard", 25, Font.BOLD, Theme.TEXT);
        subtitleLabel = Ui.label(" ", 13, Font.PLAIN, Theme.MUTED);
        titles.add(titleLabel);
        titles.add(Box.createVerticalStrut(3));
        titles.add(subtitleLabel);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.setOpaque(false);
        searchChip = new Chip("Ctrl+K", Theme.TEXT, Theme.CARD);
        searchChip.setBaseOutline(Theme.BORDER);
        searchChip.setBorder(BorderFactory.createEmptyBorder(7, 11, 7, 11));
        searchChip.setOnClick(this::openPalette);
        right.add(searchChip);

        backgroundChip = new Chip("Background", Color.WHITE, Theme.NAVY);
        backgroundChip.setBorder(BorderFactory.createEmptyBorder(7, 11, 7, 11));
        backgroundChip.setToolTipText(
                "Choose an animated school-event background or insert your own GIF, PNG or JPG");
        backgroundChip.setOnClick(() -> BackgroundPickerDialog.show(this));
        right.add(backgroundChip);

        Chip accentChip = new Chip(Theme.accent().label(), Theme.ACCENT_DARK, Theme.ACCENT_LIGHT);
        accentChip.setBorder(BorderFactory.createEmptyBorder(7, 11, 7, 11));
        accentChip.setToolTipText("Click to switch accent color palette");
        accentChip.setOnClick(() -> switchAccent(Theme.nextAccent()));
        right.add(accentChip);
        right.add(new ThemeSwitcher(false, this::switchTheme));
        RoundedPanel portalChip = new RoundedPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        portalChip.setFillColor(Theme.isDark() ? Theme.alpha(Theme.CYAN, 40) : new Color(0xE0FAF7));
        portalChip.setOutlineColor(null);
        portalChip.setArc(999);
        portalChip.setBorder(BorderFactory.createEmptyBorder(7, 11, 7, 11));
        portalChip.add(Ui.label("STUDENT PORTAL", 10, Font.BOLD,
                Theme.isDark() ? Theme.CYAN : new Color(0x0E8C86)));

        dateChipPanel = new RoundedPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        dateChipPanel.setFillColor(Theme.CARD);
        dateChipPanel.setOutlineColor(Theme.BORDER);
        dateChipPanel.setArc(999);
        dateChipPanel.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy"));
        dateLabel = Ui.label(today, 12, Font.BOLD, Theme.MUTED);
        dateChipPanel.add(dateLabel);

        right.add(portalChip);
        right.add(dateChipPanel);
        header.add(titles, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        main.add(header, BorderLayout.NORTH);

        cardPanel.setOpaque(false);
        cardPanel.setBorder(BorderFactory.createEmptyBorder(6, 26, 22, 26));

        // Factories only: each screen is built when it is first opened.
        registerCard("dashboard", () -> new StudentDashboardPanel(context, this::showCard));
        registerCard("explore", () -> new ExploreEventsPanel(context, this::showCard));
        registerCard("calendar", () -> new EventCalendarPanel(context, this::showCard));
        registerCard("registrations", () -> new MyRegistrationsPanel(context, this::showCard));
        registerCard("attendance", () -> new MyAttendancePanel(context));
        registerCard("profile", () -> new StudentProfilePanel(context));

        pageLayer = PageFade.wrap(cardPanel);
        main.add(pageLayer, BorderLayout.CENTER);
        return main;
    }

    private void registerCard(String key, Supplier<JComponent> factory) {
        cardFactories.put(key, factory);
    }

    /** Keeps the header legible over bright festival artwork. */
    private void applyHeaderChrome() {
        if (titleLabel == null || backgroundLayer == null) {
            return;
        }
        boolean artwork = backgroundLayer.hasArtwork();
        if (artwork) {
            Color glass = new Color(10, 14, 34, 150);
            Color rim = new Color(255, 255, 255, 64);
            titleLabel.setForeground(Color.WHITE);
            subtitleLabel.setForeground(new Color(0xDCE4F8));
            searchChip.setColors(Color.WHITE, glass);
            searchChip.setBaseOutline(rim);
            backgroundChip.setColors(Color.WHITE, glass);
            backgroundChip.setBaseOutline(rim);
            dateChipPanel.setFillColor(new Color(10, 14, 34, 130));
            dateChipPanel.setOutlineColor(new Color(255, 255, 255, 56));
            dateLabel.setForeground(Color.WHITE);
        } else {
            titleLabel.setForeground(Theme.TEXT);
            subtitleLabel.setForeground(Theme.MUTED);
            searchChip.setColors(Theme.TEXT, Theme.CARD);
            searchChip.setBaseOutline(Theme.BORDER);
            backgroundChip.setColors(Color.WHITE, Theme.NAVY);
            backgroundChip.setBaseOutline(null);
            dateChipPanel.setFillColor(Theme.CARD);
            dateChipPanel.setOutlineColor(Theme.BORDER);
            dateLabel.setForeground(Theme.MUTED);
        }
        backgroundChip.revalidate();
        backgroundChip.repaint();
    }

    /** Creates the screen on first use, then reuses it for every later visit. */
    private JComponent ensureCard(String key) {
        JComponent existing = cards.get(key);
        if (existing != null) {
            return existing;
        }
        Supplier<JComponent> factory = cardFactories.get(key);
        if (factory == null) {
            return null;
        }
        JComponent created = factory.get();
        cards.put(key, created);
        cardPanel.add(created, key);
        if (created instanceof Refreshable refreshable) {
            refreshables.put(key, refreshable);
        }
        return created;
    }

    public void showCard(String key) {
        if (ensureCard(key) == null) {
            return;
        }
        boolean switching = !key.equals(currentCard);
        currentCard = key;
        cardLayout.show(cardPanel, key);
        if (switching) {
            PageFade.play(pageLayer);
        }
        String[] meta = PAGES.getOrDefault(key, new String[]{"EventPulse", " "});
        if (titleLabel != null) {
            titleLabel.setText(meta[0]);
            subtitleLabel.setText(meta[1]);
        }
        navButtons.forEach((k, button) -> button.setActive(k.equals(key)));

        Refreshable refreshable = refreshables.get(key);
        if (refreshable != null) {
            try {
                refreshable.onShow();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, friendly(ex.getMessage()),
                        "Could not refresh " + meta[0], JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /** Ctrl+K opens the floating command palette. */
    private void installShortcuts() {
        int mask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        KeyStroke stroke = KeyStroke.getKeyStroke(KeyEvent.VK_K, mask);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(stroke, "commandPalette");
        getRootPane().getActionMap().put("commandPalette", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                openPalette();
            }
        });
    }

    private void openPalette() {
        java.util.ArrayList<CommandPalette.Command> extras = new java.util.ArrayList<>(List.of(
                new CommandPalette.Command("Appearance: Light", "Theme",
                        () -> switchTheme(Theme.Mode.LIGHT)),
                new CommandPalette.Command("Appearance: Dark", "Theme",
                        () -> switchTheme(Theme.Mode.DARK)),
                new CommandPalette.Command("Appearance: Follow system", "Theme",
                        () -> switchTheme(Theme.Mode.SYSTEM)),
                new CommandPalette.Command("Cycle accent color", "Color",
                        () -> switchAccent(Theme.nextAccent())),
                new CommandPalette.Command("Background: Choose or insert GIF/image", "Background",
                        () -> BackgroundPickerDialog.show(this)),
                new CommandPalette.Command("Background: None (aurora)", "Background",
                        () -> BackgroundSettings.save(BackgroundChoice.none())),
                new CommandPalette.Command("Replay festival intro", "Intro",
                        () -> FestivalIntro.replay(this)),
                new CommandPalette.Command("Log out", "Account", this::logout)));
        for (Theme.Accent accent : Theme.Accent.values()) {
            extras.add(new CommandPalette.Command("Color: " + accent.label(), "Color",
                    () -> switchAccent(accent)));
        }
        for (BackgroundPreset preset : BackgroundPreset.values()) {
            if (preset.isNone()) {
                continue;
            }
            extras.add(new CommandPalette.Command("Background: " + preset.label(), "Background",
                    () -> BackgroundSettings.save(BackgroundChoice.preset(preset))));
        }
        CommandPalette.show(this, CommandPalette.navigationCommands(PAGES, this::showCard, extras));
    }

    private void switchAccent(Theme.Accent accent) {
        Theme.setAccent(accent);
        switchTheme(Theme.mode());
    }

    /** Rebuilds once if the desktop flips light/dark while System mode is active. */
    private void installSystemWatcher() {
        addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowGainedFocus(WindowEvent e) {
                if (Theme.mode() != Theme.Mode.SYSTEM) {
                    return;
                }
                long now = System.currentTimeMillis();
                if (now - lastSystemCheck < 3000) {
                    return;
                }
                lastSystemCheck = now;
                new SwingWorker<Boolean, Void>() {
                    @Override
                    protected Boolean doInBackground() {
                        return Theme.prefersDarkNow();
                    }

                    @Override
                    protected void done() {
                        try {
                            if (get() != Theme.isDark() && Theme.mode() == Theme.Mode.SYSTEM) {
                                switchTheme(Theme.Mode.SYSTEM);
                            }
                        } catch (Exception ignored) {
                            // Detection is optional; keep the current palette.
                        }
                    }
                }.execute();
            }
        });
    }

    /** Applies the chosen appearance and rebuilds this window with the new palette. */
    private void switchTheme(Theme.Mode mode) {
        Theme.setMode(mode);
        Theme.install(mode);
        String card = currentCard;
        StudentMainFrame next = new StudentMainFrame(context);
        next.showCard(card);
        next.setVisible(true);
        dispose();
    }

    private void logout() {
        int choice = JOptionPane.showConfirmDialog(this, "Log out of the student portal?",
                "Confirm logout", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        context.authService.logout();
        dispose();
        new LoginFrame(context).setVisible(true);
    }

    @Override
    public void dispose() {
        BackgroundSettings.removeListener(backgroundListener);
        super.dispose();
    }

    private static String friendly(String message) {
        return message == null || message.isBlank() ? "An unexpected error occurred." : message;
    }
}
