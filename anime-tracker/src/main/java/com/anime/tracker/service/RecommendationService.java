package com.anime.tracker.service;

import com.anime.tracker.client.OllamaClient;
import org.springframework.stereotype.Service;

@Service
public class RecommendationService {

    private final OllamaClient ollamaClient;

    public RecommendationService(OllamaClient ollamaClient) {
        this.ollamaClient = ollamaClient;
    }

    public String getRecommendations(String prompt) {

        String instruction = """
                You are an anime recommendation assistant.

                Recommend anime based on the user's preferences.

                For each recommendation provide:
                1. Anime title
                2. Genres
                3. Short explanation

                User request:
                """ + prompt;

        return ollamaClient.chat(instruction);
    }
}
