package com.eventpulse.repository.file;

import com.eventpulse.model.Registration;
import com.eventpulse.model.RegistrationStatus;
import com.eventpulse.repository.RegistrationRepository;
import com.eventpulse.util.DateUtil;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class CsvRegistrationRepository extends AbstractCsvRepository<Registration>
        implements RegistrationRepository {

    public CsvRegistrationRepository(Path dataDir) {
        super(dataDir, "registrations.csv", "REG",
                "registration_id", "student_id", "event_id", "registration_date", "status");
    }

    @Override
    public Optional<Registration> findById(String registrationId) {
        return findAll().stream()
                .filter(r -> r.getRegistrationId().equals(registrationId))
                .findFirst();
    }

    @Override
    public Optional<Registration> findByStudentAndEvent(String studentId, String eventId) {
        return findAll().stream()
                .filter(r -> r.getStudentId().equals(studentId) && r.getEventId().equals(eventId))
                .findFirst();
    }

    @Override
    public List<Registration> findByEventId(String eventId) {
        return findAll().stream().filter(r -> r.getEventId().equals(eventId)).toList();
    }

    @Override
    public List<Registration> findByStudentId(String studentId) {
        return findAll().stream().filter(r -> r.getStudentId().equals(studentId)).toList();
    }

    @Override
    protected Registration fromRow(String[] row) {
        return new Registration(
                cell(row, 0),
                cell(row, 1),
                cell(row, 2),
                DateUtil.parseIso(cell(row, 3)),
                RegistrationStatus.parse(cell(row, 4)));
    }

    @Override
    protected String[] toRow(Registration r) {
        return new String[]{
                r.getRegistrationId(),
                r.getStudentId(),
                r.getEventId(),
                DateUtil.toIso(r.getRegistrationDate()),
                r.getStatus().name()
        };
    }

    @Override
    protected String idOf(Registration item) {
        return item.getRegistrationId();
    }
}
