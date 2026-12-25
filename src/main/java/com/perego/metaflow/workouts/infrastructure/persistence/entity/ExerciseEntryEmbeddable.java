package com.perego.metaflow.workouts.infrastructure.persistence.entity;

import com.perego.metaflow.workouts.domain.model.MuscleGroup;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.math.BigDecimal;

/**
 * JPA embeddable representation of the {@code ExerciseEntry} value object.
 * It has no standalone identity and shares the lifecycle of its owning workout session.
 */
@Embeddable
public class ExerciseEntryEmbeddable {

    @Column(name = "exercise_name", nullable = false, length = 150)
    private String exerciseName;

    @Enumerated(EnumType.STRING)
    @Column(name = "muscle_group", nullable = false, length = 30)
    private MuscleGroup muscleGroup;

    @Column(name = "sets", nullable = false)
    private int sets;

    @Column(name = "reps", nullable = false)
    private int reps;

    @Column(name = "weight_kg", nullable = false, precision = 10, scale = 2)
    private BigDecimal weightKg;

    @Column(name = "notes", length = 500)
    private String notes;

    protected ExerciseEntryEmbeddable() {
        // Required by JPA
    }

    public ExerciseEntryEmbeddable(
            String exerciseName,
            MuscleGroup muscleGroup,
            int sets,
            int reps,
            BigDecimal weightKg,
            String notes
    ) {
        this.exerciseName = exerciseName;
        this.muscleGroup = muscleGroup;
        this.sets = sets;
        this.reps = reps;
        this.weightKg = weightKg;
        this.notes = notes;
    }

    public String getExerciseName() {
        return exerciseName;
    }

    public MuscleGroup getMuscleGroup() {
        return muscleGroup;
    }

    public int getSets() {
        return sets;
    }

    public int getReps() {
        return reps;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public String getNotes() {
        return notes;
    }
}
