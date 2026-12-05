package com.eventpulse.repository.mysql;

import com.eventpulse.exception.StorageException;
import com.eventpulse.model.Admin;
import com.eventpulse.repository.AdminRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** MySQL implementation of {@link AdminRepository}. */
public class MySqlAdminRepository extends AbstractJdbcRepository<Admin> implements AdminRepository {

    public MySqlAdminRepository(MySqlConnectionFactory connections) {
        super(connections, "admins", "ADM",
                "admin_id", "username", "password_hash", "salt", "iterations");
    }

    @Override
    public Optional<Admin> findByUsername(String username) {
        String sql = "SELECT admin_id, username, password_hash, salt, iterations "
                + "FROM admins WHERE LOWER(username) = LOWER(?) LIMIT 1";
        try (Connection connection = connections().open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new StorageException("Could not find an administrator: " + e.getMessage(), e);
        }
    }

    @Override
    protected Admin map(ResultSet row) throws SQLException {
        return new Admin(
                row.getString("admin_id"),
                row.getString("username"),
                row.getString("password_hash"),
                row.getString("salt"),
                row.getInt("iterations"));
    }

    @Override
    protected Object[] values(Admin admin) {
        return new Object[]{
                admin.getId(),
                admin.getUsername(),
                admin.getPasswordHash(),
                admin.getSalt(),
                admin.getIterations()
        };
    }
}
