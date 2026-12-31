package org.example.kyraagent.memory;

import tools.jackson.databind.ObjectMapper;
import org.example.kyraagent.ai.OllamaEmbeddingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MemoryEmbeddingServiceTest {

    private OllamaEmbeddingService ollamaEmbeddingService;
    private MemoryEmbeddingService memoryEmbeddingService;

    @BeforeEach
    void setUp() {
        ollamaEmbeddingService = Mockito.mock(
                OllamaEmbeddingService.class
        );

        memoryEmbeddingService = new MemoryEmbeddingService(
                ollamaEmbeddingService,
                new ObjectMapper()
        );
    }

    @Test
    void shouldGenerateEmbeddingJson() {
        when(ollamaEmbeddingService.generateEmbedding("Kyra project"))
                .thenReturn(List.of(0.1, 0.2, 0.3));

        String result =
                memoryEmbeddingService.generateEmbeddingJson("Kyra project");

        assertEquals("[0.1,0.2,0.3]", result);

        verify(ollamaEmbeddingService)
                .generateEmbedding("Kyra project");
    }

    @Test
    void shouldParseEmbeddingJson() {
        List<Double> result =
                memoryEmbeddingService.parseEmbedding("[0.1,0.2,0.3]");

        assertEquals(List.of(0.1, 0.2, 0.3), result);
    }

    @Test
    void shouldReturnEmptyListForNullEmbedding() {
        assertTrue(
                memoryEmbeddingService.parseEmbedding(null).isEmpty()
        );
    }

    @Test
    void shouldReturnEmptyListForBlankEmbedding() {
        assertTrue(
                memoryEmbeddingService.parseEmbedding(" ").isEmpty()
        );
    }
    @Test
    void shouldThrowExceptionForInvalidEmbeddingJson() {

        assertThrows(
                RuntimeException.class,
                () -> memoryEmbeddingService.parseEmbedding("invalid-json")
        );
    }
    @Test
    void shouldReturnConfiguredEmbeddingModel() {

        when(ollamaEmbeddingService.getEmbeddingModel())
                .thenReturn("embeddinggemma");

        String result = memoryEmbeddingService.getEmbeddingModel();

        assertEquals("embeddinggemma", result);

        verify(ollamaEmbeddingService).getEmbeddingModel();
    }

}