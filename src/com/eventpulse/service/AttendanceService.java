package com.eventpulse.service;

import com.eventpulse.exception.InvalidEventException;
import com.eventpulse.exception.ValidationException;
import com.eventpulse.model.Attendance;
import com.eventpulse.model.AttendanceStatus;
import com.eventpulse.model.Event;
import com.eventpulse.model.Registration;
import com.eventpulse.model.Student;
import com.eventpulse.repository.AttendanceRepository;
import com.eventpulse.repository.EventRepository;
import com.eventpulse.repository.RegistrationRepository;
import com.eventpulse.repository.StudentRepository;
import com.eventpulse.security.AccessControl;
import com.eventpulse.service.dto.ParticipantRow;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Loads an event roster and persists Present / Absent decisions. */
public class AttendanceService {

    private final AttendanceRepository attendance;
    private final RegistrationRepository registrations;
    private final StudentRepository students;
    private final EventRepository events;

    public AttendanceService(AttendanceRepository attendance, RegistrationRepository registrations,
                             StudentRepository students, EventRepository events) {
        this.attendance = attendance;
        this.registrations = registrations;
        this.students = students;
        this.events = events;
    }

    /** All confirmed participants for an event with their current attendance state. */
    public List<ParticipantRow> roster(String eventId) throws InvalidEventException {
        AccessControl.requireAdmin();
        Event event = events.findById(eventId)
                .orElseThrow(() -> new InvalidEventException("The selected event no longer exists."));

        Map<String, Student> studentById = students.findAll().stream()
                .collect(Collectors.toMap(Student::getId, Function.identity(), (a, b) -> a));
        Map<String, Attendance> attendanceByRegistration = attendance.findAll().stream()
                .collect(Collectors.toMap(Attendance::getRegistrationId, Function.identity(), (a, b) -> a));

        List<ParticipantRow> rows = new ArrayList<>();
        for (Registration registration : registrations.findByEventId(eventId)) {
            if (!registration.isConfirmed()) {
                continue;
            }
            Student student = studentById.get(registration.getStudentId());
            if (student == null) {
                continue;
            }
            rows.add(ParticipantRow.of(registration, student, event,
                    attendanceByRegistration.get(registration.getRegistrationId())));
        }
        rows.sort(Comparator.comparing(ParticipantRow::usn));
        return rows;
    }

    public void mark(String registrationId, AttendanceStatus status)
            throws ValidationException, InvalidEventException {
        AccessControl.requireAdmin();
        if (status == null || !status.isMarked()) {
            throw new ValidationException("Choose Present or Absent before saving attendance.");
        }

        Registration registration = registrations.findById(registrationId)
                .orElseThrow(() -> new InvalidEventException("The selected registration no longer exists."));
        if (!registration.isConfirmed()) {
            throw new InvalidEventException("Attendance can only be recorded for confirmed participants.");
        }

        Optional<Attendance> existing = attendance.findByRegistrationId(registrationId);
        if (existing.isPresent()) {
            Attendance record = existing.get();
            record.setStatus(status);
            record.setMarkedDate(LocalDate.now());
            attendance.save(record);
        } else {
            attendance.save(new Attendance(attendance.nextId(), registrationId, status, LocalDate.now()));
        }
    }

    /** Marks every confirmed participant present and returns how many changed. */
    public int markAllPresent(String eventId) throws ValidationException, InvalidEventException {
        AccessControl.requireAdmin();
        int changed = 0;
        for (ParticipantRow row : roster(eventId)) {
            if (row.attendanceStatus() != AttendanceStatus.PRESENT) {
                mark(row.registrationId(), AttendanceStatus.PRESENT);
                changed++;
            }
        }
        return changed;
    }

    public int presentCount(String eventId) throws InvalidEventException {
        return (int) roster(eventId).stream()
                .filter(r -> r.attendanceStatus() == AttendanceStatus.PRESENT)
                .count();
    }

    public int absentCount(String eventId) throws InvalidEventException {
        return (int) roster(eventId).stream()
                .filter(r -> r.attendanceStatus() == AttendanceStatus.ABSENT)
                .count();
    }

    /** The signed-in student's own attendance history across all registered events. */
    public List<ParticipantRow> forStudent(String studentId) {
        AccessControl.requireSelf(studentId);
        Map<String, Student> studentById = students.findAll().stream()
                .collect(Collectors.toMap(Student::getId, Function.identity(), (a, b) -> a));
        Map<String, Event> eventById = events.findAll().stream()
                .collect(Collectors.toMap(Event::getEventId, Function.identity(), (a, b) -> a));
        Map<String, Attendance> attendanceByRegistration = attendance.findAll().stream()
                .collect(Collectors.toMap(Attendance::getRegistrationId, Function.identity(), (a, b) -> a));

        List<ParticipantRow> rows = new ArrayList<>();
        for (Registration registration : registrations.findByStudentId(studentId)) {
            if (!registration.isConfirmed()) {
                continue;
            }
            Student student = studentById.get(registration.getStudentId());
            Event event = eventById.get(registration.getEventId());
            if (student == null || event == null) {
                continue;
            }
            rows.add(ParticipantRow.of(registration, student, event,
                    attendanceByRegistration.get(registration.getRegistrationId())));
        }
        rows.sort(Comparator.comparing((ParticipantRow r) -> r.registrationDate()).reversed()
                .thenComparing(ParticipantRow::eventName, String.CASE_INSENSITIVE_ORDER));
        return rows;
    }
}
