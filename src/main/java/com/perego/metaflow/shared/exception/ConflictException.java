package com.perego.metaflow.shared.exception;

/**
 * Thrown when an operation conflicts with the current persisted state (e.g. duplicate record).
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
