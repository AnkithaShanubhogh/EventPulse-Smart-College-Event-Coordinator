package com.eventpulse.util;

import java.util.prefs.Preferences;

/**
 * Resolves preferences without assuming a desktop backing store.
 *
 * <p>The browser build (CheerpJ) may not expose {@code java.util.prefs}, so a
 * failed lookup must not break the class that owns the preference. Callers
 * receive {@code null} and simply keep their in-memory defaults.</p>
 */
public final class PreferenceSupport {

    private PreferenceSupport() {
    }

    public static Preferences node(String path) {
        if (WebRuntime.isWeb()) {
            // The browser build keeps these choices in memory only.
            return null;
        }
        try {
            return Preferences.userRoot().node(path);
        } catch (Throwable failure) {
            return null;
        }
    }
}
