package com.eventpulse.service;

import com.eventpulse.exception.InvalidEventException;
import com.eventpulse.exception.ValidationException;
import com.eventpulse.model.Event;
import com.eventpulse.model.EventStatus;
import com.eventpulse.model.Registration;
import com.eventpulse.repository.EventRepository;
import com.eventpulse.repository.RegistrationRepository;
import com.eventpulse.security.AccessControl;
import com.eventpulse.service.dto.EventInput;
import com.eventpulse.util.DateUtil;
import com.eventpulse.util.Validation;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Creates and maintains events, including capacity and status rules. */
public class EventService implements EventOperations {

    private static final Comparator<Event> EVENT_ORDER =
            Comparator.comparingInt((Event e) -> statusRank(e.getStatus()))
                    .thenComparing(Event::getEventDate)
                    .thenComparing(Event::getEventName, String.CASE_INSENSITIVE_ORDER);

    private final EventRepository events;
    private final RegistrationRepository registrations;

    public EventService(EventRepository events, RegistrationRepository registrations) {
        this.events = events;
        this.registrations = registrations;
    }

    @Override
    public Event createEvent(EventInput input) throws ValidationException, InvalidEventException {
        AccessControl.requireAdmin();
        EventStatus status = input.status() == null ? EventStatus.UPCOMING : input.status();
        Validated validated = validate(input, status);
        if (events.existsByNameAndDate(validated.name(), validated.date())) {
            throw new InvalidEventException("An event named \"" + validated.name()
                    + "\" already exists on " + DateUtil.display(validated.date()) + ".");
        }

        Event event = Event.create(events.nextId(), validated.name(), validated.category(),
                validated.date(), validated.venue(), validated.description(),
                validated.capacity(), status);
        events.save(event);
        return event;
    }

    @Override
    public Event updateEvent(String eventId, EventInput input)
            throws ValidationException, InvalidEventException {
        AccessControl.requireAdmin();
        Event existing = requireEvent(eventId);
        EventStatus status = input.status() == null ? existing.getStatus() : input.status();
        Validated validated = validate(input, status);

        boolean clash = events.findAll().stream().anyMatch(e ->
                !e.getEventId().equals(eventId)
                        && e.getEventName().equalsIgnoreCase(validated.name())
                        && e.getEventDate().equals(validated.date()));
        if (clash) {
            throw new InvalidEventException("Another event named \"" + validated.name()
                    + "\" already exists on " + DateUtil.display(validated.date()) + ".");
        }

        long confirmed = confirmedCount(eventId);
        if (validated.capacity() < confirmed) {
            throw new InvalidEventException("Capacity cannot be lower than the " + confirmed
                    + " confirmed registration(s) already recorded.");
        }

        existing.setEventName(validated.name());
        existing.setCategory(validated.category());
        existing.setEventDate(validated.date());
        existing.setVenue(validated.venue());
        existing.setDescription(validated.description());
        existing.setCapacity(validated.capacity());
        existing.setStatus(status);
        events.save(existing);
        return existing;
    }

    @Override
    public Event cancelEvent(String eventId) throws InvalidEventException {
        AccessControl.requireAdmin();
        Event existing = requireEvent(eventId);
        if (existing.getStatus() != EventStatus.CANCELLED) {
            existing.setStatus(EventStatus.CANCELLED);
            events.save(existing);
        }
        return existing;
    }

    @Override
    public void deleteEvent(String eventId) throws InvalidEventException {
        AccessControl.requireAdmin();
        requireEvent(eventId);
        if (!registrations.findByEventId(eventId).isEmpty()) {
            throw new InvalidEventException("This event has registration records and cannot be deleted. "
                    + "Cancel the event instead.");
        }
        events.deleteById(eventId);
    }

    @Override
    public List<Event> listEvents() {
        return events.findAll().stream().sorted(EVENT_ORDER).toList();
    }

    @Override
    public List<Event> searchEvents(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            return listEvents();
        }
        return listEvents().stream().filter(e ->
                contains(e.getEventName(), q)
                        || contains(e.getCategory(), q)
                        || contains(e.getVenue(), q)
                        || contains(e.getDescription(), q)).toList();
    }

    @Override
    public List<Event> upcomingEvents() {
        LocalDate today = LocalDate.now();
        return events.findAll().stream()
                .filter(e -> e.getStatus() == EventStatus.UPCOMING && !e.getEventDate().isBefore(today))
                .sorted(Comparator.comparing(Event::getEventDate).thenComparing(Event::getEventName))
                .toList();
    }

    private Event requireEvent(String eventId) throws InvalidEventException {
        return events.findById(eventId)
                .orElseThrow(() -> new InvalidEventException("The selected event no longer exists."));
    }

    private long confirmedCount(String eventId) {
        return registrations.findByEventId(eventId).stream().filter(Registration::isConfirmed).count();
    }

    private Validated validate(EventInput input, EventStatus status)
            throws ValidationException, InvalidEventException {
        String name = Validation.requireText(input.name(), "Event name", 2, 80);
        String category = Validation.optionalText(input.category(), "Category", 40);
        if (category.isEmpty()) {
            category = "General";
        }
        LocalDate date = Validation.requireDate(input.date(), "Event date");
        String venue = Validation.requireText(input.venue(), "Venue", 1, 80);
        int capacity = Validation.requireCapacity(input.capacity());
        String description = Validation.optionalText(input.description(), "Description", 500);

        if (status == EventStatus.UPCOMING && date.isBefore(LocalDate.now())) {
            throw new InvalidEventException("An upcoming event cannot be scheduled in the past.");
        }
        return new Validated(name, category, date, venue, capacity, description);
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private static int statusRank(EventStatus status) {
        return switch (status) {
            case UPCOMING -> 0;
            case COMPLETED -> 1;
            case CANCELLED -> 2;
        };
    }

    private record Validated(String name, String category, LocalDate date,
                             String venue, int capacity, String description) {
    }
}
