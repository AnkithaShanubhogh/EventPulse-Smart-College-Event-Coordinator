package com.eventpulse.service;

import com.eventpulse.exception.InvalidEventException;
import com.eventpulse.exception.ValidationException;
import com.eventpulse.model.Event;
import com.eventpulse.service.dto.EventInput;

import java.util.List;

/** Event-facing operations exposed to the presentation layer. */
public interface EventOperations {

    Event createEvent(EventInput input) throws ValidationException, InvalidEventException;

    Event updateEvent(String eventId, EventInput input) throws ValidationException, InvalidEventException;

    Event cancelEvent(String eventId) throws InvalidEventException;

    void deleteEvent(String eventId) throws InvalidEventException;

    List<Event> listEvents();

    List<Event> searchEvents(String query);

    List<Event> upcomingEvents();
}
