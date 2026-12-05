package com.eventpulse.util;

import java.util.Collection;
import java.util.Locale;

/** Creates readable, sequential identifiers such as EVT-001 or REG-014. */
public final class IdGenerator {

    private IdGenerator() {
    }

    public static String next(String prefix, Collection<String> existingIds) {
        String marker = prefix + "-";
        int max = 0;
        if (existingIds != null) {
            for (String id : existingIds) {
                if (id != null && id.startsWith(marker)) {
                    try {
                        max = Math.max(max, Integer.parseInt(id.substring(marker.length())));
                    } catch (NumberFormatException ignored) {
                        // An unexpected id simply does not participate in numbering.
                    }
                }
            }
        }
        return String.format(Locale.ROOT, "%s-%03d", prefix, max + 1);
    }
}
