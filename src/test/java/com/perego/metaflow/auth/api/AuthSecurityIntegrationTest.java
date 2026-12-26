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
                .andExpect(jsonPath("$.role").value("WORKOUT"));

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

        // Newly registered WORKOUT user can access workouts immediately, but not ADMIN-only endpoints
        mockMvc.perform(get("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/measurements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken))
                .andExpect(status().isForbidden());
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
    void roleBasedAuthorizationShouldEnforceUserWorkoutAndAdminAccess() throws Exception {
        UserEntity basicUser = createUser("basic_user", "password123", Role.USER);
        createUser("workout_user", "password123", Role.WORKOUT);
        createUser("admin_user", "password123", Role.ADMIN);

        String userToken = loginAndGetToken("basic_user", "password123");
        String workoutToken = loginAndGetToken("workout_user", "password123");
        String adminToken = loginAndGetToken("admin_user", "password123");

        // USER cannot access workouts, measurements, or admin role updates
        mockMvc.perform(get("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/measurements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/auth/users/{id}/role", basicUser.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "role": "ADMIN"
                                }
                                """))
                .andExpect(status().isForbidden());

        // WORKOUT can access workouts, but not measurements or role updates
        mockMvc.perform(get("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + workoutToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/measurements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + workoutToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/auth/users/{id}/role", basicUser.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + workoutToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "role": "WORKOUT"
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

        mockMvc.perform(patch("/api/v1/auth/users/{id}/role", basicUser.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "role": "WORKOUT"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("WORKOUT"));
    }

    private UserEntity createUser(String username, String rawPassword, Role role) {
        return userRepository.save(new UserEntity(username, passwordEncoder.encode(rawPassword), role));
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
