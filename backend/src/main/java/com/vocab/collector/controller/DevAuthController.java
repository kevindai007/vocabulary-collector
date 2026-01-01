package com.vocab.collector.controller;

import com.vocab.collector.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/auth/dev")
@Profile("dev")
@RequiredArgsConstructor
public class DevAuthController {

    private final JwtUtil jwtUtil;
    private final com.vocab.collector.repository.UserRepository userRepository;

    @PostMapping("/token")
    public ResponseEntity<Map<String, String>> generateDevToken(@RequestParam String sub) {
        // Ensure user exists (Mocking the login behavior)
        if (!userRepository.existsById(sub)) {
            com.vocab.collector.entity.User newUser = com.vocab.collector.entity.User.builder()
                    .sub(sub)
                    .email(sub + "@example.com") // Dummy email
                    .lastLoginAt(java.time.Instant.now())
                    .build();
            userRepository.save(newUser);
        }

        String token = jwtUtil.generateToken(sub);
        return ResponseEntity.ok(Map.of("token", token));
    }
}
