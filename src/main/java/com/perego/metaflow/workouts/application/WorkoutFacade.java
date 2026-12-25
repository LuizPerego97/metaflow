package com.perego.metaflow.workouts.application;

import com.perego.metaflow.shared.exception.ConflictException;
import com.perego.metaflow.shared.exception.InvalidRequestException;
import com.perego.metaflow.shared.exception.ResourceNotFoundException;
import com.perego.metaflow.workouts.domain.model.BodyMeasurement;
import com.perego.metaflow.workouts.domain.model.DomainException;
import com.perego.metaflow.workouts.domain.model.ExerciseEntry;
import com.perego.metaflow.workouts.domain.model.MuscleGroup;
import com.perego.metaflow.workouts.domain.model.WorkoutSession;
import com.perego.metaflow.workouts.domain.model.WorkoutType;
import com.perego.metaflow.workouts.domain.repository.BodyMeasurementRepository;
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
 * Application Facade coordinating workout session lifecycle, strategy dispatch,
 * body measurement registration, and evolution summary computation.
 *
 * <p>Business rules and invariants remain inside the pure domain layer; this class
 * focuses strictly on transaction boundaries, repository orchestration, and strategy lookup.</p>
 */
@Service
public class WorkoutFacade {

    private final WorkoutSessionRepository workoutSessionRepository;
    private final BodyMeasurementRepository bodyMeasurementRepository;
    private final Map<WorkoutType, VolumeCalculationStrategy> strategiesByType;

    public WorkoutFacade(
            WorkoutSessionRepository workoutSessionRepository,
            BodyMeasurementRepository bodyMeasurementRepository,
            List<VolumeCalculationStrategy> strategies
    ) {
        this.workoutSessionRepository = Objects.requireNonNull(workoutSessionRepository, "workoutSessionRepository");
        this.bodyMeasurementRepository = Objects.requireNonNull(bodyMeasurementRepository, "bodyMeasurementRepository");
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

    @Transactional
    public BodyMeasurement recordBodyMeasurement(RecordMeasurementCommand command) {
        Objects.requireNonNull(command, "command");
        BodyMeasurement measurement = BodyMeasurement.record(
                command.recordedAt(),
                command.weightKg(),
                command.heightMeters(),
                command.waistCm(),
                command.chestCm(),
                command.armCm(),
                command.thighCm(),
                command.bodyFatPercentage(),
                command.notes()
        );

        boolean duplicateExists = bodyMeasurementRepository.findByRecordedAt(measurement.getRecordedAt()).stream()
                .anyMatch(existing -> existing.hasSameValuesAs(measurement));
        if (duplicateExists) {
            throw new ConflictException("An identical body measurement already exists.");
        }

        return bodyMeasurementRepository.save(measurement);
    }

    @Transactional(readOnly = true)
    public List<BodyMeasurement> listBodyMeasurements() {
        return bodyMeasurementRepository.findAllOrderByRecordedAtAsc();
    }

    @Transactional(readOnly = true)
    public EvolutionSummary getEvolutionSummary(LocalDate from, LocalDate to) {
        boolean hasPeriod = from != null || to != null;
        if (hasPeriod) {
            if (from == null || to == null) {
                throw new InvalidRequestException("Both 'from' and 'to' parameters must be provided together.");
            }
            if (from.isAfter(to)) {
                throw new InvalidRequestException("The 'from' date must not be after the 'to' date.");
            }

            List<BodyMeasurement> periodMeasurements =
                    bodyMeasurementRepository.findByRecordedAtBetweenOrderByRecordedAtAsc(from, to);
            if (periodMeasurements.size() < 2) {
                throw new DomainException(
                        "At least two body measurements are required in the selected period to calculate evolution."
                );
            }

            BodyMeasurement start = periodMeasurements.getFirst();
            BodyMeasurement end = periodMeasurements.getLast();
            return new EvolutionSummary(from, to, start, end, end.compareWith(start));
        }

        List<BodyMeasurement> history = bodyMeasurementRepository.findAllOrderByRecordedAtAsc();
        if (history.size() < 2) {
            throw new DomainException(
                    "At least two body measurements are required to calculate evolution."
            );
        }

        BodyMeasurement start = history.get(history.size() - 2);
        BodyMeasurement end = history.getLast();
        return new EvolutionSummary(
                start.getRecordedAt(),
                end.getRecordedAt(),
                start,
                end,
                end.compareWith(start)
        );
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
