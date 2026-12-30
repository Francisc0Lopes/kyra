package org.example.kyraagent.memory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MemoryService {

    private final MemoryRepository memoryRepository;
    private final MemoryHistoryRepository memoryHistoryRepository;

    public MemoryService(MemoryRepository memoryRepository, MemoryHistoryRepository memoryHistoryRepository) {
        this.memoryRepository = memoryRepository;
        this.memoryHistoryRepository = memoryHistoryRepository;
    }

    @Transactional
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

        Memory memory = new Memory(
                category.trim().toUpperCase(),
                content.trim(),
                "USER_DECLARED",
                1.0
        );

        Memory savedMemory = memoryRepository.save(memory);

        MemoryHistory history = new MemoryHistory(
                savedMemory.getId(),
                savedMemory.getCategory(),
                "CREATED",
                null,
                savedMemory.getContent()
        );

        memoryHistoryRepository.save(history);

        return savedMemory;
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


    @Transactional
    public Memory updateMemory(Long id, String newContent) {

        if (newContent == null || newContent.isBlank()) {
            throw new IllegalArgumentException(
                    "Memory content cannot be empty."
            );
        }

        Memory memory = getMemoryById(id);

        String oldContent = memory.getContent();
        String normalizedContent = newContent.trim().replaceAll("\\s+", " ");

        if (oldContent.equals(normalizedContent)) {
            return memory;
        }

        memory.setContent(normalizedContent);

        Memory updatedMemory = memoryRepository.save(memory);

        MemoryHistory history = new MemoryHistory(
                updatedMemory.getId(),
                updatedMemory.getCategory(),
                "UPDATED",
                oldContent,
                updatedMemory.getContent()
        );

        memoryHistoryRepository.save(history);

        return updatedMemory;
    }


    @Transactional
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

        // 3. Se não existir duplicado, criar uma nova memória.
        Memory memory = new Memory(
                normalizedCategory,
                normalizedContent,
                "AI_EXTRACTED",
                confidence
        );

        Memory savedMemory = memoryRepository.save(memory);

        MemoryHistory history = new MemoryHistory(
                savedMemory.getId(),
                savedMemory.getCategory(),
                "CREATED",
                null,
                savedMemory.getContent()
        );

        memoryHistoryRepository.save(history);

        return savedMemory;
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
}
