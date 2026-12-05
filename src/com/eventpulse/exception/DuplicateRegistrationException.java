package com.eventpulse.exception;

/** The student is already registered for the selected event. */
public class DuplicateRegistrationException extends EventPulseException {

    public DuplicateRegistrationException(String message) {
        super(message);
    }
}
