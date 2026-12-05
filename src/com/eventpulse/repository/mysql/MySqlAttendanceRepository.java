package com.eventpulse.repository.mysql;

import com.eventpulse.exception.StorageException;
import com.eventpulse.model.Attendance;
import com.eventpulse.model.AttendanceStatus;
import com.eventpulse.repository.AttendanceRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** MySQL implementation of {@link AttendanceRepository}. */
public class MySqlAttendanceRepository extends AbstractJdbcRepository<Attendance>
        implements AttendanceRepository {

    public MySqlAttendanceRepository(MySqlConnectionFactory connections) {
        super(connections, "attendance", "ATT",
                "attendance_id", "registration_id", "status", "marked_date");
    }

    @Override
    public Optional<Attendance> findByRegistrationId(String registrationId) {
        String sql = "SELECT attendance_id, registration_id, status, marked_date "
                + "FROM attendance WHERE registration_id = ? LIMIT 1";
        try (Connection connection = connections().open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, registrationId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new StorageException("Could not find attendance: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteByRegistrationId(String registrationId) {
        String sql = "DELETE FROM attendance WHERE registration_id = ?";
        try (Connection connection = connections().open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, registrationId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new StorageException("Could not delete attendance: " + e.getMessage(), e);
        }
    }

    @Override
    protected Attendance map(ResultSet row) throws SQLException {
        return new Attendance(
                row.getString("attendance_id"),
                row.getString("registration_id"),
                AttendanceStatus.parse(row.getString("status")),
                date(row, "marked_date"));
    }

    @Override
    protected Object[] values(Attendance attendance) {
        return new Object[]{
                attendance.getAttendanceId(),
                attendance.getRegistrationId(),
                attendance.getStatus().name(),
                attendance.getMarkedDate()
        };
    }
}
