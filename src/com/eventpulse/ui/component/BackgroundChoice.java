package com.eventpulse.ui.component;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Immutable value object describing the workspace background the user picked:
 * the clean aurora backdrop, one of the bundled animated presets, or a custom
 * GIF/PNG/JPG copied into the workspace data folder.
 */
public final class BackgroundChoice {

    public enum Kind {
        NONE, PRESET, CUSTOM
    }

    private static final BackgroundChoice NONE =
            new BackgroundChoice(Kind.NONE, BackgroundPreset.NONE, null, null);

    private final Kind kind;
    private final BackgroundPreset preset;
    private final Path customFile;
    private final String customName;

    private BackgroundChoice(Kind kind, BackgroundPreset preset, Path customFile, String customName) {
        this.kind = kind;
        this.preset = preset == null ? BackgroundPreset.NONE : preset;
        this.customFile = customFile;
        this.customName = customName;
    }

    public static BackgroundChoice none() {
        return NONE;
    }

    public static BackgroundChoice preset(BackgroundPreset preset) {
        if (preset == null || preset == BackgroundPreset.NONE) {
            return NONE;
        }
        return new BackgroundChoice(Kind.PRESET, preset, null, null);
    }

    public static BackgroundChoice custom(Path copiedFile, String originalName) {
        Objects.requireNonNull(copiedFile, "copiedFile");
        Path normalized = copiedFile.toAbsolutePath().normalize();
        String name = originalName;
        if (name == null || name.isBlank()) {
            name = normalized.getFileName().toString();
        }
        return new BackgroundChoice(Kind.CUSTOM, BackgroundPreset.NONE, normalized, name.trim());
    }

    public Kind kind() {
        return kind;
    }

    /** Selected built-in preset, or {@link BackgroundPreset#NONE} for none/custom. */
    public BackgroundPreset preset() {
        return preset;
    }

    /** Absolute path of the copied custom artwork, or null for none/preset. */
    public Path customFile() {
        return customFile;
    }

    /** Original file name of the custom artwork, or null for none/preset. */
    public String customName() {
        return customName;
    }

    public boolean isNone() {
        return kind == Kind.NONE;
    }

    public boolean isPreset() {
        return kind == Kind.PRESET;
    }

    public boolean isCustom() {
        return kind == Kind.CUSTOM;
    }

    /** Friendly label for tiles, toasts and accessibility descriptions. */
    public String displayName() {
        return switch (kind) {
            case NONE -> "None (Aurora backdrop)";
            case PRESET -> preset.label();
            case CUSTOM -> customName == null ? "Custom image" : customName;
        };
    }

    /** True when the artwork is an animated GIF (preset or custom extension). */
    public boolean isGif() {
        if (isPreset()) {
            String asset = preset.assetPath();
            return asset != null && asset.toLowerCase(java.util.Locale.ROOT).endsWith(".gif");
        }
        if (isCustom() && customFile != null) {
            String file = customFile.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
            return file.endsWith(".gif");
        }
        return false;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof BackgroundChoice choice)) {
            return false;
        }
        return kind == choice.kind
                && preset == choice.preset
                && Objects.equals(customFile, choice.customFile)
                && Objects.equals(customName, choice.customName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, preset, customFile, customName);
    }

    @Override
    public String toString() {
        return switch (kind) {
            case NONE -> "BackgroundChoice[none]";
            case PRESET -> "BackgroundChoice[preset=" + preset.id() + "]";
            case CUSTOM -> "BackgroundChoice[custom=" + customFile + "]";
        };
    }
}
