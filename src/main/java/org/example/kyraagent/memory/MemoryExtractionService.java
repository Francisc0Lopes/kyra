package org.example.kyraagent.memory;

import org.example.kyraagent.ai.OllamaService;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;

@Service
public class MemoryExtractionService {

    private static final Logger log =
            LoggerFactory.getLogger(MemoryExtractionService.class);

    private static final Set<String> ALLOWED_CATEGORIES = Set.of(
            "PREFERENCE",
            "GOAL",
            "PROJECT",
            "EDUCATION",
            "HABIT",
            "INTEREST"
    );

    private static final double MIN_CONFIDENCE = 0.80;
    private static final int MAX_MEMORIES_PER_MESSAGE = 3;
    private static final int MAX_CONTENT_LENGTH = 500;

    private final OllamaService ollamaService;
    private final MemoryService memoryService;
    private final ObjectMapper objectMapper;

    public MemoryExtractionService(
            OllamaService ollamaService,
            MemoryService memoryService,
            ObjectMapper objectMapper
    ) {
        this.ollamaService = ollamaService;
        this.memoryService = memoryService;
        this.objectMapper = objectMapper;
    }

    public void extractFromMessage(String userMessage) {

        if (userMessage == null || userMessage.isBlank()) {
            return;
        }

        try {
            String json = ollamaService.extractMemories(userMessage);

            JsonNode root = objectMapper.readTree(json);
            JsonNode memories = root.get("memories");

            if (memories == null || !memories.isArray()) {
                log.warn("Invalid memory extraction JSON structure.");
                return;
            }

            int savedCount = 0;

            for (JsonNode candidate : memories) {

                if (savedCount >= MAX_MEMORIES_PER_MESSAGE) {
                    break;
                }

                String category = candidate.path("category").asText("");
                String content = candidate.path("content").asText("");

                JsonNode confidenceNode = candidate.get("confidence");

                if (confidenceNode == null || !confidenceNode.isNumber()) {
                    continue;
                }

                double confidence = confidenceNode.asDouble();

                category = category.trim().toUpperCase();
                content = content.trim();

                if (!ALLOWED_CATEGORIES.contains(category)) {
                    continue;
                }

                if (content.length() < 5 ||
                        content.length() > MAX_CONTENT_LENGTH) {
                    continue;
                }

                if (confidence < MIN_CONFIDENCE || confidence > 1.0) {
                    continue;
                }

                memoryService.saveExtractedMemory(
                        category,
                        content,
                        confidence
                );

                savedCount++;
            }

            log.info("Memory extraction completed. Processed: {}", savedCount);

        } catch (Exception exception) {
            log.warn(
                    "Memory extraction failed. Conversation will continue.",
                    exception
            );
        }
    }
}
