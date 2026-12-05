package com.eventpulse.exception;

/**
 * Thrown by the service layer when the signed-in role is not allowed to perform
 * an operation. This is the real guard behind the role-aware navigation.
 */
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
