package org.example.kyraagent.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

@Service
public class OllamaEmbeddingService {

    private final RestClient restClient;
    private final String embeddingModel;

    public OllamaEmbeddingService(
            RestClient restClient,
            @Value("${ollama.embedding-model}") String embeddingModel
    ) {
        this.restClient = restClient;
        this.embeddingModel = embeddingModel;
    }

    public String getEmbeddingModel() {
        return embeddingModel;
    }

    public List<Double> generateEmbedding(String text) {

        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(
                    "Text cannot be empty."
            );
        }

        EmbedRequest request = new EmbedRequest(
                embeddingModel,
                text
        );

        EmbedResponse response = restClient.post()
                .uri("/api/embed")
                .body(request)
                .retrieve()
                .body(EmbedResponse.class);

        if (response == null
                || response.embeddings() == null
                || response.embeddings().isEmpty()) {
            throw new IllegalStateException(
                    "Ollama returned an empty embedding."
            );
        }

        return response.embeddings().getFirst();
    }

    private record EmbedRequest(
            String model,
            String input
    ) {}

    private record EmbedResponse(
            String model,
            List<List<Double>> embeddings
    ) {}
}