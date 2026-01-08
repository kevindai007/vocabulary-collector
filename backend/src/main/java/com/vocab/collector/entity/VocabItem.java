package com.vocab.collector.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "vocab_items", uniqueConstraints = {
        @UniqueConstraint(columnNames = { "user_sub", "normalized_word", "source_lang", "target_lang" })
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VocabItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_sub", nullable = false)
    private String userSub;

    @Column(nullable = false)
    private String word;

    @Column(name = "normalized_word", nullable = false)
    private String normalizedWord;

    @Column(name = "source_lang", nullable = false)
    @Builder.Default
    private String sourceLang = "en";

    @Column(name = "target_lang", nullable = false)
    @Builder.Default
    private String targetLang = "zh";

    @Column(columnDefinition = "TEXT")
    private String translation;

    @Column(columnDefinition = "TEXT")
    private String definition;

    @Column(name = "context_sentence", columnDefinition = "TEXT")
    private String contextSentence;

    @Column(columnDefinition = "TEXT")
    private String url;

    @Column(name = "page_title", columnDefinition = "TEXT")
    private String pageTitle;

    @ElementCollection(fetch = FetchType.EAGER) // Eager for simplicity in v1
    @CollectionTable(name = "vocab_tags", joinColumns = @JoinColumn(name = "vocab_id"))
    @Column(name = "tag")
    private List<String> tags;

    @CreationTimestamp
    @Column(name = "added_at", updatable = false, nullable = false)
    private Instant addedAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;

    @Column(name = "times_seen")
    @Builder.Default
    private int timesSeen = 1;

    @Column(name = "is_deleted")
    @Builder.Default
    private boolean isDeleted = false;

    // V2 New Fields
    @Column(name = "domain")
    private String domain;

    @Column(name = "mastery_level")
    @Builder.Default
    private Short masteryLevel = 0; // 0=New, 1=Blurry, 2=Known

    @Column(name = "review_flag")
    @Builder.Default
    private Boolean reviewFlag = false;

}
