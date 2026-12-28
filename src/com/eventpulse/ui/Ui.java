package com.eventpulse.ui;

import com.eventpulse.ui.component.GlowButton;
import com.eventpulse.util.DateUtil;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Rectangle;
import java.time.LocalDate;
import java.util.Locale;

/** Small factory for consistently styled widgets. */
public final class Ui {

    private Ui() {
    }

    public static JButton primary(String text) {
        return new GlowButton(text, GlowButton.Style.PRIMARY);
    }

    public static JButton secondary(String text) {
        return new GlowButton(text, GlowButton.Style.SECONDARY);
    }

    public static JButton danger(String text) {
        return new GlowButton(text, GlowButton.Style.DANGER);
    }

    public static JButton cyan(String text) {
        return new GlowButton(text, GlowButton.Style.CYAN);
    }

    public static JButton ghost(String text) {
        return new GlowButton(text, GlowButton.Style.GHOST);
    }

    public static JButton link(String text) {
        JButton button = new JButton(text);
        button.setFont(Theme.font(Font.BOLD, 13));
        button.setForeground(Theme.ACCENT);
        button.setContentAreaFilled(false);
        button.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static JTextField field(int columns, String placeholder) {
        JTextField field = new JTextField(columns);
        field.setFont(Theme.font(Font.PLAIN, 14));
        if (placeholder != null && !placeholder.isBlank()) {
            field.putClientProperty("JTextField.placeholderText", placeholder);
        }
        return field;
    }

    public static JTextArea area(int rows) {
        JTextArea area = new JTextArea(rows, 20);
        area.setFont(Theme.font(Font.PLAIN, 14));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBackground(Theme.CARD_ALT);
        area.setForeground(Theme.TEXT);
        area.setCaretColor(Theme.TEXT);
        return area;
    }

    public static <T> JComboBox<T> combo(T[] values) {
        JComboBox<T> box = new JComboBox<>(values);
        box.setFont(Theme.font(Font.PLAIN, 14));
        return box;
    }

    public static JLabel label(String text, int size, int style, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(style, size));
        label.setForeground(color);
        return label;
    }

    public static JScrollPane scroll(JTable table) {
        JScrollPane pane = new JScrollPane(table);
        pane.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        pane.setOpaque(false);
        pane.getViewport().setOpaque(false);
        pane.getViewport().setBackground(new Color(0, 0, 0, 0));
        return pane;
    }

    public static JScrollPane scroll(JComponent component, int width, int height) {
        JScrollPane pane = new JScrollPane(component);
        pane.setPreferredSize(new Dimension(width, height));
        pane.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        pane.setOpaque(false);
        pane.getViewport().setOpaque(false);
        pane.getViewport().setBackground(new Color(0, 0, 0, 0));
        return pane;
    }

    /** A borderless scroll pane that lets a card background show through. */
    public static JScrollPane transparentScroll(JComponent component) {
        JScrollPane pane = new JScrollPane(component);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.setOpaque(false);
        pane.getViewport().setOpaque(false);
        pane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        pane.getVerticalScrollBar().setUnitIncrement(16);
        return pane;
    }

    /**
     * Vertical box column that always matches the width of its scroll viewport
     * so cards stretch to fit instead of being clipped on narrow windows.
     */
    public static JPanel scrollableColumn() {
        JPanel column = new ScrollableColumn();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        return column;
    }

    private static final class ScrollableColumn extends JPanel implements Scrollable {

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            int extent = orientation == SwingConstants.VERTICAL
                    ? visibleRect.height : visibleRect.width;
            return Math.max(32, extent - 32);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(38);
        table.setFillsViewportHeight(true);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setOpaque(false);
        table.setBackground(Theme.CARD_INNER);
        table.setForeground(Theme.TEXT);
        table.setGridColor(Theme.isDark() ? new Color(0x222C42) : new Color(0xEDF0F7));
        table.setSelectionBackground(Theme.ACCENT_LIGHT);
        table.setSelectionForeground(Theme.TEXT);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setFont(Theme.font(Font.BOLD, 12));
        table.getTableHeader().setPreferredSize(new Dimension(10, 40));

        DefaultTableCellRenderer cell = new DefaultTableCellRenderer();
        cell.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        table.setDefaultRenderer(Object.class, cell);
    }

    public static DefaultTableCellRenderer dateRenderer() {
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Object shown;
                if (value instanceof LocalDate date) {
                    shown = DateUtil.display(date);
                } else if (value == null) {
                    shown = "-";
                } else {
                    shown = value;
                }
                return super.getTableCellRendererComponent(table, shown, isSelected, hasFocus, row, column);
            }
        };
        renderer.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        return renderer;
    }

    public static DefaultTableCellRenderer rightRenderer() {
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer();
        renderer.setHorizontalAlignment(SwingConstants.RIGHT);
        renderer.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 14));
        return renderer;
    }

    public static String percent(double value) {
        return String.format(Locale.ROOT, "%.0f%%", value);
    }

    /** Removes any row sorter so a model can be rebuilt without stale view indexes. */
    public static void clearSorter(JTable table) {
        if (table.getRowSorter() instanceof javax.swing.table.TableRowSorter<?> sorter) {
            sorter.setSortKeys(null);
        }
    }

    /** Kept for screens that create a table quickly; not used by the main tables. */
    public static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}
