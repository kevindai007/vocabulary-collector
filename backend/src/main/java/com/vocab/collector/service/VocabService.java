package com.vocab.collector.service;

import com.vocab.collector.dto.VocabDto;
import com.vocab.collector.entity.VocabItem;
import com.vocab.collector.repository.VocabRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class VocabService {

    private final VocabRepository vocabRepository;
    private final TranslationProvider translationProvider;

    @Transactional
    public VocabDto addOrUpdateVocab(String userSub, VocabDto input) {
        String normalizedWord = input.getWord().trim().toLowerCase().replaceAll("\\s+", " ");
        String sourceLang = input.getSourceLang() == null ? "en" : input.getSourceLang();
        String targetLang = input.getTargetLang() == null ? "zh" : input.getTargetLang();

        Optional<VocabItem> existing = vocabRepository.findByUserSubAndNormalizedWordAndSourceLangAndTargetLang(
                userSub, normalizedWord, sourceLang, targetLang);

        VocabItem item;
        if (existing.isPresent()) {
            item = existing.get();
            item.setTimesSeen(item.getTimesSeen() + 1);
            item.setLastSeenAt(Instant.now());
            // Update context if provided? PRD says "conflict: update times" but capturing
            // new context might be useful.
            // However, strict dedup rules say "updates times_seen".
            // Let's keep context updates only if current is empty or explicitly requested.
            // For now, simpler: Upsert logic usually implies refreshing metadata.
            // But strict PRD: "Duplicate save not new: update times_seen += 1, last_seen =
            // now, updated_at = now."
            // So we do NOT update context.
            item.setUpdatedAt(Instant.now());
            item.setDeleted(false); // Restore if deleted
        } else {
            String translation = input.getTranslation();
            if (translation == null || translation.isBlank()) {
                translation = translationProvider.translate(normalizedWord, sourceLang, targetLang);
            }

            item = VocabItem.builder()
                    .userSub(userSub)
                    .word(input.getWord())
                    .normalizedWord(normalizedWord)
                    .sourceLang(sourceLang)
                    .targetLang(targetLang)
                    .translation(translation)
                    .definition(input.getDefinition())
                    .contextSentence(input.getContextSentence())
                    .url(input.getUrl())
                    .pageTitle(input.getPageTitle())
                    .tags(input.getTags())
                    .timesSeen(1)
                    .lastSeenAt(Instant.now())
                    .isDeleted(false)
                    .build();
        }

        VocabItem saved = vocabRepository.save(item);
        return mapToDto(saved);
    }

    @Transactional(readOnly = true)
    public List<VocabDto> sync(String userSub, Instant since) {
        List<VocabItem> items;
        if (since == null) {
            items = vocabRepository.findByUserSub(userSub);
        } else {
            items = vocabRepository.findByUserSubAndUpdatedAtAfter(userSub, since);
        }
        return items.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional
    public VocabDto updateVocab(UUID id, String userSub, VocabDto updates) {
        VocabItem item = vocabRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Vocabulary item not found"));

        if (!item.getUserSub().equals(userSub)) {
            throw new SecurityException("Unauthorized access to this item");
        }

        if (updates.getTranslation() != null)
            item.setTranslation(updates.getTranslation());
        if (updates.getDefinition() != null)
            item.setDefinition(updates.getDefinition());
        if (updates.getContextSentence() != null)
            item.setContextSentence(updates.getContextSentence());
        if (updates.getUrl() != null)
            item.setUrl(updates.getUrl());
        if (updates.getPageTitle() != null)
            item.setPageTitle(updates.getPageTitle());
        if (updates.getTags() != null)
            item.setTags(updates.getTags());

        item.setUpdatedAt(Instant.now());
        // item.setSynced(false); // If we had synced flag, but we rely on updatedAt >
        // lastSyncTime

        return mapToDto(vocabRepository.save(item));
    }

    @Transactional
    public void deleteVocab(UUID id, String userSub) {
        VocabItem item = vocabRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Vocabulary item not found"));

        if (!item.getUserSub().equals(userSub)) {
            throw new SecurityException("Unauthorized access to this item");
        }

        item.setDeleted(true);
        item.setUpdatedAt(Instant.now());
        vocabRepository.save(item);
    }

    private VocabDto mapToDto(VocabItem item) {
        return VocabDto.builder()
                .id(item.getId())
                .userSub(item.getUserSub())
                .word(item.getWord())
                .sourceLang(item.getSourceLang())
                .targetLang(item.getTargetLang())
                .translation(item.getTranslation())
                .definition(item.getDefinition())
                .contextSentence(item.getContextSentence())
                .url(item.getUrl())
                .pageTitle(item.getPageTitle())
                .tags(item.getTags())
                .addedAt(item.getAddedAt())
                .updatedAt(item.getUpdatedAt())
                .lastSeenAt(item.getLastSeenAt())
                .timesSeen(item.getTimesSeen())
                .isDeleted(item.isDeleted())
                .build();
    }
}
