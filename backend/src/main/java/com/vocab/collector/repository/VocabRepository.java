package com.vocab.collector.repository;

import com.vocab.collector.entity.VocabItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

@Repository
public interface VocabRepository extends JpaRepository<VocabItem, UUID>, JpaSpecificationExecutor<VocabItem> {

        Optional<VocabItem> findByUserSubAndNormalizedWordAndSourceLangAndTargetLang(
                        String userSub, String normalizedWord, String sourceLang, String targetLang);

        @Query("SELECT v FROM VocabItem v WHERE v.userSub = :userSub AND v.updatedAt > :since")
        List<VocabItem> findByUserSubAndUpdatedAtAfter(@Param("userSub") String userSub, @Param("since") Instant since);

        // Stats
        long countByUserSub(String userSub);

        long countByUserSubAndAddedAtAfter(String userSub, Instant addedAt);

        // For initial sync (fetch all)
        List<VocabItem> findByUserSub(String userSub);

        // V2 Stats
        @Query("SELECT new map(function('date', v.addedAt) as date, count(v) as count) " +
                        "FROM VocabItem v WHERE v.userSub = :userSub AND v.addedAt >= :since " +
                        "GROUP BY function('date', v.addedAt)")
        List<java.util.Map<String, Object>> getDailyCounts(@Param("userSub") String userSub,
                        @Param("since") Instant since);

        @Query("SELECT new map(v.domain as domain, count(v) as count) " +
                        "FROM VocabItem v WHERE v.userSub = :userSub AND v.domain IS NOT NULL " +
                        "GROUP BY v.domain ORDER BY count(v) DESC")
        List<java.util.Map<String, Object>> getSourceDistribution(@Param("userSub") String userSub);

        long countByUserSubAndMasteryLevelGreaterThan(String userSub, Short masteryLevel);

        @Query("SELECT DISTINCT function('date', v.lastSeenAt) FROM VocabItem v WHERE v.userSub = :userSub AND v.lastSeenAt IS NOT NULL ORDER BY function('date', v.lastSeenAt) DESC")
        List<java.sql.Date> findActivityDates(@Param("userSub") String userSub);
}
