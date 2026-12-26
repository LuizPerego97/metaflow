package com.perego.metaflow.bodymeasurements.application;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Input command for registering a new body measurement through {@link BodyMeasurementFacade}.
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
