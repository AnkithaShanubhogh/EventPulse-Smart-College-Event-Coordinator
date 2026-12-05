package com.eventpulse.model;

/**
 * Application administrator. Credentials are stored as a salted PBKDF2 hash.
 */
public class Admin extends Person {

    private final String username;
    private final String passwordHash;
    private final String salt;
    private final int iterations;

    public Admin(String id, String username, String passwordHash, String salt, int iterations) {
        super(id, username);
        this.username = username;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.iterations = iterations;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getSalt() {
        return salt;
    }

    public int getIterations() {
        return iterations;
    }

    @Override
    public String getRole() {
        return "Administrator";
    }
}
