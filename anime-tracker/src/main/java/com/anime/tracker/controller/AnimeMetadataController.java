
package com.anime.tracker.controller;

import com.anime.tracker.model.AnimeMetadata;
import com.anime.tracker.service.AnimeMetadataService;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/metadata")
public class AnimeMetadataController {

    private final AnimeMetadataService metadataService;

    public AnimeMetadataController(
            AnimeMetadataService metadataService) {
        this.metadataService = metadataService;
    }

    @GetMapping("/anime/{anilistId}")
    public AnimeMetadata getMetadata(
            @PathVariable Long anilistId) {

        return metadataService.getMetadata(anilistId);
    }
}
