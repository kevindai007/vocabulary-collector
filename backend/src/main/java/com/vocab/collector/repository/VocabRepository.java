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

@Repository
public interface VocabRepository extends JpaRepository<VocabItem, UUID> {

    Optional<VocabItem> findByUserSubAndNormalizedWordAndSourceLangAndTargetLang(
            String userSub, String normalizedWord, String sourceLang, String targetLang);

    @Query("SELECT v FROM VocabItem v WHERE v.userSub = :userSub AND v.updatedAt > :since")
    List<VocabItem> findByUserSubAndUpdatedAtAfter(@Param("userSub") String userSub, @Param("since") Instant since);

    // Stats
    long countByUserSub(String userSub);

    long countByUserSubAndAddedAtAfter(String userSub, Instant addedAt);

    // For initial sync (fetch all)
    List<VocabItem> findByUserSub(String userSub);
}
