package com.eventpulse.exception;

/** Username or password was rejected. */
public class InvalidLoginException extends EventPulseException {

    public InvalidLoginException(String message) {
        super(message);
    }
}
