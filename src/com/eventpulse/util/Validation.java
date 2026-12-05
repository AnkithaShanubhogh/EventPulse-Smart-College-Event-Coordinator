package com.eventpulse.util;

import com.eventpulse.exception.ValidationException;

import java.time.LocalDate;
import java.util.Locale;

/** Centralised form validation used by every service. */
public final class Validation {

    private static final String USN_PATTERN = "[A-Z0-9]{4,20}";

    private Validation() {
    }

    public static String requireText(String value, String field, int min, int max) throws ValidationException {
        String text = value == null ? "" : value.trim();
        if (text.length() < min) {
            throw new ValidationException(field + " is required.");
        }
        if (text.length() > max) {
            throw new ValidationException(field + " must be at most " + max + " characters.");
        }
        return text;
    }

    public static String optionalText(String value, String field, int max) throws ValidationException {
        String text = value == null ? "" : value.trim();
        if (text.length() > max) {
            throw new ValidationException(field + " must be at most " + max + " characters.");
        }
        return text;
    }

    public static int requireCapacity(int capacity) throws ValidationException {
        if (capacity < 1 || capacity > 10_000) {
            throw new ValidationException("Capacity must be between 1 and 10,000.");
        }
        return capacity;
    }

    public static int requireSemester(int semester) throws ValidationException {
        if (semester < 1 || semester > 8) {
            throw new ValidationException("Semester must be between 1 and 8.");
        }
        return semester;
    }

    public static LocalDate requireDate(LocalDate date, String field) throws ValidationException {
        if (date == null) {
            throw new ValidationException(field + " is required.");
        }
        return date;
    }

    public static String requireUsn(String value) throws ValidationException {
        String usn = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (!usn.matches(USN_PATTERN)) {
            throw new ValidationException("USN must be 4-20 letters or digits (for example 1AB21CS001).");
        }
        return usn;
    }

    public static String requireEmail(String value) throws ValidationException {
        String email = value == null ? "" : value.trim();
        if (email.isEmpty()) {
            return "";
        }
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new ValidationException("Email address is not valid.");
        }
        return email;
    }
}
