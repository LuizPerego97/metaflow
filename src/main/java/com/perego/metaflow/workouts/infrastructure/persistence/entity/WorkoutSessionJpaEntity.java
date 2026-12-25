package com.perego.metaflow.workouts.infrastructure.persistence.entity;

import com.perego.metaflow.workouts.domain.model.WorkoutStatus;
import com.perego.metaflow.workouts.domain.model.WorkoutType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * JPA entity mapping for the {@code WorkoutSession} aggregate root.
 * The primary key is assigned by the domain layer (no {@code @GeneratedValue}).
 */
@Entity
@Table(name = "workout_sessions")
public class WorkoutSessionJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "workout_type", nullable = false, length = 30)
    private WorkoutType workoutType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private WorkoutStatus status;

    @Column(name = "session_date", nullable = false)
    private LocalDate sessionDate;

    @Column(name = "total_volume_kg", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalVolumeKg;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "workout_exercise_entries",
            joinColumns = @JoinColumn(name = "workout_session_id", nullable = false)
    )
    @OrderColumn(name = "entry_order")
    private List<ExerciseEntryEmbeddable> entries = new ArrayList<>();

    protected WorkoutSessionJpaEntity() {
        // Required by JPA
    }

    public WorkoutSessionJpaEntity(
            UUID id,
            String title,
            WorkoutType workoutType,
            WorkoutStatus status,
            LocalDate sessionDate,
            BigDecimal totalVolumeKg,
            List<ExerciseEntryEmbeddable> entries
    ) {
        this.id = id;
        this.title = title;
        this.workoutType = workoutType;
        this.status = status;
        this.sessionDate = sessionDate;
        this.totalVolumeKg = totalVolumeKg;
        this.entries = new ArrayList<>(entries);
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

    public List<ExerciseEntryEmbeddable> getEntries() {
        return entries;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof WorkoutSessionJpaEntity that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
