package com.vocab.collector.service;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.vocab.collector.dto.AuthResponse;
import com.vocab.collector.dto.UserDto;
import com.vocab.collector.entity.User;
import com.vocab.collector.repository.UserRepository;
import com.vocab.collector.repository.VocabRepository;
import com.vocab.collector.security.GoogleTokenVerifier;
import com.vocab.collector.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.time.Instant;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final GoogleTokenVerifier tokenVerifier;
    private final UserRepository userRepository;
    private final VocabRepository vocabRepository;
    private final JwtUtil jwtUtil;

    @Value("${app.jwt.expiration-ms}")
    private long expirationMs;

    @Transactional
    public AuthResponse authenticateGoogle(String idTokenString) {
        try {
            GoogleIdToken.Payload payload = tokenVerifier.verify(idTokenString);
            String sub = payload.getSubject();
            String email = payload.getEmail();
            String name = (String) payload.get("name");
            String picture = (String) payload.get("picture");

            User user = userRepository.findById(sub)
                    .map(existingUser -> {
                        existingUser.setLastLoginAt(Instant.now());
                        existingUser.setName(name);
                        existingUser.setPicture(picture);
                        return userRepository.save(existingUser);
                    })
                    .orElseGet(() -> {
                        User newUser = User.builder()
                                .sub(sub)
                                .email(email)
                                .name(name)
                                .picture(picture)
                                .lastLoginAt(Instant.now())
                                .build();
                        return userRepository.save(newUser);
                    });

            String token = jwtUtil.generateToken(sub);

            // Calculate Stats
            long totalWords = vocabRepository.countByUserSub(sub);
            Instant todayStart = java.time.LocalDate.now().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant();
            long todayWords = vocabRepository.countByUserSubAndAddedAtAfter(sub, todayStart);

            return AuthResponse.builder()
                    .accessToken(token)
                    .expiresIn(expirationMs)
                    .user(UserDto.builder()
                            .sub(user.getSub())
                            .email(user.getEmail())
                            .name(user.getName())
                            .picture(user.getPicture())
                            .createdAt(user.getCreatedAt())
                            .lastLoginAt(user.getLastLoginAt())
                            .totalWords(totalWords)
                            .todayWords(todayWords)
                            .build())
                    .build();

        } catch (GeneralSecurityException | IOException e) {
            log.error("Google Auth failed", e);
            throw new IllegalArgumentException("Invalid ID Token");
        }
    }

    @Transactional(readOnly = true)
    public UserDto getUserProfile(String sub) {
        User user = userRepository.findById(sub)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        long totalWords = vocabRepository.countByUserSub(sub);
        Instant todayStart = java.time.LocalDate.now().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant();
        long todayWords = vocabRepository.countByUserSubAndAddedAtAfter(sub, todayStart);

        return UserDto.builder()
                .sub(user.getSub())
                .email(user.getEmail())
                .name(user.getName())
                .picture(user.getPicture())
                .createdAt(user.getCreatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .totalWords(totalWords)
                .todayWords(todayWords)
                .build();
    }

}
