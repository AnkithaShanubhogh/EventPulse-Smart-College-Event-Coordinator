package com.eventpulse.model;

/** Genuine application roles used for authentication and authorization. */
public enum Role {
    ADMIN("Administrator"),
    STUDENT("Student");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
