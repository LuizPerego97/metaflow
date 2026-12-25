package com.perego.metaflow.shared.exception;

/**
 * Thrown when a requested domain resource cannot be found by its identifier.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
