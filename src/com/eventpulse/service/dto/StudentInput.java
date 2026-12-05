package com.eventpulse.service.dto;

/** Raw student form values before validation. */
public record StudentInput(
        String usn,
        String name,
        String department,
        int semester,
        String email) {
}
