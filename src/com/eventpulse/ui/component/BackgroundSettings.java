package com.eventpulse.ui.component;

import com.eventpulse.repository.file.StorageConfig;
import com.eventpulse.util.PreferenceSupport;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import java.util.zip.CRC32;

/**
 * Persists and validates the user's workspace background selection.
 *
 * <p>Selections are stored in the existing {@code com/eventpulse/appearance}
 * preference node. Custom artwork is copied into {@code data/backgrounds/}
 * with a content-hash file name so it survives moving or deleting the original
 * file and re-picking the same image does not pile up duplicates.</p>
 *
 * <p>All filesystem and preference failures are reported as friendly
 * {@link IllegalArgumentException} messages for the picker UI, while the
 * preference store itself remains best-effort like the theme and motion
 * preferences.</p>
 */
public final class BackgroundSettings {

    public static final String BACKGROUNDS_DIR = "backgrounds";
    public static final long MAX_CUSTOM_BYTES = 60L * 1024L * 1024L;

    private static final Preferences PREFS = PreferenceSupport.node("com/eventpulse/appearance");
    private static final String KEY_MODE = "background.mode";
    private static final String KEY_PRESET = "background.preset";
    private static final String KEY_CUSTOM_FILE = "background.customFile";
    private static final String KEY_CUSTOM_NAME = "background.customName";
    private static final String MODE_NONE = "none";
    private static final String MODE_PRESET = "preset";
    private static final String MODE_CUSTOM = "custom";

    private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();
    private static volatile BackgroundChoice fallback = BackgroundChoice.preset(BackgroundPreset.FESTIVAL_STAGE);
    private static volatile BackgroundChoice sessionOverride;

    private BackgroundSettings() {
    }

    /** The out-of-the-box background shown after the first sign-in. */
    public static BackgroundChoice defaultChoice() {
        return BackgroundChoice.preset(BackgroundPreset.FESTIVAL_STAGE);
    }

    /** Registers a listener fired whenever the saved selection changes. */
    public static void addListener(Runnable listener) {
        if (listener != null) {
            LISTENERS.add(listener);
        }
    }

    public static void removeListener(Runnable listener) {
        if (listener != null) {
            LISTENERS.remove(listener);
        }
    }

    /**
     * Optional session-only override used by the screenshot helper so
     * deterministic screenshots never depend on (or modify) the saved user
     * preference. Call {@link #clearSessionOverride()} when finished.
     */
    public static void setSessionOverride(BackgroundChoice choice) {
        sessionOverride = choice;
        notifyListeners();
    }

    public static void clearSessionOverride() {
        sessionOverride = null;
        notifyListeners();
    }

    /** Currently active selection (session override, saved preference or default). */
    public static BackgroundChoice current() {
        BackgroundChoice override = sessionOverride;
        if (override != null) {
            return override;
        }
        return load(PREFS, null);
    }

    /** Persists the selection and notifies every open frame and gallery. */
    public static void save(BackgroundChoice choice) {
        BackgroundChoice safe = choice == null ? defaultChoice() : choice;
        sessionOverride = null;
        store(PREFS, safe);
        fallback = safe;
        notifyListeners();
    }

    private static void notifyListeners() {
        for (Runnable listener : LISTENERS) {
            try {
                listener.run();
            } catch (RuntimeException ignored) {
                // One stale frame must never stop the others from updating.
            }
        }
    }

    // ------------------------------------------------------------ persistence

    /** Reads a stored selection using an injectable preference node and data dir. */
    public static BackgroundChoice load(Preferences prefs, Path dataDir) {
        if (prefs == null) {
            return fallback;
        }
        try {
            String mode = prefs.get(KEY_MODE, MODE_PRESET);
            if (MODE_NONE.equalsIgnoreCase(mode)) {
                return BackgroundChoice.none();
            }
            if (MODE_CUSTOM.equalsIgnoreCase(mode)) {
                BackgroundChoice custom = resolveCustom(dataDir,
                        prefs.get(KEY_CUSTOM_FILE, ""),
                        prefs.get(KEY_CUSTOM_NAME, ""));
                return custom == null ? BackgroundChoice.none() : custom;
            }
            String defaultPresetId = defaultChoice().preset().id();
            return BackgroundChoice.preset(BackgroundPreset.fromId(
                    prefs.get(KEY_PRESET, defaultPresetId)));
        } catch (RuntimeException ex) {
            return fallback;
        }
    }

    /** Writes a selection into an injectable preference node. */
    public static void store(Preferences prefs, BackgroundChoice choice) {
        BackgroundChoice safe = choice == null ? defaultChoice() : choice;
        fallback = safe;
        if (prefs == null) {
            return;
        }
        try {
            switch (safe.kind()) {
                case NONE -> prefs.put(KEY_MODE, MODE_NONE);
                case PRESET -> {
                    prefs.put(KEY_MODE, MODE_PRESET);
                    prefs.put(KEY_PRESET, safe.preset().id());
                }
                case CUSTOM -> {
                    prefs.put(KEY_MODE, MODE_CUSTOM);
                    prefs.put(KEY_CUSTOM_FILE, safe.customFile().getFileName().toString());
                    prefs.put(KEY_CUSTOM_NAME, safe.customName() == null
                            ? safe.customFile().getFileName().toString() : safe.customName());
                }
            }
            // Leaving the custom keys untouched for NONE/PRESET lets the
            // gallery offer the last custom artwork again without re-picking.
            prefs.flush();
        } catch (RuntimeException | BackingStoreException ignored) {
            // Preferences are best-effort; the in-memory fallback still applies.
        }
    }

    /** The last custom artwork installed on this computer, even if not active. */
    public static BackgroundChoice lastCustom() {
        return lastCustom(PREFS, null);
    }

    /** Testable variant of {@link #lastCustom()}. */
    public static BackgroundChoice lastCustom(Preferences prefs, Path dataDir) {
        if (prefs == null) {
            return null;
        }
        try {
            return resolveCustom(dataDir,
                    prefs.get(KEY_CUSTOM_FILE, ""),
                    prefs.get(KEY_CUSTOM_NAME, ""));
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private static BackgroundChoice resolveCustom(Path dataDir, String fileName, String customName) {
        if (fileName == null || fileName.isBlank()) {
            return null;
        }
        Path base = (dataDir == null ? StorageConfig.resolveDataDir() : dataDir)
                .toAbsolutePath().normalize();
        Path folder = base.resolve(BACKGROUNDS_DIR).normalize();
        String safeName = Path.of(fileName).getFileName().toString();
        if (safeName.isBlank()) {
            return null;
        }
        Path file = folder.resolve(safeName).normalize();
        if (!file.startsWith(folder) || !Files.isRegularFile(file)) {
            return null;
        }
        String name = customName == null || customName.isBlank() ? safeName : customName;
        return BackgroundChoice.custom(file, name);
    }

    // ---------------------------------------------------------- custom import

    /**
     * Validates a user-chosen GIF/PNG/JPG, copies it into the workspace
     * {@code data/backgrounds/} folder and returns the resulting custom choice.
     * It does not save the choice; callers call {@link #save(BackgroundChoice)}
     * once the copy succeeded.
     */
    public static BackgroundChoice installCustom(Path source) throws IOException {
        return installCustom(source, StorageConfig.resolveDataDir());
    }

    /** Testable variant that copies into a specific data directory. */
    public static BackgroundChoice installCustom(Path source, Path dataDir) throws IOException {
        if (source == null) {
            throw new IllegalArgumentException("Choose an image or GIF file first.");
        }
        Path input = source.toAbsolutePath().normalize();
        if (!Files.isRegularFile(input)) {
            throw new IllegalArgumentException("That file does not exist or is not a regular file.");
        }
        String extension = extensionOf(input);
        if (!isSupportedExtension(extension)) {
            throw new IllegalArgumentException(
                    "Unsupported file type. Choose an animated GIF, PNG or JPG image.");
        }
        long size;
        try {
            size = Files.size(input);
        } catch (IOException ex) {
            throw new IOException("Could not read that file: " + ex.getMessage(), ex);
        }
        if (size <= 0) {
            throw new IllegalArgumentException("That image file is empty.");
        }
        if (size > MAX_CUSTOM_BYTES) {
            throw new IllegalArgumentException(
                    "That image is larger than 60 MB. Choose a smaller GIF or image.");
        }
        validateReadableImage(input, extension);

        Path folder = Objects.requireNonNull(dataDir, "dataDir")
                .toAbsolutePath().normalize().resolve(BACKGROUNDS_DIR);
        Files.createDirectories(folder);
        String normalizedExt = extension.equals("jpeg") ? "jpg" : extension;
        String fileName = "custom-" + contentHash(input) + "." + normalizedExt;
        Path destination = folder.resolve(fileName).normalize();
        if (!destination.startsWith(folder)) {
            throw new IOException("Could not resolve the custom background folder.");
        }
        if (!input.equals(destination)) {
            Path temp = Files.createTempFile(folder, "background-", ".tmp");
            try {
                Files.copy(input, temp, StandardCopyOption.REPLACE_EXISTING);
                try {
                    Files.move(temp, destination, StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException moveFailed) {
                    // Windows can refuse an atomic replace if the old custom
                    // file is open for reading; fall back to a plain copy.
                    copyReplacing(temp, destination);
                    Files.deleteIfExists(temp);
                }
            } catch (IOException ex) {
                Files.deleteIfExists(temp);
                throw ex;
            }
        }
        return BackgroundChoice.custom(destination, input.getFileName().toString());
    }

    private static void copyReplacing(Path from, Path to) throws IOException {
        try (InputStream in = Files.newInputStream(from);
             OutputStream out = Files.newOutputStream(to)) {
            in.transferTo(out);
        }
    }

    private static void validateReadableImage(Path file, String extension) {
        try {
            BufferedImage image = ImageIO.read(file.toFile());
            if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                throw new IllegalArgumentException(
                        "That file is not a readable GIF, PNG or JPG image.");
            }
            if (extension.equals("gif") && image.getWidth() > 10000) {
                throw new IllegalArgumentException("That GIF is too wide to use as a background.");
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("That file could not be read as an image.", ex);
        }
    }

    private static boolean isSupportedExtension(String extension) {
        return extension.equals("gif") || extension.equals("png")
                || extension.equals("jpg") || extension.equals("jpeg");
    }

    private static String extensionOf(Path file) {
        String name = file.getFileName() == null ? "" : file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String contentHash(Path file) throws IOException {
        CRC32 crc = new CRC32();
        byte[] buffer = new byte[16 * 1024];
        try (InputStream in = Files.newInputStream(file)) {
            int read;
            while ((read = in.read(buffer)) >= 0) {
                crc.update(buffer, 0, read);
            }
        }
        return String.format(Locale.ROOT, "%08x", crc.getValue());
    }
}
