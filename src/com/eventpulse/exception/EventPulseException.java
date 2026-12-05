package com.eventpulse.exception;

/** Base type for expected, user-facing application errors. */
public class EventPulseException extends Exception {

    public EventPulseException(String message) {
        super(message);
    }

    public EventPulseException(String message, Throwable cause) {
        super(message, cause);
    }
}
