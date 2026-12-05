package com.projectretent.server.controller;

import com.projectretent.server.model.User;
import com.projectretent.server.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;

    public AuthController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** POST /api/auth/login  — { email, password } */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        String email    = body.getOrDefault("email", "").trim();
        String password = body.getOrDefault("password", "");

        Optional<User> found = userRepository.findByEmail(email);

        if (found.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "No account found for that email."));
        }

        User user = found.get();
        String storedPw = user.getPassword();

        // Plain-text comparison (prototype only — use BCrypt in production)
        if (storedPw == null || !storedPw.equals(password)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid password."));
        }

        // Build initials from name
        String[] parts = user.getName().split(" ");
        String initials = parts.length >= 2
                ? String.valueOf(parts[0].charAt(0)) + parts[parts.length - 1].charAt(0)
                : user.getName().substring(0, Math.min(2, user.getName().length())).toUpperCase();

        return ResponseEntity.ok(Map.of(
                "userId",     user.getId(),
                "name",       user.getName(),
                "email",      user.getEmail(),
                "targetRole", user.getTargetRole() != null ? user.getTargetRole() : "Student",
                "initials",   initials,
                "token",      "demo-session-token"
        ));
    }

    /** POST /api/auth/register — registers a new student */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> body) {
        String name       = body.getOrDefault("name", "").trim();
        String email      = body.getOrDefault("email", "").trim().toLowerCase();
        String password   = body.getOrDefault("password", "");
        String targetRole = body.getOrDefault("targetRole", "Student");

        if (name.isBlank() || email.isBlank() || password.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "name, email and password are required."));
        }
        if (userRepository.findByEmail(email).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "An account with that email already exists."));
        }

        User newUser = new User(name, email, targetRole, password);
        userRepository.save(newUser);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("message", "Account created. Please sign in."));
    }
}
