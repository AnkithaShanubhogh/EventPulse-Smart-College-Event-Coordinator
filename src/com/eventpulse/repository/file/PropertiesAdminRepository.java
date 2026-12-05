package com.eventpulse.repository.file;

import com.eventpulse.exception.StorageException;
import com.eventpulse.model.Admin;
import com.eventpulse.repository.AdminRepository;
import com.eventpulse.util.IdGenerator;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

/**
 * Admin credentials live in a properties file rather than a CSV, so the salt
 * and hash travel together with the username.
 */
public class PropertiesAdminRepository implements AdminRepository {

    private final Path file;

    public PropertiesAdminRepository(Path dataDir) {
        this.file = dataDir.resolve("admin.properties");
    }

    @Override
    public List<Admin> findAll() {
        List<Admin> admins = new ArrayList<>();
        readAdmin().ifPresent(admins::add);
        return admins;
    }

    @Override
    public void save(Admin admin) {
        Properties properties = new Properties();
        properties.setProperty("admin.id", admin.getId());
        properties.setProperty("username", admin.getUsername());
        properties.setProperty("hash", admin.getPasswordHash());
        properties.setProperty("salt", admin.getSalt());
        properties.setProperty("iterations", String.valueOf(admin.getIterations()));

        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Path temp = Files.createTempFile(file.toAbsolutePath().getParent(), "eventpulse-admin-", ".tmp");
            try (OutputStream out = Files.newOutputStream(temp)) {
                properties.store(out, "EventPulse administrator credentials");
            }
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new StorageException("Could not save administrator credentials.", e);
        }
    }

    @Override
    public String nextId() {
        List<String> ids = new ArrayList<>();
        for (Admin admin : findAll()) {
            ids.add(admin.getId());
        }
        return IdGenerator.next("ADM", ids);
    }

    @Override
    public Optional<Admin> findByUsername(String username) {
        if (username == null) {
            return Optional.empty();
        }
        return findAll().stream()
                .filter(a -> a.getUsername().equalsIgnoreCase(username.trim()))
                .findFirst();
    }

    private Optional<Admin> readAdmin() {
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
        } catch (IOException e) {
            throw new StorageException("Could not read administrator credentials.", e);
        }

        String username = properties.getProperty("username", "").trim();
        String hash = properties.getProperty("hash", "").trim();
        String salt = properties.getProperty("salt", "").trim();
        if (username.isEmpty() || hash.isEmpty() || salt.isEmpty()) {
            return Optional.empty();
        }
        int iterations;
        try {
            iterations = Integer.parseInt(properties.getProperty("iterations", "120000").trim());
        } catch (NumberFormatException e) {
            iterations = 120_000;
        }
        String id = properties.getProperty("admin.id", "ADM-001").trim();
        return Optional.of(new Admin(id, username, hash, salt, iterations));
    }
}
