package com.perego.metaflow.assistant.infrastructure.tools;

import com.perego.metaflow.workouts.application.WorkoutFacade;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

@Component
public class WorkoutAssistantTools {

    private final WorkoutFacade workoutFacade;

    public WorkoutAssistantTools(WorkoutFacade workoutFacade) {
        this.workoutFacade = workoutFacade;
    }

    @Tool(description = "Lista sessões de treino cadastradas.")
    public Object listSessions() {
        return workoutFacade.listWorkoutSessions(null, null);
    }
}