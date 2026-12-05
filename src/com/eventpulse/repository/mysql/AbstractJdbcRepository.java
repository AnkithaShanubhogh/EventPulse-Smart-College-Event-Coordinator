package com.eventpulse.repository.mysql;

import com.eventpulse.exception.StorageException;
import com.eventpulse.repository.Repository;
import com.eventpulse.util.IdGenerator;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Shared JDBC plumbing for the MySQL repositories. Subclasses only describe
 * their table, columns, row mapping and how an entity maps to column values.
 */
public abstract class AbstractJdbcRepository<T> implements Repository<T> {

    private final MySqlConnectionFactory connections;
    private final String table;
    private final String[] columns;
    private final String idColumn;
    private final String idPrefix;
    private final String selectSql;
    private final String insertSql;

    protected AbstractJdbcRepository(MySqlConnectionFactory connections, String table,
                                     String idPrefix, String... columns) {
        if (columns.length == 0) {
            throw new IllegalArgumentException("A repository needs at least one column.");
        }
        this.connections = connections;
        this.table = table;
        this.columns = columns.clone();
        this.idColumn = columns[0];
        this.idPrefix = idPrefix;
        this.selectSql = "SELECT " + String.join(", ", this.columns) + " FROM " + table
                + " ORDER BY " + idColumn;
        this.insertSql = buildInsertSql();
    }

    @Override
    public List<T> findAll() {
        List<T> items = new ArrayList<>();
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(selectSql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                items.add(map(rows));
            }
        } catch (SQLException e) {
            throw new StorageException("Could not read " + table + " from MySQL: " + e.getMessage(), e);
        }
        return items;
    }

    public Optional<T> findById(String id) {
        String sql = "SELECT " + String.join(", ", columns) + " FROM " + table
                + " WHERE " + idColumn + " = ? LIMIT 1";
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new StorageException("Could not read " + table + " from MySQL: " + e.getMessage(), e);
        }
    }

    @Override
    public void save(T item) {
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(insertSql)) {
            Object[] values = values(item);
            if (values.length != columns.length) {
                throw new IllegalStateException("Column/value count mismatch for " + table);
            }
            for (int i = 0; i < values.length; i++) {
                bind(statement, i + 1, values[i]);
            }
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new StorageException("Could not save a row in " + table + ": " + e.getMessage(), e);
        }
    }

    @Override
    public String nextId() {
        List<String> ids = new ArrayList<>();
        String sql = "SELECT " + idColumn + " FROM " + table;
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                ids.add(rows.getString(1));
            }
        } catch (SQLException e) {
            throw new StorageException("Could not generate an id for " + table + ": " + e.getMessage(), e);
        }
        return IdGenerator.next(idPrefix, ids);
    }

    public void deleteById(String id) {
        String sql = "DELETE FROM " + table + " WHERE " + idColumn + " = ?";
        try (Connection connection = connections.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new StorageException("Could not delete from " + table + ": " + e.getMessage(), e);
        }
    }

    /** Maps the current result-set row to one entity. */
    protected abstract T map(ResultSet row) throws SQLException;

    /** Returns values in exactly the same order as the constructor's columns. */
    protected abstract Object[] values(T item);

    protected MySqlConnectionFactory connections() {
        return connections;
    }

    protected static LocalDate date(ResultSet row, String column) throws SQLException {
        Date value = row.getDate(column);
        return value == null ? null : value.toLocalDate();
    }

    private String buildInsertSql() {
        StringBuilder sql = new StringBuilder("INSERT INTO ").append(table).append(" (")
                .append(String.join(", ", columns)).append(") VALUES (");
        for (int i = 0; i < columns.length; i++) {
            if (i > 0) {
                sql.append(", ");
            }
            sql.append('?');
        }
        sql.append(") ON DUPLICATE KEY UPDATE ");
        for (int i = 1; i < columns.length; i++) {
            if (i > 1) {
                sql.append(", ");
            }
            sql.append(columns[i]).append(" = VALUES(").append(columns[i]).append(')');
        }
        return sql.toString();
    }

    private static void bind(PreparedStatement statement, int index, Object value) throws SQLException {
        if (value instanceof LocalDate localDate) {
            statement.setDate(index, Date.valueOf(localDate));
        } else {
            statement.setObject(index, value);
        }
    }
}
