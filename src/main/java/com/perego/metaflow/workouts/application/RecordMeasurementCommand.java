package com.perego.metaflow.workouts.application;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Input command for registering a new body measurement through {@link WorkoutFacade}.
 */
public record RecordMeasurementCommand(
        LocalDate recordedAt,
        BigDecimal weightKg,
        BigDecimal heightMeters,
        BigDecimal waistCm,
        BigDecimal chestCm,
        BigDecimal armCm,
        BigDecimal thighCm,
        BigDecimal bodyFatPercentage,
        String notes
) {
}
