package com.vocab.collector.controller;

import com.vocab.collector.dto.VocabDto;
import com.vocab.collector.service.VocabService;

import jakarta.annotation.security.PermitAll;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/vocab")
@RequiredArgsConstructor
public class VocabController {

    private final VocabService vocabService;

    @PermitAll
    @PostMapping
    public ResponseEntity<VocabDto> addVocab(@RequestBody VocabDto vocabDto,
            @RequestAttribute("userSub") String userSub) {
        return ResponseEntity.ok(vocabService.addOrUpdateVocab(userSub, vocabDto));
    }

    @PostMapping("/batch")
    public ResponseEntity<Void> batchUpdateVocab(@RequestBody List<VocabDto> batchUpdates,
            @RequestAttribute("userSub") String userSub) {
        vocabService.batchUpdate(userSub, batchUpdates);
        return ResponseEntity.ok().build();
    }

    @GetMapping
    public ResponseEntity<List<VocabDto>> getVocab(
            @RequestParam(required = false) Instant since,
            @RequestParam(required = false) String domain,
            @RequestParam(required = false) Short masteryLevel,
            @RequestParam(required = false) String sort,
            @RequestAttribute("userSub") String userSub) {

        // If 'since' is present, it's a sync request (V1 behavior preserved/compatible)
        // If other filters are present, it's a dashboard request (V2)
        // We can combine them or dispatch.
        if (since != null && domain == null && masteryLevel == null && sort == null) {
            return ResponseEntity.ok(vocabService.sync(userSub, since));
        }

        return ResponseEntity.ok(vocabService.getVocabList(userSub, domain, masteryLevel, sort));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<VocabDto> updateVocab(@PathVariable UUID id, @RequestBody VocabDto vocabDto,
            @RequestAttribute("userSub") String userSub) {
        return ResponseEntity.ok(vocabService.updateVocab(id, userSub, vocabDto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVocab(@PathVariable UUID id, @RequestAttribute("userSub") String userSub) {
        vocabService.deleteVocab(id, userSub);
        return ResponseEntity.noContent().build();
    }
}
