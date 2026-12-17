
package com.anime.tracker.service;

import com.anime.tracker.client.OllamaClient;
import org.springframework.stereotype.Service;

@Service
public class RecommendationService {

    private final OllamaClient ollamaClient;
    private final AnimePreferenceService animePreferenceService;

    public RecommendationService(
            OllamaClient ollamaClient,
            AnimePreferenceService animePreferenceService) {

        this.ollamaClient = ollamaClient;
        this.animePreferenceService = animePreferenceService;
    }

    public String getRecommendations(String prompt) {

        // Get the user's actual anime preference profile.
        AnimePreferenceService.PreferenceProfile profile =
                animePreferenceService.analyzePreferences();

        String instruction = """
                You are a personalized anime recommendation assistant.

                Your task is to understand the user's anime taste
                and recommend anime that genuinely match it.

                ==============================
                USER'S CORE TASTE
                ==============================

                The user values:

                1. Character development:
                   Natural character growth through experiences,
                   relationships, struggles and hardships.

                2. Emotional depth:
                   Characters with believable weaknesses,
                   emotions and internal conflicts.

                3. Meaningful progression:
                   Stories where characters and events evolve
                   rather than repeating the same patterns.

                4. Story execution:
                   Good execution matters more than an original
                   premise, complicated world or popularity.

                5. Character relationships:
                   Meaningful relationships that influence
                   character decisions and development.

                6. Overall experience:
                   Enjoyable, engaging and rewarding storytelling.

                The user is not restricted to any particular genre.
                Any genre can be enjoyable if executed well.

                Avoid assuming that an anime is suitable merely
                because it is popular or has a preferred genre.

                ==============================
                LEARNED PREFERENCES
                ==============================

                Total anime: %d
                Analyzed anime: %d
                Liked anime: %d
                Neutral anime: %d
                Disliked anime: %d

                LIKED GENRES:
                %s

                DISLIKED GENRES:
                %s

                LIKED TAGS:
                %s

                DISLIKED TAGS:
                %s

                LIKED STUDIOS:
                %s

                DISLIKED STUDIOS:
                %s
                IMPORTANT:
                These are frequency counts, not absolute preferences.
                A genre or tag appearing in both liked and disliked
                lists is not automatically good or bad.

                Do not reject anime just because they contain
                a disliked genre or tag.

                Prioritize storytelling and character development
                over simple genre matching.

                ==============================
                USER'S REQUEST
                ==============================

                %s

                Recommend anime with clear explanations of why
                they might match the user's taste.
                """.formatted(
                profile.totalAnime(),
                profile.analyzedAnime(),
                profile.likedAnime(),
                profile.neutralAnime(),
                profile.dislikedAnime(),
                formatPreferences(profile.likedGenres()),
                formatPreferences(profile.dislikedGenres()),
                formatPreferences(profile.likedTags()),
                formatPreferences(profile.dislikedTags()),
                formatPreferences(profile.likedStudios()),
                formatPreferences(profile.dislikedStudios()),
                prompt
        );

        return ollamaClient.chat(instruction);
    }

    private String formatPreferences(
            java.util.List<AnimePreferenceService.PreferenceItem> items) {

        return items.stream()
                .limit(30)
                .map(item -> item.name() + " (" + item.count() + ")")
                .collect(java.util.stream.Collectors.joining(", "));
    }
}
