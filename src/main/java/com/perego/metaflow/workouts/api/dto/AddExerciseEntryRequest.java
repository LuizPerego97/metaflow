package com.perego.metaflow.workouts.api.dto;

import com.perego.metaflow.workouts.domain.model.ExerciseEntry;
import com.perego.metaflow.workouts.domain.model.MuscleGroup;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Request payload for appending an exercise entry to a workout session.
 */
public record AddExerciseEntryRequest(
        @NotBlank(message = "exerciseName must not be blank")
        @Size(max = 150, message = "exerciseName must not exceed 150 characters")
        String exerciseName,

        @NotNull(message = "muscleGroup is required")
        MuscleGroup muscleGroup,

        @NotNull(message = "sets is required")
        @Positive(message = "sets must be greater than zero")
        Integer sets,

        @NotNull(message = "reps is required")
        @Positive(message = "reps must be greater than zero")
        Integer reps,

        @NotNull(message = "weightKg is required")
        @DecimalMin(value = "0.0", message = "weightKg must not be negative")
        BigDecimal weightKg,

        @Size(max = 500, message = "notes must not exceed 500 characters")
        String notes
) {

    public ExerciseEntry toDomain() {
        return new ExerciseEntry(exerciseName, muscleGroup, sets, reps, weightKg, notes);
    }
}
