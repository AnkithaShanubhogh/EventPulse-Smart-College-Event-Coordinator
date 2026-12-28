package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;
import com.eventpulse.ui.Ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Spotlight-style command palette opened with Ctrl+K. It floats over the whole
 * window, filters as you type, and runs the highlighted action with Enter. Both
 * workspaces build their own command list from their navigation map.
 */
public final class CommandPalette {

    /** A single palette entry: a label, a grouping caption and the action to run. */
    public record Command(String title, String group, Runnable action) {
    }

    private CommandPalette() {
    }

    public static void show(JFrame owner, List<Command> commands) {
        if (owner == null || commands == null || commands.isEmpty()) {
            return;
        }

        JDialog dialog = new JDialog(owner, true);
        dialog.setUndecorated(true);
        try {
            dialog.setBackground(new Color(0, 0, 0, 0));
        } catch (RuntimeException ignored) {
            // Per-pixel transparency is best-effort; the scrim still works.
        }
        dialog.setSize(Math.max(720, owner.getWidth()), Math.max(560, owner.getHeight()));
        dialog.setLocationRelativeTo(owner);

        Scrim scrim = new Scrim();
        scrim.setLayout(new GridBagLayout());
        scrim.setOpaque(false);
        dialog.setContentPane(scrim);

        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12));
        card.setArc(22);
        card.setShadow(true);
        card.setFillColor(Theme.CARD_SOLID);
        card.setOutlineColor(Theme.BORDER_STRONG);
        card.setBorder(BorderFactory.createEmptyBorder(18, 18, 14, 18));
        card.setPreferredSize(new Dimension(600, 440));
        card.setMaximumSize(new Dimension(680, 480));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JPanel caption = new JPanel(new BorderLayout());
        caption.setOpaque(false);
        JLabel title = Ui.label("COMMAND PALETTE", 10, Font.BOLD, Theme.MUTED);
        JLabel hint = Ui.label("Ctrl K", 10, Font.BOLD, Theme.FAINT);
        caption.add(title, BorderLayout.WEST);
        caption.add(hint, BorderLayout.EAST);
        caption.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField search = Ui.field(20, "Jump to a page or run an action\u2026");
        search.setFont(Theme.font(Font.PLAIN, 16));
        search.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        search.setPreferredSize(new Dimension(10, 46));
        search.setAlignmentX(Component.LEFT_ALIGNMENT);

        header.add(caption);
        header.add(Box.createVerticalStrut(10));
        header.add(search);

        DefaultListModel<Command> model = new DefaultListModel<>();
        JList<Command> list = new JList<>(model);
        list.setOpaque(false);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFixedCellHeight(46);
        list.setCellRenderer(new CommandRenderer());
        list.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(18);

        JLabel status = Ui.label(" ", 10, Font.PLAIN, Theme.FAINT);
        JLabel footer = Ui.label("\u2191 \u2193 navigate     Enter run     Esc close", 10,
                Font.PLAIN, Theme.FAINT);
        JPanel footerRow = new JPanel(new BorderLayout());
        footerRow.setOpaque(false);
        footerRow.add(status, BorderLayout.WEST);
        footerRow.add(footer, BorderLayout.EAST);

        card.add(header, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        card.add(footerRow, BorderLayout.SOUTH);
        scrim.add(card);

        Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            String query = search.getText() == null ? "" : search.getText().trim().toLowerCase(Locale.ROOT);
            model.clear();
            for (Command command : commands) {
                String haystack = (command.title() + " " + command.group()).toLowerCase(Locale.ROOT);
                if (query.isEmpty() || haystack.contains(query)) {
                    model.addElement(command);
                }
            }
            if (model.isEmpty()) {
                status.setText("No matching command");
            } else {
                status.setText(model.size() + " result(s)");
                list.setSelectedIndex(0);
            }
        };

        Consumer<Command> run = command -> {
            dialog.dispose();
            if (command != null) {
                SwingUtilities.invokeLater(command.action());
            }
        };

        search.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_DOWN -> {
                        int index = list.getSelectedIndex();
                        if (index < model.size() - 1) {
                            list.setSelectedIndex(index + 1);
                            list.ensureIndexIsVisible(index + 1);
                        }
                        e.consume();
                    }
                    case KeyEvent.VK_UP -> {
                        int index = list.getSelectedIndex();
                        if (index > 0) {
                            list.setSelectedIndex(index - 1);
                            list.ensureIndexIsVisible(index - 1);
                        }
                        e.consume();
                    }
                    case KeyEvent.VK_ENTER -> {
                        Command selected = list.getSelectedValue();
                        run.accept(selected != null ? selected : (model.isEmpty() ? null : model.get(0)));
                        e.consume();
                    }
                    case KeyEvent.VK_ESCAPE -> {
                        dialog.dispose();
                        e.consume();
                    }
                    default -> {
                    }
                }
            }
        });
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                refresh[0].run();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                refresh[0].run();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                refresh[0].run();
            }
        });
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int index = list.locationToIndex(e.getPoint());
                if (index >= 0) {
                    run.accept(model.get(index));
                }
            }
        });
        list.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    run.accept(list.getSelectedValue());
                } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    dialog.dispose();
                }
            }
        });
        scrim.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!card.getBounds().contains(e.getPoint())) {
                    dialog.dispose();
                }
            }
        });
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        refresh[0].run();
        SwingUtilities.invokeLater(search::requestFocusInWindow);
        dialog.setVisible(true);
    }

    /** Builds palette commands from an ordered page map. */
    public static List<Command> navigationCommands(java.util.Map<String, String[]> pages,
                                                   Consumer<String> navigate,
                                                   List<Command> extra) {
        List<Command> result = new ArrayList<>();
        pages.forEach((key, meta) -> result.add(new Command(meta[0], "Go to", () -> navigate.accept(key))));
        if (extra != null) {
            result.addAll(extra);
        }
        return result;
    }

    /** Dimmed, click-through-to-close backdrop. */
    private static final class Scrim extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(4, 7, 16, Theme.isDark() ? 190 : 150));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }

    /** Two-line row: action title with a small group caption. */
    private static final class CommandRenderer extends JPanel implements ListCellRenderer<Command> {

        private final JLabel title = Ui.label(" ", 13, Font.BOLD, Theme.TEXT);
        private final JLabel group = Ui.label(" ", 9, Font.BOLD, Theme.FAINT);
        private boolean selected;

        private CommandRenderer() {
            setOpaque(false);
            setLayout(new BorderLayout(10, 0));
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 14));
            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            text.add(title);
            text.add(Box.createVerticalStrut(1));
            text.add(group);
            add(text, BorderLayout.WEST);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Command> list, Command value,
                                                      int index, boolean isSelected, boolean cellHasFocus) {
            this.selected = isSelected;
            title.setText(value.title());
            group.setText(value.group().toUpperCase(Locale.ROOT));
            title.setForeground(isSelected ? Theme.ACCENT_DARK : Theme.TEXT);
            group.setForeground(isSelected ? Theme.ACCENT_DARK : Theme.FAINT);
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (!selected) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.ACCENT_LIGHT);
            g2.fillRoundRect(0, 3, getWidth() - 1, getHeight() - 6, 12, 12);
            g2.dispose();
        }
    }
}
