package com.eventpulse.service;

import com.eventpulse.model.Attendance;
import com.eventpulse.model.AttendanceStatus;
import com.eventpulse.model.Event;
import com.eventpulse.model.EventStatus;
import com.eventpulse.model.Registration;
import com.eventpulse.model.Student;
import com.eventpulse.repository.AttendanceRepository;
import com.eventpulse.repository.EventRepository;
import com.eventpulse.repository.RegistrationRepository;
import com.eventpulse.repository.StudentRepository;
import com.eventpulse.security.AccessControl;
import com.eventpulse.service.dto.DashboardStats;
import com.eventpulse.service.dto.EventSummary;
import com.eventpulse.service.dto.ParticipantRow;
import com.eventpulse.service.dto.StudentOverview;
import com.eventpulse.service.dto.TimelineEntry;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Dashboard totals and event-wise report data. */
public class ReportService {

    private final EventRepository events;
    private final RegistrationRepository registrations;
    private final StudentRepository students;
    private final AttendanceRepository attendance;

    public ReportService(EventRepository events, RegistrationRepository registrations,
                         StudentRepository students, AttendanceRepository attendance) {
        this.events = events;
        this.registrations = registrations;
        this.students = students;
        this.attendance = attendance;
    }

    public DashboardStats dashboard() {
        AccessControl.requireAdmin();
        List<EventSummary> all = summaries(events.findAll());
        int totalEvents = all.size();
        int confirmed = 0;
        int totalCapacity = 0;
        int available = 0;
        int present = 0;
        int absent = 0;

        for (EventSummary summary : all) {
            if (summary.event().getStatus() == EventStatus.CANCELLED) {
                continue;
            }
            confirmed += summary.registered();
            totalCapacity += summary.capacity();
            available += summary.available();
            present += summary.present();
            absent += summary.absent();
        }
        int unmarked = Math.max(0, confirmed - present - absent);
        return new DashboardStats(totalEvents, confirmed, totalCapacity, available, present, absent, unmarked);
    }

    public List<EventSummary> eventSummaries() {
        AccessControl.requireAdmin();
        return summaries(events.findAll());
    }

    public List<EventSummary> upcomingSummaries(int limit) {
        AccessControl.requireAdmin();
        LocalDate today = LocalDate.now();
        List<Event> upcoming = events.findAll().stream()
                .filter(e -> e.getStatus() == EventStatus.UPCOMING && !e.getEventDate().isBefore(today))
                .sorted(Comparator.comparing(Event::getEventDate).thenComparing(Event::getEventName))
                .limit(Math.max(0, limit))
                .toList();
        return summaries(upcoming);
    }

    /** Confirmed participants, for a single event or for every event when eventId is null. */
    public List<ParticipantRow> participants(String eventId) {
        AccessControl.requireAdmin();
        List<Registration> regs = (eventId == null || eventId.isBlank())
                ? registrations.findAll()
                : registrations.findByEventId(eventId);

        Map<String, Student> studentById = students.findAll().stream()
                .collect(Collectors.toMap(Student::getId, Function.identity(), (a, b) -> a));
        Map<String, Event> eventById = events.findAll().stream()
                .collect(Collectors.toMap(Event::getEventId, Function.identity(), (a, b) -> a));
        Map<String, Attendance> attendanceByRegistration = attendance.findAll().stream()
                .collect(Collectors.toMap(Attendance::getRegistrationId, Function.identity(), (a, b) -> a));

        List<ParticipantRow> rows = new ArrayList<>();
        for (Registration registration : regs) {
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
        rows.sort(Comparator.comparing(ParticipantRow::eventName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ParticipantRow::usn));
        return rows;
    }

    /** Personal totals for the signed-in student's own dashboard. */
    public StudentOverview studentOverview(String studentId) {
        AccessControl.requireSelf(studentId);
        Map<String, Event> eventById = events.findAll().stream()
                .collect(Collectors.toMap(Event::getEventId, Function.identity(), (a, b) -> a));
        Map<String, Attendance> attendanceByRegistration = attendance.findAll().stream()
                .collect(Collectors.toMap(Attendance::getRegistrationId, Function.identity(), (a, b) -> a));

        int confirmed = 0;
        int upcoming = 0;
        int present = 0;
        int absent = 0;
        LocalDate today = LocalDate.now();
        for (Registration registration : registrations.findByStudentId(studentId)) {
            if (!registration.isConfirmed()) {
                continue;
            }
            confirmed++;
            Event event = eventById.get(registration.getEventId());
            if (event != null && event.getStatus() == EventStatus.UPCOMING
                    && !event.getEventDate().isBefore(today)) {
                upcoming++;
            }
            Attendance record = attendanceByRegistration.get(registration.getRegistrationId());
            if (record != null) {
                if (record.getStatus() == AttendanceStatus.PRESENT) {
                    present++;
                } else if (record.getStatus() == AttendanceStatus.ABSENT) {
                    absent++;
                }
            }
        }
        int unmarked = Math.max(0, confirmed - present - absent);
        return new StudentOverview(confirmed, upcoming, present, absent, unmarked);
    }

    /** Most recent confirmed registrations, newest first. */
    public List<ParticipantRow> recentRegistrations(int limit) {
        AccessControl.requireAdmin();
        return participants(null).stream()
                .filter(ParticipantRow::isConfirmed)
                .sorted(Comparator.comparing(ParticipantRow::registrationDate).reversed()
                        .thenComparing(ParticipantRow::studentName, String.CASE_INSENSITIVE_ORDER))
                .limit(Math.max(0, limit))
                .toList();
    }

    /**
     * Confirmed registrations per day for the last {@code days} days, oldest
     * first. Used by the animated activity chart.
     */
    public int[] registrationActivity(int days) {
        AccessControl.requireAdmin();
        int span = Math.max(1, days);
        int[] counts = new int[span];
        LocalDate start = LocalDate.now().minusDays(span - 1L);
        for (Registration registration : registrations.findAll()) {
            if (!registration.isConfirmed() || registration.getRegistrationDate() == null) {
                continue;
            }
            LocalDate date = registration.getRegistrationDate();
            if (date.isBefore(start)) {
                continue;
            }
            long offset = java.time.temporal.ChronoUnit.DAYS.between(start, date);
            if (offset >= 0 && offset < span) {
                counts[(int) offset]++;
            }
        }
        return counts;
    }

    /** Mixed registration/attendance events for the dashboard activity timeline. */
    public List<TimelineEntry> recentActivity(int limit) {
        AccessControl.requireAdmin();
        Map<String, Student> studentById = students.findAll().stream()
                .collect(Collectors.toMap(Student::getId, Function.identity(), (a, b) -> a));
        Map<String, Event> eventById = events.findAll().stream()
                .collect(Collectors.toMap(Event::getEventId, Function.identity(), (a, b) -> a));
        Map<String, Registration> registrationById = registrations.findAll().stream()
                .collect(Collectors.toMap(Registration::getRegistrationId, Function.identity(), (a, b) -> a));

        List<TimelineEntry> entries = new ArrayList<>();
        for (Registration registration : registrations.findAll()) {
            if (!registration.isConfirmed()) {
                continue;
            }
            Student student = studentById.get(registration.getStudentId());
            Event event = eventById.get(registration.getEventId());
            if (student == null || event == null) {
                continue;
            }
            entries.add(new TimelineEntry("New registration",
                    student.getName() + " registered for " + event.getEventName(),
                    registration.getRegistrationDate(), "violet"));
        }
        for (Attendance attendance : attendance.findAll()) {
            Registration registration = registrationById.get(attendance.getRegistrationId());
            if (registration == null) {
                continue;
            }
            Student student = studentById.get(registration.getStudentId());
            Event event = eventById.get(registration.getEventId());
            if (student == null || event == null) {
                continue;
            }
            String tone = attendance.getStatus() == AttendanceStatus.PRESENT ? "green" : "red";
            entries.add(new TimelineEntry("Attendance " + attendance.getStatus().label().toLowerCase(),
                    student.getName() + "  |  " + event.getEventName(),
                    attendance.getMarkedDate(), tone));
        }
        entries.sort(Comparator.comparing(TimelineEntry::date,
                        Comparator.nullsLast(Comparator.naturalOrder())).reversed());
        return entries.stream().limit(Math.max(0, limit)).toList();
    }

    private List<EventSummary> summaries(List<Event> eventList) {
        Map<String, Attendance> attendanceByRegistration = attendance.findAll().stream()
                .collect(Collectors.toMap(Attendance::getRegistrationId, Function.identity(), (a, b) -> a));
        Map<String, List<Registration>> registrationsByEvent = registrations.findAll().stream()
                .collect(Collectors.groupingBy(Registration::getEventId));

        List<Event> ordered = new ArrayList<>(eventList);
        ordered.sort(Comparator.comparingInt((Event e) -> statusRank(e.getStatus()))
                .thenComparing(Event::getEventDate)
                .thenComparing(Event::getEventName, String.CASE_INSENSITIVE_ORDER));

        List<EventSummary> summaries = new ArrayList<>();
        for (Event event : ordered) {
            int registered = 0;
            int present = 0;
            int absent = 0;
            for (Registration registration : registrationsByEvent.getOrDefault(event.getEventId(), List.of())) {
                if (!registration.isConfirmed()) {
                    continue;
                }
                registered++;
                Attendance record = attendanceByRegistration.get(registration.getRegistrationId());
                if (record != null) {
                    if (record.getStatus() == AttendanceStatus.PRESENT) {
                        present++;
                    } else if (record.getStatus() == AttendanceStatus.ABSENT) {
                        absent++;
                    }
                }
            }
            int unmarked = Math.max(0, registered - present - absent);
            summaries.add(new EventSummary(event, registered, present, absent, unmarked));
        }
        return summaries;
    }

    private static int statusRank(EventStatus status) {
        return switch (status) {
            case UPCOMING -> 0;
            case COMPLETED -> 1;
            case CANCELLED -> 2;
        };
    }
}
