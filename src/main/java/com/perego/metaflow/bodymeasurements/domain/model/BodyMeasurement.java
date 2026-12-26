package com.perego.metaflow.bodymeasurements.domain.model;

import com.perego.metaflow.shared.domain.DomainException;
import com.perego.metaflow.shared.domain.DomainPreconditions;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Domain entity capturing body weight and anthropometric measurements for evolution tracking.
 */
public class BodyMeasurement {

    private static final BigDecimal MAX_BODY_FAT_PERCENTAGE = new BigDecimal("100");
    private static final int BMI_SCALE = 2;

    private final UUID id;
    private final LocalDate recordedAt;
    private final BigDecimal weightKg;
    private final BigDecimal heightMeters;
    private final BigDecimal waistCm;
    private final BigDecimal chestCm;
    private final BigDecimal armCm;
    private final BigDecimal thighCm;
    private final BigDecimal bodyFatPercentage;
    private final String notes;

    private BodyMeasurement(
            UUID id,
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
        this.id = DomainPreconditions.requireNonNull(id, "id");
        this.recordedAt = DomainPreconditions.requireNonNull(recordedAt, "recordedAt");
        this.weightKg = DomainPreconditions.requirePositive(weightKg, "weightKg");
        this.heightMeters = DomainPreconditions.requirePositive(heightMeters, "heightMeters");
        this.waistCm = DomainPreconditions.requirePositive(waistCm, "waistCm");
        this.chestCm = DomainPreconditions.requirePositive(chestCm, "chestCm");
        this.armCm = DomainPreconditions.requirePositive(armCm, "armCm");
        this.thighCm = DomainPreconditions.requirePositive(thighCm, "thighCm");
        this.bodyFatPercentage = validateBodyFat(bodyFatPercentage);
        this.notes = DomainPreconditions.normalizeOptionalText(notes);
    }

    public static BodyMeasurement record(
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
        return new BodyMeasurement(
                UUID.randomUUID(),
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

    public static BodyMeasurement reconstitute(
            UUID id,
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
        return new BodyMeasurement(
                id,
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

    private static BigDecimal validateBodyFat(BigDecimal bodyFatPercentage) {
        if (bodyFatPercentage == null) {
            return null;
        }
        DomainPreconditions.requirePositive(bodyFatPercentage, "bodyFatPercentage");
        if (bodyFatPercentage.compareTo(MAX_BODY_FAT_PERCENTAGE) > 0) {
            throw new DomainException("bodyFatPercentage must not exceed 100.");
        }
        return bodyFatPercentage;
    }

    /**
     * Calculates Body Mass Index (BMI) as weightKg / (heightMeters^2).
     */
    public BigDecimal calculateBmi() {
        BigDecimal heightSquared = heightMeters.multiply(heightMeters);
        return weightKg.divide(heightSquared, BMI_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Compares this measurement against a previous baseline measurement.
     * Positive values indicate an increase; negative values indicate a reduction.
     */
    public MeasurementDelta compareWith(BodyMeasurement previous) {
        DomainPreconditions.requireNonNull(previous, "previous");
        BigDecimal bodyFatDelta = (this.bodyFatPercentage != null && previous.bodyFatPercentage != null)
                ? this.bodyFatPercentage.subtract(previous.bodyFatPercentage)
                : null;

        return new MeasurementDelta(
                this.weightKg.subtract(previous.weightKg),
                this.waistCm.subtract(previous.waistCm),
                this.chestCm.subtract(previous.chestCm),
                this.armCm.subtract(previous.armCm),
                this.thighCm.subtract(previous.thighCm),
                this.calculateBmi().subtract(previous.calculateBmi()),
                bodyFatDelta
        );
    }

    /**
     * Checks whether this measurement has identical values to another measurement,
     * ignoring identity ({@code id}) and {@link BigDecimal} scale differences.
     */
    public boolean hasSameValuesAs(BodyMeasurement other) {
        if (other == null) {
            return false;
        }
        return Objects.equals(this.recordedAt, other.recordedAt)
                && compareBigDecimal(this.weightKg, other.weightKg)
                && compareBigDecimal(this.heightMeters, other.heightMeters)
                && compareBigDecimal(this.waistCm, other.waistCm)
                && compareBigDecimal(this.chestCm, other.chestCm)
                && compareBigDecimal(this.armCm, other.armCm)
                && compareBigDecimal(this.thighCm, other.thighCm)
                && compareBigDecimal(this.bodyFatPercentage, other.bodyFatPercentage)
                && Objects.equals(this.notes, other.notes);
    }

    private static boolean compareBigDecimal(BigDecimal left, BigDecimal right) {
        if (left == null && right == null) {
            return true;
        }
        if (left == null || right == null) {
            return false;
        }
        return left.compareTo(right) == 0;
    }

    public UUID getId() {
        return id;
    }

    public LocalDate getRecordedAt() {
        return recordedAt;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public BigDecimal getHeightMeters() {
        return heightMeters;
    }

    public BigDecimal getWaistCm() {
        return waistCm;
    }

    public BigDecimal getChestCm() {
        return chestCm;
    }

    public BigDecimal getArmCm() {
        return armCm;
    }

    public BigDecimal getThighCm() {
        return thighCm;
    }

    public BigDecimal getBodyFatPercentage() {
        return bodyFatPercentage;
    }

    public String getNotes() {
        return notes;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof BodyMeasurement that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
