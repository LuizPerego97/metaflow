package com.perego.metaflow.workouts.infrastructure.persistence.repository;

import com.perego.metaflow.workouts.domain.model.MuscleGroup;
import com.perego.metaflow.workouts.domain.model.WorkoutType;
import com.perego.metaflow.workouts.infrastructure.persistence.entity.WorkoutSessionJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link WorkoutSessionJpaEntity}.
 */
public interface SpringDataWorkoutSessionRepository extends JpaRepository<WorkoutSessionJpaEntity, UUID> {

    List<WorkoutSessionJpaEntity> findAllByOrderBySessionDateDesc();

    @Query("""
            SELECT DISTINCT s
            FROM WorkoutSessionJpaEntity s
            LEFT JOIN s.entries e
            WHERE (:workoutType IS NULL OR s.workoutType = :workoutType)
              AND (:muscleGroup IS NULL OR e.muscleGroup = :muscleGroup)
            ORDER BY s.sessionDate DESC
            """)
    List<WorkoutSessionJpaEntity> findByFilters(
            @Param("workoutType") WorkoutType workoutType,
            @Param("muscleGroup") MuscleGroup muscleGroup
    );
}
