package org.example.kyraagent.memory;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import org.example.kyraagent.ai.OllamaEmbeddingService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MemoryEmbeddingService {

    private final OllamaEmbeddingService ollamaEmbeddingService;
    private final ObjectMapper objectMapper;

    public MemoryEmbeddingService(
            OllamaEmbeddingService ollamaEmbeddingService,
            ObjectMapper objectMapper
    ) {
        this.ollamaEmbeddingService = ollamaEmbeddingService;
        this.objectMapper = objectMapper;
    }

    public String generateEmbeddingJson(String content) {
        List<Double> embedding =
                ollamaEmbeddingService.generateEmbedding(content);

        return objectMapper.writeValueAsString(embedding);
    }

    public List<Double> parseEmbedding(String embeddingJson) {
        if (embeddingJson == null || embeddingJson.isBlank()) {
            return List.of();
        }

        return objectMapper.readValue(
                embeddingJson,
                new TypeReference<List<Double>>() {}
        );
    }

    public String getEmbeddingModel() {
        return ollamaEmbeddingService.getEmbeddingModel();
    }
}