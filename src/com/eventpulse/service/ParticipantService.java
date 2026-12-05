package com.eventpulse.service;

import com.eventpulse.model.Attendance;
import com.eventpulse.model.Event;
import com.eventpulse.model.Registration;
import com.eventpulse.model.Student;
import com.eventpulse.repository.AttendanceRepository;
import com.eventpulse.repository.EventRepository;
import com.eventpulse.repository.RegistrationRepository;
import com.eventpulse.repository.StudentRepository;
import com.eventpulse.security.AccessControl;
import com.eventpulse.service.dto.ParticipantRow;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Participant lookup, filtering and the syllabus recursive-search demo. */
public class ParticipantService {

    public enum SearchField {
        ANY("All fields"),
        NAME("Name"),
        USN("USN");

        private final String label;

        SearchField(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final Comparator<ParticipantRow> BY_DATE_DESC =
            Comparator.comparing(ParticipantRow::registrationDate).reversed()
                    .thenComparing(ParticipantRow::studentName, String.CASE_INSENSITIVE_ORDER);

    private final RegistrationRepository registrations;
    private final StudentRepository students;
    private final EventRepository events;
    private final AttendanceRepository attendance;

    public ParticipantService(RegistrationRepository registrations, StudentRepository students,
                              EventRepository events, AttendanceRepository attendance) {
        this.registrations = registrations;
        this.students = students;
        this.events = events;
        this.attendance = attendance;
    }

    public List<ParticipantRow> all() {
        AccessControl.requireAdmin();
        List<ParticipantRow> rows = buildRows(registrations.findAll());
        rows.sort(BY_DATE_DESC);
        return rows;
    }

    public List<ParticipantRow> forEvent(String eventId) {
        AccessControl.requireAdmin();
        List<ParticipantRow> rows = buildRows(registrations.findByEventId(eventId));
        rows.sort(Comparator.comparing(ParticipantRow::usn));
        return rows;
    }

    /** The signed-in student's own participation history only. */
    public List<ParticipantRow> forStudent(String studentId) {
        AccessControl.requireSelf(studentId);
        List<ParticipantRow> rows = buildRows(registrations.findByStudentId(studentId));
        rows.sort(Comparator.comparing(ParticipantRow::registrationDate).reversed()
                .thenComparing(ParticipantRow::eventName, String.CASE_INSENSITIVE_ORDER));
        return rows;
    }

    /** Overload retained for the method-overloading demonstration. */
    public List<ParticipantRow> search(String query) {
        return search(query, SearchField.ANY);
    }

    public List<ParticipantRow> search(String query, SearchField field) {
        AccessControl.requireAdmin();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            return all();
        }
        SearchField effective = field == null ? SearchField.ANY : field;
        return all().stream().filter(row -> switch (effective) {
            case NAME -> contains(row.studentName(), q);
            case USN -> contains(row.usn(), q);
            case ANY -> contains(row.studentName(), q)
                    || contains(row.usn(), q)
                    || contains(row.eventName(), q);
        }).toList();
    }

    private List<ParticipantRow> buildRows(List<Registration> regs) {
        Map<String, Student> studentById = students.findAll().stream()
                .collect(Collectors.toMap(Student::getId, Function.identity(), (a, b) -> a));
        Map<String, Event> eventById = events.findAll().stream()
                .collect(Collectors.toMap(Event::getEventId, Function.identity(), (a, b) -> a));
        Map<String, Attendance> attendanceByRegistration = attendance.findAll().stream()
                .collect(Collectors.toMap(Attendance::getRegistrationId, Function.identity(), (a, b) -> a));

        List<ParticipantRow> rows = new ArrayList<>();
        for (Registration registration : regs) {
            Student student = studentById.get(registration.getStudentId());
            Event event = eventById.get(registration.getEventId());
            if (student == null || event == null) {
                continue;
            }
            rows.add(ParticipantRow.of(registration, student, event,
                    attendanceByRegistration.get(registration.getRegistrationId())));
        }
        return rows;
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    /**
     * Recursive binary search over USNs already sorted ascending. Returns the
     * index of the target or -1. Included as the recursion syllabus demonstration.
     */
    public static int recursiveFindUsn(String[] sortedUsns, String target) {
        if (sortedUsns == null || target == null) {
            return -1;
        }
        return recursiveFindUsn(sortedUsns, target, 0, sortedUsns.length - 1);
    }

    private static int recursiveFindUsn(String[] usns, String target, int low, int high) {
        if (low > high) {
            return -1;
        }
        int mid = (low + high) >>> 1;
        int comparison = usns[mid].compareToIgnoreCase(target);
        if (comparison == 0) {
            return mid;
        }
        if (comparison < 0) {
            return recursiveFindUsn(usns, target, mid + 1, high);
        }
        return recursiveFindUsn(usns, target, low, mid - 1);
    }
}
