package com.perego.metaflow.workouts.application;

import com.perego.metaflow.shared.exception.ResourceNotFoundException;
import com.perego.metaflow.workouts.domain.model.ExerciseEntry;
import com.perego.metaflow.workouts.domain.model.MuscleGroup;
import com.perego.metaflow.workouts.domain.model.WorkoutSession;
import com.perego.metaflow.workouts.domain.model.WorkoutType;
import com.perego.metaflow.workouts.domain.repository.WorkoutSessionRepository;
import com.perego.metaflow.workouts.domain.strategy.VolumeCalculationStrategy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Application Facade coordinating workout session lifecycle and strategy dispatch.
 *
 * <p>Business rules and invariants remain inside the pure domain layer; this class
 * focuses strictly on transaction boundaries, repository orchestration, and strategy lookup.</p>
 */
@Service
public class WorkoutFacade {

    private final WorkoutSessionRepository workoutSessionRepository;
    private final Map<WorkoutType, VolumeCalculationStrategy> strategiesByType;

    public WorkoutFacade(
            WorkoutSessionRepository workoutSessionRepository,
            List<VolumeCalculationStrategy> strategies
    ) {
        this.workoutSessionRepository = Objects.requireNonNull(workoutSessionRepository, "workoutSessionRepository");
        this.strategiesByType = indexStrategies(strategies);
    }

    @Transactional
    public WorkoutSession createWorkoutSession(String title, WorkoutType workoutType, LocalDate sessionDate) {
        WorkoutSession session = WorkoutSession.create(title, workoutType, sessionDate);
        return workoutSessionRepository.save(session);
    }

    @Transactional
    public WorkoutSession addExerciseEntry(UUID sessionId, ExerciseEntry entry) {
        WorkoutSession session = findSessionOrThrow(sessionId);
        session.addEntry(entry);
        return workoutSessionRepository.save(session);
    }

    @Transactional
    public WorkoutSession completeWorkoutSession(UUID sessionId) {
        WorkoutSession session = findSessionOrThrow(sessionId);
        VolumeCalculationStrategy strategy = resolveStrategy(session.getWorkoutType());
        session.complete(strategy);
        return workoutSessionRepository.save(session);
    }

    @Transactional(readOnly = true)
    public List<WorkoutSession> listWorkoutSessions(WorkoutType workoutType, MuscleGroup muscleGroup) {
        if (workoutType == null && muscleGroup == null) {
            return workoutSessionRepository.findAll();
        }
        return workoutSessionRepository.findByFilters(workoutType, muscleGroup);
    }

    private WorkoutSession findSessionOrThrow(UUID sessionId) {
        Objects.requireNonNull(sessionId, "sessionId");
        return workoutSessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Workout session not found: " + sessionId));
    }

    private VolumeCalculationStrategy resolveStrategy(WorkoutType workoutType) {
        VolumeCalculationStrategy strategy = strategiesByType.get(workoutType);
        if (strategy == null) {
            throw new IllegalStateException("No VolumeCalculationStrategy registered for type: " + workoutType);
        }
        return strategy;
    }

    private static Map<WorkoutType, VolumeCalculationStrategy> indexStrategies(
            List<VolumeCalculationStrategy> strategies
    ) {
        Objects.requireNonNull(strategies, "strategies");
        EnumMap<WorkoutType, VolumeCalculationStrategy> indexed = new EnumMap<>(WorkoutType.class);

        for (VolumeCalculationStrategy strategy : strategies) {
            WorkoutType type = Objects.requireNonNull(strategy.supportedType(), "strategy.supportedType()");
            VolumeCalculationStrategy existing = indexed.putIfAbsent(type, strategy);
            if (existing != null) {
                throw new IllegalStateException("Duplicate VolumeCalculationStrategy registered for type: " + type);
            }
        }

        for (WorkoutType type : WorkoutType.values()) {
            if (!indexed.containsKey(type)) {
                throw new IllegalStateException("Missing VolumeCalculationStrategy registration for type: " + type);
            }
        }

        return Map.copyOf(indexed);
    }
}
