package com.perego.metaflow.shared.domain;

/**
 * Represents a violation of a domain invariant or business rule.
 */
public class DomainException extends RuntimeException {

    public DomainException(String message) {
        super(message);
    }
}
