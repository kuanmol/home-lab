
package com.anime.tracker.service;

import com.anime.tracker.model.Anime;
import com.anime.tracker.model.AnimeMetadata;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AnimeMetadataBatchService {

    private static final long REQUEST_DELAY_MS = 2100;

    private final AnimeService animeService;
    private final AnimeMetadataService metadataService;

    public AnimeMetadataBatchService(
            AnimeService animeService,
            AnimeMetadataService metadataService) {

        this.animeService = animeService;
        this.metadataService = metadataService;
    }

    public BatchResult fetchAllMetadata() {

        List<Anime> animeList = animeService.getAllAnime();

        int total = animeList.size();
        int fetched = 0;
        int skipped = 0;
        int failed = 0;

        List<String> errors = new ArrayList<>();

        boolean firstRequest = true;

        for (Anime anime : animeList) {

            Long anilistId = anime.getAnilistId();

            if (anilistId == null) {
                skipped++;
                continue;
            }

            if (metadataService.hasMetadata(anilistId)) {
                skipped++;
                continue;
            }

            // Add a delay between AniList API requests.
            if (!firstRequest) {
                try {
                    Thread.sleep(REQUEST_DELAY_MS);

                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();

                    throw new IllegalStateException(
                            "Metadata batch interrupted",
                            ex
                    );
                }
            }

            firstRequest = false;

            try {
                AnimeMetadata metadata =
                        metadataService.getMetadata(anilistId);

                if (metadata != null) {
                    fetched++;
                }

            } catch (Exception ex) {
                failed++;

                errors.add(
                        anime.getTitle() + ": " + ex.getMessage()
                );
            }
        }

        return new BatchResult(
                total,
                fetched,
                skipped,
                failed,
                errors
        );
    }

    public record BatchResult(
            int total,
            int fetched,
            int skipped,
            int failed,
            List<String> errors
    ) {}
}
