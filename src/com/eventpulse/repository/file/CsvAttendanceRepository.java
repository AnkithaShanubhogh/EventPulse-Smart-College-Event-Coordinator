package com.eventpulse.repository.file;

import com.eventpulse.model.Attendance;
import com.eventpulse.model.AttendanceStatus;
import com.eventpulse.repository.AttendanceRepository;
import com.eventpulse.util.DateUtil;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CsvAttendanceRepository extends AbstractCsvRepository<Attendance>
        implements AttendanceRepository {

    public CsvAttendanceRepository(Path dataDir) {
        super(dataDir, "attendance.csv", "ATT",
                "attendance_id", "registration_id", "status", "marked_date");
    }

    @Override
    public Optional<Attendance> findByRegistrationId(String registrationId) {
        return findAll().stream()
                .filter(a -> a.getRegistrationId().equals(registrationId))
                .findFirst();
    }

    @Override
    public void deleteByRegistrationId(String registrationId) {
        List<Attendance> all = new ArrayList<>(findAll());
        all.removeIf(a -> a.getRegistrationId().equals(registrationId));
        writeAll(all);
    }

    @Override
    protected Attendance fromRow(String[] row) {
        return new Attendance(
                cell(row, 0),
                cell(row, 1),
                AttendanceStatus.parse(cell(row, 2)),
                DateUtil.parseIso(cell(row, 3)));
    }

    @Override
    protected String[] toRow(Attendance a) {
        return new String[]{
                a.getAttendanceId(),
                a.getRegistrationId(),
                a.getStatus().name(),
                DateUtil.toIso(a.getMarkedDate())
        };
    }

    @Override
    protected String idOf(Attendance item) {
        return item.getAttendanceId();
    }
}
