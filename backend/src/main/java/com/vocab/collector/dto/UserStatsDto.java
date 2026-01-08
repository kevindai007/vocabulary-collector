package com.vocab.collector.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserStatsDto {
    private long totalWords;
    private long todayWords;
    private double masteryRate; // e.g. 0.45 for 45%
    private int streakDays;
}
