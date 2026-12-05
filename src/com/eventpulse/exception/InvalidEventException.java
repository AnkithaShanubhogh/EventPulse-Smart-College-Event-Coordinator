package com.eventpulse.exception;

/** The requested event does not exist or cannot be changed. */
public class InvalidEventException extends EventPulseException {

    public InvalidEventException(String message) {
        super(message);
    }
}
