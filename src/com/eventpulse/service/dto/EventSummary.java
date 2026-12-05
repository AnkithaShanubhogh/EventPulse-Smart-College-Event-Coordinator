package com.eventpulse.service.dto;

import com.eventpulse.model.Event;

/** Per-event registration and attendance totals used by reports. */
public record EventSummary(
        Event event,
        int registered,
        int present,
        int absent,
        int unmarked) {

    public int capacity() {
        return event.getCapacity();
    }

    public int available() {
        return Math.max(0, capacity() - registered);
    }

    /** Present participants as a percentage of confirmed registrations. */
    public double attendanceRate() {
        return registered == 0 ? 0 : present * 100.0 / registered;
    }
}
