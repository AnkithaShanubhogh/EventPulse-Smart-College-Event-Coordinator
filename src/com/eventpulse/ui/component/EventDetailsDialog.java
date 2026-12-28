package com.eventpulse.ui.component;

import com.eventpulse.model.Event;
import com.eventpulse.model.EventStatus;
import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;
import com.eventpulse.util.DateUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Frosted modal dialog displaying full event details, live seat capacity and
 * contextual portal actions (register, view registration, edit, attendance).
 */
public final class EventDetailsDialog {

    public record Action(String label, GlowButton.Style style, Runnable handler) {
    }

    private EventDetailsDialog() {
    }

    public static void show(Component anchor, Event event, int registered,
                            boolean alreadyRegistered, List<Action> actions) {
        if (event == null) {
            return;
        }
        java.awt.Window window = anchor == null ? null : SwingUtilities.getWindowAncestor(anchor);
        JFrame owner = window instanceof JFrame frame ? frame : null;
        JDialog dialog = new JDialog(owner, true);
        dialog.setUndecorated(true);
        try {
            dialog.setBackground(new Color(0, 0, 0, 0));
        } catch (RuntimeException ignored) {
            // Per-pixel transparency is best-effort.
        }
        if (window != null) {
            dialog.setSize(Math.max(660, window.getWidth()), Math.max(520, window.getHeight()));
            dialog.setLocationRelativeTo(window);
        } else {
            dialog.setSize(720, 560);
            dialog.setLocationRelativeTo(null);
        }

        JPanel scrim = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(8, 12, 24, 155));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        scrim.setOpaque(false);
        dialog.setContentPane(scrim);

        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 16));
        card.setArc(22);
        card.setShadow(true);
        card.setShadowSize(16);
        card.setFillColor(Theme.CARD_SOLID);
        card.setOutlineColor(Theme.BORDER_STRONG);
        card.setBorder(BorderFactory.createEmptyBorder(20, 22, 18, 22));
        card.setPreferredSize(new Dimension(560, 440));
        card.setMaximumSize(new Dimension(600, 480));

        card.add(buildBanner(event, alreadyRegistered), BorderLayout.NORTH);
        card.add(buildBody(event, registered), BorderLayout.CENTER);
        card.add(buildFooter(dialog, actions), BorderLayout.SOUTH);

        scrim.add(card);
        scrim.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getSource() == scrim) {
                    dialog.dispose();
                }
            }
        });
        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        dialog.setVisible(true);
    }

    private static JPanel buildBanner(Event event, boolean alreadyRegistered) {
        RoundedPanel banner = new RoundedPanel(new BorderLayout(0, 10));
        banner.setGradient(Theme.NAVY, Theme.INDIGO);
        banner.setOutlineColor(null);
        banner.setArc(16);
        banner.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        chips.setOpaque(false);
        chips.add(new Chip(event.getCategory(), Color.WHITE, Theme.alpha(Theme.VIOLET, 160)));
        chips.add(statusChip(event.getStatus()));
        if (alreadyRegistered) {
            chips.add(new Chip("Registered", Color.WHITE, Theme.alpha(Theme.SUCCESS, 180)));
        }
        String countdown = countdownLabel(event);
        if (countdown != null) {
            chips.add(new Chip(countdown, Theme.CYAN, Theme.alpha(Theme.CYAN, 36)));
        }

        JLabel title = Ui.label(event.getEventName(), 21, Font.BOLD, Color.WHITE);
        JLabel subtitle = Ui.label(event.getEventId() + "   \u2022   " + DateUtil.display(event.getEventDate())
                + "   \u2022   " + event.getVenue(), 12, Font.PLAIN, new Color(0xCBD5E1));

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        texts.add(title);
        texts.add(Box.createVerticalStrut(4));
        texts.add(subtitle);

        banner.add(chips, BorderLayout.NORTH);
        banner.add(texts, BorderLayout.CENTER);
        return banner;
    }

    private static JPanel buildBody(Event event, int registered) {
        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);

        JPanel stats = new JPanel(new GridLayout(1, 3, 10, 0));
        stats.setOpaque(false);
        int capacity = Math.max(1, event.getCapacity());
        int seatsLeft = Math.max(0, event.getCapacity() - registered);
        stats.add(miniTile("DATE", DateUtil.display(event.getEventDate())));
        stats.add(miniTile("VENUE", event.getVenue()));
        stats.add(miniTile("SEATS", registered + " / " + event.getCapacity()
                + (event.getStatus() == EventStatus.UPCOMING ? " (" + seatsLeft + " left)" : "")));

        JPanel progressPanel = new JPanel(new BorderLayout(0, 5));
        progressPanel.setOpaque(false);
        int pct = (int) Math.min(100, Math.round(100.0 * registered / capacity));
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue(pct);
        bar.setPreferredSize(new Dimension(10, 8));
        bar.setBorderPainted(false);
        bar.setBackground(Theme.BORDER);
        bar.setForeground(seatsLeft == 0 ? Theme.DANGER : (pct >= 80 ? Theme.WARNING : Theme.VIOLET));
        JLabel capNote = Ui.label(pct + "% filled  \u2022  "
                + (event.getStatus() != EventStatus.UPCOMING ? event.getStatus().label()
                : seatsLeft == 0 ? "All seats taken" : seatsLeft + " seat(s) still available"),
                11, Font.BOLD, seatsLeft == 0 ? Theme.DANGER : Theme.MUTED);
        progressPanel.add(bar, BorderLayout.NORTH);
        progressPanel.add(capNote, BorderLayout.SOUTH);

        JTextArea desc = Ui.area(4);
        desc.setEditable(false);
        desc.setText(event.getDescription() == null || event.getDescription().isBlank()
                ? "No description provided for this event."
                : event.getDescription());
        desc.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JScrollPane scroll = new JScrollPane(desc);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        stats.setAlignmentX(Component.LEFT_ALIGNMENT);
        progressPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(stats);
        top.add(Box.createVerticalStrut(12));
        top.add(progressPanel);

        body.add(top, BorderLayout.NORTH);
        body.add(scroll, BorderLayout.CENTER);
        return body;
    }

    private static RoundedPanel miniTile(String label, String value) {
        RoundedPanel tile = new RoundedPanel();
        tile.setLayout(new BoxLayout(tile, BoxLayout.Y_AXIS));
        tile.setFillColor(Theme.CARD_ALT);
        tile.setOutlineColor(Theme.BORDER);
        tile.setArc(12);
        tile.setBorder(BorderFactory.createEmptyBorder(9, 11, 9, 11));
        JLabel k = Ui.label(label, 9, Font.BOLD, Theme.MUTED);
        JLabel v = Ui.label(value == null || value.isBlank() ? "-" : value, 12, Font.BOLD, Theme.TEXT);
        k.setAlignmentX(Component.LEFT_ALIGNMENT);
        v.setAlignmentX(Component.LEFT_ALIGNMENT);
        tile.add(k);
        tile.add(Box.createVerticalStrut(3));
        tile.add(v);
        return tile;
    }

    private static JPanel buildFooter(JDialog dialog, List<Action> actions) {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);

        JLabel hint = Ui.label("Esc to close", 11, Font.PLAIN, Theme.FAINT);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);

        if (actions != null) {
            for (Action action : actions) {
                GlowButton button = new GlowButton(action.label(), action.style());
                button.addActionListener(e -> {
                    dialog.dispose();
                    if (action.handler() != null) {
                        SwingUtilities.invokeLater(action.handler());
                    }
                });
                buttons.add(button);
            }
        }
        JButton close = Ui.secondary("Close");
        close.addActionListener(e -> dialog.dispose());
        buttons.add(close);

        footer.add(hint, BorderLayout.WEST);
        footer.add(buttons, BorderLayout.EAST);
        return footer;
    }

    private static Chip statusChip(EventStatus status) {
        return switch (status) {
            case UPCOMING -> new Chip("Upcoming", Color.WHITE, Theme.alpha(Theme.SUCCESS, 185));
            case COMPLETED -> new Chip("Completed", Color.WHITE, Theme.alpha(Theme.NEUTRAL, 175));
            case CANCELLED -> new Chip("Cancelled", Color.WHITE, Theme.alpha(Theme.DANGER, 185));
        };
    }

    private static String countdownLabel(Event event) {
        if (event.getStatus() != EventStatus.UPCOMING) {
            return null;
        }
        long days = ChronoUnit.DAYS.between(LocalDate.now(), event.getEventDate());
        if (days < 0) {
            return "Past date";
        }
        if (days == 0) {
            return "Happening today";
        }
        if (days == 1) {
            return "Tomorrow";
        }
        return "In " + days + " days";
    }
}
