
package com.anime.tracker.service;

import com.anime.tracker.model.Anime;
import com.anime.tracker.model.AnimeMetadata;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnimePreferenceService {

    private static final double LIKED_RATING = 8.0;
    private static final double DISLIKED_RATING = 5.0;

    private final AnimeService animeService;
    private final AnimeMetadataService metadataService;

    public AnimePreferenceService(
            AnimeService animeService,
            AnimeMetadataService metadataService) {

        this.animeService = animeService;
        this.metadataService = metadataService;
    }

    // BUILD PREFERENCE PROFILE
    public PreferenceProfile analyzePreferences() {

        List<Anime> animeList = animeService.getAllAnime();

        Map<String, Integer> likedGenres = new HashMap<>();
        Map<String, Integer> dislikedGenres = new HashMap<>();

        Map<String, Integer> likedTags = new HashMap<>();
        Map<String, Integer> dislikedTags = new HashMap<>();

        Map<String, Integer> likedStudios = new HashMap<>();
        Map<String, Integer> dislikedStudios = new HashMap<>();

        int likedCount = 0;
        int dislikedCount = 0;
        int neutralCount = 0;
        int analyzedCount = 0;
        int missingMetadataCount = 0;

        for (Anime anime : animeList) {

            if (anime.getRating() == null || anime.getAnilistId() == null) {
                missingMetadataCount++;
                continue;
            }

            if (!metadataService.hasMetadata(anime.getAnilistId())) {
                missingMetadataCount++;
                continue;
            }

            AnimeMetadata metadata =
                    metadataService.getMetadata(anime.getAnilistId());

            if (metadata == null) {
                missingMetadataCount++;
                continue;
            }

            analyzedCount++;

            double rating = anime.getRating();

            boolean liked = rating >= LIKED_RATING;
            boolean disliked = rating <= DISLIKED_RATING;

            if (liked) {
                likedCount++;
            } else if (disliked) {
                dislikedCount++;
            } else {
                neutralCount++;
            }

            if (!liked && !disliked) {
                continue;
            }

            Map<String, Integer> genreMap =
                    liked ? likedGenres : dislikedGenres;

            Map<String, Integer> tagMap =
                    liked ? likedTags : dislikedTags;

            Map<String, Integer> studioMap =
                    liked ? likedStudios : dislikedStudios;

            // GENRES
            if (metadata.genres() != null) {
                for (String genre : metadata.genres()) {
                    addToCount(genreMap, genre);
                }
            }

            // TAGS
            if (metadata.tags() != null) {
                for (AnimeMetadata.AnimeTag tag : metadata.tags()) {
                    if (tag != null) {
                        addToCount(tagMap, tag.name());
                    }
                }
            }

            // STUDIOS
            if (metadata.studios() != null) {
                for (String studio : metadata.studios()) {
                    addToCount(studioMap, studio);
                }
            }
        }

        return new PreferenceProfile(
                animeList.size(),
                analyzedCount,
                missingMetadataCount,
                likedCount,
                neutralCount,
                dislikedCount,
                toPreferenceItems(likedGenres),
                toPreferenceItems(dislikedGenres),
                toPreferenceItems(likedTags),
                toPreferenceItems(dislikedTags),
                toPreferenceItems(likedStudios),
                toPreferenceItems(dislikedStudios)
        );
    }

    // INCREMENT METADATA FREQUENCY
    private void addToCount(Map<String, Integer> counts, String value) {

        if (value == null || value.isBlank()) {
            return;
        }

        counts.merge(value.trim(), 1, Integer::sum);
    }

    // SORT PREFERENCES BY FREQUENCY
    private List<PreferenceItem> toPreferenceItems(
            Map<String, Integer> counts) {

        List<PreferenceItem> items = new ArrayList<>();

        counts.forEach((name, count) ->
                items.add(new PreferenceItem(name, count)));

        items.sort(
                Comparator.comparingInt(PreferenceItem::count).reversed()
        );

        return items;
    }

    // PREFERENCE PROFILE RESPONSE
    public record PreferenceProfile(
            int totalAnime,
            int analyzedAnime,
            int missingMetadata,
            int likedAnime,
            int neutralAnime,
            int dislikedAnime,
            List<PreferenceItem> likedGenres,
            List<PreferenceItem> dislikedGenres,
            List<PreferenceItem> likedTags,
            List<PreferenceItem> dislikedTags,
            List<PreferenceItem> likedStudios,
            List<PreferenceItem> dislikedStudios
    ) {}

    // INDIVIDUAL PREFERENCE ITEM
    public record PreferenceItem(
            String name,
            int count
    ) {}
}
