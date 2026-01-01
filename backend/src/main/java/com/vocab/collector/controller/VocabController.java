package com.vocab.collector.controller;

import com.vocab.collector.dto.VocabDto;
import com.vocab.collector.service.VocabService;

import jakarta.annotation.security.PermitAll;
import jakarta.servlet.http.HttpServletRequest;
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
    public ResponseEntity<VocabDto> addVocab(@RequestBody VocabDto vocabDto, HttpServletRequest request) {
        String userSub = (String) request.getAttribute("userSub");
        return ResponseEntity.ok(vocabService.addOrUpdateVocab(userSub, vocabDto));
    }

    @GetMapping
    public ResponseEntity<List<VocabDto>> syncVocab(@RequestParam(required = false) Instant since,
            HttpServletRequest request) {
        String userSub = (String) request.getAttribute("userSub");
        return ResponseEntity.ok(vocabService.sync(userSub, since));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<VocabDto> updateVocab(@PathVariable UUID id, @RequestBody VocabDto vocabDto,
            HttpServletRequest request) {
        String userSub = (String) request.getAttribute("userSub");
        return ResponseEntity.ok(vocabService.updateVocab(id, userSub, vocabDto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVocab(@PathVariable UUID id, HttpServletRequest request) {
        String userSub = (String) request.getAttribute("userSub");
        vocabService.deleteVocab(id, userSub);
        return ResponseEntity.noContent().build();
    }
}
