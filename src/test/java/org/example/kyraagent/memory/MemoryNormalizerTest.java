package org.example.kyraagent.memory;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MemoryNormalizerTest {

    @Test
    void shouldIdentifyEquivalentProjectDescriptions() {

        String first =
                "Desenvolvimento de um projeto pessoal chamado HomeLab Manager.";

        String second =
                "Desenvolver um projeto pessoal chamado HomeLab Manager.";

        assertTrue(MemoryNormalizer.areSimilar(first, second));
    }

    @Test
    void shouldNotIdentifyDifferentProjectsAsDuplicates() {

        String first =
                "Desenvolvimento de um projeto pessoal chamado HomeLab Manager.";

        String second =
                "Desenvolvimento de um projeto pessoal chamado Kyra.";

        assertFalse(MemoryNormalizer.areSimilar(first, second));
    }

    @Test
    void shouldNotIdentifyDifferentCategoriesAsEquivalent() {

        // A categoria é verificada no MemoryService.
        // Aqui testamos apenas o conteúdo.
        String first = "Objetivo profissional Backend Engineer.";
        String second = "Projeto pessoal HomeLab Manager.";

        assertFalse(MemoryNormalizer.areSimilar(first, second));
    }

    @Test
    void shouldIdentifySameProjectWithAdditionalContext() {

        String first =
                "Estou a desenvolver um projeto pessoal chamado Kyra.";

        String second =
                "O meu projeto pessoal chama-se Kyra e estou a trabalhar nele.";

        assertTrue(MemoryNormalizer.areSimilar(first, second));
    }
}
