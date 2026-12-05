package com.eventpulse.repository.mysql;

import com.eventpulse.exception.StorageException;
import com.eventpulse.model.Event;
import com.eventpulse.model.EventStatus;
import com.eventpulse.repository.EventRepository;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

/** MySQL implementation of {@link EventRepository}. */
public class MySqlEventRepository extends AbstractJdbcRepository<Event> implements EventRepository {

    public MySqlEventRepository(MySqlConnectionFactory connections) {
        super(connections, "events", "EVT",
                "event_id", "event_name", "category", "event_date", "venue",
                "description", "capacity", "status");
    }

    @Override
    public boolean existsByNameAndDate(String eventName, LocalDate date) {
        String sql = "SELECT 1 FROM events WHERE LOWER(event_name) = LOWER(?) AND event_date = ? LIMIT 1";
        try (Connection connection = connections().open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, eventName);
            statement.setDate(2, Date.valueOf(date));
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        } catch (SQLException e) {
            throw new StorageException("Could not check for a duplicate event: " + e.getMessage(), e);
        }
    }

    @Override
    protected Event map(ResultSet row) throws SQLException {
        return new Event(
                row.getString("event_id"),
                row.getString("event_name"),
                row.getString("category"),
                date(row, "event_date"),
                row.getString("venue"),
                row.getString("description"),
                row.getInt("capacity"),
                EventStatus.parse(row.getString("status")));
    }

    @Override
    protected Object[] values(Event event) {
        return new Object[]{
                event.getEventId(),
                event.getEventName(),
                event.getCategory(),
                event.getEventDate(),
                event.getVenue(),
                event.getDescription(),
                event.getCapacity(),
                event.getStatus().name()
        };
    }
}
