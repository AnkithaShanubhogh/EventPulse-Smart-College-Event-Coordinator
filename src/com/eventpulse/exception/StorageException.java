package com.eventpulse.exception;

/**
 * A data file could not be read or written. Unchecked so storage failures can
 * surface through any layer while the UI still catches Exception in one place.
 */
public class StorageException extends RuntimeException {

    public StorageException(String message) {
        super(message);
    }

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
