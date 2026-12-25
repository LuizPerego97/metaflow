package com.perego.metaflow.workouts.domain.model;

import java.math.BigDecimal;

/**
 * Immutable Value Object representing anthropometric deltas between two body measurements
 * (current minus previous).
 */
public record MeasurementDelta(
        BigDecimal weightDeltaKg,
        BigDecimal waistDeltaCm,
        BigDecimal chestDeltaCm,
        BigDecimal armDeltaCm,
        BigDecimal thighDeltaCm,
        BigDecimal bmiDelta,
        BigDecimal bodyFatDeltaPercentage
) {
}
