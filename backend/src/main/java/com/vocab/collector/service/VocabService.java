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
            item.setUpdatedAt(Instant.now());
            item.setDeleted(false); // Restore if deleted

            // Allow updating fields if provided (V2 enhancement for better data quality on
            // re-save)
            if (input.getContextSentence() != null && !input.getContextSentence().isBlank()) {
                item.setContextSentence(input.getContextSentence());
            }
        } else {
            String translation = input.getTranslation();
            if (translation == null || translation.isBlank()) {
                translation = translationProvider.translate(normalizedWord, sourceLang, targetLang);
            }

            String domain = extractDomain(input.getUrl());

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
                    .domain(domain)
                    .masteryLevel((short) 0)
                    .reviewFlag(false)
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

    // V2: Filtered List
    @Transactional(readOnly = true)
    public List<VocabDto> getVocabList(String userSub, String domain, Short masteryLevel, String sort) {
        // Simple implementation using Specification or manual filtering would be better
        // For now, using Specification via Repository
        org.springframework.data.jpa.domain.Specification<VocabItem> spec = (root, query, cb) -> {
            java.util.List<jakarta.persistence.criteria.Predicate> predicates = new java.util.ArrayList<>();
            predicates.add(cb.equal(root.get("userSub"), userSub));
            predicates.add(cb.equal(root.get("isDeleted"), false));

            if (domain != null && !domain.isBlank()) {
                predicates.add(cb.equal(root.get("domain"), domain));
            }
            if (masteryLevel != null) {
                predicates.add(cb.equal(root.get("masteryLevel"), masteryLevel));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };

        // Handling Sort
        org.springframework.data.domain.Sort sortObj = org.springframework.data.domain.Sort
                .by(org.springframework.data.domain.Sort.Direction.DESC, "addedAt");
        if (sort != null) {
            String[] parts = sort.split(",");
            if (parts.length == 2) {
                sortObj = org.springframework.data.domain.Sort.by(
                        parts[1].equalsIgnoreCase("asc") ? org.springframework.data.domain.Sort.Direction.ASC
                                : org.springframework.data.domain.Sort.Direction.DESC,
                        parts[0]);
            }
        }

        return vocabRepository.findAll(spec, sortObj).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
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
        if (updates.getUrl() != null) {
            item.setUrl(updates.getUrl());
            item.setDomain(extractDomain(updates.getUrl()));
        }
        if (updates.getPageTitle() != null)
            item.setPageTitle(updates.getPageTitle());
        if (updates.getTags() != null)
            item.setTags(updates.getTags());

        // V2 Updates
        if (updates.getMasteryLevel() != null)
            item.setMasteryLevel(updates.getMasteryLevel());
        if (updates.getReviewFlag() != null)
            item.setReviewFlag(updates.getReviewFlag());

        item.setUpdatedAt(Instant.now());

        return mapToDto(vocabRepository.save(item));
    }

    @Transactional
    public void batchUpdate(String userSub, List<VocabDto> updates) {
        for (VocabDto update : updates) {
            try {
                if (update.getId() != null) {
                    VocabItem item = vocabRepository.findById(update.getId()).orElse(null);
                    if (item != null && item.getUserSub().equals(userSub)) {
                        if (update.getMasteryLevel() != null)
                            item.setMasteryLevel(update.getMasteryLevel());
                        if (update.getLastSeenAt() != null)
                            item.setLastSeenAt(update.getLastSeenAt());
                        // Increment timesSeen if needed, though usually handled by reviewing
                        item.setTimesSeen(item.getTimesSeen() + 1);
                        item.setUpdatedAt(Instant.now());
                        vocabRepository.save(item);
                    }
                }
            } catch (Exception e) {
                log.error("Failed to batch update item: {}", update.getId(), e);
            }
        }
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

    private String extractDomain(String url) {
        if (url == null || url.isBlank())
            return null;
        try {
            // Handle common cases where scheme is missing
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                // Attempt to parse as is, or prepend https://
                java.net.URI uri = new java.net.URI("https://" + url);
                String domain = uri.getHost();
                return cleanDomain(domain);
            }

            java.net.URI uri = new java.net.URI(url);
            String domain = uri.getHost();
            return cleanDomain(domain);
        } catch (Exception e) {
            log.warn("Failed to extract domain from URL: {}", url);
            return null;
        }
    }

    private String cleanDomain(String domain) {
        if (domain == null)
            return null;
        return domain.startsWith("www.") ? domain.substring(4) : domain;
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
                .domain(item.getDomain())
                .masteryLevel(item.getMasteryLevel())
                .reviewFlag(item.getReviewFlag())
                .build();
    }
}
