package com.perego.metaflow.bodymeasurements.infrastructure.persistence.mapper;

import com.perego.metaflow.bodymeasurements.domain.model.BodyMeasurement;
import com.perego.metaflow.bodymeasurements.infrastructure.persistence.entity.BodyMeasurementJpaEntity;
import org.springframework.stereotype.Component;

/**
 * Translates between the pure {@link BodyMeasurement} entity and {@link BodyMeasurementJpaEntity}.
 */
@Component
public class BodyMeasurementMapper {

    public BodyMeasurementJpaEntity toJpaEntity(BodyMeasurement domain) {
        return new BodyMeasurementJpaEntity(
                domain.getId(),
                domain.getRecordedAt(),
                domain.getWeightKg(),
                domain.getHeightMeters(),
                domain.getWaistCm(),
                domain.getChestCm(),
                domain.getArmCm(),
                domain.getThighCm(),
                domain.getBodyFatPercentage(),
                domain.getNotes()
        );
    }

    public BodyMeasurement toDomain(BodyMeasurementJpaEntity entity) {
        return BodyMeasurement.reconstitute(
                entity.getId(),
                entity.getRecordedAt(),
                entity.getWeightKg(),
                entity.getHeightMeters(),
                entity.getWaistCm(),
                entity.getChestCm(),
                entity.getArmCm(),
                entity.getThighCm(),
                entity.getBodyFatPercentage(),
                entity.getNotes()
        );
    }
}
