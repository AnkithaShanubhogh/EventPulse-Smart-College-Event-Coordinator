package com.eventpulse.ui.panel;

import com.eventpulse.AppContext;
import com.eventpulse.repository.file.StorageConfig;
import com.eventpulse.security.AccessControl;
import com.eventpulse.security.Session;
import com.eventpulse.ui.Refreshable;
import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;
import com.eventpulse.ui.component.BackgroundCard;
import com.eventpulse.ui.component.CardPanel;
import com.eventpulse.ui.component.Chip;
import com.eventpulse.ui.component.FormGrid;
import com.eventpulse.ui.component.MessageLabel;
import com.eventpulse.ui.component.Motion;
import com.eventpulse.ui.component.RoundedPanel;
import com.eventpulse.ui.component.ThemeSwitcher;
import com.eventpulse.ui.component.ToastHost;
import com.eventpulse.ui.component.WrapLayout;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/** Administrator account security, storage backend and workspace information. */
public class SettingsPanel extends JPanel implements Refreshable {

    private final AppContext context;
    private final Consumer<Theme.Mode> onThemeChange;

    private final JPasswordField currentField = new JPasswordField(14);
    private final JPasswordField newField = new JPasswordField(14);
    private final JPasswordField confirmField = new JPasswordField(14);
    private final MessageLabel message = new MessageLabel();
    private final JButton saveButton = Ui.primary("Update password");
    private final JLabel identityLabel = Ui.label(" ", 20, Font.BOLD, Theme.TEXT);
    private final JLabel roleLabel = Ui.label(" ", 12, Font.PLAIN, Theme.MUTED);

    public SettingsPanel(AppContext context) {
        this(context, null);
    }

    public SettingsPanel(AppContext context, Consumer<Theme.Mode> onThemeChange) {
        this.context = context;
        this.onThemeChange = onThemeChange;

        setOpaque(false);
        setLayout(new BorderLayout(16, 16));
        setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        add(buildAccountCard(), BorderLayout.WEST);
        add(buildRightColumn(), BorderLayout.CENTER);

        saveButton.addActionListener(e -> changePassword());
    }

    private CardPanel buildAccountCard() {
        CardPanel card = new CardPanel("Account security");
        card.setPreferredSize(new Dimension(430, 0));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        RoundedPanel identity = new RoundedPanel(new BorderLayout(12, 0));
        identity.setGradient(Theme.NAVY, Theme.INDIGO);
        identity.setOutlineColor(null);
        identity.setArc(16);
        identity.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        identity.setMaximumSize(new Dimension(Integer.MAX_VALUE, 88));
        identity.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedPanel avatar = new RoundedPanel(new BorderLayout());
        avatar.setGradient(Theme.VIOLET, Theme.CYAN);
        avatar.setOutlineColor(null);
        avatar.setArc(999);
        avatar.setPreferredSize(new Dimension(46, 46));
        avatar.setMaximumSize(new Dimension(46, 46));
        JLabel initial = Ui.label(AccessControl.current().initial(), 18, Font.BOLD, java.awt.Color.WHITE);
        initial.setHorizontalAlignment(JLabel.CENTER);
        avatar.add(initial, BorderLayout.CENTER);

        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        identityLabel.setForeground(java.awt.Color.WHITE);
        roleLabel.setForeground(Theme.SIDEBAR_TEXT);
        names.add(identityLabel);
        names.add(Box.createVerticalStrut(2));
        names.add(roleLabel);

        identity.add(avatar, BorderLayout.WEST);
        identity.add(names, BorderLayout.CENTER);

        JLabel formTitle = Ui.label("CHANGE ADMINISTRATOR PASSWORD", 10, Font.BOLD, Theme.MUTED);
        formTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        FormGrid grid = new FormGrid();
        currentField.setEchoChar('\u2022');
        newField.setEchoChar('\u2022');
        confirmField.setEchoChar('\u2022');
        grid.addRow("Current", currentField);
        grid.addRow("New", newField);
        grid.addRow("Confirm", confirmField);

        saveButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        saveButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        message.setAlignmentX(Component.LEFT_ALIGNMENT);

        content.add(identity);
        content.add(Box.createVerticalStrut(22));
        content.add(formTitle);
        content.add(Box.createVerticalStrut(10));
        content.add(grid);
        content.add(Box.createVerticalStrut(14));
        content.add(saveButton);
        content.add(Box.createVerticalStrut(8));
        content.add(message);
        content.add(Box.createVerticalStrut(18));

        JLabel note = Ui.label("Use at least 8 characters. The new password is hashed with "
                + "PBKDF2-HMAC-SHA256 and a fresh random salt.", 11, Font.PLAIN, Theme.MUTED);
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(note);
        content.add(Box.createVerticalGlue());

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JComponent buildRightColumn() {
        JPanel column = Ui.scrollableColumn();
        column.add(new BackgroundCard(this));
        column.add(Box.createVerticalStrut(16));
        column.add(buildPaletteCard());
        column.add(Box.createVerticalStrut(16));
        column.add(buildStorageCard());
        column.add(Box.createVerticalStrut(16));
        column.add(buildSecurityCard());
        column.add(Box.createVerticalGlue());
        return Ui.transparentScroll(column);
    }

    private CardPanel buildStorageCard() {
        CardPanel card = new CardPanel("Storage backend");
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        top.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(new Chip(context.storage.label(), Theme.SUCCESS, Theme.SUCCESS_BG));
        top.add(new Chip(context.storage == AppContext.Storage.MYSQL ? "JDBC" : "Local files",
                Theme.ACCENT_DARK, Theme.ACCENT_LIGHT));

        JLabel detail = Ui.label(context.storage == AppContext.Storage.MYSQL
                ? "MySQL 8 is enabled through db.properties. The schema and seed data are created automatically."
                : "CSV data is stored at " + (context.dataDir != null
                        ? context.dataDir.toAbsolutePath()
                        : StorageConfig.resolveDataDir().toAbsolutePath()),
                12, Font.PLAIN, Theme.MUTED);
        detail.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel note = Ui.label("The active backend is chosen at startup and shared by every screen.",
                11, Font.PLAIN, Theme.FAINT);
        note.setAlignmentX(Component.LEFT_ALIGNMENT);

        rows.add(top);
        rows.add(Box.createVerticalStrut(10));
        rows.add(detail);
        rows.add(Box.createVerticalStrut(5));
        rows.add(note);
        card.add(rows, BorderLayout.CENTER);
        return card;
    }

    private CardPanel buildPaletteCard() {
        CardPanel card = new CardPanel("Appearance & accent palette");
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 355));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel appearance = Ui.label("THEME", 10, Font.BOLD, Theme.MUTED);
        appearance.setAlignmentX(Component.LEFT_ALIGNMENT);

        ThemeSwitcher switcher = new ThemeSwitcher(false, mode -> {
            if (onThemeChange != null) {
                onThemeChange.accept(mode);
            }
        });
        JPanel switcherRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        switcherRow.setOpaque(false);
        switcherRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        switcherRow.add(switcher);

        JLabel accentTitle = Ui.label("ACCENT PALETTE", 10, Font.BOLD, Theme.MUTED);
        accentTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel accentRow = new JPanel(new WrapLayout(FlowLayout.LEFT, 8, 6));
        accentRow.setOpaque(false);
        accentRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (Theme.Accent accent : Theme.Accent.values()) {
            accentRow.add(accentPill(accent));
        }

        JLabel appearanceNote = Ui.label("Theme and accent palette are remembered on this computer.",
                11, Font.PLAIN, Theme.MUTED);
        appearanceNote.setAlignmentX(Component.LEFT_ALIGNMENT);

        JCheckBox reduceMotion = new JCheckBox("Reduce motion", Motion.isReduced());
        reduceMotion.setOpaque(false);
        reduceMotion.setFont(Theme.font(Font.PLAIN, 12));
        reduceMotion.setForeground(Theme.TEXT);
        reduceMotion.setFocusPainted(false);
        reduceMotion.setAlignmentX(Component.LEFT_ALIGNMENT);
        reduceMotion.addActionListener(e -> Motion.setReduced(reduceMotion.isSelected()));

        JLabel motionNote = Ui.label("Calms confetti, page fades, 3D animations, the login hero, "
                + "festival backgrounds and the intro.", 11, Font.PLAIN, Theme.MUTED);
        motionNote.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel swatches = new JPanel(new GridLayout(1, 6, 10, 0));
        swatches.setOpaque(false);
        swatches.add(swatch("Midnight", Theme.NAVY));
        swatches.add(swatch("Indigo", Theme.INDIGO));
        swatches.add(swatch("Primary", Theme.VIOLET));
        swatches.add(swatch("Secondary", Theme.CYAN));
        swatches.add(swatch("Surface", Theme.SOFT_WHITE));
        swatches.add(swatch("Slate", Theme.SLATE));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        appearance.setAlignmentX(Component.LEFT_ALIGNMENT);
        swatches.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(appearance);
        content.add(Box.createVerticalStrut(6));
        content.add(switcherRow);
        content.add(Box.createVerticalStrut(12));
        content.add(accentTitle);
        content.add(Box.createVerticalStrut(6));
        content.add(accentRow);
        content.add(Box.createVerticalStrut(6));
        content.add(appearanceNote);
        content.add(Box.createVerticalStrut(8));
        content.add(reduceMotion);
        content.add(Box.createVerticalStrut(2));
        content.add(motionNote);
        content.add(Box.createVerticalStrut(12));
        content.add(swatches);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private RoundedPanel accentPill(Theme.Accent accent) {
        boolean active = Theme.accent() == accent;
        RoundedPanel pill = new RoundedPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pill.setArc(999);
        pill.setFillColor(active ? Theme.ACCENT_LIGHT : Theme.CARD_ALT);
        pill.setOutlineColor(active ? accent.primary() : Theme.BORDER);
        pill.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 11));
        pill.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        RoundedPanel swatch = new RoundedPanel();
        swatch.setGradient(accent.primary(), accent.secondary());
        swatch.setOutlineColor(null);
        swatch.setArc(999);
        swatch.setPreferredSize(new Dimension(12, 12));

        JLabel label = Ui.label(accent.label(), 11, active ? Font.BOLD : Font.PLAIN,
                active ? Theme.ACCENT_DARK : Theme.TEXT);
        pill.add(swatch);
        pill.add(label);
        pill.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!active) {
                    pill.setOutlineColor(accent.primary());
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!active) {
                    pill.setOutlineColor(Theme.BORDER);
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                Theme.setAccent(accent);
                if (onThemeChange != null) {
                    onThemeChange.accept(Theme.mode());
                }
            }
        });
        return pill;
    }

    private JPanel swatch(String name, java.awt.Color color) {
        JPanel item = new JPanel();
        item.setOpaque(false);
        item.setLayout(new BoxLayout(item, BoxLayout.Y_AXIS));
        RoundedPanel block = new RoundedPanel();
        block.setFillColor(color);
        block.setOutlineColor(Theme.BORDER);
        block.setArc(12);
        block.setPreferredSize(new Dimension(10, 46));
        block.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        JLabel label = Ui.label(name, 10, Font.BOLD, Theme.MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        block.setAlignmentX(Component.LEFT_ALIGNMENT);
        item.add(block);
        item.add(Box.createVerticalStrut(5));
        item.add(label);
        return item;
    }

    private CardPanel buildSecurityCard() {
        CardPanel card = new CardPanel("Security model");
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 210));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.add(point("Role-aware sessions", "ADMIN and STUDENT are real roles stored in the session."));
        content.add(Box.createVerticalStrut(8));
        content.add(point("Service-layer guards", "Sensitive operations call requireAdmin() or requireSelf() before touching data."));
        content.add(Box.createVerticalStrut(8));
        content.add(point("Hashed secrets", "Passwords use salted PBKDF2-HMAC-SHA256 with 120,000 iterations."));
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel point(String title, String detail) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));

        RoundedPanel dot = new RoundedPanel();
        dot.setGradient(Theme.VIOLET, Theme.CYAN);
        dot.setOutlineColor(null);
        dot.setArc(999);
        dot.setPreferredSize(new Dimension(9, 9));
        dot.setMaximumSize(new Dimension(9, 9));
        JPanel dotWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 5));
        dotWrap.setOpaque(false);
        dotWrap.add(dot);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(Ui.label(title, 12, Font.BOLD, Theme.TEXT));
        text.add(Ui.label(detail, 11, Font.PLAIN, Theme.MUTED));

        row.add(dotWrap, BorderLayout.WEST);
        row.add(text, BorderLayout.CENTER);
        return row;
    }

    @Override
    public void onShow() {
        Session session = AccessControl.current();
        identityLabel.setText(session.displayName());
        roleLabel.setText(session.role().label() + "  |  " + session.loginName());
        currentField.setText("");
        newField.setText("");
        confirmField.setText("");
        message.clear();
    }

    private void changePassword() {
        message.clear();
        try {
            context.authService.changeAdminPassword(currentField.getPassword(),
                    newField.getPassword(), confirmField.getPassword());
            currentField.setText("");
            newField.setText("");
            confirmField.setText("");
            message.success("Administrator password updated.");
            ToastHost.success(this, "Administrator password updated.");
        } catch (Exception ex) {
            message.error(ex.getMessage());
        }
    }
}
