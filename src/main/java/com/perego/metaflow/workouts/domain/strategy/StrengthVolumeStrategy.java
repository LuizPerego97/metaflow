package com.perego.metaflow.workouts.domain.strategy;

import com.perego.metaflow.workouts.domain.model.ExerciseEntry;
import com.perego.metaflow.workouts.domain.model.WorkoutType;

import java.math.BigDecimal;

/**
 * Volume calculation strategy for strength sessions. Applies a neural-intensity multiplier
 * to heavy low-rep sets (1 to 5 reps with external load).
 */
public class StrengthVolumeStrategy extends AbstractVolumeCalculationStrategy {

    private static final int HEAVY_STRENGTH_MAX_REPS = 5;
    private static final BigDecimal HEAVY_INTENSITY_FACTOR = new BigDecimal("1.20");

    @Override
    public WorkoutType supportedType() {
        return WorkoutType.STRENGTH;
    }

    @Override
    protected BigDecimal calculateEntryVolume(ExerciseEntry entry) {
        BigDecimal baseVolume = entry.rawVolumeKg();
        boolean isHeavyLowRepSet = entry.reps() > 0
                && entry.reps() <= HEAVY_STRENGTH_MAX_REPS
                && entry.weightKg().compareTo(BigDecimal.ZERO) > 0;

        return isHeavyLowRepSet ? baseVolume.multiply(HEAVY_INTENSITY_FACTOR) : baseVolume;
    }
}
