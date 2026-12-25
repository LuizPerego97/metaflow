package com.perego.metaflow.workouts.infrastructure.persistence.mapper;

import com.perego.metaflow.workouts.domain.model.ExerciseEntry;
import com.perego.metaflow.workouts.domain.model.WorkoutSession;
import com.perego.metaflow.workouts.infrastructure.persistence.entity.ExerciseEntryEmbeddable;
import com.perego.metaflow.workouts.infrastructure.persistence.entity.WorkoutSessionJpaEntity;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Translates between the pure {@link WorkoutSession} aggregate root and {@link WorkoutSessionJpaEntity}.
 */
@Component
public class WorkoutSessionMapper {

    public WorkoutSessionJpaEntity toJpaEntity(WorkoutSession domain) {
        List<ExerciseEntryEmbeddable> entries = domain.getEntries().stream()
                .map(this::toEmbeddable)
                .toList();

        return new WorkoutSessionJpaEntity(
                domain.getId(),
                domain.getTitle(),
                domain.getWorkoutType(),
                domain.getStatus(),
                domain.getSessionDate(),
                domain.getTotalVolumeKg(),
                entries
        );
    }

    public WorkoutSession toDomain(WorkoutSessionJpaEntity entity) {
        List<ExerciseEntry> entries = entity.getEntries().stream()
                .map(this::toValueObject)
                .toList();

        return WorkoutSession.reconstitute(
                entity.getId(),
                entity.getTitle(),
                entity.getWorkoutType(),
                entity.getStatus(),
                entity.getSessionDate(),
                entity.getTotalVolumeKg(),
                entries
        );
    }

    private ExerciseEntryEmbeddable toEmbeddable(ExerciseEntry entry) {
        return new ExerciseEntryEmbeddable(
                entry.exerciseName(),
                entry.muscleGroup(),
                entry.sets(),
                entry.reps(),
                entry.weightKg(),
                entry.notes()
        );
    }

    private ExerciseEntry toValueObject(ExerciseEntryEmbeddable embeddable) {
        return new ExerciseEntry(
                embeddable.getExerciseName(),
                embeddable.getMuscleGroup(),
                embeddable.getSets(),
                embeddable.getReps(),
                embeddable.getWeightKg(),
                embeddable.getNotes()
        );
    }
}
