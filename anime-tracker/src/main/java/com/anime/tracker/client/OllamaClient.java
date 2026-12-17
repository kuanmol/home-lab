
package com.anime.tracker.client;

import com.anime.tracker.exception.OllamaException;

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
                "stream", false,
                "think", false,
                "options", Map.of(
                        "num_predict", 1000
                )
        );

        try {

            Map<?, ?> response = restClient.post()
                    .uri("/api/chat")
                    .body(request)
                    .retrieve()
                    .body(Map.class);

            if (response == null ||
                    !(response.get("message") instanceof Map<?, ?> message) ||
                    !(message.get("content") instanceof String content) ||
                    content.isBlank()) {

                throw new OllamaException(
                        "Invalid or empty response received from Ollama"
                );
            }

            return content;

        } catch (OllamaException ex) {

            throw ex;

        } catch (Exception ex) {

            throw new OllamaException(
                    "Ollama is currently unavailable. Please try again later.",
                    ex
            );
        }
    }

}
