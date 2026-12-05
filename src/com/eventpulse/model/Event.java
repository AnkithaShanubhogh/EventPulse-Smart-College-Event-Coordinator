package com.eventpulse.model;

import java.time.LocalDate;

/**
 * A college event. Capacity is the maximum number of confirmed registrations.
 */
public class Event {

    public static final String ID_PREFIX = "EVT";

    /** Static member used for the "static members" syllabus demonstration. */
    private static int createdCount;

    private final String eventId;
    private String eventName;
    private String category;
    private LocalDate eventDate;
    private String venue;
    private String description;
    private int capacity;
    private EventStatus status;

    public Event(String eventId, String eventName, String category, LocalDate eventDate,
                 String venue, String description, int capacity, EventStatus status) {
        this.eventId = eventId;
        this.eventName = eventName;
        this.category = category;
        this.eventDate = eventDate;
        this.venue = venue;
        this.description = description == null ? "" : description;
        this.capacity = capacity;
        this.status = status;
    }

    /**
     * Factory used when an organizer creates a brand new event. Reading events
     * back from storage uses the constructor, so the counter is not inflated.
     */
    public static Event create(String eventId, String eventName, String category, LocalDate eventDate,
                               String venue, String description, int capacity, EventStatus status) {
        createdCount++;
        return new Event(eventId, eventName, category, eventDate, venue, description, capacity, status);
    }

    public static int getCreatedCount() {
        return createdCount;
    }

    public boolean isOpenForRegistration() {
        return status == EventStatus.UPCOMING && !eventDate.isBefore(LocalDate.now());
    }

    public String getEventId() {
        return eventId;
    }

    public String getEventName() {
        return eventName;
    }

    public void setEventName(String eventName) {
        this.eventName = eventName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public LocalDate getEventDate() {
        return eventDate;
    }

    public void setEventDate(LocalDate eventDate) {
        this.eventDate = eventDate;
    }

    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = venue;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? "" : description;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public EventStatus getStatus() {
        return status;
    }

    public void setStatus(EventStatus status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return eventName;
    }
}
