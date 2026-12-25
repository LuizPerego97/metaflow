package com.perego.metaflow.workouts.domain.strategy;

import com.perego.metaflow.workouts.domain.model.DomainException;
import com.perego.metaflow.workouts.domain.model.ExerciseEntry;
import com.perego.metaflow.workouts.domain.model.MuscleGroup;
import com.perego.metaflow.workouts.domain.model.WorkoutSession;
import com.perego.metaflow.workouts.domain.model.WorkoutType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VolumeCalculationStrategyTest {

    private static final LocalDate DATE = LocalDate.of(2026, 12, 19);

    @Test
    void hypertrophyStrategyShouldCalculateClassicTonnage() {
        WorkoutSession session = WorkoutSession.create("Hypertrophy Push", WorkoutType.HYPERTROPHY, DATE);
        session.addEntry(new ExerciseEntry("Bench Press", MuscleGroup.CHEST, 4, 10, new BigDecimal("80"), null));
        session.addEntry(new ExerciseEntry("Triceps Pushdown", MuscleGroup.TRICEPS, 3, 12, new BigDecimal("25"), null));

        VolumeCalculationStrategy strategy = new HypertrophyVolumeStrategy();

        assertEquals(WorkoutType.HYPERTROPHY, strategy.supportedType());
        assertEquals(0, new BigDecimal("4100").compareTo(strategy.calculateTotalVolume(session)));
    }

    @Test
    void strengthStrategyShouldApplyIntensityMultiplierOnlyToHeavyLowRepSets() {
        WorkoutSession session = WorkoutSession.create("Strength Day", WorkoutType.STRENGTH, DATE);
        // Heavy low-rep (5 reps, 100kg): 3 * 5 * 100 * 1.20 = 1800
        session.addEntry(new ExerciseEntry("Deadlift", MuscleGroup.BACK, 3, 5, new BigDecimal("100"), null));
        // Higher-rep accessory (8 reps, 50kg): 3 * 8 * 50 = 1200
        session.addEntry(new ExerciseEntry("Barbell Row", MuscleGroup.BACK, 3, 8, new BigDecimal("50"), null));

        VolumeCalculationStrategy strategy = new StrengthVolumeStrategy();

        assertEquals(WorkoutType.STRENGTH, strategy.supportedType());
        assertEquals(0, new BigDecimal("3000").compareTo(strategy.calculateTotalVolume(session)));
    }

    @Test
    void cardioStrategyShouldUseEffortFactorForBodyweightAndTonnageForLoadedWork() {
        WorkoutSession session = WorkoutSession.create("Conditioning", WorkoutType.CARDIO, DATE);
        // Bodyweight (0kg): 5 * 2 * 10 = 100
        session.addEntry(new ExerciseEntry("Sprint Intervals", MuscleGroup.CARDIO, 5, 2, BigDecimal.ZERO, null));
        // Loaded carry (40kg): 4 * 1 * 40 = 160
        session.addEntry(new ExerciseEntry("Farmers Walk", MuscleGroup.CORE, 4, 1, new BigDecimal("40"), null));

        VolumeCalculationStrategy strategy = new CardioVolumeStrategy();

        assertEquals(WorkoutType.CARDIO, strategy.supportedType());
        assertEquals(0, new BigDecimal("260").compareTo(strategy.calculateTotalVolume(session)));
    }

    @Test
    void strategyShouldRejectMismatchedWorkoutType() {
        WorkoutSession session = WorkoutSession.create("Cardio", WorkoutType.CARDIO, DATE);
        VolumeCalculationStrategy hypertrophyStrategy = new HypertrophyVolumeStrategy();

        assertThrows(DomainException.class, () -> hypertrophyStrategy.calculateTotalVolume(session));
    }
}
