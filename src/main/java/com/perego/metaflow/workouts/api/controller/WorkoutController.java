package com.perego.metaflow.workouts.api.controller;

import com.perego.metaflow.workouts.api.dto.AddExerciseEntryRequest;
import com.perego.metaflow.workouts.api.dto.CreateWorkoutSessionRequest;
import com.perego.metaflow.workouts.api.dto.WorkoutSessionResponse;
import com.perego.metaflow.workouts.application.WorkoutFacade;
import com.perego.metaflow.workouts.domain.model.MuscleGroup;
import com.perego.metaflow.workouts.domain.model.WorkoutSession;
import com.perego.metaflow.workouts.domain.model.WorkoutType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * REST controller exposing workout session management endpoints.
 */
@RestController
@RequestMapping("/api/v1/workouts")
@Tag(name = "Workouts", description = "Workout sessions, exercise entries, and volume calculation")
public class WorkoutController {

    private final WorkoutFacade workoutFacade;

    public WorkoutController(WorkoutFacade workoutFacade) {
        this.workoutFacade = workoutFacade;
    }

    @PostMapping
    @Operation(summary = "Create a new planned workout session")
    public ResponseEntity<WorkoutSessionResponse> createWorkout(
            @Valid @RequestBody CreateWorkoutSessionRequest request
    ) {
        WorkoutSession created = workoutFacade.createWorkoutSession(
                request.title(),
                request.workoutType(),
                request.sessionDate()
        );
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(WorkoutSessionResponse.from(created));
    }

    @PostMapping("/{id}/entries")
    @Operation(summary = "Add an exercise entry to a workout session")
    public ResponseEntity<WorkoutSessionResponse> addExerciseEntry(
            @PathVariable UUID id,
            @Valid @RequestBody AddExerciseEntryRequest request
    ) {
        WorkoutSession updated = workoutFacade.addExerciseEntry(id, request.toDomain());
        return ResponseEntity.ok(WorkoutSessionResponse.from(updated));
    }

    @PatchMapping("/{id}/complete")
    @Operation(summary = "Complete a workout session and compute total volume via Strategy")
    public ResponseEntity<WorkoutSessionResponse> completeWorkout(@PathVariable UUID id) {
        WorkoutSession completed = workoutFacade.completeWorkoutSession(id);
        return ResponseEntity.ok(WorkoutSessionResponse.from(completed));
    }

    @GetMapping
    @Operation(summary = "List workout sessions with optional filters")
    public ResponseEntity<List<WorkoutSessionResponse>> listWorkouts(
            @RequestParam(required = false) WorkoutType workoutType,
            @RequestParam(required = false) MuscleGroup muscleGroup
    ) {
        List<WorkoutSessionResponse> response = workoutFacade.listWorkoutSessions(workoutType, muscleGroup).stream()
                .map(WorkoutSessionResponse::from)
                .toList();
        return ResponseEntity.ok(response);
    }
}
