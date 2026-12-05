package com.eventpulse.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/** Shared date formats: ISO for storage, friendly text for the interface. */
public final class DateUtil {

    public static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE;
    public static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private DateUtil() {
    }

    public static String toIso(LocalDate date) {
        return date == null ? "" : date.format(ISO);
    }

    public static LocalDate parseIso(String value) {
        try {
            return LocalDate.parse(value.trim(), ISO);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new IllegalArgumentException("invalid date '" + value + "'");
        }
    }

    public static String display(LocalDate date) {
        return date == null ? "-" : date.format(DISPLAY);
    }
}
