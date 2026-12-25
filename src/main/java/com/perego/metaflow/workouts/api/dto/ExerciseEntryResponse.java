package com.perego.metaflow.workouts.api.dto;

import com.perego.metaflow.workouts.domain.model.ExerciseEntry;
import com.perego.metaflow.workouts.domain.model.MuscleGroup;

import java.math.BigDecimal;

/**
 * Response representation of an exercise entry within a workout session.
 */
public record ExerciseEntryResponse(
        String exerciseName,
        MuscleGroup muscleGroup,
        int sets,
        int reps,
        BigDecimal weightKg,
        BigDecimal rawVolumeKg,
        String notes
) {

    public static ExerciseEntryResponse from(ExerciseEntry entry) {
        return new ExerciseEntryResponse(
                entry.exerciseName(),
                entry.muscleGroup(),
                entry.sets(),
                entry.reps(),
                entry.weightKg(),
                entry.rawVolumeKg(),
                entry.notes()
        );
    }
}
