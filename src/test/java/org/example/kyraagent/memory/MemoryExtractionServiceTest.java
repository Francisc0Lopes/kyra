package org.example.kyraagent.memory;

import org.example.kyraagent.ai.OllamaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.*;

class MemoryExtractionServiceTest {

    private OllamaService ollamaService;
    private MemoryService memoryService;
    private MemoryExtractionService extractionService;

    @BeforeEach
    void setUp() {
        ollamaService = mock(OllamaService.class);
        memoryService = mock(MemoryService.class);

        extractionService = new MemoryExtractionService(
                ollamaService,
                memoryService,
                new ObjectMapper()
        );
    }

    @Test
    void shouldExtractValidMemory() throws Exception {

        when(ollamaService.extractMemories("Quero ser Backend Engineer."))
                .thenReturn("""
                        {
                          "memories": [
                            {
                              "category": "GOAL",
                              "content": "Tornar-se Backend Engineer.",
                              "confidence": 0.95
                            }
                          ]
                        }
                        """);

        extractionService.extractFromMessage(
                "Quero ser Backend Engineer."
        );

        verify(memoryService).saveExtractedMemory(
                "GOAL",
                "Tornar-se Backend Engineer.",
                0.95
        );
    }

    @Test
    void shouldIgnoreInvalidCategory() throws Exception {

        when(ollamaService.extractMemories("Tenho experiência profissional em Java."))
                .thenReturn("""
                        {
                          "memories": [
                            {
                              "category": "PROFESSIONAL",
                              "content": "Experiência profissional em Java.",
                              "confidence": 0.95
                            }
                          ]
                        }
                        """);

        extractionService.extractFromMessage(
                "Tenho experiência profissional em Java."
        );

        verifyNoInteractions(memoryService);
    }

    @Test
    void shouldIgnoreLowConfidenceMemory() throws Exception {

        when(ollamaService.extractMemories("Gosto de programação."))
                .thenReturn("""
                        {
                          "memories": [
                            {
                              "category": "INTEREST",
                              "content": "Gosta de programação.",
                              "confidence": 0.60
                            }
                          ]
                        }
                        """);

        extractionService.extractFromMessage("Gosto de programação.");

        verifyNoInteractions(memoryService);
    }

    @Test
    void shouldSaveMaximumThreeMemories() throws Exception {

        when(ollamaService.extractMemories("Mensagem de teste"))
                .thenReturn("""
                        {
                          "memories": [
                            {"category":"GOAL","content":"Objetivo profissional A","confidence":0.95},
                            {"category":"PROJECT","content":"Projeto pessoal B","confidence":0.95},
                            {"category":"INTEREST","content":"Interesse pessoal C","confidence":0.95},
                            {"category":"HABIT","content":"Hábito pessoal D","confidence":0.95}
                          ]
                        }
                        """);

        extractionService.extractFromMessage("Mensagem de teste");

        verify(memoryService, times(3)).saveExtractedMemory(
                anyString(),
                anyString(),
                anyDouble()
        );
    }

    @Test
    void shouldIgnoreInvalidJson() throws Exception {

        when(ollamaService.extractMemories("Mensagem inválida"))
                .thenReturn("Isto não é JSON.");

        extractionService.extractFromMessage("Mensagem inválida");

        verifyNoInteractions(memoryService);
    }

    @Test
    void shouldNotCallOllamaForBlankMessage() {

        extractionService.extractFromMessage("   ");

        verifyNoInteractions(ollamaService);
        verifyNoInteractions(memoryService);
    }
}
