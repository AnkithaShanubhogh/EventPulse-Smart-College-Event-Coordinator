package com.eventpulse.repository.file;

import com.eventpulse.model.Event;
import com.eventpulse.model.EventStatus;
import com.eventpulse.repository.EventRepository;
import com.eventpulse.util.DateUtil;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CsvEventRepository extends AbstractCsvRepository<Event> implements EventRepository {

    public CsvEventRepository(Path dataDir) {
        super(dataDir, "events.csv", Event.ID_PREFIX,
                "event_id", "event_name", "category", "event_date", "venue",
                "capacity", "description", "status");
    }

    @Override
    public Optional<Event> findById(String eventId) {
        return findAll().stream().filter(e -> e.getEventId().equals(eventId)).findFirst();
    }

    @Override
    public boolean existsByNameAndDate(String eventName, LocalDate date) {
        return findAll().stream().anyMatch(e -> e.getEventName().equalsIgnoreCase(eventName)
                && e.getEventDate().equals(date));
    }

    @Override
    public void deleteById(String eventId) {
        List<Event> all = new ArrayList<>(findAll());
        all.removeIf(e -> e.getEventId().equals(eventId));
        writeAll(all);
    }

    @Override
    protected Event fromRow(String[] row) {
        return new Event(
                cell(row, 0),
                cell(row, 1),
                cell(row, 2),
                DateUtil.parseIso(cell(row, 3)),
                cell(row, 4),
                cell(row, 5),
                intCell(row, 6),
                EventStatus.parse(cell(row, 7)));
    }

    @Override
    protected String[] toRow(Event e) {
        return new String[]{
                e.getEventId(),
                e.getEventName(),
                e.getCategory(),
                DateUtil.toIso(e.getEventDate()),
                e.getVenue(),
                e.getDescription(),
                String.valueOf(e.getCapacity()),
                e.getStatus().name()
        };
    }

    @Override
    protected String idOf(Event item) {
        return item.getEventId();
    }
}
