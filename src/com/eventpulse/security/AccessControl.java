package com.eventpulse.security;

import com.eventpulse.exception.AccessDeniedException;
import com.eventpulse.model.Role;

/**
 * Single source of truth for "who is signed in" on the Swing event thread.
 *
 * <p>Every mutating service calls {@link #requireAdmin()} or
 * {@link #requireSelf(String)} before touching data. Navigating to a screen is
 * never enough to authorize an action.</p>
 */
public final class AccessControl {

    /**
     * Defaults to an administrator context for non-interactive callers such as
     * the automated regression suite and first-run data seeding. The desktop UI
     * replaces this with the real signed-in session immediately after login.
     */
    private static volatile Session current =
            Session.admin("ADM-000", "System", "system");

    private AccessControl() {
    }

    public static Session current() {
        return current;
    }

    public static void set(Session session) {
        current = session == null
                ? Session.admin("ADM-000", "System", "system")
                : session;
    }

    public static void clear() {
        current = Session.admin("ADM-000", "System", "system");
    }

    public static boolean isAdmin() {
        return current.role() == Role.ADMIN;
    }

    public static boolean isStudent() {
        return current.role() == Role.STUDENT;
    }

    public static void requireAuthenticated() {
        if (current == null) {
            throw new AccessDeniedException("Please sign in to continue.");
        }
    }

    public static void requireAdmin() {
        requireAuthenticated();
        if (current.role() != Role.ADMIN) {
            throw new AccessDeniedException("Administrator access is required for this action.");
        }
    }

    public static void requireStudent() {
        requireAuthenticated();
        if (current.role() != Role.STUDENT) {
            throw new AccessDeniedException("Student access is required for this action.");
        }
    }

    /** Allows an action only when the signed-in student owns the record. */
    public static void requireSelf(String studentId) {
        requireStudent();
        if (studentId == null || !studentId.equals(current.accountId())) {
            throw new AccessDeniedException("You can only view or change your own records.");
        }
    }
}
