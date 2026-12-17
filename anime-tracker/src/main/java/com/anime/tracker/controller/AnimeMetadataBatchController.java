package com.anime.tracker.controller;

import com.anime.tracker.service.AnimeMetadataBatchService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/metadata")
public class AnimeMetadataBatchController {

    private final AnimeMetadataBatchService batchService;

    public AnimeMetadataBatchController(
            AnimeMetadataBatchService batchService) {
        this.batchService = batchService;
    }

    @PostMapping("/fetch-all")
    public AnimeMetadataBatchService.BatchResult fetchAll() {
        return batchService.fetchAllMetadata();
    }
}
