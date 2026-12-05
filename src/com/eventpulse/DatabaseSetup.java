package com.eventpulse;

import com.eventpulse.exception.StorageException;
import com.eventpulse.repository.mysql.DatabaseSettings;
import com.eventpulse.repository.mysql.MySqlSchema;

import java.io.Console;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.util.regex.Pattern;

/**
 * Interactive one-time setup for the optional MySQL backend. It creates the
 * database and a dedicated application user, writes {@code db.properties},
 * creates the tables and seeds the default administrator/demo data.
 *
 * <p>Run it from a terminal with {@code setup-db.bat}. The root password is
 * only used for this setup connection and is never written to disk.</p>
 */
public final class DatabaseSetup {

    private static final Pattern SAFE_NAME = Pattern.compile("[A-Za-z0-9_]{1,40}");
    private static final String DEFAULT_APP_PASSWORD = "eventpulse123";

    private DatabaseSetup() {
    }

    public static void main(String[] args) {
        Console console = System.console();
        if (console == null) {
            System.out.println("[ERROR] No interactive console available.");
            System.out.println("        Run setup-db.bat from the VS Code terminal or Windows Command Prompt.");
            return;
        }

        System.out.println("EventPulse - MySQL backend setup");
        System.out.println("================================");
        System.out.println("This creates a database and a dedicated MySQL user.");
        System.out.println("Your MySQL root password is used once and is NOT saved.");
        System.out.println();

        String host = ask(console, "MySQL host", "localhost");
        String port = ask(console, "MySQL port", "3306");
        String rootUser = ask(console, "MySQL admin username", "root");
        String rootPassword = askPassword(console, "MySQL admin password: ");

        String database = askName(console, "Database name", "eventpulse");
        String appUser = askName(console, "Application username", "eventpulse");
        String appPassword = askPassword(console,
                "Application password [" + DEFAULT_APP_PASSWORD + "]: ");
        if (appPassword.isBlank()) {
            appPassword = DEFAULT_APP_PASSWORD;
        }

        String serverUrl = "jdbc:mysql://" + host + ":" + port
                + "/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
                + "&characterEncoding=UTF-8";
        String databaseUrl = "jdbc:mysql://" + host + ":" + port + "/" + database
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
                + "&characterEncoding=UTF-8";

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            System.out.println();
            System.out.println("Connecting to MySQL...");
            try (Connection connection = DriverManager.getConnection(serverUrl, rootUser, rootPassword);
                 Statement statement = connection.createStatement()) {

                statement.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + database
                        + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
                for (String accountHost : new String[]{"localhost", "127.0.0.1"}) {
                    statement.executeUpdate("CREATE USER IF NOT EXISTS '" + appUser
                            + "'@'" + accountHost + "' IDENTIFIED BY '" + escapeSql(appPassword) + "'");
                    statement.executeUpdate("ALTER USER '" + appUser
                            + "'@'" + accountHost + "' IDENTIFIED BY '" + escapeSql(appPassword) + "'");
                    statement.executeUpdate("GRANT ALL PRIVILEGES ON `" + database
                            + "`.* TO '" + appUser + "'@'" + accountHost + "'");
                }
                statement.executeUpdate("FLUSH PRIVILEGES");
            }
        } catch (ClassNotFoundException e) {
            System.out.println("[ERROR] MySQL driver missing. Restore lib/mysql-connector-j-8.4.0.jar.");
            return;
        } catch (SQLException e) {
            System.out.println("[ERROR] MySQL setup failed: " + e.getMessage());
            System.out.println("        Check the root username/password and that MySQL80 is running.");
            return;
        }

        DatabaseSettings settings = new DatabaseSettings(true, databaseUrl, appUser, appPassword);
        writeConfig(settings);
        MySqlSchema.initialize(settings);

        // Boot the real application context once to verify the connection and seed data.
        AppContext context = AppContext.bootstrap();
        System.out.println();
        System.out.println("[OK] MySQL backend is connected and configured.");
        System.out.println("     Database : " + database);
        System.out.println("     User     : " + appUser);
        System.out.println("     Events   : " + context.eventRepository.findAll().size());
        System.out.println("     Config   : " + DatabaseSettings.resolveConfigPath().toAbsolutePath());
        System.out.println();
        System.out.println("Start EventPulse with run.bat or F5 in VS Code.");
        System.out.println("Login with admin / admin123");
    }

    private static String ask(Console console, String label, String defaultValue) {
        System.out.print(label + " [" + defaultValue + "]: ");
        System.out.flush();
        String answer = console.readLine();
        return answer == null || answer.isBlank() ? defaultValue : answer.trim();
    }

    private static String askName(Console console, String label, String defaultValue) {
        while (true) {
            String answer = ask(console, label, defaultValue);
            if (SAFE_NAME.matcher(answer).matches()) {
                return answer;
            }
            System.out.println("Use only letters, digits and underscore (maximum 40 characters).");
        }
    }

    /** Reads a password without echoing it, after flushing the prompt. */
    private static String askPassword(Console console, String label) {
        System.out.print(label);
        System.out.flush();
        char[] chars = console.readPassword();
        return chars == null ? "" : new String(chars);
    }

    private static void writeConfig(DatabaseSettings settings) {
        Properties properties = new Properties();
        properties.setProperty("db.enabled", "true");
        properties.setProperty("db.url", settings.getUrl());
        properties.setProperty("db.user", settings.getUser());
        properties.setProperty("db.password", settings.getPassword());

        Path file = DatabaseSettings.resolveConfigPath();
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "EventPulse MySQL settings - keep this file private");
            }
        } catch (IOException e) {
            throw new StorageException("Could not write " + file + ".", e);
        }
    }

    private static String escapeSql(String value) {
        return value.replace("\\", "\\\\").replace("'", "''");
    }
}
