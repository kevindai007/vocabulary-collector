package com.vocab.collector.controller;

import com.vocab.collector.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/v1/stats")
@RequiredArgsConstructor
public class StatsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/heatmap")
    public ResponseEntity<List<Map<String, Object>>> getHeatmap(@RequestAttribute("userSub") String userSub) {
        return ResponseEntity.ok(analyticsService.getHeatmapData(userSub));
    }

    @GetMapping("/sources")
    public ResponseEntity<List<Map<String, Object>>> getSources(@RequestAttribute("userSub") String userSub) {
        return ResponseEntity.ok(analyticsService.getSourceDistribution(userSub));
    }
}
