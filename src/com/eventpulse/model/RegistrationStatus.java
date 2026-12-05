package com.eventpulse.model;

public enum RegistrationStatus {
    CONFIRMED("Confirmed"),
    CANCELLED("Cancelled");

    private final String label;

    RegistrationStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static RegistrationStatus parse(String value) {
        return RegistrationStatus.valueOf(value.trim().toUpperCase());
    }

    @Override
    public String toString() {
        return label;
    }
}
