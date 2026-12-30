package org.example.kyraagent.memory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MemoryServiceTest {
    private MemoryRepository memoryRepository;
    private MemoryService memoryService;
    private MemoryHistoryRepository memoryHistoryRepository;
    @BeforeEach
    void setUp() {
        memoryRepository = mock(MemoryRepository.class);
        memoryHistoryRepository = mock(MemoryHistoryRepository.class);

        memoryService = new MemoryService(
                memoryRepository,
                memoryHistoryRepository
        );
    }

    @Test
    void shouldCreateNewMemory() {

        String category = "PROJECT";
        String content = "Projeto pessoal HomeLab Manager.";

        when(memoryRepository.findByCategory(category))
                .thenReturn(List.of());

        when(memoryRepository.save(any(Memory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Memory result = memoryService.saveExtractedMemory(
                category,
                content,
                0.95
        );

        assertEquals(category, result.getCategory());
        assertEquals(content, result.getContent());
        assertEquals("AI_EXTRACTED", result.getSource());

        verify(memoryRepository).save(any(Memory.class));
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

        when(memoryRepository.save(any(Memory.class)))
                .thenReturn(memory);

        memoryService.saveMemory(
                "PREFERENCE",
                "Prefere respostas em português europeu."
        );

        verify(memoryHistoryRepository).save(
                argThat(history ->
                        history.getCategory().equals("PREFERENCE")
                                && history.getAction().equals("CREATED")
                                && history.getOldContent() == null
                                && history.getNewContent().equals(
                                "Prefere respostas em português europeu."
                        )
                )
        );
    }


    @Test
    void shouldCreateHistoryWhenSavingExtractedMemory() {

        Memory memory = new Memory(
                "PROJECT",
                "Projeto pessoal Kyra.",
                "AI_EXTRACTED",
                0.95
        );

        when(memoryRepository.findByCategoryAndContentIgnoreCase(
                "PROJECT",
                "Projeto pessoal Kyra."
        )).thenReturn(Optional.empty());

        when(memoryRepository.findByCategory("PROJECT"))
                .thenReturn(List.of());

        when(memoryRepository.save(any(Memory.class)))
                .thenReturn(memory);

        memoryService.saveExtractedMemory(
                "PROJECT",
                "Projeto pessoal Kyra.",
                0.95
        );

        verify(memoryHistoryRepository).save(
                argThat(history ->
                        history.getCategory().equals("PROJECT")
                                && history.getAction().equals("CREATED")
                                && history.getOldContent() == null
                                && history.getNewContent().equals("Projeto pessoal Kyra.")
                )
        );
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

        when(memoryRepository.save(any(Memory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Memory result = memoryService.updateMemory(
                1L,
                "Projeto atualizado."
        );

        assertEquals("Projeto atualizado.", result.getContent());

        verify(memoryHistoryRepository).save(
                argThat(history ->
                        history.getAction().equals("UPDATED")
                                && history.getOldContent().equals("Projeto antigo.")
                                && history.getNewContent().equals("Projeto atualizado.")
                )
        );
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

}
