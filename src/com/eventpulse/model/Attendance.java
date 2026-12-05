package com.eventpulse.model;

import java.time.LocalDate;

/**
 * Attendance for one confirmed registration. UNMARKED is never persisted;
 * storing PRESENT or ABSENT is what makes a participant marked.
 */
public class Attendance {

    private final String attendanceId;
    private final String registrationId;
    private AttendanceStatus status;
    private LocalDate markedDate;

    public Attendance(String attendanceId, String registrationId, AttendanceStatus status, LocalDate markedDate) {
        this.attendanceId = attendanceId;
        this.registrationId = registrationId;
        this.status = status;
        this.markedDate = markedDate;
    }

    public String getAttendanceId() {
        return attendanceId;
    }

    public String getRegistrationId() {
        return registrationId;
    }

    public AttendanceStatus getStatus() {
        return status;
    }

    public void setStatus(AttendanceStatus status) {
        this.status = status;
    }

    public LocalDate getMarkedDate() {
        return markedDate;
    }

    public void setMarkedDate(LocalDate markedDate) {
        this.markedDate = markedDate;
    }
}
