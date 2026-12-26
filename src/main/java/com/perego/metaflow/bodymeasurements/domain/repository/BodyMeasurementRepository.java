package com.perego.metaflow.bodymeasurements.domain.repository;

import com.perego.metaflow.bodymeasurements.domain.model.BodyMeasurement;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Domain repository port for persisting and querying {@link BodyMeasurement} records.
 */
public interface BodyMeasurementRepository {

    BodyMeasurement save(BodyMeasurement measurement);

    Optional<BodyMeasurement> findById(UUID id);

    List<BodyMeasurement> findAllOrderByRecordedAtAsc();

    List<BodyMeasurement> findByRecordedAt(LocalDate recordedAt);

    List<BodyMeasurement> findByRecordedAtBetweenOrderByRecordedAtAsc(LocalDate from, LocalDate to);

    Optional<BodyMeasurement> findLatest();
}
