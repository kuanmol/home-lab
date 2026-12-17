package com.anime.tracker.model;

import java.util.List;

public record AnimeMetadata(
        Integer anilistId,
        String title,
        String description,
        List<String> genres,
        List<AnimeTag> tags,
        List<AnimeCharacter> characters,
        List<String> studios
) {
    public record AnimeTag(
            String name,
            Integer rank,
            String category
    ) {}

    public record AnimeCharacter(
            String name,
            String role,
            String description
    ) {}
}
