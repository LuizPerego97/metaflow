package com.perego.metaflow.workouts.infrastructure.persistence.repository;

import com.perego.metaflow.workouts.domain.model.MuscleGroup;
import com.perego.metaflow.workouts.domain.model.WorkoutSession;
import com.perego.metaflow.workouts.domain.model.WorkoutType;
import com.perego.metaflow.workouts.domain.repository.WorkoutSessionRepository;
import com.perego.metaflow.workouts.infrastructure.persistence.entity.WorkoutSessionJpaEntity;
import com.perego.metaflow.workouts.infrastructure.persistence.mapper.WorkoutSessionMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence adapter implementing the {@link WorkoutSessionRepository} domain port with Spring Data JPA.
 */
@Repository
public class WorkoutSessionRepositoryAdapter implements WorkoutSessionRepository {

    private final SpringDataWorkoutSessionRepository jpaRepository;
    private final WorkoutSessionMapper mapper;

    public WorkoutSessionRepositoryAdapter(
            SpringDataWorkoutSessionRepository jpaRepository,
            WorkoutSessionMapper mapper
    ) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public WorkoutSession save(WorkoutSession session) {
        WorkoutSessionJpaEntity saved = jpaRepository.save(mapper.toJpaEntity(session));
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<WorkoutSession> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<WorkoutSession> findAll() {
        return jpaRepository.findAllByOrderBySessionDateDesc().stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<WorkoutSession> findByFilters(WorkoutType workoutType, MuscleGroup muscleGroup) {
        return jpaRepository.findByFilters(workoutType, muscleGroup).stream()
                .map(mapper::toDomain)
                .toList();
    }
}
