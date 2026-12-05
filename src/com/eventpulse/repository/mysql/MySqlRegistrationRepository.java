package com.eventpulse.repository.mysql;

import com.eventpulse.exception.StorageException;
import com.eventpulse.model.Registration;
import com.eventpulse.model.RegistrationStatus;
import com.eventpulse.repository.RegistrationRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** MySQL implementation of {@link RegistrationRepository}. */
public class MySqlRegistrationRepository extends AbstractJdbcRepository<Registration>
        implements RegistrationRepository {

    private static final String COLUMNS =
            "registration_id, student_id, event_id, registration_date, status";

    public MySqlRegistrationRepository(MySqlConnectionFactory connections) {
        super(connections, "registrations", "REG",
                "registration_id", "student_id", "event_id", "registration_date", "status");
    }

    @Override
    public Optional<Registration> findByStudentAndEvent(String studentId, String eventId) {
        String sql = "SELECT " + COLUMNS + " FROM registrations "
                + "WHERE student_id = ? AND event_id = ? LIMIT 1";
        try (Connection connection = connections().open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, studentId);
            statement.setString(2, eventId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new StorageException("Could not find a registration: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Registration> findByEventId(String eventId) {
        return findBy("event_id", eventId);
    }

    @Override
    public List<Registration> findByStudentId(String studentId) {
        return findBy("student_id", studentId);
    }

    private List<Registration> findBy(String column, String value) {
        String sql = "SELECT " + COLUMNS + " FROM registrations WHERE " + column
                + " = ? ORDER BY registration_id";
        List<Registration> items = new ArrayList<>();
        try (Connection connection = connections().open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, value);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    items.add(map(rows));
                }
            }
        } catch (SQLException e) {
            throw new StorageException("Could not read registrations: " + e.getMessage(), e);
        }
        return items;
    }

    @Override
    protected Registration map(ResultSet row) throws SQLException {
        return new Registration(
                row.getString("registration_id"),
                row.getString("student_id"),
                row.getString("event_id"),
                date(row, "registration_date"),
                RegistrationStatus.parse(row.getString("status")));
    }

    @Override
    protected Object[] values(Registration registration) {
        return new Object[]{
                registration.getRegistrationId(),
                registration.getStudentId(),
                registration.getEventId(),
                registration.getRegistrationDate(),
                registration.getStatus().name()
        };
    }
}
