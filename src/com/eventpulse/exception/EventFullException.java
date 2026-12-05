package com.eventpulse.exception;

/** Every seat for the event has already been confirmed. */
public class EventFullException extends EventPulseException {

    public EventFullException(String message) {
        super(message);
    }
}
