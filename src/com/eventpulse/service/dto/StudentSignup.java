package com.eventpulse.service.dto;

/** Raw student account registration values before validation. */
public record StudentSignup(
        String usn,
        String name,
        String department,
        int semester,
        String email,
        char[] password,
        char[] confirmPassword) {
}
