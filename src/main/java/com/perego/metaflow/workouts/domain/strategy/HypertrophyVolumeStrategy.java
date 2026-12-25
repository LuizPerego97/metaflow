package com.perego.metaflow.workouts.domain.strategy;

import com.perego.metaflow.workouts.domain.model.ExerciseEntry;
import com.perego.metaflow.workouts.domain.model.WorkoutType;

import java.math.BigDecimal;

/**
 * Volume calculation strategy for hypertrophy sessions using classic mechanical tonnage
 * (sets * reps * weightKg).
 */
public class HypertrophyVolumeStrategy extends AbstractVolumeCalculationStrategy {

    @Override
    public WorkoutType supportedType() {
        return WorkoutType.HYPERTROPHY;
    }

    @Override
    protected BigDecimal calculateEntryVolume(ExerciseEntry entry) {
        return entry.rawVolumeKg();
    }
}
