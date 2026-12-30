package org.example.kyraagent.memory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MemoryRetrievalServiceTest {

    private MemoryService memoryService;
    private MemoryRetrievalService memoryRetrievalService;

    @BeforeEach
    void setUp() {
        memoryService = mock(MemoryService.class);

        memoryRetrievalService = new MemoryRetrievalService(
                memoryService
        );
    }

    @Test
    void shouldReturnRelevantMemoriesAndExcludeUnrelatedOnes() {

        Memory project = new Memory(
                "PROJECT",
                "Projeto pessoal Kyra desenvolvido em Java e Spring Boot.",
                "USER_DECLARED",
                1.0
        );

        Memory interest = new Memory(
                "INTEREST",
                "Pratica kickboxing regularmente.",
                "USER_DECLARED",
                1.0
        );

        when(memoryService.getAllMemories())
                .thenReturn(List.of(project, interest));

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(
                        "Quero melhorar a arquitetura da Kyra em Java."
                );

        assertEquals(1, result.size());
        assertSame(project, result.get(0));
    }

    @Test
    void shouldOrderMemoriesByRelevance() {

        Memory lessRelevant = new Memory(
                "PROJECT",
                "Projeto pessoal Kyra em Java com frontend.",
                "USER_DECLARED",
                1.0
        );

        Memory moreRelevant = new Memory(
                "PROJECT",
                "Projeto Kyra desenvolvido em Java e Spring Boot.",
                "USER_DECLARED",
                1.0
        );

        when(memoryService.getAllMemories())
                .thenReturn(List.of(lessRelevant, moreRelevant));

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(
                        "Kyra Java Spring Boot"
                );

        assertEquals(2, result.size());
        assertSame(moreRelevant, result.get(0));
        assertSame(lessRelevant, result.get(1));
    }

    @Test
    void shouldReturnEmptyListForBlankMessage() {

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(" ");

        assertTrue(result.isEmpty());

        verifyNoInteractions(memoryService);
    }


    @Test
    void shouldReturnEmptyListForNullMessage() {

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(null);

        assertTrue(result.isEmpty());

        verifyNoInteractions(memoryService);
    }

    @Test
    void shouldAlwaysIncludeGlobalPreferences() {

        Memory preference = new Memory(
                "PREFERENCE",
                "Prefere respostas em português europeu.",
                "USER_DECLARED",
                1.0
        );

        Memory unrelatedInterest = new Memory(
                "INTEREST",
                "Pratica kickboxing regularmente.",
                "USER_DECLARED",
                1.0
        );

        when(memoryService.getAllMemories())
                .thenReturn(List.of(preference, unrelatedInterest));

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(
                        "Como implementar autenticação em Java?"
                );

        assertEquals(1, result.size());
        assertSame(preference, result.get(0));
    }

    @Test
    void shouldPreservePreferencesAndLimitContextualMemoriesToFive() {

        Memory preference = new Memory(
                "PREFERENCE",
                "Prefere respostas em português europeu.",
                "USER_DECLARED",
                1.0
        );

        Memory project1 = new Memory(
                "PROJECT",
                "Projeto Kyra desenvolvido em Java Spring Boot.",
                "USER_DECLARED",
                1.0
        );

        Memory project2 = new Memory(
                "PROJECT",
                "Projeto Kyra desenvolvido em Java Spring Boot com API REST.",
                "USER_DECLARED",
                1.0
        );

        Memory project3 = new Memory(
                "PROJECT",
                "Projeto Kyra desenvolvido em Java Spring Boot com SQLite.",
                "USER_DECLARED",
                1.0
        );

        Memory project4 = new Memory(
                "PROJECT",
                "Projeto Kyra desenvolvido em Java Spring Boot com Maven.",
                "USER_DECLARED",
                1.0
        );

        Memory project5 = new Memory(
                "PROJECT",
                "Projeto Kyra desenvolvido em Java Spring Boot com Ollama.",
                "USER_DECLARED",
                1.0
        );

        Memory project6 = new Memory(
                "PROJECT",
                "Projeto Kyra desenvolvido em Java Spring Boot com testes.",
                "USER_DECLARED",
                1.0
        );

        when(memoryService.getAllMemories()).thenReturn(
                List.of(
                        preference,
                        project1,
                        project2,
                        project3,
                        project4,
                        project5,
                        project6
                )
        );

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(
                        "Projeto Kyra Java Spring Boot"
                );

        assertEquals(6, result.size());
        assertTrue(result.contains(preference));

        long contextualMemories = result.stream()
                .filter(memory ->
                        !"PREFERENCE".equalsIgnoreCase(memory.getCategory())
                )
                .count();

        assertEquals(5, contextualMemories);
    }
}