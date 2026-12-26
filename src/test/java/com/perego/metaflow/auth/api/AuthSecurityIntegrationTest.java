package com.perego.metaflow.auth.api;

import com.jayway.jsonpath.JsonPath;
import com.perego.metaflow.auth.domain.Role;
import com.perego.metaflow.auth.domain.UserEntity;
import com.perego.metaflow.auth.infrastructure.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void registerLoginAndInvalidCredentialsShouldWork() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "alice",
                                  "password": "password123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.roles", hasSize(2)))
                .andExpect(jsonPath("$.roles", containsInAnyOrder("WORKOUT", "BODY_MEASUREMENT")));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "alice",
                                  "password": "wrong-password"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Unauthorized"));

        String loginResponse = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "alice",
                                  "password": "password123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresInMs").value(86400000))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String aliceToken = JsonPath.read(loginResponse, "$.token");

        // Newly registered user has WORKOUT and BODY_MEASUREMENT access
        mockMvc.perform(get("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/measurements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken))
                .andExpect(status().isOk());
    }

    @Test
    void missingAndInvalidTokensShouldBeRejectedOnProtectedEndpoints() throws Exception {
        mockMvc.perform(get("/api/v1/workouts"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/measurements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void roleBasedAuthorizationShouldEnforceWorkoutBodyMeasurementAndAdminAccess() throws Exception {
        UserEntity regularUser = createUser("regular_user", "password123", Set.of(Role.WORKOUT, Role.BODY_MEASUREMENT));
        createUser("workout_user", "password123", Set.of(Role.WORKOUT));
        createUser("measurement_user", "password123", Set.of(Role.BODY_MEASUREMENT));
        createUser("admin_user", "password123", Set.of(Role.ADMIN));

        String regularToken = loginAndGetToken("regular_user", "password123");
        String workoutToken = loginAndGetToken("workout_user", "password123");
        String measurementToken = loginAndGetToken("measurement_user", "password123");
        String adminToken = loginAndGetToken("admin_user", "password123");

        // Regular user (WORKOUT + BODY_MEASUREMENT) can access workouts and measurements, but not role updates
        mockMvc.perform(get("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + regularToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/measurements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + regularToken))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/auth/users/{id}/roles", regularUser.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + regularToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "roles": ["ADMIN"]
                                }
                                """))
                .andExpect(status().isForbidden());

        // WORKOUT-only user can access workouts, but receives 403 on measurements and role updates
        mockMvc.perform(get("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + workoutToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/measurements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + workoutToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/auth/users/{id}/roles", regularUser.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + workoutToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "roles": ["WORKOUT", "BODY_MEASUREMENT"]
                                }
                                """))
                .andExpect(status().isForbidden());

        // BODY_MEASUREMENT-only user can access measurements, but receives 403 on workouts and role updates
        mockMvc.perform(get("/api/v1/measurements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + measurementToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + measurementToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/auth/users/{id}/roles", regularUser.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + measurementToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "roles": ["WORKOUT", "BODY_MEASUREMENT"]
                                }
                                """))
                .andExpect(status().isForbidden());

        // ADMIN can access workouts, measurements, and update user roles
        mockMvc.perform(get("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/measurements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/auth/users/{id}/roles", regularUser.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "roles": ["WORKOUT"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles", hasSize(1)))
                .andExpect(jsonPath("$.roles", containsInAnyOrder("WORKOUT")));
    }

    private UserEntity createUser(String username, String rawPassword, Set<Role> roles) {
        return userRepository.save(new UserEntity(username, passwordEncoder.encode(rawPassword), roles));
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "%s",
                                  "password": "%s"
                                }
                                """.formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(response, "$.token");
    }
}
