package com.anime.tracker.controller;

import com.anime.tracker.service.RecommendationService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(
            RecommendationService recommendationService) {

        this.recommendationService = recommendationService;
    }

    @PostMapping
    public Map<String, String> recommend(
            @RequestBody Map<String, String> request) {

        String prompt = request.get("prompt");

        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException(
                    "Recommendation prompt cannot be empty"
            );
        }

        return Map.of(
                "recommendations",
                recommendationService.getRecommendations(prompt)
        );
    }
}
