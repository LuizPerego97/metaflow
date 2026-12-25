package com.perego.metaflow.workouts.domain.repository;

import com.perego.metaflow.workouts.domain.model.MuscleGroup;
import com.perego.metaflow.workouts.domain.model.WorkoutSession;
import com.perego.metaflow.workouts.domain.model.WorkoutType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Domain repository port for persisting and querying {@link WorkoutSession} aggregates.
 */
public interface WorkoutSessionRepository {

    WorkoutSession save(WorkoutSession session);

    Optional<WorkoutSession> findById(UUID id);

    List<WorkoutSession> findAll();

    List<WorkoutSession> findByFilters(WorkoutType workoutType, MuscleGroup muscleGroup);
}
