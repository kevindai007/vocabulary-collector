package com.vocab.collector.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class UserDto {
    private String sub;
    private String email;
    private String name;
    private String picture;
    private Instant createdAt;
    private Instant lastLoginAt;
    private long totalWords;
    private long todayWords;
}
