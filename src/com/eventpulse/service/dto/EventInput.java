package com.eventpulse.service.dto;

import com.eventpulse.model.EventStatus;

import java.time.LocalDate;

/** Raw event form values before validation. */
public record EventInput(
        String name,
        String category,
        LocalDate date,
        String venue,
        int capacity,
        String description,
        EventStatus status) {
}
