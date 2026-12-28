package com.eventpulse.security;

import com.eventpulse.model.Person;
import com.eventpulse.model.Role;

import java.util.Objects;

/**
 * The authenticated identity for the current desktop session. A session carries
 * a real role; UI code branches on it and services enforce it.
 */
public final class Session {

    private final String accountId;
    private final String displayName;
    private final String loginName;
    private final Role role;

    public Session(String accountId, String displayName, String loginName, Role role) {
        this.accountId = Objects.requireNonNull(accountId, "accountId");
        this.displayName = displayName == null ? "" : displayName;
        this.loginName = loginName == null ? "" : loginName;
        this.role = Objects.requireNonNull(role, "role");
    }

    /**
     * Builds a session for any signed-in person. The role comes from the
     * object's own {@link Person#role()} override, so {@code Admin} and
     * {@code Student} supply their roles through dynamic dispatch.
     */
    public static Session forPerson(Person person, String accountId, String displayName, String loginName) {
        Objects.requireNonNull(person, "person");
        return new Session(accountId, displayName, loginName, person.role());
    }

    public static Session admin(String accountId, String displayName, String username) {
        return new Session(accountId, displayName, username, Role.ADMIN);
    }

    public static Session student(String studentId, String displayName, String usn) {
        return new Session(studentId, displayName, usn, Role.STUDENT);
    }

    public String accountId() {
        return accountId;
    }

    public String displayName() {
        return displayName;
    }

    public String loginName() {
        return loginName;
    }

    public Role role() {
        return role;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public boolean isStudent() {
        return role == Role.STUDENT;
    }

    public String initial() {
        return displayName.isBlank() ? "?" : displayName.substring(0, 1).toUpperCase();
    }

    @Override
    public String toString() {
        return displayName + " (" + role.label() + ")";
    }
}
