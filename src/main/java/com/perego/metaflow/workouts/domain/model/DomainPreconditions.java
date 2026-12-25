package com.perego.metaflow.workouts.domain.model;

import java.math.BigDecimal;

/**
 * Shared domain invariant checks kept pure without external validation framework dependencies.
 */
public final class DomainPreconditions {

    private DomainPreconditions() {
    }

    public static <T> T requireNonNull(T value, String fieldName) {
        if (value == null) {
            throw new DomainException(fieldName + " must not be null.");
        }
        return value;
    }

    public static String requireNonBlank(String value, String fieldName) {
        requireNonNull(value, fieldName);
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new DomainException(fieldName + " must not be blank.");
        }
        return trimmed;
    }

    public static int requireNonNegative(int value, String fieldName) {
        if (value < 0) {
            throw new DomainException(fieldName + " must not be negative.");
        }
        return value;
    }

    public static int requirePositive(int value, String fieldName) {
        if (value <= 0) {
            throw new DomainException(fieldName + " must be greater than zero.");
        }
        return value;
    }

    public static BigDecimal requireNonNegative(BigDecimal value, String fieldName) {
        requireNonNull(value, fieldName);
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new DomainException(fieldName + " must not be negative.");
        }
        return value;
    }

    public static BigDecimal requirePositive(BigDecimal value, String fieldName) {
        requireNonNull(value, fieldName);
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new DomainException(fieldName + " must be greater than zero.");
        }
        return value;
    }

    public static String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
