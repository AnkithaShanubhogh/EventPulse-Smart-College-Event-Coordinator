package com.eventpulse.service;

import com.eventpulse.exception.DuplicateRegistrationException;
import com.eventpulse.exception.EventFullException;
import com.eventpulse.exception.InvalidEventException;
import com.eventpulse.exception.ValidationException;
import com.eventpulse.model.Registration;
import com.eventpulse.service.dto.StudentInput;

import java.util.List;

/** Registration rules exposed to the presentation layer. */
public interface RegistrationOperations {

    Registration register(StudentInput student, String eventId)
            throws ValidationException, InvalidEventException,
            DuplicateRegistrationException, EventFullException;

    Registration cancelRegistration(String registrationId) throws InvalidEventException;

    List<Registration> registrationsForEvent(String eventId);

    int confirmedCount(String eventId);

    int availableSeats(String eventId);
}
