package com.vocab.collector.service;

import com.vocab.collector.dto.UserStatsDto;
import com.vocab.collector.repository.VocabRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final VocabRepository vocabRepository;

    @Transactional(readOnly = true)
    public UserStatsDto getUserStats(String userSub) {
        long totalWords = vocabRepository.countByUserSub(userSub);
        long todayWords = vocabRepository.countByUserSubAndAddedAtAfter(userSub,
                Instant.now().truncatedTo(ChronoUnit.DAYS));

        // Mastery Rate: (Known + Blurry) / Total (Mastery > 0)
        long masteredWords = vocabRepository.countByUserSubAndMasteryLevelGreaterThan(userSub, (short) 0);
        double masteryRate = totalWords > 0 ? (double) masteredWords / totalWords : 0.0;

        // Streak Calculation
        List<java.sql.Date> activityDates = vocabRepository.findActivityDates(userSub);
        int streakDays = calculateStreak(activityDates);

        return UserStatsDto.builder()
                .totalWords(totalWords)
                .todayWords(todayWords)
                .masteryRate(masteryRate)
                .streakDays(streakDays)
                .build();
    }

    private int calculateStreak(List<java.sql.Date> dates) {
        if (dates == null || dates.isEmpty())
            return 0;

        int streak = 0;
        java.time.LocalDate currentCheck = java.time.LocalDate.now();

        // Check if active today
        boolean activeToday = false;
        java.time.LocalDate latest = dates.get(0).toLocalDate();
        if (latest.equals(currentCheck)) {
            activeToday = true;
            streak++;
            currentCheck = currentCheck.minusDays(1);
        } else if (latest.equals(currentCheck.minusDays(1))) {
            // Active yesterday, streak continues
        } else {
            // Gap > 1 day, streak broken (or 0 if not active today/yesterday)
            return 0;
        }

        // Iterate dates (already sorted DESC)
        // If we handled today above, we can skip it if it's in the list?
        // Actually simpler logic:
        // Set 'target' to TODAY. If dates[0] == TODAY, streak++, target = YESTERDAY.
        // If dates[0] == YESTERDAY, streak=0 (start loop), target = YESTERDAY.

        // Let's restart logic cleanly
        streak = 0;
        java.time.LocalDate target = java.time.LocalDate.now();

        for (java.sql.Date sqlDate : dates) {
            java.time.LocalDate d = sqlDate.toLocalDate();
            if (d.equals(target)) {
                streak++;
                target = target.minusDays(1);
            } else if (d.isAfter(target)) {
                // Should not happen if sorted DESC and we start from NOW
                continue;
            } else {
                // Gap found
                if (d.equals(target.plusDays(1))) {
                    // Duplicate date in source? DISTINCT should handle it.
                    continue;
                }
                break;
            }
        }

        // If the user hasn't done anything today, but did yesterday, streak should be
        // non-zero?
        // Usually streak implies "current streak". If I collected yesterday but not
        // today, is my streak 1?
        // Duolingo says yes (streak freeze aside).
        // Logic above: target starts at TODAY. If first date is YESTERDAY, loop fails
        // immediately (d != target).
        // Fix: Allow target to be YESTERDAY if TODAY is missing.

        if (streak == 0 && !dates.isEmpty()) {
            java.time.LocalDate first = dates.get(0).toLocalDate();
            if (first.equals(java.time.LocalDate.now().minusDays(1))) {
                // Resume calculation from yesterday
                streak = 1;
                target = java.time.LocalDate.now().minusDays(2);
                // Skip first element as we counted it
                for (int i = 1; i < dates.size(); i++) {
                    java.time.LocalDate d = dates.get(i).toLocalDate();
                    if (d.equals(target)) {
                        streak++;
                        target = target.minusDays(1);
                    } else {
                        break;
                    }
                }
            }
        }

        return streak;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getHeatmapData(String userSub) {
        Instant since = Instant.now().minus(365, ChronoUnit.DAYS);
        return vocabRepository.getDailyCounts(userSub, since);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getSourceDistribution(String userSub) {
        return vocabRepository.getSourceDistribution(userSub);
    }
}
