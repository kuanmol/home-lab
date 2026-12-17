
package com.anime.tracker.service;

import com.anime.tracker.model.AnimeMetadata;

import com.fasterxml.jackson.annotation.JsonProperty;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AnimeMetadataService {

    private static final String ANILIST_URL =
            "https://graphql.anilist.co";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final File metadataFile;

    private final Map<Long, AnimeMetadata> cache =
            new ConcurrentHashMap<>();

    private static final String QUERY = """
            query ($id: Int) {
              Media(id: $id, type: ANIME) {
                id
                title {
                  romaji
                  english
                }
                description(asHtml: false)
                genres
                tags {
                  name
                  rank
                  category
                }
                characters(page: 1, perPage: 10, sort: [ROLE]) {
                  edges {
                    role
                    node {
                      name {
                        full
                      }
                      description
                    }
                  }
                }
                studios {
                  nodes {
                    name
                  }
                }
              }
            }
            """;

    public AnimeMetadataService(
            ObjectMapper objectMapper,
            @Value("${anime.metadata.file:data/anime-metadata.json}")
            String filePath) {

        this.objectMapper = objectMapper;
        this.metadataFile = new File(filePath);

        this.restClient = RestClient.builder()
                .baseUrl(ANILIST_URL)
                .defaultHeader("Content-Type", "application/json")
                .defaultHeader("Accept", "application/json")
                .build();

        loadMetadata();
    }

    private void loadMetadata() {

        try {
            if (!metadataFile.exists()) {
                return;
            }

            List<AnimeMetadata> savedMetadata =
                    objectMapper.readValue(
                            metadataFile,
                            new TypeReference<List<AnimeMetadata>>() {
                            }
                    );

            for (AnimeMetadata metadata : savedMetadata) {
                if (metadata.anilistId() != null) {
                    cache.put(
                            metadata.anilistId().longValue(),
                            metadata
                    );
                }
            }

            System.out.println(
                    "Loaded " + cache.size() +
                            " anime metadata records from JSON"
            );

        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Could not load anime metadata",
                    ex
            );
        }
    }

    private synchronized void saveMetadata() {

        try {
            File parent = metadataFile.getParentFile();

            if (parent != null) {
                parent.mkdirs();
            }

            objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValue(metadataFile, cache.values());

        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Could not save anime metadata",
                    ex
            );
        }
    }

    public AnimeMetadata getMetadata(Long anilistId) {

        if (anilistId == null ||
                anilistId <= 0 ||
                anilistId > Integer.MAX_VALUE) {

            throw new IllegalArgumentException("Invalid AniList ID");
        }

        AnimeMetadata metadata = cache.get(anilistId);

        if (metadata != null) {
            return metadata;
        }

        synchronized (this) {
            metadata = cache.get(anilistId);

            if (metadata != null) {
                return metadata;
            }

            metadata = fetchFromAniList(anilistId);
            cache.put(anilistId, metadata);
            saveMetadata();
            return metadata;
        }
    }

    private AnimeMetadata fetchFromAniList(Long anilistId) {

        AniListResponse response = restClient.post()
                .body(Map.of(
                        "query", QUERY,
                        "variables", Map.of(
                                "id", anilistId.intValue()
                        )
                ))
                .retrieve()
                .body(AniListResponse.class);

        if (response == null ||
                response.data() == null ||
                response.data().media() == null) {

            throw new IllegalStateException(
                    "Anime metadata not found on AniList: " + anilistId
            );
        }

        Media media = response.data().media();

        String title = media.title().english() != null
                ? media.title().english()
                : media.title().romaji();

        List<AnimeMetadata.AnimeTag> tags =
                media.tags().stream()
                        .map(tag -> new AnimeMetadata.AnimeTag(
                                tag.name(),
                                tag.rank(),
                                tag.category()
                        ))
                        .toList();

        List<AnimeMetadata.AnimeCharacter> characters =
                media.characters().edges().stream()
                        .map(edge -> new AnimeMetadata.AnimeCharacter(
                                edge.node().name().full(),
                                edge.role(),
                                edge.node().description()
                        ))
                        .toList();

        List<String> studios = media.studios().nodes()
                .stream()
                .map(Studio::name)
                .toList();

        return new AnimeMetadata(
                media.id(),
                title,
                media.description(),
                media.genres(),
                tags,
                characters,
                studios
        );
    }

    private record AniListResponse(AniListData data) {
    }

    private record AniListData(
            @JsonProperty("Media") Media media
    ) {
    }

    private record Media(
            Integer id,
            MediaTitle title,
            String description,
            List<String> genres,
            List<Tag> tags,
            CharacterConnection characters,
            StudioConnection studios
    ) {
    }

    private record MediaTitle(String romaji, String english) {
    }

    private record Tag(String name, Integer rank, String category) {
    }

    private record CharacterConnection(List<CharacterEdge> edges) {
    }

    private record CharacterEdge(String role, CharacterNode node) {
    }

    private record CharacterNode(
            CharacterName name,
            String description
    ) {
    }

    private record CharacterName(String full) {
    }

    private record StudioConnection(List<Studio> nodes) {
    }

    private record Studio(String name) {
    }
}
