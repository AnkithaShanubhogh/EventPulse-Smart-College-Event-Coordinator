package com.eventpulse.ui.component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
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
        if (path == null || path.isBlank()) {
            return null;
        }
        String clean = path.replace('\\', '/');
        if (clean.startsWith("./")) {
            clean = clean.substring(2);
        }
        String resource = clean.startsWith("/") ? clean : "/" + clean;

        try (InputStream in = AssetLoader.class.getResourceAsStream(resource)) {
            if (in != null) {
                BufferedImage image = ImageIO.read(in);
                if (image != null) {
                    return image;
                }
            }
        } catch (Exception ignored) {
            // Fall through to the filesystem candidates.
        }

        for (File candidate : candidates(clean)) {
            try {
                if (candidate.isFile()) {
                    BufferedImage image = ImageIO.read(candidate);
                    if (image != null) {
                        return image;
                    }
                }
            } catch (Exception ignored) {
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
