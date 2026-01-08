package com.vocab.collector.controller;

import com.vocab.collector.dto.UserStatsDto;
import com.vocab.collector.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final AnalyticsService analyticsService;

    @GetMapping("/me/stats")
    public ResponseEntity<UserStatsDto> getUserStats(@RequestAttribute("userSub") String userSub) {
        return ResponseEntity.ok(analyticsService.getUserStats(userSub));
    }
}
