package com.eventpulse.ui.component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Loads bundled artwork from the classpath first and then from the working
 * directory, so the login hero works whether the app runs from {@code bin/},
 * from the project root, or from a jar. Missing files return {@code null} and
 * the caller paints its own gradient fallback.
 */
public final class AssetLoader {

    private AssetLoader() {
    }

    public static BufferedImage load(String path) {
        try (InputStream in = open(path)) {
            return in == null ? null : ImageIO.read(in);
        } catch (Exception ignored) {
            return null;
        }
    }

    /**
     * Opens a bundled asset stream, checking the classpath (including the jar)
     * first and then the working-directory candidates. The caller closes it.
     */
    public static InputStream open(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        String clean = path.replace('\\', '/');
        if (clean.startsWith("./")) {
            clean = clean.substring(2);
        }
        String resource = clean.startsWith("/") ? clean : "/" + clean;

        InputStream resourceStream = AssetLoader.class.getResourceAsStream(resource);
        if (resourceStream != null) {
            return resourceStream;
        }
        for (File candidate : candidates(clean)) {
            try {
                if (candidate.isFile()) {
                    return new FileInputStream(candidate);
                }
            } catch (IOException ignored) {
                // Keep trying the next candidate.
            }
        }
        return null;
    }

    private static File[] candidates(String clean) {
        File direct = new File(clean);
        File bin = new File("bin", clean);
        File parent = new File(new File(System.getProperty("user.dir")).getParentFile() == null
                ? new File(".")
                : new File(System.getProperty("user.dir")).getParentFile(), clean);
        return new File[]{direct, bin, parent};
    }
}
