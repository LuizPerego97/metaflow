package com.perego.metaflow.workouts.domain.strategy;

import com.perego.metaflow.workouts.domain.model.DomainException;
import com.perego.metaflow.workouts.domain.model.DomainPreconditions;
import com.perego.metaflow.workouts.domain.model.ExerciseEntry;
import com.perego.metaflow.workouts.domain.model.WorkoutSession;

import java.math.BigDecimal;

/**
 * Shared validation and aggregation template for concrete {@link VolumeCalculationStrategy} implementations.
 */
abstract class AbstractVolumeCalculationStrategy implements VolumeCalculationStrategy {

    @Override
    public final BigDecimal calculateTotalVolume(WorkoutSession session) {
        DomainPreconditions.requireNonNull(session, "session");
        if (session.getWorkoutType() != supportedType()) {
            throw new DomainException(
                    "Strategy " + getClass().getSimpleName()
                            + " only supports " + supportedType()
                            + " sessions, got " + session.getWorkoutType() + "."
            );
        }

        return session.getEntries().stream()
                .map(this::calculateEntryVolume)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    protected abstract BigDecimal calculateEntryVolume(ExerciseEntry entry);
}
