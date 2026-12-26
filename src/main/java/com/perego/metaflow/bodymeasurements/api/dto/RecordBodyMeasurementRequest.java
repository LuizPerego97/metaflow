package com.perego.metaflow.bodymeasurements.api.dto;

import com.perego.metaflow.bodymeasurements.application.RecordMeasurementCommand;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request payload for recording body weight and anthropometric measurements.
 */
public record RecordBodyMeasurementRequest(
        @NotNull(message = "recordedAt is required")
        LocalDate recordedAt,

        @NotNull(message = "weightKg is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "weightKg must be greater than zero")
        BigDecimal weightKg,

        @NotNull(message = "heightMeters is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "heightMeters must be greater than zero")
        BigDecimal heightMeters,

        @NotNull(message = "waistCm is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "waistCm must be greater than zero")
        BigDecimal waistCm,

        @NotNull(message = "chestCm is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "chestCm must be greater than zero")
        BigDecimal chestCm,

        @NotNull(message = "armCm is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "armCm must be greater than zero")
        BigDecimal armCm,

        @NotNull(message = "thighCm is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "thighCm must be greater than zero")
        BigDecimal thighCm,

        @DecimalMin(value = "0.0", inclusive = false, message = "bodyFatPercentage must be greater than zero")
        @DecimalMax(value = "100.0", message = "bodyFatPercentage must not exceed 100")
        BigDecimal bodyFatPercentage,

        @Size(max = 500, message = "notes must not exceed 500 characters")
        String notes
) {

    public RecordMeasurementCommand toCommand() {
        return new RecordMeasurementCommand(
                recordedAt,
                weightKg,
                heightMeters,
                waistCm,
                chestCm,
                armCm,
                thighCm,
                bodyFatPercentage,
                notes
        );
    }
}
