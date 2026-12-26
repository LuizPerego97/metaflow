package com.perego.metaflow.bodymeasurements.api.dto;

import com.perego.metaflow.bodymeasurements.domain.model.BodyMeasurement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Response representation of a recorded body measurement, including computed BMI.
 */
public record BodyMeasurementResponse(
        UUID id,
        LocalDate recordedAt,
        BigDecimal weightKg,
        BigDecimal heightMeters,
        BigDecimal waistCm,
        BigDecimal chestCm,
        BigDecimal armCm,
        BigDecimal thighCm,
        BigDecimal bodyFatPercentage,
        BigDecimal bmi,
        String notes
) {

    public static BodyMeasurementResponse from(BodyMeasurement measurement) {
        if (measurement == null) {
            return null;
        }
        return new BodyMeasurementResponse(
                measurement.getId(),
                measurement.getRecordedAt(),
                measurement.getWeightKg(),
                measurement.getHeightMeters(),
                measurement.getWaistCm(),
                measurement.getChestCm(),
                measurement.getArmCm(),
                measurement.getThighCm(),
                measurement.getBodyFatPercentage(),
                measurement.calculateBmi(),
                measurement.getNotes()
        );
    }
}
