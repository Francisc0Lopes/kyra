package org.example.kyraagent.memory;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MemoryIntentClassifierTest {

    private final MemoryIntentClassifier classifier =
            new MemoryIntentClassifier();

    @Test
    void shouldClassifyProjectIntent() {
        assertTrue(classifier.classify(
                "Que projetos pessoais estou a desenvolver?"
        ).contains(MemoryIntentClassifier.MemoryIntent.PROJECT));
    }

    @Test
    void shouldClassifyGoalIntent() {
        assertTrue(classifier.classify(
                "Quais são os meus objetivos profissionais?"
        ).contains(MemoryIntentClassifier.MemoryIntent.GOAL));
    }

    @Test
    void shouldClassifyEducationIntent() {
        assertTrue(classifier.classify(
                "Que formação académica tenho?"
        ).contains(MemoryIntentClassifier.MemoryIntent.EDUCATION));
    }

    @Test
    void shouldReturnEmptyForBlankMessage() {
        assertEquals(Set.of(), classifier.classify(" "));
    }

    @Test
    void shouldReturnEmptyForNullMessage() {
        assertEquals(Set.of(), classifier.classify(null));
    }
}