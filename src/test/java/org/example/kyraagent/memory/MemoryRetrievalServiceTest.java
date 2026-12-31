
package org.example.kyraagent.memory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MemoryRetrievalServiceTest {

    @Mock
    private MemoryService memoryService;

    @Mock
    private MemoryEmbeddingService memoryEmbeddingService;

    @Mock
    private MemorySimilarityService memorySimilarityService;

    private MemoryIntentClassifier intentClassifier;

    private MemoryRetrievalService memoryRetrievalService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        intentClassifier = new MemoryIntentClassifier();

        memoryRetrievalService = new MemoryRetrievalService(
                memoryService,
                intentClassifier,
                memoryEmbeddingService,
                memorySimilarityService
        );

        when(memoryEmbeddingService.getEmbeddingModel())
                .thenReturn("embeddinggemma");

        when(memoryEmbeddingService.generateEmbeddingJson(anyString()))
                .thenReturn("[1.0, 0.0]");

        when(memoryEmbeddingService.parseEmbedding("[1.0, 0.0]"))
                .thenReturn(List.of(1.0, 0.0));

        when(memorySimilarityService.calculateCosineSimilarity(
                anyList(),
                anyList()
        )).thenReturn(1.0);
    }

    private void addEmbedding(Memory memory) {
        memory.setEmbedding("[1.0, 0.0]");
        memory.setEmbeddingModel("embeddinggemma");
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

        addEmbedding(project);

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

        addEmbedding(lessRelevant);
        addEmbedding(moreRelevant);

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
        verifyNoInteractions(memoryEmbeddingService);
        verifyNoInteractions(memorySimilarityService);
    }

    @Test
    void shouldReturnEmptyListForNullMessage() {

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(null);

        assertTrue(result.isEmpty());

        verifyNoInteractions(memoryService);
        verifyNoInteractions(memoryEmbeddingService);
        verifyNoInteractions(memorySimilarityService);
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

        addEmbedding(project1);
        addEmbedding(project2);
        addEmbedding(project3);
        addEmbedding(project4);
        addEmbedding(project5);
        addEmbedding(project6);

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

    @Test
    void shouldRetrieveHomeLabProjectWhenAskedAboutPersonalProjects() {

        Memory homeLab = new Memory(
                "PROJECT",
                "Desenvolvimento de um projeto pessoal chamado HomeLab Manager.",
                "AI_EXTRACTED",
                0.95
        );

        addEmbedding(homeLab);

        when(memoryService.getAllMemories())
                .thenReturn(List.of(homeLab));

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(
                        "Que projetos pessoais estou a desenvolver?"
                );

        assertEquals(1, result.size());
        assertSame(homeLab, result.get(0));
    }

    @Test
    void shouldRetrieveKyraProjectWhenAskedAboutJavaDevelopment() {

        Memory kyra = new Memory(
                "PROJECT",
                "Kyra is a personal AI assistant developed in Java.",
                "USER_DECLARED",
                1.0
        );

        addEmbedding(kyra);

        when(memoryService.getAllMemories())
                .thenReturn(List.of(kyra));

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(
                        "O que estou a construir em Java?"
                );

        assertEquals(1, result.size());
        assertSame(kyra, result.get(0));
    }

    @Test
    void shouldRetrieveCareerGoalsWhenAskedAboutProfessionalObjectives() {

        Memory goal = new Memory(
                "GOAL",
                "Tornar-se Backend Engineer e evoluir para Cloud Engineering.",
                "AI_EXTRACTED",
                0.95
        );

        addEmbedding(goal);

        when(memoryService.getAllMemories())
                .thenReturn(List.of(goal));

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(
                        "Quais são os meus objetivos profissionais?"
                );

        assertEquals(1, result.size());
        assertSame(goal, result.get(0));
    }

    @Test
    void shouldRetrieveMemoriesBasedOnSemanticSimilarity() {

        Memory similarMemory = new Memory(
                "INTEREST",
                "Observar estrelas e acompanhar constelações.",
                "USER_DECLARED",
                1.0
        );

        Memory unrelatedMemory = new Memory(
                "INTEREST",
                "Aprender receitas de cozinha italiana.",
                "USER_DECLARED",
                1.0
        );

        similarMemory.setEmbedding("[0.9, 0.1]");
        similarMemory.setEmbeddingModel("embeddinggemma");

        unrelatedMemory.setEmbedding("[0.0, 1.0]");
        unrelatedMemory.setEmbeddingModel("embeddinggemma");

        when(memoryService.getAllMemories())
                .thenReturn(List.of(similarMemory, unrelatedMemory));

        when(memoryEmbeddingService.generateEmbeddingJson(anyString()))
                .thenReturn("[1.0, 0.0]");

        when(memoryEmbeddingService.parseEmbedding("[1.0, 0.0]"))
                .thenReturn(List.of(1.0, 0.0));

        when(memoryEmbeddingService.parseEmbedding("[0.9, 0.1]"))
                .thenReturn(List.of(0.9, 0.1));

        when(memoryEmbeddingService.parseEmbedding("[0.0, 1.0]"))
                .thenReturn(List.of(0.0, 1.0));

        MemoryRetrievalService semanticRetrievalService =
                new MemoryRetrievalService(
                        memoryService,
                        intentClassifier,
                        memoryEmbeddingService,
                        new MemorySimilarityService()
                );

        List<Memory> result =
                semanticRetrievalService.retrieveRelevantMemories(
                        "constelações"
                );

        assertEquals(1, result.size());
        assertSame(similarMemory, result.get(0));
    }

    @Test
    void shouldFallbackToLexicalRetrievalWhenEmbeddingGenerationFails() {

        Memory project = new Memory(
                "PROJECT",
                "Projeto pessoal Kyra desenvolvido em Java e Spring Boot.",
                "USER_DECLARED",
                1.0
        );

        when(memoryService.getAllMemories())
                .thenReturn(List.of(project));

        when(memoryEmbeddingService.generateEmbeddingJson(anyString()))
                .thenThrow(new RuntimeException("Ollama unavailable"));

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(
                        "Quero melhorar o projeto pessoal Kyra desenvolvido em Java."
                );

        assertEquals(1, result.size());
        assertSame(project, result.get(0));

        verify(memoryEmbeddingService).generateEmbeddingJson(anyString());
        verify(memorySimilarityService, never())
                .calculateCosineSimilarity(anyList(), anyList());
    }


    @Test
    void shouldIgnoreInvalidMemoryEmbeddingAndContinueRetrieval() {

        Memory invalidMemory = new Memory(
                "INTEREST",
                "Projeto completamente diferente.",
                "USER_DECLARED",
                1.0
        );

        invalidMemory.setEmbedding("invalid-json");
        invalidMemory.setEmbeddingModel("embeddinggemma");

        Memory validMemory = new Memory(
                "PROJECT",
                "Projeto pessoal Kyra desenvolvido em Java e Spring Boot.",
                "USER_DECLARED",
                1.0
        );

        addEmbedding(validMemory);

        when(memoryService.getAllMemories())
                .thenReturn(List.of(invalidMemory, validMemory));

        when(memoryEmbeddingService.parseEmbedding("invalid-json"))
                .thenThrow(new RuntimeException("Invalid embedding"));

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(
                        "Quero melhorar o projeto pessoal Kyra em Java."
                );

        assertEquals(1, result.size());
        assertSame(validMemory, result.get(0));
    }


    @Test
    void shouldFallbackWhenQueryEmbeddingParsingFails() {

        Memory project = new Memory(
                "PROJECT",
                "Projeto pessoal Kyra desenvolvido em Java e Spring Boot.",
                "USER_DECLARED",
                1.0
        );

        when(memoryService.getAllMemories())
                .thenReturn(List.of(project));

        when(memoryEmbeddingService.generateEmbeddingJson(anyString()))
                .thenReturn("[invalid-json]");

        when(memoryEmbeddingService.parseEmbedding("[invalid-json]"))
                .thenThrow(new RuntimeException("Invalid query embedding"));

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(
                        "Quero melhorar o projeto pessoal Kyra desenvolvido em Java."
                );

        assertEquals(1, result.size());
        assertSame(project, result.get(0));

        verify(memorySimilarityService, never())
                .calculateCosineSimilarity(anyList(), anyList());
    }

    @Test
    void shouldUseOriginalWeightsWhenSemanticRetrievalIsAvailable() {

        Memory project = new Memory(
                "PROJECT",
                "Aprender receitas de cozinha italiana.",
                "USER_DECLARED",
                1.0
        );

        addEmbedding(project);

        when(memoryService.getAllMemories())
                .thenReturn(List.of(project));

        when(memorySimilarityService.calculateCosineSimilarity(
                anyList(),
                anyList()
        )).thenReturn(0.0);

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(
                        "Quero melhorar o projeto pessoal Kyra em Java."
                );

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldRedistributeWeightsWhenSemanticRetrievalIsUnavailable() {

        Memory project = new Memory(
                "PROJECT",
                "Aprender receitas de cozinha italiana.",
                "USER_DECLARED",
                1.0
        );

        when(memoryService.getAllMemories())
                .thenReturn(List.of(project));

        when(memoryEmbeddingService.generateEmbeddingJson(anyString()))
                .thenThrow(new RuntimeException("Ollama unavailable"));

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(
                        "Quero melhorar o projeto pessoal Kyra em Java."
                );

        assertEquals(1, result.size());
        assertSame(project, result.get(0));
    }

    @Test
    void shouldIgnoreMemoriesWithDifferentEmbeddingModels() {

        Memory incompatibleMemory = new Memory(
                "PROJECT",
                "Projeto pessoal Kyra desenvolvido em Java e Spring Boot.",
                "USER_DECLARED",
                1.0
        );

        incompatibleMemory.setEmbedding("[1.0, 0.0]");
        incompatibleMemory.setEmbeddingModel("old-embedding-model");

        when(memoryService.getAllMemories())
                .thenReturn(List.of(incompatibleMemory));

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(
                        "Quero melhorar o projeto pessoal Kyra em Java."
                );

        assertEquals(1, result.size());
        assertSame(incompatibleMemory, result.get(0));

        verify(memorySimilarityService, never())
                .calculateCosineSimilarity(anyList(), anyList());
    }

    @Test
    void shouldRetrieveMemoriesWithoutEmbeddingUsingLexicalFallback() {

        Memory project = new Memory(
                "PROJECT",
                "Projeto pessoal Kyra desenvolvido em Java e Spring Boot.",
                "USER_DECLARED",
                1.0
        );

        when(memoryService.getAllMemories())
                .thenReturn(List.of(project));

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(
                        "Quero melhorar o projeto pessoal Kyra em Java."
                );

        assertEquals(1, result.size());
        assertSame(project, result.get(0));

        verify(memorySimilarityService, never())
                .calculateCosineSimilarity(anyList(), anyList());
    }

    @Test
    void shouldUseHybridWeightsForMemoryWithoutEmbeddingWhenQueryEmbeddingIsAvailable() {

        Memory project = new Memory(
                "PROJECT",
                "Projeto culinário.",
                "USER_DECLARED",
                1.0
        );

        when(memoryService.getAllMemories())
                .thenReturn(List.of(project));

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(
                        "Projeto Kyra"
                );

        // Lexical score: 0.5
        // Semantic score: 0.0 (memory has no embedding)
        // Intent score: 1.0
        // Combined score: (0.5 * 0.30) + (0.0 * 0.50) + (1.0 * 0.20)
        // Result: 0.35, below MIN_RELEVANCE_SCORE (0.40).

        assertTrue(result.isEmpty());

        verify(memoryEmbeddingService)
                .generateEmbeddingJson("Projeto Kyra");

        verify(memorySimilarityService, never())
                .calculateCosineSimilarity(anyList(), anyList());
    }

    @Test
    void shouldUseFallbackWeightsWhenQueryEmbeddingGenerationFails() {

        Memory project = new Memory(
                "PROJECT",
                "Culinária italiana.",
                "USER_DECLARED",
                1.0
        );

        when(memoryService.getAllMemories())
                .thenReturn(List.of(project));

        when(memoryEmbeddingService.generateEmbeddingJson(anyString()))
                .thenThrow(new RuntimeException("Ollama unavailable"));

        List<Memory> result =
                memoryRetrievalService.retrieveRelevantMemories(
                        "Quero falar sobre o meu projeto Kyra"
                );

        // Lexical score: 0.0
        // Intent score: 1.0
        // Fallback score: (0.0 * 0.60) + (1.0 * 0.40)
        // Result: 0.40, equal to MIN_RELEVANCE_SCORE.

        assertEquals(1, result.size());
        assertSame(project, result.get(0));

        verify(memorySimilarityService, never())
                .calculateCosineSimilarity(anyList(), anyList());
    }

}