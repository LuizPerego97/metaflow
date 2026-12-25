package com.perego.metaflow.workouts.application;

import com.perego.metaflow.shared.exception.ConflictException;
import com.perego.metaflow.shared.exception.InvalidRequestException;
import com.perego.metaflow.shared.exception.ResourceNotFoundException;
import com.perego.metaflow.workouts.domain.model.BodyMeasurement;
import com.perego.metaflow.workouts.domain.model.DomainException;
import com.perego.metaflow.workouts.domain.model.ExerciseEntry;
import com.perego.metaflow.workouts.domain.model.MuscleGroup;
import com.perego.metaflow.workouts.domain.model.WorkoutSession;
import com.perego.metaflow.workouts.domain.model.WorkoutStatus;
import com.perego.metaflow.workouts.domain.model.WorkoutType;
import com.perego.metaflow.workouts.domain.repository.BodyMeasurementRepository;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkoutFacadeTest {

    @Mock
    private WorkoutSessionRepository workoutSessionRepository;

    @Mock
    private BodyMeasurementRepository bodyMeasurementRepository;

    private WorkoutFacade workoutFacade;

    @BeforeEach
    void setUp() {
        List<VolumeCalculationStrategy> strategies = List.of(
                new HypertrophyVolumeStrategy(),
                new StrengthVolumeStrategy(),
                new CardioVolumeStrategy()
        );
        workoutFacade = new WorkoutFacade(workoutSessionRepository, bodyMeasurementRepository, strategies);
    }

    @Test
    void constructorShouldFailFastWhenStrategiesAreMissingOrDuplicated() {
        List<VolumeCalculationStrategy> missing = List.of(new HypertrophyVolumeStrategy());
        assertThrows(IllegalStateException.class,
                () -> new WorkoutFacade(workoutSessionRepository, bodyMeasurementRepository, missing));

        List<VolumeCalculationStrategy> duplicated = List.of(
                new HypertrophyVolumeStrategy(),
                new HypertrophyVolumeStrategy(),
                new StrengthVolumeStrategy(),
                new CardioVolumeStrategy()
        );
        assertThrows(IllegalStateException.class,
                () -> new WorkoutFacade(workoutSessionRepository, bodyMeasurementRepository, duplicated));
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

    @Test
    void recordBodyMeasurementShouldRejectExactDuplicateAndAcceptDifferentValues() {
        LocalDate date = LocalDate.of(2026, 12, 10);
        BodyMeasurement existing = measurement(date, "82.00", "86.00", "Morning");
        when(bodyMeasurementRepository.findByRecordedAt(date)).thenReturn(List.of(existing));

        RecordMeasurementCommand duplicate = command(date, "82.0", "86.0", "Morning");
        assertThrows(ConflictException.class, () -> workoutFacade.recordBodyMeasurement(duplicate));
        verify(bodyMeasurementRepository, never()).save(any(BodyMeasurement.class));

        when(bodyMeasurementRepository.save(any(BodyMeasurement.class))).thenAnswer(inv -> inv.getArgument(0));
        RecordMeasurementCommand differentNotes = command(date, "82.00", "86.00", "Evening");
        assertNotNull(workoutFacade.recordBodyMeasurement(differentNotes));

        RecordMeasurementCommand differentDate = command(date.plusDays(1), "82.00", "86.00", "Morning");
        when(bodyMeasurementRepository.findByRecordedAt(date.plusDays(1))).thenReturn(List.of());
        assertNotNull(workoutFacade.recordBodyMeasurement(differentDate));
    }

    @Test
    void listBodyMeasurementsShouldReturnOrderedHistory() {
        BodyMeasurement first = measurement(LocalDate.of(2026, 11, 1), "85.00", "90.00", null);
        BodyMeasurement second = measurement(LocalDate.of(2026, 12, 1), "82.00", "86.00", null);
        when(bodyMeasurementRepository.findAllOrderByRecordedAtAsc()).thenReturn(List.of(first, second));

        List<BodyMeasurement> result = workoutFacade.listBodyMeasurements();

        assertEquals(List.of(first, second), result);
    }

    @Test
    void getEvolutionSummaryWithoutPeriodShouldCompareTwoMostRecentMeasurements() {
        BodyMeasurement first = measurement(LocalDate.of(2026, 10, 1), "90.00", "94.00", null);
        BodyMeasurement second = measurement(LocalDate.of(2026, 11, 1), "87.00", "91.00", null);
        BodyMeasurement third = measurement(LocalDate.of(2026, 12, 1), "85.50", "89.00", null);
        when(bodyMeasurementRepository.findAllOrderByRecordedAtAsc()).thenReturn(List.of(first, second, third));

        EvolutionSummary summary = workoutFacade.getEvolutionSummary(null, null);

        assertEquals(second.getRecordedAt(), summary.from());
        assertEquals(third.getRecordedAt(), summary.to());
        assertEquals(second, summary.startMeasurement());
        assertEquals(third, summary.endMeasurement());
        assertEquals(new BigDecimal("-1.50"), summary.delta().weightDeltaKg());
        assertEquals(new BigDecimal("-2.00"), summary.delta().waistDeltaCm());
    }

    @Test
    void getEvolutionSummaryWithPeriodShouldCompareFirstAndLastInclusive() {
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 24);
        BodyMeasurement start = measurement(from, "88.00", "92.00", null);
        BodyMeasurement middle = measurement(LocalDate.of(2026, 12, 12), "86.50", "90.00", null);
        BodyMeasurement end = measurement(to, "85.00", "88.50", null);
        when(bodyMeasurementRepository.findByRecordedAtBetweenOrderByRecordedAtAsc(from, to))
                .thenReturn(List.of(start, middle, end));

        EvolutionSummary summary = workoutFacade.getEvolutionSummary(from, to);

        assertEquals(from, summary.from());
        assertEquals(to, summary.to());
        assertEquals(start, summary.startMeasurement());
        assertEquals(end, summary.endMeasurement());
        assertEquals(new BigDecimal("-3.00"), summary.delta().weightDeltaKg());
        assertEquals(new BigDecimal("-3.50"), summary.delta().waistDeltaCm());
    }

    @Test
    void getEvolutionSummaryShouldValidatePeriodAndMinimumCount() {
        LocalDate d1 = LocalDate.of(2026, 12, 1);
        LocalDate d2 = LocalDate.of(2026, 12, 24);

        assertThrows(InvalidRequestException.class, () -> workoutFacade.getEvolutionSummary(d1, null));
        assertThrows(InvalidRequestException.class, () -> workoutFacade.getEvolutionSummary(null, d2));
        assertThrows(InvalidRequestException.class, () -> workoutFacade.getEvolutionSummary(d2, d1));

        when(bodyMeasurementRepository.findAllOrderByRecordedAtAsc()).thenReturn(List.of(measurement(d1, "85.00", "90.00", null)));
        assertThrows(DomainException.class, () -> workoutFacade.getEvolutionSummary(null, null));

        when(bodyMeasurementRepository.findByRecordedAtBetweenOrderByRecordedAtAsc(d1, d2)).thenReturn(List.of());
        assertThrows(DomainException.class, () -> workoutFacade.getEvolutionSummary(d1, d2));
    }

    private static BodyMeasurement measurement(LocalDate date, String weightKg, String waistCm, String notes) {
        return BodyMeasurement.record(
                date,
                new BigDecimal(weightKg),
                new BigDecimal("1.80"),
                new BigDecimal(waistCm),
                new BigDecimal("100.00"),
                new BigDecimal("38.00"),
                new BigDecimal("58.00"),
                new BigDecimal("18.00"),
                notes
        );
    }

    private static RecordMeasurementCommand command(LocalDate date, String weightKg, String waistCm, String notes) {
        return new RecordMeasurementCommand(
                date,
                new BigDecimal(weightKg),
                new BigDecimal("1.80"),
                new BigDecimal(waistCm),
                new BigDecimal("100.00"),
                new BigDecimal("38.00"),
                new BigDecimal("58.00"),
                new BigDecimal("18.00"),
                notes
        );
    }
}
