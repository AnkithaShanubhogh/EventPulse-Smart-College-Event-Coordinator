package com.eventpulse.ui.component;

import com.eventpulse.util.PreferenceSupport;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

/**
 * Shared motion preferences and easing helpers.
 *
 * <p>The whole product is a little livelier because of small animations, but a
 * desktop app should never ignore accessibility. The <strong>Reduce motion</strong>
 * switch in Settings flips {@link #isReduced()}, and every custom-painted
 * animation checks it before looping. Nothing here needs extra dependencies.</p>
 */
public final class Motion {

    private static final Preferences PREFS = PreferenceSupport.node("com/eventpulse/appearance");
    private static final String KEY = "reduceMotion";

    private static volatile boolean reduced = load();
    private static final List<Consumer<Boolean>> LISTENERS = new CopyOnWriteArrayList<>();

    private Motion() {
    }

    /** Registers a callback fired whenever the Reduce motion switch changes. */
    public static void addListener(Consumer<Boolean> listener) {
        if (listener != null) {
            LISTENERS.add(listener);
        }
    }

    public static void removeListener(Consumer<Boolean> listener) {
        if (listener != null) {
            LISTENERS.remove(listener);
        }
    }

    /** True when the user asked for calmer screens. */
    public static boolean isReduced() {
        return reduced;
    }

    /** Persists and applies the preference immediately. */
    public static void setReduced(boolean value) {
        reduced = value;
        if (PREFS != null) {
            try {
                PREFS.putBoolean(KEY, value);
            } catch (RuntimeException ignored) {
                // Preferences are best-effort; the in-memory flag still works.
            }
        }
        for (Consumer<Boolean> listener : LISTENERS) {
            listener.accept(value);
        }
    }

    private static boolean load() {
        if (PREFS == null) {
            return false;
        }
        try {
            return PREFS.getBoolean(KEY, false);
        } catch (RuntimeException ex) {
            return false;
        }
    }

    /** Fast-out, slow-in curve used for entrances. */
    public static float easeOutCubic(float t) {
        float clamped = Math.max(0f, Math.min(1f, t));
        float inv = 1f - clamped;
        return 1f - inv * inv * inv;
    }

    /** Smooth start and end curve. */
    public static float easeInOut(float t) {
        float clamped = Math.max(0f, Math.min(1f, t));
        return clamped < 0.5f
                ? 2f * clamped * clamped
                : 1f - (float) Math.pow(-2f * clamped + 2f, 2) / 2f;
    }

    /** A gentle overshoot for playful pops. */
    public static float spring(float t) {
        float clamped = Math.max(0f, Math.min(1f, t));
        return (float) (1f - Math.pow(1f - clamped, 3) * Math.cos(clamped * Math.PI * 1.4));
    }

    public static float lerp(float from, float to, float amount) {
        return from + (to - from) * Math.max(0f, Math.min(1f, amount));
    }

    public static int lerp(int from, int to, float amount) {
        return Math.round(from + (to - from) * Math.max(0f, Math.min(1f, amount)));
    }

    /**
     * Leaves shorter delays before a run of staggered entrances feels slow.
     * Returns 0 when motion is reduced so screens appear instantly.
     */
    public static int stagger(int index, int stepMillis) {
        return isReduced() ? 0 : Math.max(0, index) * Math.max(0, stepMillis);
    }
}
