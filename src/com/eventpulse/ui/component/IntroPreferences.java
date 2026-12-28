package com.eventpulse.ui.component;

import com.eventpulse.util.PreferenceSupport;

import java.util.prefs.Preferences;

/**
 * Remembers whether the cinematic festival intro plays after sign-in and
 * whether its synthesized music starts with it. Uses the shared appearance
 * preference node so it travels with the other desktop preferences.
 */
public final class IntroPreferences {

    private static final Preferences PREFS = PreferenceSupport.node("com/eventpulse/appearance");
    private static final String KEY_ENABLED = "festivalIntro.enabled";
    private static final String KEY_SOUND = "festivalIntro.sound";

    private static volatile boolean enabled = read(KEY_ENABLED, true);
    private static volatile boolean sound = read(KEY_SOUND, true);

    private IntroPreferences() {
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        write(KEY_ENABLED, value);
    }

    public static boolean isSoundEnabled() {
        return sound;
    }

    public static void setSoundEnabled(boolean value) {
        sound = value;
        write(KEY_SOUND, value);
    }

    private static boolean read(String key, boolean fallback) {
        if (PREFS == null) {
            return fallback;
        }
        try {
            return PREFS.getBoolean(key, fallback);
        } catch (RuntimeException ex) {
            return fallback;
        }
    }

    private static void write(String key, boolean value) {
        if (PREFS == null) {
            return;
        }
        try {
            PREFS.putBoolean(key, value);
        } catch (RuntimeException ignored) {
            // Preferences are best-effort; the in-memory flag still works.
        }
    }
}
