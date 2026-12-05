package com.eventpulse.service;

import com.eventpulse.exception.StorageException;
import com.eventpulse.model.Event;
import com.eventpulse.service.dto.EventSummary;
import com.eventpulse.service.dto.ParticipantRow;
import com.eventpulse.util.CsvUtil;
import com.eventpulse.util.DateUtil;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Writes participant data to CSV files that open directly in Excel. */
public final class ReportExporter {

    private ReportExporter() {
    }

    /** Exports the given participant rows to a CSV file. */
    public static void exportParticipants(Path file, List<ParticipantRow> rows) {
        List<String[]> csv = new ArrayList<>();
        csv.add(new String[]{"Registration ID", "Student Name", "USN", "Department", "Semester",
                "Email", "Event", "Registered On", "Registration Status", "Attendance", "Marked On"});
        for (ParticipantRow row : rows) {
            csv.add(new String[]{
                    row.registrationId(),
                    row.studentName(),
                    row.usn(),
                    row.department(),
                    String.valueOf(row.semester()),
                    row.email(),
                    row.eventName(),
                    DateUtil.display(row.registrationDate()),
                    row.registrationStatus().label(),
                    row.attendanceStatus().label(),
                    row.markedDate() == null ? "-" : DateUtil.display(row.markedDate())
            });
        }
        write(file, csv);
    }

    /** Exports the per-event summary table used on the reports screen. */
    public static void exportSummaries(Path file, List<EventSummary> summaries) {
        List<String[]> csv = new ArrayList<>();
        csv.add(new String[]{"Event ID", "Event", "Category", "Date", "Venue", "Status",
                "Capacity", "Registered", "Available", "Present", "Absent", "Unmarked", "Attendance %"});
        for (EventSummary summary : summaries) {
            Event event = summary.event();
            csv.add(new String[]{
                    event.getEventId(),
                    event.getEventName(),
                    event.getCategory(),
                    DateUtil.display(event.getEventDate()),
                    event.getVenue(),
                    event.getStatus().label(),
                    String.valueOf(summary.capacity()),
                    String.valueOf(summary.registered()),
                    String.valueOf(summary.available()),
                    String.valueOf(summary.present()),
                    String.valueOf(summary.absent()),
                    String.valueOf(summary.unmarked()),
                    String.format(java.util.Locale.ROOT, "%.0f", summary.attendanceRate())
            });
        }
        write(file, csv);
    }

    private static void write(Path file, List<String[]> rows) {
        try {
            CsvUtil.write(file, rows);
        } catch (RuntimeException e) {
            throw new StorageException("Could not write the report to " + file.getFileName() + ".", e);
        }
    }
}
