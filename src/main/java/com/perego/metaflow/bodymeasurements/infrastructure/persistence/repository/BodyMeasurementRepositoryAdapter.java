package com.perego.metaflow.bodymeasurements.infrastructure.persistence.repository;

import com.perego.metaflow.bodymeasurements.domain.model.BodyMeasurement;
import com.perego.metaflow.bodymeasurements.domain.repository.BodyMeasurementRepository;
import com.perego.metaflow.bodymeasurements.infrastructure.persistence.entity.BodyMeasurementJpaEntity;
import com.perego.metaflow.bodymeasurements.infrastructure.persistence.mapper.BodyMeasurementMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence adapter implementing the {@link BodyMeasurementRepository} domain port with Spring Data JPA.
 */
@Repository
public class BodyMeasurementRepositoryAdapter implements BodyMeasurementRepository {

    private final SpringDataBodyMeasurementRepository jpaRepository;
    private final BodyMeasurementMapper mapper;

    public BodyMeasurementRepositoryAdapter(
            SpringDataBodyMeasurementRepository jpaRepository,
            BodyMeasurementMapper mapper
    ) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public BodyMeasurement save(BodyMeasurement measurement) {
        BodyMeasurementJpaEntity saved = jpaRepository.save(mapper.toJpaEntity(measurement));
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<BodyMeasurement> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<BodyMeasurement> findAllOrderByRecordedAtAsc() {
        return jpaRepository.findAllByOrderByRecordedAtAsc().stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<BodyMeasurement> findByRecordedAt(LocalDate recordedAt) {
        return jpaRepository.findByRecordedAt(recordedAt).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<BodyMeasurement> findByRecordedAtBetweenOrderByRecordedAtAsc(LocalDate from, LocalDate to) {
        return jpaRepository.findByRecordedAtBetweenOrderByRecordedAtAsc(from, to).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public Optional<BodyMeasurement> findLatest() {
        return jpaRepository.findFirstByOrderByRecordedAtDesc().map(mapper::toDomain);
    }
}
