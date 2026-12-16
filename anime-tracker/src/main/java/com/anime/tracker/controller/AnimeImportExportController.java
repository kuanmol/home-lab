package com.anime.tracker.controller;

import com.anime.tracker.model.Anime;
import com.anime.tracker.service.AnimeService;
import com.anime.tracker.service.AnimeImportService;
import com.anime.tracker.service.AnimeImportService.ImportResult;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/anime")
public class AnimeImportExportController {

    private final AnimeService animeService;
    private final AnimeImportService importService;

    public AnimeImportExportController(
            AnimeService animeService,
            AnimeImportService importService) {

        this.animeService = animeService;
        this.importService = importService;
    }

    // JSON IMPORT
    @PostMapping(
            value = "/import/json",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ImportResult> importJson(
            @RequestParam("file") MultipartFile file)
            throws Exception {

        validateFile(file);

        return ResponseEntity.ok(
                importService.importJson(file)
        );
    }

    // CSV IMPORT
    @PostMapping(
            value = "/import/csv",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ImportResult> importCsv(
            @RequestParam("file") MultipartFile file)
            throws Exception {

        validateFile(file);

        return ResponseEntity.ok(
                importService.importCsv(file)
        );
    }

    // JSON EXPORT
    @GetMapping("/export/json")
    public ResponseEntity<List<Anime>> exportJson() {

        List<Anime> animeList = animeService.getAllAnime();

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=anime-library.json"
                )
                .contentType(MediaType.APPLICATION_JSON)
                .body(animeList);
    }

    private void validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please upload a valid file"
            );
        }

        if (file.getSize() > 10 * 1024 * 1024) {
            throw new IllegalArgumentException(
                    "File size cannot exceed 10 MB"
            );
        }
    }
}