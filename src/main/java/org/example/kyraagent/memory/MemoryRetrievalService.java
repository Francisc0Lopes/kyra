package org.example.kyraagent.memory;

import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.Map;

@Service
public class MemoryRetrievalService {

    private static final double MIN_RELEVANCE_SCORE = 0.40;
    private static final int MAX_RETRIEVED_MEMORIES = 5;
    private final MemoryService memoryService;
    private final MemoryIntentClassifier intentClassifier;
    private static final double LEXICAL_WEIGHT = 0.60;
    private static final double INTENT_WEIGHT = 0.40;

    private static final Map<String, String> WORD_EQUIVALENCES = Map.of(
            "projetos", "projeto",
            "pessoais", "pessoal",
            "objetivos", "objetivo",
            "profissionais", "profissional"
    );

    public MemoryRetrievalService(
            MemoryService memoryService,
            MemoryIntentClassifier intentClassifier
    ) {
        this.memoryService = memoryService;
        this.intentClassifier = intentClassifier;
    }

    public List<Memory> retrieveRelevantMemories(String message) {

        if (message == null || message.isBlank()) {
            return List.of();
        }

        Set<String> messageWords = normalizeForRetrieval(message);

        if (messageWords.isEmpty()) {
            return List.of();
        }
        Set<MemoryIntentClassifier.MemoryIntent> detectedIntents =
                intentClassifier.classify(message);

        List<ScoredMemory> scoredMemories = memoryService.getAllMemories()
                .stream()
                .map(memory -> new ScoredMemory(
                        memory,
                        calculateCombinedScore(
                                messageWords,
                                memory,
                                detectedIntents
                        )
                ))
                .toList();;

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
                normalizeForRetrieval(memoryContent);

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

    private Set<String> normalizeForRetrieval(String content) {
        return MemoryNormalizer.normalize(content)
                .stream()
                .map(word -> WORD_EQUIVALENCES.getOrDefault(word, word))
                .collect(java.util.stream.Collectors.toSet());
    }

    private double calculateCombinedScore(
            Set<String> messageWords,
            Memory memory,
            Set<MemoryIntentClassifier.MemoryIntent> detectedIntents
    ) {
        double lexicalScore = calculateRelevance(
                messageWords,
                memory.getContent()
        );

        boolean intentMatch = detectedIntents.stream()
                .anyMatch(intent ->
                        intent.name().equalsIgnoreCase(memory.getCategory())
                );

        if (!intentMatch) {
            return lexicalScore;
        }

        return (lexicalScore * LEXICAL_WEIGHT)
                + INTENT_WEIGHT;
    }
}