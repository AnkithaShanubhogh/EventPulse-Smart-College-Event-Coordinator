package com.eventpulse.service;

import com.eventpulse.exception.DuplicateRegistrationException;
import com.eventpulse.exception.EventFullException;
import com.eventpulse.exception.InvalidEventException;
import com.eventpulse.exception.ValidationException;
import com.eventpulse.model.Event;
import com.eventpulse.model.EventStatus;
import com.eventpulse.model.Registration;
import com.eventpulse.model.RegistrationStatus;
import com.eventpulse.model.Student;
import com.eventpulse.repository.AttendanceRepository;
import com.eventpulse.repository.EventRepository;
import com.eventpulse.repository.RegistrationRepository;
import com.eventpulse.repository.StudentRepository;
import com.eventpulse.security.AccessControl;
import com.eventpulse.service.dto.StudentInput;
import com.eventpulse.util.Validation;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Applies registration rules: validation, duplicates, capacity and dates. */
public class RegistrationService {

    private final RegistrationRepository registrations;
    private final StudentRepository students;
    private final EventRepository events;
    private final AttendanceRepository attendance;

    public RegistrationService(RegistrationRepository registrations, StudentRepository students,
                               EventRepository events, AttendanceRepository attendance) {
        this.registrations = registrations;
        this.students = students;
        this.events = events;
        this.attendance = attendance;
    }

    public Registration register(StudentInput input, String eventId)
            throws ValidationException, InvalidEventException,
            DuplicateRegistrationException, EventFullException {

        AccessControl.requireAdmin();
        String usn = Validation.requireUsn(input.usn());
        String name = Validation.requireText(input.name(), "Student name", 2, 80);
        String department = Validation.requireText(input.department(), "Department", 1, 40);
        int semester = Validation.requireSemester(input.semester());
        String email = Validation.requireEmail(input.email());

        Event event = requireOpenEvent(eventId);

        Student student = students.findByUsn(usn).orElse(null);
        if (student == null) {
            student = new Student(students.nextId(), usn, name, department, semester, email);
        } else {
            student.setName(name);
            student.setDepartment(department);
            student.setSemester(semester);
            student.setEmail(email);
        }
        // Reserve first: if the event is full or the student is already registered,
        // the student row must stay untouched (no half-completed operation).
        Registration registration = reserve(student, event);
        students.save(student);
        return registration;
    }

    /**
     * Student self-service registration. The signed-in student can only reserve
     * a seat for their own account, and the same duplicate/capacity rules apply.
     */
    public Registration registerForStudent(String studentId, String eventId)
            throws ValidationException, InvalidEventException,
            DuplicateRegistrationException, EventFullException {
        AccessControl.requireSelf(studentId);
        Student student = students.findById(studentId).orElseThrow(() ->
                new InvalidEventException("The signed-in student record no longer exists."));
        Event event = requireOpenEvent(eventId);
        return reserve(student, event);
    }

    public Registration cancelRegistration(String registrationId) throws InvalidEventException {
        AccessControl.requireAdmin();
        return cancel(registrationId);
    }

    /** Student cancellation, restricted to the signed-in student's own row. */
    public Registration cancelForStudent(String studentId, String registrationId) throws InvalidEventException {
        AccessControl.requireSelf(studentId);
        Registration registration = registrations.findById(registrationId)
                .orElseThrow(() -> new InvalidEventException("The selected registration no longer exists."));
        if (!registration.getStudentId().equals(studentId)) {
            throw new InvalidEventException("You can only cancel your own registration.");
        }
        return cancel(registrationId);
    }

    public List<Registration> registrationsForEvent(String eventId) {
        AccessControl.requireAdmin();
        return registrations.findByEventId(eventId);
    }

    /** The signed-in student's own registration rows. */
    public List<Registration> registrationsForStudent(String studentId) {
        AccessControl.requireSelf(studentId);
        return registrations.findByStudentId(studentId);
    }

    public int confirmedCount(String eventId) {
        return (int) registrations.findByEventId(eventId).stream()
                .filter(Registration::isConfirmed)
                .count();
    }

    public int availableSeats(String eventId) {
        return events.findById(eventId)
                .map(e -> Math.max(0, e.getCapacity() - confirmedCount(eventId)))
                .orElse(0);
    }

    /** Whether the signed-in student already holds a confirmed seat. */
    public boolean isRegistered(String studentId, String eventId) {
        AccessControl.requireSelf(studentId);
        Student student = students.findById(studentId).orElse(null);
        if (student == null) {
            return false;
        }
        return registrations.findByStudentAndEvent(studentId, eventId)
                .map(Registration::isConfirmed)
                .orElse(false);
    }

    private Registration reserve(Student student, Event event)
            throws DuplicateRegistrationException, EventFullException {
        Optional<Registration> existing = registrations.findByStudentAndEvent(student.getId(),
                event.getEventId());
        if (existing.isPresent()) {
            Registration registration = existing.get();
            if (registration.isConfirmed()) {
                throw new DuplicateRegistrationException(student.getName() + " (" + student.getUsn()
                        + ") is already registered for " + event.getEventName() + ".");
            }
            ensureCapacity(event);
            registration.setStatus(RegistrationStatus.CONFIRMED);
            registration.setRegistrationDate(LocalDate.now());
            registrations.save(registration);
            return registration;
        }

        ensureCapacity(event);
        Registration registration = new Registration(registrations.nextId(), student.getId(),
                event.getEventId(), LocalDate.now(), RegistrationStatus.CONFIRMED);
        registrations.save(registration);
        return registration;
    }

    private Registration cancel(String registrationId) throws InvalidEventException {
        Registration registration = registrations.findById(registrationId)
                .orElseThrow(() -> new InvalidEventException("The selected registration no longer exists."));
        if (!registration.isConfirmed()) {
            throw new InvalidEventException("This registration is already cancelled.");
        }
        registration.setStatus(RegistrationStatus.CANCELLED);
        registrations.save(registration);
        attendance.deleteByRegistrationId(registrationId);
        return registration;
    }

    private Event requireOpenEvent(String eventId) throws InvalidEventException {
        Event event = events.findById(eventId)
                .orElseThrow(() -> new InvalidEventException("Please choose an event to register for."));

        if (event.getStatus() == EventStatus.CANCELLED) {
            throw new InvalidEventException("This event has been cancelled and is not accepting registrations.");
        }
        if (event.getStatus() == EventStatus.COMPLETED || event.getEventDate().isBefore(LocalDate.now())) {
            throw new InvalidEventException("Registration for this event is closed.");
        }
        return event;
    }

    private void ensureCapacity(Event event) throws EventFullException {
        if (confirmedCount(event.getEventId()) >= event.getCapacity()) {
            throw new EventFullException("\"" + event.getEventName() + "\" is full. All "
                    + event.getCapacity() + " seats are taken.");
        }
    }
}
