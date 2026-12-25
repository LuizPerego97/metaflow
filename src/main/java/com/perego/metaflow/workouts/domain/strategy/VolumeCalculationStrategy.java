package com.perego.metaflow.workouts.domain.strategy;

import com.perego.metaflow.workouts.domain.model.WorkoutSession;
import com.perego.metaflow.workouts.domain.model.WorkoutType;

import java.math.BigDecimal;

/**
 * Strategy contract for calculating total session volume or effort score based on workout modality.
 */
public interface VolumeCalculationStrategy {

    WorkoutType supportedType();

    BigDecimal calculateTotalVolume(WorkoutSession session);
}
