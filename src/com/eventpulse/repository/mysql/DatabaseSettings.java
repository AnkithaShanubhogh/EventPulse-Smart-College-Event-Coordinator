package com.eventpulse.repository.mysql;

import com.eventpulse.exception.StorageException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Connection settings for the optional MySQL backend.
 *
 * <p>Settings are read from {@code db.properties} in the working directory. The
 * file is only honoured when {@code db.enabled=true}. If the file is missing or
 * disabled, EventPulse keeps using the CSV backend, so the project still runs on
 * any machine with no database installed.</p>
 */
public final class DatabaseSettings {

    public static final String CONFIG_PROPERTY = "eventpulse.db.config";
    public static final String DEFAULT_CONFIG_FILE = "db.properties";

    private final boolean enabled;
    private final String url;
    private final String user;
    private final String password;

    public DatabaseSettings(boolean enabled, String url, String user, String password) {
        this.enabled = enabled;
        this.url = url == null ? "" : url.trim();
        this.user = user == null ? "" : user.trim();
        this.password = password == null ? "" : password;
    }

    public static DatabaseSettings disabled() {
        return new DatabaseSettings(false, "", "", "");
    }

    /** Reads {@code db.properties}; never throws when the file is absent. */
    public static DatabaseSettings load() {
        Path config = resolveConfigPath();
        if (!Files.exists(config)) {
            return disabled();
        }

        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(config)) {
            properties.load(in);
        } catch (IOException e) {
            throw new StorageException("Could not read database settings from " + config + ".", e);
        }

        boolean enabled = Boolean.parseBoolean(properties.getProperty("db.enabled", "false").trim());
        if (!enabled) {
            return disabled();
        }

        String url = properties.getProperty("db.url", "").trim();
        String user = properties.getProperty("db.user", "").trim();
        String password = properties.getProperty("db.password", "");
        String envPassword = System.getenv("EVENTPULSE_DB_PASSWORD");
        if (envPassword != null && !envPassword.isBlank()) {
            password = envPassword;
        }

        if (url.isEmpty() || user.isEmpty()) {
            throw new StorageException("db.properties is enabled but db.url or db.user is missing.");
        }
        return new DatabaseSettings(true, url, user, password);
    }

    public static Path resolveConfigPath() {
        String override = System.getProperty(CONFIG_PROPERTY);
        return (override == null || override.isBlank())
                ? Path.of(DEFAULT_CONFIG_FILE)
                : Path.of(override);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getUrl() {
        return url;
    }

    public String getUser() {
        return user;
    }

    public String getPassword() {
        return password;
    }

    /** Masks the password so accidental logging cannot leak it. */
    @Override
    public String toString() {
        return "DatabaseSettings{enabled=" + enabled + ", url='" + url + "', user='" + user
                + "', password='******'}";
    }
}
