package com.perego.metaflow.auth.api;

import com.perego.metaflow.auth.domain.Role;
import com.perego.metaflow.auth.domain.UserEntity;
import com.perego.metaflow.auth.infrastructure.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        if (userRepository.findByUsername(request.username()).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        String encodedPassword = passwordEncoder.encode(request.password());
        UserEntity user = new UserEntity(request.username(), encodedPassword, Role.USER);
        UserEntity saved = userRepository.save(user);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new RegisterResponse(saved.getId(), saved.getUsername(), saved.getRole()));
    }

    @PatchMapping("/users/{id}/role")
    public ResponseEntity<RegisterResponse> updateRole(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRoleRequest request
    ) {
        return userRepository.findById(id)
                .map(user -> {
                    user.changeRole(request.role());
                    UserEntity saved = userRepository.save(user);
                    return ResponseEntity.ok(
                            new RegisterResponse(saved.getId(), saved.getUsername(), saved.getRole())
                    );
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 50) String username,
            @NotBlank @Size(min = 6, max = 100) String password
    ) {
    }

    public record UpdateRoleRequest(@NotNull Role role) {
    }

    public record RegisterResponse(UUID id, String username, Role role) {
    }
}