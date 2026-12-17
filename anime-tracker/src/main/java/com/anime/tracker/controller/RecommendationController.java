
package com.anime.tracker.controller;

import com.anime.tracker.service.RecommendationService;
import com.anime.tracker.service.AnimePreferenceService;

import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;
    private final AnimePreferenceService animePreferenceService;

    public RecommendationController(
            RecommendationService recommendationService,
            AnimePreferenceService animePreferenceService) {

        this.recommendationService = recommendationService;
        this.animePreferenceService = animePreferenceService;
    }

    // GET PREFERENCE PROFILE
    @GetMapping("/preferences")
    public AnimePreferenceService.PreferenceProfile getPreferences() {

        return animePreferenceService.analyzePreferences();
    }

    // GET RECOMMENDATIONS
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
