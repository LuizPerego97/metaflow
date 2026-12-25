package com.perego.metaflow.workouts.domain.strategy;

import com.perego.metaflow.workouts.domain.model.ExerciseEntry;
import com.perego.metaflow.workouts.domain.model.WorkoutType;

import java.math.BigDecimal;

/**
 * Volume/effort calculation strategy for cardio sessions. Uses loaded tonnage when external weight
 * is present, or applies a standardized bodyweight effort factor per interval/minute unit.
 */
public class CardioVolumeStrategy extends AbstractVolumeCalculationStrategy {

    private static final BigDecimal BODYWEIGHT_EFFORT_FACTOR = new BigDecimal("10.00");

    @Override
    public WorkoutType supportedType() {
        return WorkoutType.CARDIO;
    }

    @Override
    protected BigDecimal calculateEntryVolume(ExerciseEntry entry) {
        if (entry.weightKg().compareTo(BigDecimal.ZERO) > 0) {
            return entry.rawVolumeKg();
        }
        return BigDecimal.valueOf((long) entry.sets() * entry.reps())
                .multiply(BODYWEIGHT_EFFORT_FACTOR);
    }
}
