package com.perego.metaflow.workouts.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class WorkoutApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private RequestPostProcessor adminUser() {
        return user("luiz").roles("ADMIN");
    }

    @Test
    void fullWorkoutLifecycleAndFilteringShouldWorkEndToEnd() throws Exception {
        String createResponse = mockMvc.perform(post("/api/v1/workouts")
                        .with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Upper Body A",
                                  "workoutType": "HYPERTROPHY",
                                  "sessionDate": "2026-12-19"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("PLANNED"))
                .andExpect(jsonPath("$.totalVolumeKg").value(0))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String sessionId = JsonPath.read(createResponse, "$.id");

        // Completing an empty workout violates a domain invariant -> 422
        mockMvc.perform(patch("/api/v1/workouts/{id}/complete", sessionId)
                        .with(adminUser()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.title").value("Business rule violation"));

        // Zero sets or reps must fail validation without mutating the session
        mockMvc.perform(post("/api/v1/workouts/{id}/entries", sessionId)
                        .with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "exerciseName": "Bench Press",
                                  "muscleGroup": "CHEST",
                                  "sets": 0,
                                  "reps": 10,
                                  "weightKg": 80.00
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.sets").exists());

        mockMvc.perform(post("/api/v1/workouts/{id}/entries", sessionId)
                        .with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "exerciseName": "Bench Press",
                                  "muscleGroup": "CHEST",
                                  "sets": 4,
                                  "reps": 0,
                                  "weightKg": 80.00
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.reps").exists());

        mockMvc.perform(get("/api/v1/workouts")
                        .with(adminUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(sessionId))
                .andExpect(jsonPath("$[0].status").value("PLANNED"))
                .andExpect(jsonPath("$[0].entries", hasSize(0)));

        // Add two CHEST entries to ensure DISTINCT filtering returns the session only once
        String entryPayload = """
                {
                  "exerciseName": "Bench Press",
                  "muscleGroup": "CHEST",
                  "sets": 4,
                  "reps": 10,
                  "weightKg": 80.00,
                  "notes": "Main lift"
                }
                """;
        mockMvc.perform(post("/api/v1/workouts/{id}/entries", sessionId)
                        .with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(entryPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.entries", hasSize(1)));

        mockMvc.perform(post("/api/v1/workouts/{id}/entries", sessionId)
                        .with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "exerciseName": "Incline Dumbbell Press",
                                  "muscleGroup": "CHEST",
                                  "sets": 3,
                                  "reps": 10,
                                  "weightKg": 30.00
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries", hasSize(2)));

        // Complete -> 4*10*80 + 3*10*30 = 3200 + 900 = 4100.00
        mockMvc.perform(patch("/api/v1/workouts/{id}/complete", sessionId)
                        .with(adminUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.totalVolumeKg").value(4100.00));

        // Adding after completion violates immutability invariant -> 422
        mockMvc.perform(post("/api/v1/workouts/{id}/entries", sessionId)
                        .with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(entryPayload))
                .andExpect(status().isUnprocessableContent());

        // Filter returns the matching session once (no duplicate from JOIN)
        mockMvc.perform(get("/api/v1/workouts")
                        .with(adminUser())
                        .param("workoutType", "HYPERTROPHY")
                        .param("muscleGroup", "CHEST"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(sessionId));

        mockMvc.perform(get("/api/v1/workouts")
                        .with(adminUser())
                        .param("muscleGroup", "LEGS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void measurementListingEvolutionByPeriodAndDuplicateChecksShouldWorkEndToEnd() throws Exception {
        // Fewer than two measurements -> 422
        mockMvc.perform(get("/api/v1/measurements/evolution")
                        .with(adminUser()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.title").value("Business rule violation"));

        // Record out of chronological order to verify ascending sorting
        String dec01Payload = """
                {
                  "recordedAt": "2026-12-01",
                  "weightKg": 85.00,
                  "heightMeters": 1.80,
                  "waistCm": 90.00,
                  "chestCm": 100.00,
                  "armCm": 38.00,
                  "thighCm": 57.00,
                  "bodyFatPercentage": 18.50,
                  "notes": "Morning"
                }
                """;
        mockMvc.perform(post("/api/v1/measurements")
                        .with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dec01Payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bmi").value(26.23));

        // Exact duplicate (even with different numeric formatting) -> 409 Conflict
        mockMvc.perform(post("/api/v1/measurements")
                        .with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recordedAt": "2026-12-01",
                                  "weightKg": 85.0,
                                  "heightMeters": 1.8,
                                  "waistCm": 90,
                                  "chestCm": 100,
                                  "armCm": 38,
                                  "thighCm": 57,
                                  "bodyFatPercentage": 18.5,
                                  "notes": "  Morning  "
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflict"));

        // Same date, different weight -> 201 Created
        mockMvc.perform(post("/api/v1/measurements")
                        .with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recordedAt": "2026-12-01",
                                  "weightKg": 84.50,
                                  "heightMeters": 1.80,
                                  "waistCm": 90.00,
                                  "chestCm": 100.00,
                                  "armCm": 38.00,
                                  "thighCm": 57.00,
                                  "bodyFatPercentage": 18.50,
                                  "notes": "Morning"
                                }
                                """))
                .andExpect(status().isCreated());

        // Same date, different notes -> 201 Created
        mockMvc.perform(post("/api/v1/measurements")
                        .with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recordedAt": "2026-12-01",
                                  "weightKg": 85.00,
                                  "heightMeters": 1.80,
                                  "waistCm": 90.00,
                                  "chestCm": 100.00,
                                  "armCm": 38.00,
                                  "thighCm": 57.00,
                                  "bodyFatPercentage": 18.50,
                                  "notes": "After workout"
                                }
                                """))
                .andExpect(status().isCreated());

        // Same values on a different date -> 201 Created
        mockMvc.perform(post("/api/v1/measurements")
                        .with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recordedAt": "2026-11-15",
                                  "weightKg": 85.00,
                                  "heightMeters": 1.80,
                                  "waistCm": 90.00,
                                  "chestCm": 100.00,
                                  "armCm": 38.00,
                                  "thighCm": 57.00,
                                  "bodyFatPercentage": 18.50,
                                  "notes": "Morning"
                                }
                                """))
                .andExpect(status().isCreated());

        // Dec 12 and Dec 24 measurements
        mockMvc.perform(post("/api/v1/measurements")
                        .with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recordedAt": "2026-12-12",
                                  "weightKg": 83.00,
                                  "heightMeters": 1.80,
                                  "waistCm": 88.00,
                                  "chestCm": 100.50,
                                  "armCm": 38.20,
                                  "thighCm": 57.50,
                                  "bodyFatPercentage": 17.00
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/measurements")
                        .with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recordedAt": "2026-12-24",
                                  "weightKg": 82.00,
                                  "heightMeters": 1.80,
                                  "waistCm": 86.50,
                                  "chestCm": 101.00,
                                  "armCm": 38.50,
                                  "thighCm": 58.00,
                                  "bodyFatPercentage": 16.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bmi").value(25.31));

        // GET /api/v1/measurements returns full history ordered by recordedAt ascending
        mockMvc.perform(get("/api/v1/measurements")
                        .with(adminUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(6)))
                .andExpect(jsonPath("$[0].recordedAt").value("2026-11-15"))
                .andExpect(jsonPath("$[4].recordedAt").value("2026-12-12"))
                .andExpect(jsonPath("$[5].recordedAt").value("2026-12-24"));

        // Default evolution compares the two most recent (Dec 12 -> Dec 24), without embedded history
        mockMvc.perform(get("/api/v1/measurements/evolution")
                        .with(adminUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.history").doesNotExist())
                .andExpect(jsonPath("$.period.from").value("2026-12-12"))
                .andExpect(jsonPath("$.period.to").value("2026-12-24"))
                .andExpect(jsonPath("$.startMeasurement.recordedAt").value("2026-12-12"))
                .andExpect(jsonPath("$.endMeasurement.recordedAt").value("2026-12-24"))
                .andExpect(jsonPath("$.delta.weightDeltaKg").value(-1.00))
                .andExpect(jsonPath("$.delta.waistDeltaCm").value(-1.50))
                .andExpect(jsonPath("$.delta.bodyFatDeltaPercentage").value(-1.00));

        // Period evolution (inclusive) compares first and last in range (Dec 01 -> Dec 24)
        mockMvc.perform(get("/api/v1/measurements/evolution")
                        .with(adminUser())
                        .param("from", "2026-12-01")
                        .param("to", "2026-12-24"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.history").doesNotExist())
                .andExpect(jsonPath("$.period.from").value("2026-12-01"))
                .andExpect(jsonPath("$.period.to").value("2026-12-24"))
                .andExpect(jsonPath("$.startMeasurement.recordedAt").value("2026-12-01"))
                .andExpect(jsonPath("$.endMeasurement.recordedAt").value("2026-12-24"))
                .andExpect(jsonPath("$.delta.weightDeltaKg").value(-3.00))
                .andExpect(jsonPath("$.delta.waistDeltaCm").value(-3.50))
                .andExpect(jsonPath("$.delta.bodyFatDeltaPercentage").value(-2.50));

        // Invalid period: only one date -> 400
        mockMvc.perform(get("/api/v1/measurements/evolution")
                        .with(adminUser())
                        .param("from", "2026-12-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid request"));

        mockMvc.perform(get("/api/v1/measurements/evolution")
                        .with(adminUser())
                        .param("to", "2026-12-24"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid request"));

        // Invalid period: from after to -> 400
        mockMvc.perform(get("/api/v1/measurements/evolution")
                        .with(adminUser())
                        .param("from", "2026-12-24")
                        .param("to", "2026-12-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid request"));

        // Period with fewer than two measurements -> 422
        mockMvc.perform(get("/api/v1/measurements/evolution")
                        .with(adminUser())
                        .param("from", "2026-11-01")
                        .param("to", "2026-11-30"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.title").value("Business rule violation"));

        // 404 for missing session
        mockMvc.perform(patch("/api/v1/workouts/{id}/complete", UUID.randomUUID())
                        .with(adminUser()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource not found"));

        // 400 for invalid request body
        mockMvc.perform(post("/api/v1/workouts")
                        .with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "",
                                  "workoutType": "HYPERTROPHY"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists())
                .andExpect(jsonPath("$.fieldErrors.sessionDate").exists());
    }
}