package com.eventpulse.exception;

/** A field or form value failed validation. */
public class ValidationException extends EventPulseException {

    public ValidationException(String message) {
        super(message);
    }
}
