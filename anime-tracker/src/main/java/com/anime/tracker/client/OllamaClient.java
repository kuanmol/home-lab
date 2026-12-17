
package com.anime.tracker.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class OllamaClient {

    private final RestClient restClient;
    private final String model;

    public OllamaClient(
            RestClient ollamaRestClient,
            @Value("${ollama.model}") String model) {

        this.restClient = ollamaRestClient;
        this.model = model;
    }

    public String chat(String prompt) {

        Map<String, Object> request = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of(
                                "role", "user",
                                "content", prompt
                        )
                ),
                "stream", false
        );

        Map<?, ?> response = restClient.post()
                .uri("/api/chat")
                .body(request)
                .retrieve()
                .body(Map.class);

        if (response == null ||
                !(response.get("message") instanceof Map<?, ?> message) ||
                !(message.get("content") instanceof String content)) {

            throw new IllegalStateException(
                    "Invalid response received from Ollama"
            );
        }

        return content;
    }
}
