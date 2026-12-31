package org.example.kyraagent.memory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class MemoryEmbeddingBackfillServiceTest {

    private MemoryRepository memoryRepository;
    private MemoryEmbeddingService memoryEmbeddingService;
    private MemoryEmbeddingBackfillService backfillService;

    @BeforeEach
    void setUp() {
        memoryRepository = mock(MemoryRepository.class);
        memoryEmbeddingService = mock(MemoryEmbeddingService.class);

        backfillService = new MemoryEmbeddingBackfillService(
                memoryRepository,
                memoryEmbeddingService
        );
    }

    @Test
    void shouldGenerateMissingEmbeddings() {

        Memory memory = new Memory(
                "PROJECT",
                "Projeto Kyra.",
                "USER_DECLARED",
                1.0
        );

        when(memoryRepository.findMemoriesWithoutEmbedding())
                .thenReturn(List.of(memory));

        when(memoryEmbeddingService.generateEmbeddingJson(
                "Projeto Kyra."
        )).thenReturn("[0.1,0.2,0.3]");

        when(memoryEmbeddingService.getEmbeddingModel())
                .thenReturn("embeddinggemma");

        int result = backfillService.generateMissingEmbeddings();

        assertEquals(1, result);
        assertEquals("[0.1,0.2,0.3]", memory.getEmbedding());
        assertEquals("embeddinggemma", memory.getEmbeddingModel());

        verify(memoryRepository).save(memory);
    }

    @Test
    void shouldReturnZeroWhenNoMemoriesNeedEmbeddings() {

        when(memoryRepository.findMemoriesWithoutEmbedding())
                .thenReturn(List.of());

        int result = backfillService.generateMissingEmbeddings();

        assertEquals(0, result);

        verify(memoryRepository, never()).save(any(Memory.class));
        verifyNoInteractions(memoryEmbeddingService);
    }


    @Test
    void shouldStopWhenEmbeddingGenerationFails() {

        Memory memory = new Memory(
                "PROJECT",
                "Projeto Kyra.",
                "USER_DECLARED",
                1.0
        );

        when(memoryRepository.findMemoriesWithoutEmbedding())
                .thenReturn(List.of(memory));

        when(memoryEmbeddingService.generateEmbeddingJson(
                "Projeto Kyra."
        )).thenThrow(new IllegalStateException("Ollama unavailable"));

        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalStateException.class,
                () -> backfillService.generateMissingEmbeddings()
        );

        verify(memoryRepository, never()).save(any(Memory.class));
    }
}