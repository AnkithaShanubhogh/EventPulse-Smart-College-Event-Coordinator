package com.eventpulse.repository.file;

import com.eventpulse.exception.StorageException;
import com.eventpulse.util.WebRuntime;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Resolves the runtime data directory. */
public final class StorageConfig {

    public static final String DATA_DIR_PROPERTY = "eventpulse.data.dir";

    private StorageConfig() {
    }

    public static Path resolveDataDir() {
        String override = System.getProperty(DATA_DIR_PROPERTY);
        Path dir;
        if (override == null || override.isBlank()) {
            dir = WebRuntime.isWeb()
                    ? Path.of("/files/data")
                    : Path.of(System.getProperty("user.dir"), "data");
        } else {
            dir = Path.of(override);
        }
        ensureDir(dir);
        return dir;
    }

    public static void ensureDir(Path dir) {
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new StorageException("Cannot create data directory: " + dir, e);
        }
    }
}
