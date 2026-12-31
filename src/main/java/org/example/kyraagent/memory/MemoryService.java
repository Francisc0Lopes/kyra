
package org.example.kyraagent.memory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MemoryService {

    private static final Logger logger =
            LoggerFactory.getLogger(MemoryService.class);

    private final MemoryEmbeddingService memoryEmbeddingService;
    private final MemoryPersistenceService memoryPersistenceService;
    private final MemoryRepository memoryRepository;
    private final MemoryHistoryRepository memoryHistoryRepository;

    public MemoryService(
            MemoryRepository memoryRepository,
            MemoryHistoryRepository memoryHistoryRepository,
            MemoryEmbeddingService memoryEmbeddingService,
            MemoryPersistenceService memoryPersistenceService
    ) {
        this.memoryRepository = memoryRepository;
        this.memoryHistoryRepository = memoryHistoryRepository;
        this.memoryEmbeddingService = memoryEmbeddingService;
        this.memoryPersistenceService = memoryPersistenceService;
    }

    public Memory saveMemory(String category, String content) {

        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException(
                    "Memory category cannot be empty."
            );
        }

        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException(
                    "Memory content cannot be empty."
            );
        }

        String normalizedCategory = category.trim().toUpperCase();
        String normalizedContent = content.trim();

        GeneratedEmbedding generatedEmbedding =
                generateOptionalEmbedding(normalizedContent);

        Memory memory = new Memory(
                normalizedCategory,
                normalizedContent,
                "USER_DECLARED",
                1.0
        );

        memory.setEmbedding(generatedEmbedding.embedding());
        memory.setEmbeddingModel(generatedEmbedding.model());

        return memoryPersistenceService.saveMemoryWithHistory(
                memory,
                "CREATED",
                null
        );
    }

    @Transactional(readOnly = true)
    public List<Memory> getAllMemories() {
        return memoryRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Memory> getMemoriesByCategory(String category) {
        return memoryRepository.findByCategory(
                category.trim().toUpperCase()
        );
    }

    @Transactional
    public void deleteMemory(Long id) {
        Memory memory = getMemoryById(id);

        MemoryHistory history = new MemoryHistory(
                memory.getId(),
                memory.getCategory(),
                "DELETED",
                memory.getContent(),
                null
        );

        memoryHistoryRepository.save(history);
        memoryRepository.delete(memory);
    }

    @Transactional(readOnly = true)
    public Memory getMemoryById(Long id) {
        return memoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Memory not found: " + id
                ));
    }

    public Memory updateMemory(Long id, String newContent) {

        if (newContent == null || newContent.isBlank()) {
            throw new IllegalArgumentException(
                    "Memory content cannot be empty."
            );
        }

        String normalizedContent = newContent.trim()
                .replaceAll("\\s+", " ");

        Memory memory = getMemoryById(id);

        if (memory.getContent().equals(normalizedContent)) {
            return memory;
        }

        GeneratedEmbedding generatedEmbedding =
                generateOptionalEmbedding(normalizedContent);

        return memoryPersistenceService.updateMemoryWithHistory(
                id,
                normalizedContent,
                generatedEmbedding.embedding(),
                generatedEmbedding.model()
        );
    }

    public Memory saveExtractedMemory(
            String category,
            String content,
            Double confidence
    ) {
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Invalid memory category.");
        }

        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Memory content cannot be empty.");
        }

        if (confidence == null || confidence < 0.80 || confidence > 1.0) {
            throw new IllegalArgumentException("Invalid memory confidence.");
        }

        String normalizedCategory = category.trim().toUpperCase();
        String normalizedContent = content.trim().replaceAll("\\s+", " ");

        // 1. Procurar primeiro uma correspondência textual exata.
        var exactMatch = memoryRepository
                .findByCategoryAndContentIgnoreCase(
                        normalizedCategory,
                        normalizedContent
                );

        if (exactMatch.isPresent()) {
            Memory memory = exactMatch.get();

            if ("USER_DECLARED".equals(memory.getSource())) {
                return memory;
            }

            return updateExtractedMemory(memory, confidence);
        }

        // 2. Procurar possíveis duplicados por semelhança textual.
        List<Memory> categoryMemories =
                memoryRepository.findByCategory(normalizedCategory);

        for (Memory existingMemory : categoryMemories) {

            if (MemoryNormalizer.areSimilar(
                    existingMemory.getContent(),
                    normalizedContent
            )) {

                // Nunca substituir uma memória declarada pelo utilizador.
                if ("USER_DECLARED".equals(existingMemory.getSource())) {
                    return existingMemory;
                }

                return updateExtractedMemory(existingMemory, confidence);
            }
        }

        // 3. Gerar embedding opcional antes da persistência.
        GeneratedEmbedding generatedEmbedding =
                generateOptionalEmbedding(normalizedContent);

        // 4. Criar a memória extraída.
        Memory memory = new Memory(
                normalizedCategory,
                normalizedContent,
                "AI_EXTRACTED",
                confidence
        );

        memory.setEmbedding(generatedEmbedding.embedding());
        memory.setEmbeddingModel(generatedEmbedding.model());

        // 5. Guardar memória e histórico na mesma transação.
        return memoryPersistenceService.saveMemoryWithHistory(
                memory,
                "CREATED",
                null
        );
    }

    @Transactional(readOnly = true)
    public List<MemoryHistory> getMemoryHistory(Long memoryId) {
        return memoryHistoryRepository
                .findByMemoryIdOrderByCreatedAtAsc(memoryId);
    }

    private Memory updateExtractedMemory(
            Memory memory,
            Double confidence
    ) {
        if (confidence.equals(memory.getConfidence())) {
            return memory;
        }

        memory.setConfidence(confidence);

        return memoryRepository.save(memory);
    }

    private GeneratedEmbedding generateOptionalEmbedding(String content) {

        try {
            String embedding =
                    memoryEmbeddingService.generateEmbeddingJson(content);

            String model =
                    memoryEmbeddingService.getEmbeddingModel();

            return new GeneratedEmbedding(embedding, model);

        } catch (RuntimeException exception) {

            logger.warn(
                    "Could not generate embedding for memory. "
                            + "Memory will be saved without embedding. Reason: {}",
                    exception.getMessage()
            );

            return new GeneratedEmbedding(null, null);
        }
    }

    private record GeneratedEmbedding(
            String embedding,
            String model
    ) {}
}
