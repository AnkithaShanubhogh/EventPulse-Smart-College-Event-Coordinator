package com.eventpulse.ui.component;

import java.util.Locale;

/**
 * Built-in school-event backgrounds bundled with EventPulse.
 *
 * <p>Each artwork is an original animated GIF rendered with Java2D by
 * {@code BackgroundGifGenerator}. The ids are stable and stored in the user
 * preferences, so renaming a constant must not silently change its id.</p>
 */
public enum BackgroundPreset {

    NONE("none", "None", "Clean EventPulse aurora backdrop", null),
    FESTIVAL_STAGE("festival-stage", "Festival stage",
            "Concert beams and confetti over the main campus stage",
            "assets/backgrounds/festival-stage.gif"),
    CAMPUS_LIGHTS("campus-lights", "Campus lights",
            "Festoon lights, stalls and a Ferris wheel on the campus plaza",
            "assets/backgrounds/campus-lights.gif"),
    CULTURAL_NIGHT("cultural-night", "Cultural night",
            "Lanterns, marigold garlands and a glowing rangoli stage",
            "assets/backgrounds/cultural-night.gif");

    private final String id;
    private final String label;
    private final String description;
    private final String assetPath;

    BackgroundPreset(String id, String label, String description, String assetPath) {
        this.id = id;
        this.label = label;
        this.description = description;
        this.assetPath = assetPath;
    }

    /** Stable identifier used in preferences and tests. */
    public String id() {
        return id;
    }

    /** Short human-friendly name shown in the picker. */
    public String label() {
        return label;
    }

    /** One-line description shown under the thumbnail. */
    public String description() {
        return description;
    }

    /** Classpath/working-directory path of the bundled GIF, or null for NONE. */
    public String assetPath() {
        return assetPath;
    }

    public boolean isNone() {
        return this == NONE;
    }

    /**
     * Resolves a stored id (case-insensitive, dashes or enum name accepted)
     * back to a preset. Unknown values fall back to {@link #NONE}.
     */
    public static BackgroundPreset fromId(String value) {
        if (value == null || value.isBlank()) {
            return NONE;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        for (BackgroundPreset preset : values()) {
            if (preset.id.equals(normalized) || preset.name().toLowerCase(Locale.ROOT).equals(normalized)) {
                return preset;
            }
        }
        return NONE;
    }
}
