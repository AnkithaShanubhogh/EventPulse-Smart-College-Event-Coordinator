package com.eventpulse.service.dto;

import com.eventpulse.model.Attendance;
import com.eventpulse.model.AttendanceStatus;
import com.eventpulse.model.Event;
import com.eventpulse.model.Registration;
import com.eventpulse.model.RegistrationStatus;
import com.eventpulse.model.Student;

import java.time.LocalDate;

/** Flattened view of a registration with student, event and attendance data. */
public record ParticipantRow(
        String registrationId,
        String studentId,
        String usn,
        String studentName,
        String department,
        int semester,
        String email,
        String eventId,
        String eventName,
        LocalDate registrationDate,
        RegistrationStatus registrationStatus,
        AttendanceStatus attendanceStatus,
        LocalDate markedDate) {

    public static ParticipantRow of(Registration registration, Student student, Event event, Attendance attendance) {
        return new ParticipantRow(
                registration.getRegistrationId(),
                student.getId(),
                student.getUsn(),
                student.getName(),
                student.getDepartment(),
                student.getSemester(),
                student.getEmail(),
                event.getEventId(),
                event.getEventName(),
                registration.getRegistrationDate(),
                registration.getStatus(),
                attendance == null ? AttendanceStatus.UNMARKED : attendance.getStatus(),
                attendance == null ? null : attendance.getMarkedDate());
    }

    public boolean isConfirmed() {
        return registrationStatus == RegistrationStatus.CONFIRMED;
    }
}
