package com.eventpulse.ui.component;

import com.eventpulse.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;

/** Colour-codes status words such as Present, Absent, Upcoming or Cancelled. */
public class StatusRenderer extends DefaultTableCellRenderer {

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                   boolean hasFocus, int row, int column) {
        String text = value == null ? "" : value.toString();
        Component component = super.getTableCellRendererComponent(table, text, isSelected, hasFocus, row, column);
        setFont(Theme.font(Font.BOLD, 12));
        setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        if (!isSelected) {
            setForeground(colorFor(text));
        }
        return component;
    }

    private static Color colorFor(String text) {
        return switch (text) {
            case "Present", "Confirmed" -> Theme.SUCCESS;
            case "Absent", "Cancelled" -> Theme.DANGER;
            case "Unmarked" -> Theme.WARNING;
            case "Upcoming" -> Theme.ACCENT;
            case "Completed" -> Theme.MUTED;
            default -> Theme.TEXT;
        };
    }
}
