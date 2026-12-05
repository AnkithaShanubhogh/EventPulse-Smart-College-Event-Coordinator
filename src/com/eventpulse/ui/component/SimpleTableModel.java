package com.eventpulse.ui.component;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/** Simple read-only table model backed by a list of object arrays. */
public class SimpleTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;

    private final String[] columns;
    private final Class<?>[] classes;
    private final List<Object[]> rows = new ArrayList<>();

    public SimpleTableModel(String... columns) {
        this(columns, new Class<?>[0]);
    }

    public SimpleTableModel(String[] columns, Class<?>[] classes) {
        this.columns = columns.clone();
        this.classes = classes == null ? new Class<?>[0] : classes.clone();
    }

    public void setRows(List<Object[]> data) {
        rows.clear();
        if (data != null) {
            rows.addAll(data);
        }
        fireTableDataChanged();
    }

    public Object[] rowAt(int modelRow) {
        return rows.get(modelRow);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return columns.length;
    }

    @Override
    public String getColumnName(int column) {
        return columns[column];
    }

    @Override
    public Class<?> getColumnClass(int column) {
        if (column < classes.length && classes[column] != null) {
            return classes[column];
        }
        return Object.class;
    }

    @Override
    public Object getValueAt(int row, int column) {
        return rows.get(row)[column];
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return false;
    }
}
