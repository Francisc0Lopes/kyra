package org.example.kyraagent.memory;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MemoryEmbeddingBackfillService {

    private final MemoryRepository memoryRepository;
    private final MemoryEmbeddingService memoryEmbeddingService;

    public MemoryEmbeddingBackfillService(
            MemoryRepository memoryRepository,
            MemoryEmbeddingService memoryEmbeddingService
    ) {
        this.memoryRepository = memoryRepository;
        this.memoryEmbeddingService = memoryEmbeddingService;
    }

    public int generateMissingEmbeddings() {

        List<Memory> memories =
                memoryRepository.findMemoriesWithoutEmbedding();

        int processed = 0;

        for (Memory memory : memories) {

            String embedding = memoryEmbeddingService
                    .generateEmbeddingJson(memory.getContent());

            memory.setEmbedding(embedding);
            memory.setEmbeddingModel(
                    memoryEmbeddingService.getEmbeddingModel()
            );

            memoryRepository.save(memory);

            processed++;
        }

        return processed;
    }
}