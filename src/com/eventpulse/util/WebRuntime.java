package com.eventpulse.util;

import java.io.File;

/**
 * Flags and folders that only exist in the CheerpJ browser build.
 *
 * <p>The flag is supplied by the web launcher as
 * {@code -Deventpulse.web=true}; desktop runs are unaffected. The virtual
 * filesystem mounts {@code /files/downloads}, where anything the app writes is
 * handed to the user's normal download folder by the browser.</p>
 */
public final class WebRuntime {

    public static final String WEB_PROPERTY = "eventpulse.web";

    private WebRuntime() {
    }

    public static boolean isWeb() {
        try {
            return Boolean.getBoolean(WEB_PROPERTY);
        } catch (Throwable failure) {
            return false;
        }
    }

    /**
     * Optional one-click demo portal for the browser build: {@code admin},
     * {@code student} or blank. Set with {@code -Deventpulse.demo}.
     */
    public static String demoPortal() {
        try {
            String value = System.getProperty("eventpulse.demo", "").trim();
            return value;
        } catch (Throwable failure) {
            return "";
        }
    }

    public static File downloadsDir() {
        return new File("/files/downloads");
    }
}
