package org.example.kyraagent.memory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MemoryServiceTest {
    private MemoryRepository memoryRepository;
    private MemoryService memoryService;
    private MemoryHistoryRepository memoryHistoryRepository;
    private MemoryEmbeddingService memoryEmbeddingService;
    private MemoryPersistenceService memoryPersistenceService;
        @BeforeEach
        void setUp() {
            memoryRepository = mock(MemoryRepository.class);
            memoryHistoryRepository = mock(MemoryHistoryRepository.class);
            memoryEmbeddingService = Mockito.mock(MemoryEmbeddingService.class);
            memoryPersistenceService = Mockito.mock(MemoryPersistenceService.class);
            memoryService = new MemoryService(
                    memoryRepository,
                    memoryHistoryRepository,
                    memoryEmbeddingService,
                    memoryPersistenceService
            );
            when(memoryEmbeddingService.getEmbeddingModel())
                    .thenReturn("embeddinggemma");
        }

    @Test
    void shouldCreateNewMemory() {

        String category = "PROJECT";
        String content = "Projeto pessoal HomeLab Manager.";

        when(memoryRepository.findByCategory(category))
                .thenReturn(List.of());

        when(memoryEmbeddingService.generateEmbeddingJson(content))
                .thenReturn("[0.1,0.2,0.3]");

        when(memoryPersistenceService.saveMemoryWithHistory(
                any(Memory.class),
                eq("CREATED"),
                isNull()
        )).thenAnswer(invocation -> invocation.getArgument(0));

        Memory result = memoryService.saveExtractedMemory(
                category,
                content,
                0.95
        );

        assertEquals(category, result.getCategory());
        assertEquals(content, result.getContent());
        assertEquals("AI_EXTRACTED", result.getSource());
        assertEquals("[0.1,0.2,0.3]", result.getEmbedding());
        assertEquals("embeddinggemma", result.getEmbeddingModel());

        verify(memoryEmbeddingService).generateEmbeddingJson(content);

        verify(memoryPersistenceService).saveMemoryWithHistory(
                any(Memory.class),
                eq("CREATED"),
                isNull()
        );

        verify(memoryRepository, never()).save(any(Memory.class));
    }

    @Test
    void shouldNotCreateDuplicateMemory() {

        Memory existing = new Memory(
                "PROJECT",
                "Desenvolvimento de um projeto pessoal chamado HomeLab Manager.",
                "AI_EXTRACTED",
                0.95
        );

        when(memoryRepository.findByCategoryAndContentIgnoreCase(
                "PROJECT",
                "Desenvolver um projeto pessoal chamado HomeLab Manager."
        )).thenReturn(Optional.empty());

        when(memoryRepository.findByCategory("PROJECT"))
                .thenReturn(List.of(existing));

        when(memoryRepository.save(any(Memory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Memory result = memoryService.saveExtractedMemory(
                "PROJECT",
                "Desenvolver um projeto pessoal chamado HomeLab Manager.",
                0.98
        );

        assertSame(existing, result);
        assertEquals(0.98, result.getConfidence());

        verify(memoryRepository, times(1)).save(existing);
    }

    @Test
    void shouldPreserveUserDeclaredMemory() {

        Memory existing = new Memory(
                "PROJECT",
                "Desenvolvimento de um projeto pessoal chamado HomeLab Manager.",
                "USER_DECLARED",
                1.0
        );

        when(memoryRepository.findByCategoryAndContentIgnoreCase(
                "PROJECT",
                "Desenvolver um projeto pessoal chamado HomeLab Manager."
        )).thenReturn(Optional.empty());

        when(memoryRepository.findByCategory("PROJECT"))
                .thenReturn(List.of(existing));

        Memory result = memoryService.saveExtractedMemory(
                "PROJECT",
                "Desenvolver um projeto pessoal chamado HomeLab Manager.",
                0.95
        );

        assertSame(existing, result);
        assertEquals("USER_DECLARED", result.getSource());
        assertEquals(1.0, result.getConfidence());
        verify(memoryRepository, never()).save(any(Memory.class));
    }

    @Test
    void shouldRejectInvalidConfidence() {

        assertThrows(
                IllegalArgumentException.class,
                () -> memoryService.saveExtractedMemory(
                        "PROJECT",
                        "Projeto HomeLab Manager.",
                        0.50
                )
        );

        verifyNoInteractions(memoryRepository);
    }

    @Test
    void shouldCreateHistoryWhenSavingMemory() {

        Memory memory = new Memory(
                "PREFERENCE",
                "Prefere respostas em português europeu.",
                "USER_DECLARED",
                1.0
        );

        when(memoryEmbeddingService.generateEmbeddingJson(anyString()))
                .thenReturn("[0.1,0.2,0.3]");

        when(memoryPersistenceService.saveMemoryWithHistory(
                any(Memory.class),
                eq("CREATED"),
                isNull()
        )).thenAnswer(invocation -> invocation.getArgument(0));

        Memory result = memoryService.saveMemory(
                "PREFERENCE",
                "Prefere respostas em português europeu."
        );

        assertEquals("PREFERENCE", result.getCategory());
        assertEquals("[0.1,0.2,0.3]", result.getEmbedding());
        assertEquals("embeddinggemma", result.getEmbeddingModel());

        verify(memoryEmbeddingService).generateEmbeddingJson(
                "Prefere respostas em português europeu."
        );

        verify(memoryPersistenceService).saveMemoryWithHistory(
                any(Memory.class),
                eq("CREATED"),
                isNull()
        );

        verifyNoInteractions(memoryHistoryRepository);
    }


    @Test
    void shouldCreateHistoryWhenSavingExtractedMemory() {

        String category = "PROJECT";
        String content = "Projeto pessoal Kyra.";

        when(memoryRepository.findByCategoryAndContentIgnoreCase(
                category,
                content
        )).thenReturn(Optional.empty());

        when(memoryRepository.findByCategory(category))
                .thenReturn(List.of());

        when(memoryEmbeddingService.generateEmbeddingJson(content))
                .thenReturn("[0.1,0.2,0.3]");

        when(memoryPersistenceService.saveMemoryWithHistory(
                any(Memory.class),
                eq("CREATED"),
                isNull()
        )).thenAnswer(invocation -> invocation.getArgument(0));

        Memory result = memoryService.saveExtractedMemory(
                category,
                content,
                0.95
        );

        assertEquals(category, result.getCategory());
        assertEquals(content, result.getContent());
        assertEquals("AI_EXTRACTED", result.getSource());

        verify(memoryPersistenceService).saveMemoryWithHistory(
                argThat(memory ->
                        memory.getCategory().equals(category)
                                && memory.getContent().equals(content)
                                && memory.getEmbedding() != null
                ),
                eq("CREATED"),
                isNull()
        );

        verifyNoInteractions(memoryHistoryRepository);
    }

    @Test
    void shouldUpdateMemoryAndCreateHistory() {

        Memory existing = new Memory(
                "PROJECT",
                "Projeto antigo.",
                "USER_DECLARED",
                1.0
        );

        when(memoryRepository.findById(1L))
                .thenReturn(Optional.of(existing));

        when(memoryEmbeddingService.generateEmbeddingJson(
                "Projeto atualizado."
        )).thenReturn("[0.4,0.5,0.6]");

        when(memoryPersistenceService.updateMemoryWithHistory(
                eq(1L),
                eq("Projeto atualizado."),
                eq("[0.4,0.5,0.6]"),
                eq("embeddinggemma")
        )).thenAnswer(invocation -> {
            existing.setContent(invocation.getArgument(1));
            existing.setEmbedding(invocation.getArgument(2));
            existing.setEmbeddingModel(invocation.getArgument(3));
            return existing;
        });

        Memory result = memoryService.updateMemory(
                1L,
                "Projeto atualizado."
        );

        assertEquals("Projeto atualizado.", result.getContent());
        assertEquals("[0.4,0.5,0.6]", result.getEmbedding());

        verify(memoryEmbeddingService)
                .generateEmbeddingJson("Projeto atualizado.");

        verify(memoryPersistenceService).updateMemoryWithHistory(
                1L,
                "Projeto atualizado.",
                "[0.4,0.5,0.6]",
                "embeddinggemma"
        );

        verifyNoInteractions(memoryHistoryRepository);
    }
    @Test
    void shouldNotCreateHistoryWhenContentIsUnchanged() {

        Memory existing = new Memory(
                "PROJECT",
                "Projeto Kyra.",
                "USER_DECLARED",
                1.0
        );

        when(memoryRepository.findById(1L))
                .thenReturn(Optional.of(existing));

        memoryService.updateMemory(1L, "Projeto Kyra.");

        verify(memoryRepository, never()).save(any(Memory.class));
        verifyNoInteractions(memoryHistoryRepository);
    }

    @Test
    void shouldRejectEmptyContentWhenUpdatingMemory() {

        assertThrows(
                IllegalArgumentException.class,
                () -> memoryService.updateMemory(1L, " ")
        );

        verifyNoInteractions(memoryRepository);
        verifyNoInteractions(memoryHistoryRepository);
    }

    @Test
    void shouldCreateHistoryWhenDeletingMemory() {

        Memory existing = new Memory(
                "PROJECT",
                "Projeto Kyra.",
                "USER_DECLARED",
                1.0
        );

        when(memoryRepository.findById(1L))
                .thenReturn(Optional.of(existing));

        memoryService.deleteMemory(1L);

        verify(memoryHistoryRepository).save(
                argThat(history ->
                        history.getAction().equals("DELETED")
                                && history.getOldContent().equals("Projeto Kyra.")
                                && history.getNewContent() == null
                )
        );

        verify(memoryRepository).delete(existing);
    }

    @Test
    void shouldNotDeleteMemoryThatDoesNotExist() {

        when(memoryRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> memoryService.deleteMemory(99L)
        );

        verifyNoInteractions(memoryHistoryRepository);
        verify(memoryRepository, never()).delete(any(Memory.class));
    }

    @Test
    void shouldNotUpdateMemoryWhenConfidenceIsUnchanged() {

        Memory existing = new Memory(
                "PROJECT",
                "Projeto pessoal Kyra.",
                "AI_EXTRACTED",
                0.95
        );

        when(memoryRepository.findByCategoryAndContentIgnoreCase(
                "PROJECT",
                "Projeto pessoal Kyra."
        )).thenReturn(Optional.of(existing));

        Memory result = memoryService.saveExtractedMemory(
                "PROJECT",
                "Projeto pessoal Kyra.",
                0.95
        );

        assertSame(existing, result);
        assertEquals(0.95, result.getConfidence());

        verify(memoryRepository, never()).save(any(Memory.class));
        verifyNoInteractions(memoryHistoryRepository);
    }

    @Test
    void shouldUpdateConfidenceWhenExistingMemoryIsExtractedAgain() {

        Memory existing = new Memory(
                "PROJECT",
                "Projeto pessoal Kyra.",
                "AI_EXTRACTED",
                0.90
        );

        when(memoryRepository.findByCategoryAndContentIgnoreCase(
                "PROJECT",
                "Projeto pessoal Kyra."
        )).thenReturn(Optional.of(existing));

        when(memoryRepository.save(any(Memory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Memory result = memoryService.saveExtractedMemory(
                "PROJECT",
                "Projeto pessoal Kyra.",
                0.98
        );

        assertSame(existing, result);
        assertEquals(0.98, result.getConfidence());
        assertEquals("AI_EXTRACTED", result.getSource());

        verify(memoryRepository, times(1)).save(existing);
        verifyNoInteractions(memoryHistoryRepository);
    }

    @Test
    void shouldSaveMemoryWithoutEmbeddingWhenOllamaIsUnavailable() {

        when(memoryEmbeddingService.generateEmbeddingJson(anyString()))
                .thenThrow(new RuntimeException("Ollama unavailable"));

        when(memoryPersistenceService.saveMemoryWithHistory(
                any(Memory.class),
                eq("CREATED"),
                isNull()
        )).thenAnswer(invocation -> invocation.getArgument(0));

        Memory result = memoryService.saveMemory(
                "PROJECT",
                "Projeto pessoal Kyra."
        );

        assertEquals("PROJECT", result.getCategory());
        assertEquals("Projeto pessoal Kyra.", result.getContent());
        assertEquals("USER_DECLARED", result.getSource());

        assertNull(result.getEmbedding());
        assertNull(result.getEmbeddingModel());

        verify(memoryEmbeddingService)
                .generateEmbeddingJson("Projeto pessoal Kyra.");

        verify(memoryPersistenceService).saveMemoryWithHistory(
                any(Memory.class),
                eq("CREATED"),
                isNull()
        );
    }

    @Test
    void shouldUpdateMemoryAndClearEmbeddingWhenOllamaIsUnavailable() {

        Memory existing = new Memory(
                "PROJECT",
                "Projeto antigo.",
                "USER_DECLARED",
                1.0
        );

        existing.setEmbedding("[0.1,0.2,0.3]");
        existing.setEmbeddingModel("embeddinggemma");

        when(memoryRepository.findById(1L))
                .thenReturn(Optional.of(existing));

        when(memoryEmbeddingService.generateEmbeddingJson(
                "Projeto atualizado."
        )).thenThrow(new RuntimeException("Ollama unavailable"));

        when(memoryPersistenceService.updateMemoryWithHistory(
                1L,
                "Projeto atualizado.",
                null,
                null
        )).thenAnswer(invocation -> {
            existing.setContent(invocation.getArgument(1));
            existing.setEmbedding(invocation.getArgument(2));
            existing.setEmbeddingModel(invocation.getArgument(3));
            return existing;
        });

        Memory result = memoryService.updateMemory(
                1L,
                "Projeto atualizado."
        );

        assertEquals("Projeto atualizado.", result.getContent());
        assertNull(result.getEmbedding());
        assertNull(result.getEmbeddingModel());

        verify(memoryPersistenceService).updateMemoryWithHistory(
                1L,
                "Projeto atualizado.",
                null,
                null
        );
    }

    @Test
    void shouldSaveExtractedMemoryWithoutEmbeddingWhenOllamaIsUnavailable() {

        String category = "PROJECT";
        String content = "Projeto pessoal Kyra.";

        when(memoryRepository.findByCategoryAndContentIgnoreCase(
                category,
                content
        )).thenReturn(Optional.empty());

        when(memoryRepository.findByCategory(category))
                .thenReturn(List.of());

        when(memoryEmbeddingService.generateEmbeddingJson(content))
                .thenThrow(new RuntimeException("Ollama unavailable"));

        when(memoryPersistenceService.saveMemoryWithHistory(
                any(Memory.class),
                eq("CREATED"),
                isNull()
        )).thenAnswer(invocation -> invocation.getArgument(0));

        Memory result = memoryService.saveExtractedMemory(
                category,
                content,
                0.95
        );

        assertEquals(category, result.getCategory());
        assertEquals(content, result.getContent());
        assertEquals("AI_EXTRACTED", result.getSource());

        assertNull(result.getEmbedding());
        assertNull(result.getEmbeddingModel());

        verify(memoryPersistenceService).saveMemoryWithHistory(
                any(Memory.class),
                eq("CREATED"),
                isNull()
        );
    }
}
