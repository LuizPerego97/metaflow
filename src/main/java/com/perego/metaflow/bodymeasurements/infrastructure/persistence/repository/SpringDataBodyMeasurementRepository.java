package com.perego.metaflow.bodymeasurements.infrastructure.persistence.repository;

import com.perego.metaflow.bodymeasurements.infrastructure.persistence.entity.BodyMeasurementJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link BodyMeasurementJpaEntity}.
 */
public interface SpringDataBodyMeasurementRepository extends JpaRepository<BodyMeasurementJpaEntity, UUID> {

    List<BodyMeasurementJpaEntity> findAllByOrderByRecordedAtAsc();

    List<BodyMeasurementJpaEntity> findByRecordedAt(LocalDate recordedAt);

    List<BodyMeasurementJpaEntity> findByRecordedAtBetweenOrderByRecordedAtAsc(LocalDate from, LocalDate to);

    Optional<BodyMeasurementJpaEntity> findFirstByOrderByRecordedAtDesc();
}
