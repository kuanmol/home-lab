package com.anime.tracker.service;

import com.anime.tracker.model.Anime;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class AnimeImportService {

    private final AnimeService animeService;
    private final ObjectMapper objectMapper;

    public AnimeImportService(
            AnimeService animeService,
            ObjectMapper objectMapper) {

        this.animeService = animeService;
        this.objectMapper = objectMapper;
    }

    public ImportResult importJson(MultipartFile file) throws Exception {

        List<Anime> animeList = objectMapper.readValue(
                file.getInputStream(),
                new TypeReference<List<Anime>>() {
                }
        );

        return importAnime(animeList);
    }

    public ImportResult importCsv(MultipartFile file) throws Exception {

        List<Anime> animeList = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        file.getInputStream(),
                        StandardCharsets.UTF_8))) {

            String headerLine = reader.readLine();

            if (headerLine.startsWith("\uFEFF")) {
                headerLine = headerLine.substring(1);
            }

            if (headerLine == null) {
                throw new IllegalArgumentException("CSV file is empty");
            }

            List<String> headers = parseCsvLine(headerLine);

            int anilistIndex = headers.indexOf("anilistId");
            int titleIndex = headers.indexOf("title");
            int genreIndex = headers.indexOf("genre");
            int episodesIndex = headers.indexOf("episodes");
            int ratingIndex = headers.indexOf("rating");
            int statusIndex = headers.indexOf("status");

            if (titleIndex < 0 || genreIndex < 0 ||
                    episodesIndex < 0 || ratingIndex < 0 ||
                    statusIndex < 0 || anilistIndex < 0) {

                throw new IllegalArgumentException(
                        "CSV must contain: anilistId,title,genre,episodes,rating,status");
            }

            String line;

            while ((line = reader.readLine()) != null) {

                if (line.isBlank()) {
                    continue;
                }

                List<String> values = parseCsvLine(line);

                if (values.size() != headers.size()) {
                    continue;
                }

                try {
                    Anime anime = new Anime();

                    anime.setAnilistId(
                            Long.parseLong(values.get(anilistIndex)));

                    anime.setTitle(values.get(titleIndex));
                    anime.setGenre(values.get(genreIndex));

                    anime.setEpisodes(
                            Integer.parseInt(values.get(episodesIndex)));

                    anime.setRating(
                            Double.parseDouble(values.get(ratingIndex)));

                    anime.setStatus(values.get(statusIndex));

                    animeList.add(anime);

                } catch (NumberFormatException ex) {
                    // Invalid records are excluded from the import.
                }
            }
        }

        return importAnime(animeList);
    }

    private ImportResult importAnime(List<Anime> animeList) {

        int imported = 0;
        int duplicates = 0;
        int invalid = 0;

        for (Anime anime : animeList) {

            if (!isValid(anime)) {
                invalid++;
                continue;
            }

            if (animeService.existsByAnilistId(anime.getAnilistId())) {
                duplicates++;
                continue;
            }

            anime.setId(null);
            animeService.addAnime(anime);

            imported++;
        }

        return new ImportResult(
                animeList.size(),
                imported,
                duplicates,
                invalid
        );
    }

    private boolean isValid(Anime anime) {

        if (anime == null ||
                anime.getAnilistId() == null ||
                anime.getAnilistId() <= 0 ||
                anime.getTitle() == null ||
                anime.getTitle().isBlank() ||
                anime.getTitle().length() > 200 ||
                anime.getGenre() == null ||
                anime.getGenre().isBlank() ||
                anime.getEpisodes() < 0 ||
                anime.getRating() == null ||
                !Double.isFinite(anime.getRating()) ||
                anime.getRating() < 0 ||
                anime.getRating() > 10 ||
                anime.getStatus() == null) {

            return false;
        }

        return List.of(
                "WATCHING",
                "COMPLETED",
                "PLAN_TO_WATCH",
                "PAUSED",
                "DROPPED"
        ).contains(anime.getStatus().toUpperCase(Locale.ROOT));
    }

    // Handles commas and quoted values in CSV fields.
    private List<String> parseCsvLine(String line) {

        List<String> values = new ArrayList<>();
        StringBuilder value = new StringBuilder();

        boolean insideQuotes = false;

        for (int i = 0; i < line.length(); i++) {

            char current = line.charAt(i);

            if (current == '"') {

                if (insideQuotes &&
                        i + 1 < line.length() &&
                        line.charAt(i + 1) == '"') {

                    value.append('"');
                    i++;

                } else {
                    insideQuotes = !insideQuotes;
                }

            } else if (current == ',' && !insideQuotes) {

                values.add(value.toString().trim());
                value.setLength(0);

            } else {
                value.append(current);
            }
        }

        if (insideQuotes) {
            throw new IllegalArgumentException("Invalid CSV quoting");
        }

        values.add(value.toString().trim());

        return values;
    }

    public static class ImportResult {

        private final int totalRecords;
        private final int imported;
        private final int duplicates;
        private final int invalid;

        public ImportResult(
                int totalRecords,
                int imported,
                int duplicates,
                int invalid) {

            this.totalRecords = totalRecords;
            this.imported = imported;
            this.duplicates = duplicates;
            this.invalid = invalid;
        }

        public int getTotalRecords() {
            return totalRecords;
        }

        public int getImported() {
            return imported;
        }

        public int getDuplicates() {
            return duplicates;
        }

        public int getInvalid() {
            return invalid;
        }
    }
}