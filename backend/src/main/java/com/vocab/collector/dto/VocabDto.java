package com.vocab.collector.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VocabDto {
    private UUID id;
    private String userSub;
    private String word;
    private String sourceLang;
    private String targetLang;
    private String translation;
    private String definition;
    private String contextSentence;
    private String url;
    private String pageTitle;
    private List<String> tags;
    private Instant addedAt;
    private Instant updatedAt;
    private Instant lastSeenAt;
    private int timesSeen;
    private boolean isDeleted;
    private String domain;
    private Short masteryLevel;
    private Boolean reviewFlag;
}
