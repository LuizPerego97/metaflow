package com.perego.metaflow.workouts.domain.model;

/**
 * Represents a violation of a domain invariant or business rule within the workouts bounded context.
 */
public class DomainException extends RuntimeException {

    public DomainException(String message) {
        super(message);
    }
}
