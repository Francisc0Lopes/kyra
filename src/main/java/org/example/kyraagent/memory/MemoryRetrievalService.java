package org.example.kyraagent.memory;

import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
public class MemoryRetrievalService {

    private static final double MIN_RELEVANCE_SCORE = 0.40;
    private static final int MAX_RETRIEVED_MEMORIES = 5;
    private final MemoryService memoryService;

    public MemoryRetrievalService(MemoryService memoryService) {
        this.memoryService = memoryService;
    }

    public List<Memory> retrieveRelevantMemories(String message) {

        if (message == null || message.isBlank()) {
            return List.of();
        }

        Set<String> messageWords = MemoryNormalizer.normalize(message);

        if (messageWords.isEmpty()) {
            return List.of();
        }

        List<ScoredMemory> scoredMemories = memoryService.getAllMemories()
                .stream()
                .map(memory -> new ScoredMemory(
                        memory,
                        calculateRelevance(
                                messageWords,
                                memory.getContent()
                        )
                ))
                .toList();

        List<Memory> preferences = scoredMemories.stream()
                .filter(scoredMemory ->
                        "PREFERENCE".equalsIgnoreCase(
                                scoredMemory.memory().getCategory()
                        )
                )
                .sorted(
                        Comparator.comparingDouble(
                                ScoredMemory::score
                        ).reversed()
                )
                .map(ScoredMemory::memory)
                .toList();

        List<Memory> contextualMemories = scoredMemories.stream()
                .filter(scoredMemory ->
                        !"PREFERENCE".equalsIgnoreCase(
                                scoredMemory.memory().getCategory()
                        )
                )
                .filter(scoredMemory ->
                        scoredMemory.score() >= MIN_RELEVANCE_SCORE
                )
                .sorted(
                        Comparator.comparingDouble(
                                ScoredMemory::score
                        ).reversed()
                )
                .limit(MAX_RETRIEVED_MEMORIES)
                .map(ScoredMemory::memory)
                .toList();

        return java.util.stream.Stream.concat(
                preferences.stream(),
                contextualMemories.stream()
        ).toList();
    }

    private double calculateRelevance(
            Set<String> messageWords,
            String memoryContent
    ) {

        Set<String> memoryWords =
                MemoryNormalizer.normalize(memoryContent);

        if (memoryWords.isEmpty()) {
            return 0.0;
        }

        long commonWords = messageWords.stream()
                .filter(memoryWords::contains)
                .count();

        return (double) commonWords / messageWords.size();
    }

    private record ScoredMemory(
            Memory memory,
            double score
    ) {
    }
}