package com.anime.tracker.service;

import com.anime.tracker.model.Anime;
import com.anime.tracker.exception.AnimeNotFoundException;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AnimeService {

    private final List<Anime> animeList = new ArrayList<>();

    private Long nextId = 1L;

    // CREATE
    public Anime addAnime(Anime anime) {

        anime.setId(nextId++);
        animeList.add(anime);

        return anime;
    }

    // READ ALL
    public List<Anime> getAllAnime() {
        return new ArrayList<>(animeList);
    }

    // READ BY ID
    public Anime getAnimeById(Long id) {

        return animeList.stream()
                .filter(anime -> anime.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new AnimeNotFoundException(id));
    }

    // UPDATE
    public Anime updateAnime(Long id, Anime updatedAnime) {

        Anime existingAnime = getAnimeById(id);

        existingAnime.setTitle(updatedAnime.getTitle());
        existingAnime.setGenre(updatedAnime.getGenre());
        existingAnime.setEpisodes(updatedAnime.getEpisodes());
        existingAnime.setRating(updatedAnime.getRating());
        existingAnime.setStatus(updatedAnime.getStatus());

        return existingAnime;
    }

    // DELETE
    public void deleteAnime(Long id) {

        Anime anime = getAnimeById(id);

        animeList.remove(anime);
    }

    // CHECK DUPLICATE ANILIST ID
    public boolean existsByAnilistId(Long anilistId) {

        if (anilistId == null) {
            return false;
        }

        return animeList.stream()
                .anyMatch(anime ->
                        anilistId.equals(anime.getAnilistId()));
    }
}