package com.eventpulse.repository.file;

import com.eventpulse.exception.StorageException;
import com.eventpulse.repository.Repository;
import com.eventpulse.util.CsvUtil;
import com.eventpulse.util.IdGenerator;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * CSV-backed repository base. The header row is written once and recognised on
 * read, so an empty file simply behaves like an empty collection.
 */
public abstract class AbstractCsvRepository<T> implements Repository<T> {

    private final Path file;
    private final String[] header;
    private final String idPrefix;

    protected AbstractCsvRepository(Path dataDir, String fileName, String idPrefix, String... header) {
        this.file = dataDir.resolve(fileName);
        this.idPrefix = idPrefix;
        this.header = header;
    }

    @Override
    public List<T> findAll() {
        List<String[]> rows = CsvUtil.read(file);
        List<T> items = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            String[] row = rows.get(i);
            if (isHeader(row)) {
                continue;
            }
            try {
                items.add(fromRow(row));
            } catch (RuntimeException e) {
                throw new StorageException("Row " + (i + 1) + " in " + file.getFileName()
                        + " could not be read: " + e.getMessage(), e);
            }
        }
        return items;
    }

    @Override
    public void save(T item) {
        List<T> all = findAll();
        String id = idOf(item);
        boolean replaced = false;
        for (int i = 0; i < all.size(); i++) {
            if (idOf(all.get(i)).equals(id)) {
                all.set(i, item);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            all.add(item);
        }
        writeAll(all);
    }

    @Override
    public String nextId() {
        List<String> ids = new ArrayList<>();
        for (T item : findAll()) {
            ids.add(idOf(item));
        }
        return IdGenerator.next(idPrefix, ids);
    }

    protected void writeAll(Collection<T> items) {
        List<String[]> rows = new ArrayList<>();
        rows.add(header);
        for (T item : items) {
            rows.add(toRow(item));
        }
        CsvUtil.write(file, rows);
    }

    protected Path file() {
        return file;
    }

    private boolean isHeader(String[] row) {
        if (row.length == 0 || row.length > header.length) {
            return false;
        }
        // Prefix matching lets older files (with fewer columns) migrate safely:
        // the old header is still recognised, then rewritten with the new one.
        for (int i = 0; i < row.length; i++) {
            if (!header[i].equals(row[i])) {
                return false;
            }
        }
        return true;
    }

    protected String cell(String[] row, int index) {
        return index < row.length ? row[index] : "";
    }

    protected int intCell(String[] row, int index) {
        String value = cell(row, index).trim();
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("invalid number '" + value + "'");
        }
    }

    protected abstract T fromRow(String[] row);

    protected abstract String[] toRow(T item);

    protected abstract String idOf(T item);
}
