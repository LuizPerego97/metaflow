package com.perego.metaflow.assistant.infrastructure.tools;

import com.perego.metaflow.workouts.application.WorkoutFacade;
import com.perego.metaflow.workouts.domain.model.WorkoutSession;
import com.perego.metaflow.workouts.domain.model.WorkoutType;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Component
public class WorkoutAssistantTools {

    private final WorkoutFacade workoutFacade;

    public WorkoutAssistantTools(WorkoutFacade workoutFacade) {
        this.workoutFacade = workoutFacade;
    }

    @Tool(description = "Lista todas as sessões de treino cadastradas no MetaFlow.")
    public List<WorkoutSessionSummary> listSessions() {
        return workoutFacade.listWorkoutSessions(null, null).stream()
                .map(WorkoutSessionSummary::from)
                .toList();
    }

    @Tool(description = "Cria uma nova sessão de treino no MetaFlow. Exige título, tipo (HYPERTROPHY, STRENGTH ou CARDIO) e data no formato ISO YYYY-MM-DD.")
    public WorkoutSessionSummary createWorkoutSession(
            @ToolParam(description = "Título da sessão de treino (obrigatório, não vazio).") String title,
            @ToolParam(description = "Tipo da sessão de treino (obrigatório). Valores aceitos: HYPERTROPHY, STRENGTH ou CARDIO.") String workoutType,
            @ToolParam(description = "Data da sessão no formato YYYY-MM-DD (obrigatória).") String sessionDate
    ) {
        String validTitle = requireNonBlank(title, "O título da sessão de treino é obrigatório.");
        WorkoutType parsedType = parseWorkoutType(workoutType);
        LocalDate parsedDate = parseSessionDate(sessionDate);

        WorkoutSession created = workoutFacade.createWorkoutSession(validTitle, parsedType, parsedDate);
        return WorkoutSessionSummary.from(created);
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private static WorkoutType parseWorkoutType(String rawType) {
        String normalized = requireNonBlank(rawType, "O tipo da sessão de treino é obrigatório.")
                .toUpperCase(Locale.ROOT);
        try {
            return WorkoutType.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Tipo de treino inválido: '" + rawType + "'. Valores aceitos: HYPERTROPHY, STRENGTH ou CARDIO.",
                    ex
            );
        }
    }

    private static LocalDate parseSessionDate(String rawDate) {
        String normalized = requireNonBlank(rawDate, "A data da sessão de treino é obrigatória.");
        try {
            return LocalDate.parse(normalized);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                    "Data da sessão inválida: '" + rawDate + "'. Use o formato YYYY-MM-DD.",
                    ex
            );
        }
    }

    public record WorkoutSessionSummary(
            UUID id,
            String title,
            String workoutType,
            String status,
            String sessionDate,
            BigDecimal totalVolumeKg,
            int exerciseCount
    ) {
        public static WorkoutSessionSummary from(WorkoutSession session) {
            return new WorkoutSessionSummary(
                    session.getId(),
                    session.getTitle(),
                    session.getWorkoutType().name(),
                    session.getStatus().name(),
                    session.getSessionDate().toString(),
                    session.getTotalVolumeKg(),
                    session.getEntries().size()
            );
        }
    }
}
