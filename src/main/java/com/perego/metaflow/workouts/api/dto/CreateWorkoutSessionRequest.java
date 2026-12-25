package com.perego.metaflow.workouts.api.dto;

import com.perego.metaflow.workouts.domain.model.WorkoutType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Request payload for creating a new planned workout session.
 */
public record CreateWorkoutSessionRequest(
        @NotBlank(message = "title must not be blank")
        @Size(max = 150, message = "title must not exceed 150 characters")
        String title,

        @NotNull(message = "workoutType is required")
        WorkoutType workoutType,

        @NotNull(message = "sessionDate is required")
        LocalDate sessionDate
) {
}
