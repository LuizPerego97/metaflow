package com.perego.metaflow.assistant.infrastructure.tools;

import com.perego.metaflow.assistant.infrastructure.tools.WorkoutAssistantTools.WorkoutSessionSummary;
import com.perego.metaflow.workouts.application.WorkoutFacade;
import com.perego.metaflow.workouts.domain.model.WorkoutSession;
import com.perego.metaflow.workouts.domain.model.WorkoutType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkoutAssistantToolsTest {

    @Mock
    private WorkoutFacade workoutFacade;

    @InjectMocks
    private WorkoutAssistantTools tools;

    @Test
    void listSessionsShouldDelegateToWorkoutFacadeAndMapSummaries() {
        WorkoutSession session = WorkoutSession.create(
                "Treino A - Push",
                WorkoutType.HYPERTROPHY,
                LocalDate.of(2026, 12, 26)
        );
        when(workoutFacade.listWorkoutSessions(null, null)).thenReturn(List.of(session));

        List<WorkoutSessionSummary> result = tools.listSessions();

        assertEquals(1, result.size());
        WorkoutSessionSummary summary = result.getFirst();
        assertEquals(session.getId(), summary.id());
        assertEquals("Treino A - Push", summary.title());
        assertEquals("HYPERTROPHY", summary.workoutType());
        assertEquals("PLANNED", summary.status());
        assertEquals("2026-12-26", summary.sessionDate());
        assertEquals(BigDecimal.ZERO, summary.totalVolumeKg());
        assertEquals(0, summary.exerciseCount());
        verify(workoutFacade).listWorkoutSessions(null, null);
    }

    @Test
    void createWorkoutSessionShouldValidateNormalizeAndDelegateToWorkoutFacade() {
        LocalDate date = LocalDate.of(2026, 12, 27);
        WorkoutSession created = WorkoutSession.create("Treino de Força", WorkoutType.STRENGTH, date);
        when(workoutFacade.createWorkoutSession("Treino de Força", WorkoutType.STRENGTH, date))
                .thenReturn(created);

        WorkoutSessionSummary summary = tools.createWorkoutSession(
                "  Treino de Força  ",
                "strength",
                "2026-12-27"
        );

        assertEquals(created.getId(), summary.id());
        assertEquals("Treino de Força", summary.title());
        assertEquals("STRENGTH", summary.workoutType());
        assertEquals("PLANNED", summary.status());
        assertEquals("2026-12-27", summary.sessionDate());
        verify(workoutFacade).createWorkoutSession("Treino de Força", WorkoutType.STRENGTH, date);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void createWorkoutSessionShouldRejectBlankTitle(String title) {
        assertThrows(
                IllegalArgumentException.class,
                () -> tools.createWorkoutSession(title, "HYPERTROPHY", "2026-12-26")
        );
        verifyNoInteractions(workoutFacade);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "CROSSFIT", "INVALID"})
    void createWorkoutSessionShouldRejectInvalidWorkoutType(String workoutType) {
        assertThrows(
                IllegalArgumentException.class,
                () -> tools.createWorkoutSession("Treino A", workoutType, "2026-12-26")
        );
        verifyNoInteractions(workoutFacade);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "26/12/2026", "not-a-date", "2026-13-40"})
    void createWorkoutSessionShouldRejectInvalidDate(String sessionDate) {
        assertThrows(
                IllegalArgumentException.class,
                () -> tools.createWorkoutSession("Treino A", "CARDIO", sessionDate)
        );
        verifyNoInteractions(workoutFacade);
    }
}
