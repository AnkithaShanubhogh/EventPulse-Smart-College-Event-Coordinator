package com.eventpulse.model;

import java.time.LocalDate;

/**
 * Links one student to one event. A student can hold at most one registration
 * row per event; cancelling flips the row to CANCELLED.
 */
public class Registration {

    private final String registrationId;
    private final String studentId;
    private final String eventId;
    private LocalDate registrationDate;
    private RegistrationStatus status;

    public Registration(String registrationId, String studentId, String eventId,
                        LocalDate registrationDate, RegistrationStatus status) {
        this.registrationId = registrationId;
        this.studentId = studentId;
        this.eventId = eventId;
        this.registrationDate = registrationDate;
        this.status = status;
    }

    public String getRegistrationId() {
        return registrationId;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getEventId() {
        return eventId;
    }

    public LocalDate getRegistrationDate() {
        return registrationDate;
    }

    public void setRegistrationDate(LocalDate registrationDate) {
        this.registrationDate = registrationDate;
    }

    public RegistrationStatus getStatus() {
        return status;
    }

    public void setStatus(RegistrationStatus status) {
        this.status = status;
    }

    public boolean isConfirmed() {
        return status == RegistrationStatus.CONFIRMED;
    }
}
