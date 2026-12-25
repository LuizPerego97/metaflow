package com.perego.metaflow.shared.exception;

/**
 * Thrown when request parameters fail cross-field or semantic validation.
 */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
