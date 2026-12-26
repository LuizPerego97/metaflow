package com.perego.metaflow.workouts.domain.model;

import com.perego.metaflow.shared.domain.DomainException;
import com.perego.metaflow.workouts.domain.strategy.CardioVolumeStrategy;
import com.perego.metaflow.workouts.domain.strategy.HypertrophyVolumeStrategy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkoutSessionTest {

    private static final LocalDate SESSION_DATE = LocalDate.of(2026, 12, 19);

    @Test
    void createShouldStartAsPlannedWithZeroVolumeAndEmptyEntries() {
        WorkoutSession session = WorkoutSession.create("Upper Body A", WorkoutType.HYPERTROPHY, SESSION_DATE);

        assertNotNull(session.getId());
        assertEquals("Upper Body A", session.getTitle());
        assertEquals(WorkoutType.HYPERTROPHY, session.getWorkoutType());
        assertEquals(WorkoutStatus.PLANNED, session.getStatus());
        assertEquals(SESSION_DATE, session.getSessionDate());
        assertEquals(0, BigDecimal.ZERO.compareTo(session.getTotalVolumeKg()));
        assertTrue(session.getEntries().isEmpty());
    }

    @Test
    void addEntryShouldTransitionFromPlannedToInProgress() {
        WorkoutSession session = WorkoutSession.create("Upper Body A", WorkoutType.HYPERTROPHY, SESSION_DATE);
        ExerciseEntry benchPress = new ExerciseEntry("Bench Press", MuscleGroup.CHEST, 4, 10, new BigDecimal("80.00"), "  Controlled tempo  ");

        session.addEntry(benchPress);

        assertEquals(WorkoutStatus.IN_PROGRESS, session.getStatus());
        assertEquals(1, session.getEntries().size());
        assertEquals("Controlled tempo", session.getEntries().getFirst().notes());
        assertTrue(session.containsMuscleGroup(MuscleGroup.CHEST));
        assertFalse(session.containsMuscleGroup(MuscleGroup.LEGS));
    }

    @Test
    void getEntriesShouldBeUnmodifiable() {
        WorkoutSession session = WorkoutSession.create("Push Day", WorkoutType.HYPERTROPHY, SESSION_DATE);
        ExerciseEntry entry = new ExerciseEntry("Overhead Press", MuscleGroup.SHOULDERS, 3, 12, new BigDecimal("40"), null);

        assertThrows(UnsupportedOperationException.class, () -> session.getEntries().add(entry));
    }

    @Test
    void updateEntryShouldReplaceEntryAtIndexAndRejectOutOfBounds() {
        WorkoutSession session = WorkoutSession.create("Leg Day", WorkoutType.HYPERTROPHY, SESSION_DATE);
        session.addEntry(new ExerciseEntry("Squat", MuscleGroup.LEGS, 4, 8, new BigDecimal("100"), null));

        ExerciseEntry updated = new ExerciseEntry("Back Squat", MuscleGroup.LEGS, 4, 10, new BigDecimal("105"), "PR");
        session.updateEntry(0, updated);

        assertEquals("Back Squat", session.getEntries().getFirst().exerciseName());
        assertThrows(DomainException.class, () -> session.updateEntry(1, updated));
        assertThrows(DomainException.class, () -> session.updateEntry(-1, updated));
    }

    @Test
    void completeShouldFailWhenNoEntriesExist() {
        WorkoutSession session = WorkoutSession.create("Empty", WorkoutType.HYPERTROPHY, SESSION_DATE);

        assertThrows(DomainException.class, () -> session.complete(new HypertrophyVolumeStrategy()));
    }

    @Test
    void completeShouldFailWhenStrategyTypeDoesNotMatch() {
        WorkoutSession session = WorkoutSession.create("Upper", WorkoutType.HYPERTROPHY, SESSION_DATE);
        session.addEntry(new ExerciseEntry("Bench Press", MuscleGroup.CHEST, 3, 10, new BigDecimal("60"), null));

        assertThrows(DomainException.class, () -> session.complete(new CardioVolumeStrategy()));
    }

    @Test
    void completedSessionShouldRejectFurtherMutations() {
        WorkoutSession session = WorkoutSession.create("Upper", WorkoutType.HYPERTROPHY, SESSION_DATE);
        ExerciseEntry entry = new ExerciseEntry("Row", MuscleGroup.BACK, 4, 10, new BigDecimal("70"), null);
        session.addEntry(entry);

        session.complete(new HypertrophyVolumeStrategy());

        assertEquals(WorkoutStatus.COMPLETED, session.getStatus());
        assertEquals(new BigDecimal("2800.00"), session.getTotalVolumeKg());
        assertThrows(DomainException.class, () -> session.addEntry(entry));
        assertThrows(DomainException.class, () -> session.updateEntry(0, entry));
        assertThrows(DomainException.class, () -> session.complete(new HypertrophyVolumeStrategy()));
    }

    @Test
    void exerciseEntryShouldValidatePositiveSetsAndRepsAllowZeroWeightAndCalculateRawVolume() {
        ExerciseEntry bodyweight = new ExerciseEntry("  Pull Up  ", MuscleGroup.BACK, 3, 10, BigDecimal.ZERO, "   ");
        assertEquals("Pull Up", bodyweight.exerciseName());
        assertEquals(0, BigDecimal.ZERO.compareTo(bodyweight.rawVolumeKg()));
        assertNull(bodyweight.notes());

        ExerciseEntry weighted = new ExerciseEntry("Bench Press", MuscleGroup.CHEST, 4, 10, new BigDecimal("80.00"), "Main");
        assertEquals(0, new BigDecimal("3200.00").compareTo(weighted.rawVolumeKg()));

        assertThrows(DomainException.class, () -> new ExerciseEntry("  ", MuscleGroup.CHEST, 3, 10, BigDecimal.ONE, null));
        assertThrows(DomainException.class, () -> new ExerciseEntry("Curl", MuscleGroup.BICEPS, 0, 10, BigDecimal.ONE, null));
        assertThrows(DomainException.class, () -> new ExerciseEntry("Curl", MuscleGroup.BICEPS, 3, 0, BigDecimal.ONE, null));
        assertThrows(DomainException.class, () -> new ExerciseEntry("Curl", MuscleGroup.BICEPS, -1, 10, BigDecimal.ONE, null));
        assertThrows(DomainException.class, () -> new ExerciseEntry("Curl", MuscleGroup.BICEPS, 3, -1, BigDecimal.ONE, null));
        assertThrows(DomainException.class, () -> new ExerciseEntry("Curl", MuscleGroup.BICEPS, 3, 10, new BigDecimal("-0.5"), null));
    }
}
