package com.eventpulse.repository;

import com.eventpulse.model.Event;

import java.time.LocalDate;
import java.util.Optional;

public interface EventRepository extends Repository<Event> {

    Optional<Event> findById(String eventId);

    boolean existsByNameAndDate(String eventName, LocalDate date);

    void deleteById(String eventId);
}
