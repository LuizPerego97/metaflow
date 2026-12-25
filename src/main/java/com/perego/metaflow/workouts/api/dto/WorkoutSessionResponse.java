package com.perego.metaflow.workouts.api.dto;

import com.perego.metaflow.workouts.domain.model.WorkoutSession;
import com.perego.metaflow.workouts.domain.model.WorkoutStatus;
import com.perego.metaflow.workouts.domain.model.WorkoutType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Response representation of a workout session aggregate.
 */
public record WorkoutSessionResponse(
        UUID id,
        String title,
        WorkoutType workoutType,
        WorkoutStatus status,
        LocalDate sessionDate,
        BigDecimal totalVolumeKg,
        List<ExerciseEntryResponse> entries
) {

    public static WorkoutSessionResponse from(WorkoutSession session) {
        List<ExerciseEntryResponse> entryResponses = session.getEntries().stream()
                .map(ExerciseEntryResponse::from)
                .toList();

        return new WorkoutSessionResponse(
                session.getId(),
                session.getTitle(),
                session.getWorkoutType(),
                session.getStatus(),
                session.getSessionDate(),
                session.getTotalVolumeKg(),
                entryResponses
        );
    }
}
