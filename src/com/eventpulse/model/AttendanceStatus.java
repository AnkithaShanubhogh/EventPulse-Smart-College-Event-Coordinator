package com.eventpulse.model;

public enum AttendanceStatus {
    UNMARKED("Unmarked"),
    PRESENT("Present"),
    ABSENT("Absent");

    private final String label;

    AttendanceStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean isMarked() {
        return this == PRESENT || this == ABSENT;
    }

    public static AttendanceStatus parse(String value) {
        return AttendanceStatus.valueOf(value.trim().toUpperCase());
    }

    @Override
    public String toString() {
        return label;
    }
}
