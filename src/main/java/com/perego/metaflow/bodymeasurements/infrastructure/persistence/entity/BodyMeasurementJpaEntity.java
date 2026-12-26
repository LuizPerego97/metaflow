package com.perego.metaflow.bodymeasurements.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * JPA entity mapping for {@code BodyMeasurement}.
 * The primary key is assigned by the domain layer (no {@code @GeneratedValue}).
 */
@Entity
@Table(name = "body_measurements")
public class BodyMeasurementJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "recorded_at", nullable = false)
    private LocalDate recordedAt;

    @Column(name = "weight_kg", nullable = false, precision = 6, scale = 2)
    private BigDecimal weightKg;

    @Column(name = "height_meters", nullable = false, precision = 4, scale = 2)
    private BigDecimal heightMeters;

    @Column(name = "waist_cm", nullable = false, precision = 6, scale = 2)
    private BigDecimal waistCm;

    @Column(name = "chest_cm", nullable = false, precision = 6, scale = 2)
    private BigDecimal chestCm;

    @Column(name = "arm_cm", nullable = false, precision = 6, scale = 2)
    private BigDecimal armCm;

    @Column(name = "thigh_cm", nullable = false, precision = 6, scale = 2)
    private BigDecimal thighCm;

    @Column(name = "body_fat_percentage", precision = 5, scale = 2)
    private BigDecimal bodyFatPercentage;

    @Column(name = "notes", length = 500)
    private String notes;

    protected BodyMeasurementJpaEntity() {
        // Required by JPA
    }

    public BodyMeasurementJpaEntity(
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
        this.id = id;
        this.recordedAt = recordedAt;
        this.weightKg = weightKg;
        this.heightMeters = heightMeters;
        this.waistCm = waistCm;
        this.chestCm = chestCm;
        this.armCm = armCm;
        this.thighCm = thighCm;
        this.bodyFatPercentage = bodyFatPercentage;
        this.notes = notes;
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
        if (!(o instanceof BodyMeasurementJpaEntity that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
