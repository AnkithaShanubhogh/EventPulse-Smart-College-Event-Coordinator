package com.eventpulse.repository.mysql;

import com.eventpulse.exception.StorageException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Opens JDBC connections with clear, user-facing error messages. */
public final class MySqlConnectionFactory {

    private static final String DRIVER = "com.mysql.cj.jdbc.Driver";

    private final DatabaseSettings settings;

    public MySqlConnectionFactory(DatabaseSettings settings) {
        this.settings = settings;
        loadDriver();
    }

    public Connection open() {
        try {
            return DriverManager.getConnection(settings.getUrl(), settings.getUser(), settings.getPassword());
        } catch (SQLException e) {
            throw new StorageException("Could not connect to MySQL. Check db.properties and that the "
                    + "MySQL80 service is running. Details: " + e.getMessage(), e);
        }
    }

    private static void loadDriver() {
        try {
            Class.forName(DRIVER);
        } catch (ClassNotFoundException e) {
            throw new StorageException("MySQL JDBC driver not found. Make sure "
                    + "mysql-connector-j-8.4.0.jar is inside the lib folder.", e);
        }
    }
}
