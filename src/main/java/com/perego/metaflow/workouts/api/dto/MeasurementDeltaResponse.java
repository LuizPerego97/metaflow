package com.perego.metaflow.workouts.api.dto;

import com.perego.metaflow.workouts.domain.model.MeasurementDelta;

import java.math.BigDecimal;

/**
 * Response representation of anthropometric deltas between two body measurements.
 */
public record MeasurementDeltaResponse(
        BigDecimal weightDeltaKg,
        BigDecimal waistDeltaCm,
        BigDecimal chestDeltaCm,
        BigDecimal armDeltaCm,
        BigDecimal thighDeltaCm,
        BigDecimal bmiDelta,
        BigDecimal bodyFatDeltaPercentage
) {

    public static MeasurementDeltaResponse from(MeasurementDelta delta) {
        if (delta == null) {
            return null;
        }
        return new MeasurementDeltaResponse(
                delta.weightDeltaKg(),
                delta.waistDeltaCm(),
                delta.chestDeltaCm(),
                delta.armDeltaCm(),
                delta.thighDeltaCm(),
                delta.bmiDelta(),
                delta.bodyFatDeltaPercentage()
        );
    }
}
