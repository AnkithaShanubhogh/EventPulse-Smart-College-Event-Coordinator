package com.eventpulse.util;

import java.util.prefs.Preferences;

/**
 * Resolves user preference nodes without letting an unavailable desktop
 * preference store break the screen that owns the preference.
 */
public final class PreferenceSupport {

    private PreferenceSupport() {
    }

    public static Preferences node(String path) {
        try {
            return Preferences.userRoot().node(path);
        } catch (Throwable failure) {
            return null;
        }
    }
}
