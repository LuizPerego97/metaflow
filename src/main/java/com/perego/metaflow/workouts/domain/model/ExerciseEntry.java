package com.perego.metaflow.workouts.domain.model;

import com.perego.metaflow.shared.domain.DomainPreconditions;

import java.math.BigDecimal;

/**
 * Immutable Value Object representing a single exercise execution within a workout session.
 */
public record ExerciseEntry(
        String exerciseName,
        MuscleGroup muscleGroup,
        int sets,
        int reps,
        BigDecimal weightKg,
        String notes
) {

    public ExerciseEntry {
        exerciseName = DomainPreconditions.requireNonBlank(exerciseName, "exerciseName");
        DomainPreconditions.requireNonNull(muscleGroup, "muscleGroup");
        DomainPreconditions.requirePositive(sets, "sets");
        DomainPreconditions.requirePositive(reps, "reps");
        DomainPreconditions.requireNonNegative(weightKg, "weightKg");
        notes = DomainPreconditions.normalizeOptionalText(notes);
    }

    /**
     * Computes raw tonnage (sets * reps * weightKg) for this exercise entry.
     */
    public BigDecimal rawVolumeKg() {
        return weightKg.multiply(BigDecimal.valueOf((long) sets * reps));
    }
}
