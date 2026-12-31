
package org.example.kyraagent.memory;

import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class MemoryRetrievalService {

    private static final double MIN_RELEVANCE_SCORE = 0.40;
    private static final int MAX_RETRIEVED_MEMORIES = 5;

    private static final double LEXICAL_WEIGHT = 0.30;
    private static final double SEMANTIC_WEIGHT = 0.50;
    private static final double INTENT_WEIGHT = 0.20;

    private static final double FALLBACK_LEXICAL_WEIGHT = 0.60;
    private static final double FALLBACK_INTENT_WEIGHT = 0.40;

    private static final Map<String, String> WORD_EQUIVALENCES = Map.of(
            "projetos", "projeto",
            "pessoais", "pessoal",
            "objetivos", "objetivo",
            "profissionais", "profissional"
    );

    private final MemoryService memoryService;
    private final MemoryIntentClassifier intentClassifier;
    private final MemoryEmbeddingService memoryEmbeddingService;
    private final MemorySimilarityService memorySimilarityService;

    public MemoryRetrievalService(
            MemoryService memoryService,
            MemoryIntentClassifier intentClassifier,
            MemoryEmbeddingService memoryEmbeddingService,
            MemorySimilarityService memorySimilarityService
    ) {
        this.memoryService = memoryService;
        this.intentClassifier = intentClassifier;
        this.memoryEmbeddingService = memoryEmbeddingService;
        this.memorySimilarityService = memorySimilarityService;
    }

    public List<Memory> retrieveRelevantMemories(String message) {

        if (message == null || message.isBlank()) {
            return List.of();
        }

        Set<String> messageWords = normalizeForRetrieval(message);

        if (messageWords.isEmpty()) {
            return List.of();
        }

        List<Memory> memories = memoryService.getAllMemories();

        Set<MemoryIntentClassifier.MemoryIntent> detectedIntents =
                intentClassifier.classify(message);

        // Generate the query embedding once.
        List<Double> queryVector = List.of();
        String queryModel = null;

        try {
            String queryEmbedding =
                    memoryEmbeddingService.generateEmbeddingJson(message);

            queryVector =
                    memoryEmbeddingService.parseEmbedding(queryEmbedding);

            queryModel = memoryEmbeddingService.getEmbeddingModel();

            if (queryVector.isEmpty()) {
                queryModel = null;
            }

        } catch (RuntimeException exception) {
            // Semantic retrieval is unavailable for this request.
            queryVector = List.of();
            queryModel = null;
        }

        final List<Double> finalQueryVector = queryVector;
        final String finalQueryModel = queryModel;

        // Semantic availability is determined globally for this request.
        final boolean semanticAvailable =
                finalQueryVector != null
                        && !finalQueryVector.isEmpty()
                        && finalQueryModel != null;

        List<ScoredMemory> scoredMemories = memories.stream()
                .map(memory -> new ScoredMemory(
                        memory,
                        calculateCombinedScore(
                                messageWords,
                                memory,
                                detectedIntents,
                                finalQueryVector,
                                finalQueryModel,
                                semanticAvailable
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

        return Stream.concat(
                preferences.stream(),
                contextualMemories.stream()
        ).toList();
    }

    private double calculateCombinedScore(
            Set<String> messageWords,
            Memory memory,
            Set<MemoryIntentClassifier.MemoryIntent> detectedIntents,
            List<Double> queryVector,
            String queryModel,
            boolean semanticAvailable
    ) {

        double lexicalScore = calculateRelevance(
                messageWords,
                memory.getContent()
        );

        boolean intentMatch = detectedIntents.stream()
                .anyMatch(intent ->
                        intent.name().equalsIgnoreCase(memory.getCategory())
                );

        double intentScore = intentMatch ? 1.0 : 0.0;

        if (!semanticAvailable) {
            return lexicalScore * FALLBACK_LEXICAL_WEIGHT
                    + intentScore * FALLBACK_INTENT_WEIGHT;
        }

        double semanticScore = 0.0;

        boolean hasCompatibleEmbedding =
                memory.getEmbedding() != null
                        && !memory.getEmbedding().isBlank()
                        && queryModel.equals(memory.getEmbeddingModel());

        if (hasCompatibleEmbedding) {
            try {
                List<Double> memoryVector =
                        memoryEmbeddingService.parseEmbedding(
                                memory.getEmbedding()
                        );

                semanticScore = Math.max(
                        0.0,
                        memorySimilarityService.calculateCosineSimilarity(
                                queryVector,
                                memoryVector
                        )
                );

            } catch (RuntimeException exception) {
                // Invalid memory embedding: semantic score remains zero.
            }
        }

        return lexicalScore * LEXICAL_WEIGHT
                + semanticScore * SEMANTIC_WEIGHT
                + intentScore * INTENT_WEIGHT;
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

    private Set<String> normalizeForRetrieval(String content) {
        return MemoryNormalizer.normalize(content)
                .stream()
                .map(word -> WORD_EQUIVALENCES.getOrDefault(word, word))
                .collect(Collectors.toSet());
    }

    private record ScoredMemory(
            Memory memory,
            double score
    ) {}
}
