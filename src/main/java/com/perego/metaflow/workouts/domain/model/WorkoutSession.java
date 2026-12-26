package com.perego.metaflow.workouts.domain.model;

import com.perego.metaflow.shared.domain.DomainException;
import com.perego.metaflow.shared.domain.DomainPreconditions;
import com.perego.metaflow.workouts.domain.strategy.VolumeCalculationStrategy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Aggregate Root governing workout execution lifecycle, exercise entries, and total volume calculation.
 */
public class WorkoutSession {

    private static final int VOLUME_SCALE = 2;

    private final UUID id;
    private final String title;
    private final WorkoutType workoutType;
    private final LocalDate sessionDate;
    private final List<ExerciseEntry> entries;

    private WorkoutStatus status;
    private BigDecimal totalVolumeKg;

    private WorkoutSession(
            UUID id,
            String title,
            WorkoutType workoutType,
            WorkoutStatus status,
            LocalDate sessionDate,
            BigDecimal totalVolumeKg,
            List<ExerciseEntry> entries
    ) {
        this.id = DomainPreconditions.requireNonNull(id, "id");
        this.title = DomainPreconditions.requireNonBlank(title, "title");
        this.workoutType = DomainPreconditions.requireNonNull(workoutType, "workoutType");
        this.status = DomainPreconditions.requireNonNull(status, "status");
        this.sessionDate = DomainPreconditions.requireNonNull(sessionDate, "sessionDate");
        this.totalVolumeKg = DomainPreconditions.requireNonNegative(totalVolumeKg, "totalVolumeKg");
        DomainPreconditions.requireNonNull(entries, "entries");
        this.entries = new ArrayList<>(entries);
    }

    /**
     * Creates a new workout session. Every new session starts in {@link WorkoutStatus#PLANNED}.
     */
    public static WorkoutSession create(String title, WorkoutType workoutType, LocalDate sessionDate) {
        return new WorkoutSession(
                UUID.randomUUID(),
                title,
                workoutType,
                WorkoutStatus.PLANNED,
                sessionDate,
                BigDecimal.ZERO,
                List.of()
        );
    }

    /**
     * Reconstitutes an existing workout session from persistence.
     */
    public static WorkoutSession reconstitute(
            UUID id,
            String title,
            WorkoutType workoutType,
            WorkoutStatus status,
            LocalDate sessionDate,
            BigDecimal totalVolumeKg,
            List<ExerciseEntry> entries
    ) {
        return new WorkoutSession(id, title, workoutType, status, sessionDate, totalVolumeKg, entries);
    }

    /**
     * Appends an exercise entry to the session and advances status from PLANNED to IN_PROGRESS.
     */
    public void addEntry(ExerciseEntry entry) {
        ensureMutable();
        DomainPreconditions.requireNonNull(entry, "entry");
        this.entries.add(entry);
        if (this.status == WorkoutStatus.PLANNED) {
            this.status = WorkoutStatus.IN_PROGRESS;
        }
    }

    /**
     * Updates an existing exercise entry at the given position while the session is not completed.
     */
    public void updateEntry(int index, ExerciseEntry updatedEntry) {
        ensureMutable();
        DomainPreconditions.requireNonNull(updatedEntry, "updatedEntry");
        if (index < 0 || index >= this.entries.size()) {
            throw new DomainException("Exercise entry index out of bounds: " + index);
        }
        this.entries.set(index, updatedEntry);
    }

    /**
     * Completes the session after validating at least one exercise exists, delegating total volume
     * calculation to the provided {@link VolumeCalculationStrategy}.
     */
    public void complete(VolumeCalculationStrategy strategy) {
        ensureMutable();
        DomainPreconditions.requireNonNull(strategy, "strategy");
        if (this.entries.isEmpty()) {
            throw new DomainException("Cannot complete a workout session without at least one exercise entry.");
        }
        if (strategy.supportedType() != this.workoutType) {
            throw new DomainException(
                    "Strategy for " + strategy.supportedType()
                            + " cannot calculate volume for workout type " + this.workoutType + "."
            );
        }

        BigDecimal calculated = DomainPreconditions.requireNonNegative(
                strategy.calculateTotalVolume(this),
                "calculatedVolume"
        );
        this.totalVolumeKg = calculated.setScale(VOLUME_SCALE, RoundingMode.HALF_UP);
        this.status = WorkoutStatus.COMPLETED;
    }

    public boolean containsMuscleGroup(MuscleGroup muscleGroup) {
        DomainPreconditions.requireNonNull(muscleGroup, "muscleGroup");
        return this.entries.stream().anyMatch(entry -> entry.muscleGroup() == muscleGroup);
    }

    private void ensureMutable() {
        if (this.status == WorkoutStatus.COMPLETED) {
            throw new DomainException("Completed workout sessions cannot be modified.");
        }
    }

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public WorkoutType getWorkoutType() {
        return workoutType;
    }

    public WorkoutStatus getStatus() {
        return status;
    }

    public LocalDate getSessionDate() {
        return sessionDate;
    }

    public BigDecimal getTotalVolumeKg() {
        return totalVolumeKg;
    }

    public List<ExerciseEntry> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof WorkoutSession that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
