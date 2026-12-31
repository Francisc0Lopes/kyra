package org.example.kyraagent.memory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemoryPersistenceService {

    private final MemoryRepository memoryRepository;
    private final MemoryHistoryRepository memoryHistoryRepository;

    public MemoryPersistenceService(
            MemoryRepository memoryRepository,
            MemoryHistoryRepository memoryHistoryRepository
    ) {
        this.memoryRepository = memoryRepository;
        this.memoryHistoryRepository = memoryHistoryRepository;
    }

    @Transactional
    public Memory saveMemoryWithHistory(
            Memory memory,
            String action,
            String oldContent
    ) {
        Memory savedMemory = memoryRepository.save(memory);

        MemoryHistory history = new MemoryHistory(
                savedMemory.getId(),
                savedMemory.getCategory(),
                action,
                oldContent,
                savedMemory.getContent()
        );

        memoryHistoryRepository.save(history);

        return savedMemory;
    }

    @Transactional
    public Memory updateMemoryWithHistory(
            Long id,
            String newContent,
            String embedding,
            String embeddingModel
    ) {
        Memory memory = memoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Memory not found: " + id
                ));

        String oldContent = memory.getContent();

        memory.setContent(newContent);
        memory.setEmbedding(embedding);
        memory.setEmbeddingModel(embeddingModel);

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
}