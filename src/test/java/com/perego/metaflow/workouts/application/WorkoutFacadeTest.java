package com.perego.metaflow.workouts.application;

import com.perego.metaflow.shared.exception.ResourceNotFoundException;
import com.perego.metaflow.workouts.domain.model.ExerciseEntry;
import com.perego.metaflow.workouts.domain.model.MuscleGroup;
import com.perego.metaflow.workouts.domain.model.WorkoutSession;
import com.perego.metaflow.workouts.domain.model.WorkoutStatus;
import com.perego.metaflow.workouts.domain.model.WorkoutType;
import com.perego.metaflow.workouts.domain.repository.WorkoutSessionRepository;
import com.perego.metaflow.workouts.domain.strategy.CardioVolumeStrategy;
import com.perego.metaflow.workouts.domain.strategy.HypertrophyVolumeStrategy;
import com.perego.metaflow.workouts.domain.strategy.StrengthVolumeStrategy;
import com.perego.metaflow.workouts.domain.strategy.VolumeCalculationStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkoutFacadeTest {

    @Mock
    private WorkoutSessionRepository workoutSessionRepository;

    private WorkoutFacade workoutFacade;

    @BeforeEach
    void setUp() {
        List<VolumeCalculationStrategy> strategies = List.of(
                new HypertrophyVolumeStrategy(),
                new StrengthVolumeStrategy(),
                new CardioVolumeStrategy()
        );
        workoutFacade = new WorkoutFacade(workoutSessionRepository, strategies);
    }

    @Test
    void constructorShouldFailFastWhenStrategiesAreMissingOrDuplicated() {
        List<VolumeCalculationStrategy> missing = List.of(new HypertrophyVolumeStrategy());
        assertThrows(IllegalStateException.class,
                () -> new WorkoutFacade(workoutSessionRepository, missing));

        List<VolumeCalculationStrategy> duplicated = List.of(
                new HypertrophyVolumeStrategy(),
                new HypertrophyVolumeStrategy(),
                new StrengthVolumeStrategy(),
                new CardioVolumeStrategy()
        );
        assertThrows(IllegalStateException.class,
                () -> new WorkoutFacade(workoutSessionRepository, duplicated));
    }

    @Test
    void createAddAndCompleteSessionShouldDispatchMatchingStrategy() {
        WorkoutSession session = WorkoutSession.create("Strength A", WorkoutType.STRENGTH, LocalDate.of(2026, 12, 19));
        when(workoutSessionRepository.findById(session.getId())).thenReturn(Optional.of(session));
        when(workoutSessionRepository.save(any(WorkoutSession.class))).thenAnswer(inv -> inv.getArgument(0));

        ExerciseEntry entry = new ExerciseEntry("Squat", MuscleGroup.LEGS, 3, 5, new BigDecimal("100"), null);
        WorkoutSession updated = workoutFacade.addExerciseEntry(session.getId(), entry);
        assertEquals(WorkoutStatus.IN_PROGRESS, updated.getStatus());

        WorkoutSession completed = workoutFacade.completeWorkoutSession(session.getId());
        assertEquals(WorkoutStatus.COMPLETED, completed.getStatus());
        assertEquals(new BigDecimal("1800.00"), completed.getTotalVolumeKg());
    }

    @Test
    void addExerciseEntryShouldThrowNotFoundWhenSessionDoesNotExist() {
        UUID missingId = UUID.randomUUID();
        when(workoutSessionRepository.findById(missingId)).thenReturn(Optional.empty());
        ExerciseEntry entry = new ExerciseEntry("Bench", MuscleGroup.CHEST, 3, 10, new BigDecimal("60"), null);

        assertThrows(ResourceNotFoundException.class, () -> workoutFacade.addExerciseEntry(missingId, entry));
    }

    @Test
    void listWorkoutSessionsShouldSwitchBetweenFindAllAndFilteredQuery() {
        when(workoutSessionRepository.findAll()).thenReturn(List.of());
        when(workoutSessionRepository.findByFilters(WorkoutType.CARDIO, MuscleGroup.CARDIO)).thenReturn(List.of());

        workoutFacade.listWorkoutSessions(null, null);
        workoutFacade.listWorkoutSessions(WorkoutType.CARDIO, MuscleGroup.CARDIO);

        verify(workoutSessionRepository).findAll();
        verify(workoutSessionRepository).findByFilters(WorkoutType.CARDIO, MuscleGroup.CARDIO);
    }
}