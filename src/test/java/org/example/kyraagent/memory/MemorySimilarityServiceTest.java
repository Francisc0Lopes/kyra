package org.example.kyraagent.memory;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MemorySimilarityServiceTest {

    private final MemorySimilarityService similarityService =
            new MemorySimilarityService();

    @Test
    void shouldReturnOneForIdenticalVectors() {
        double result = similarityService.calculateCosineSimilarity(
                List.of(1.0, 0.0),
                List.of(1.0, 0.0)
        );

        assertEquals(1.0, result, 0.000001);
    }

    @Test
    void shouldReturnZeroForOrthogonalVectors() {
        double result = similarityService.calculateCosineSimilarity(
                List.of(1.0, 0.0),
                List.of(0.0, 1.0)
        );

        assertEquals(0.0, result, 0.000001);
    }

    @Test
    void shouldReturnMinusOneForOppositeVectors() {
        double result = similarityService.calculateCosineSimilarity(
                List.of(1.0, 0.0),
                List.of(-1.0, 0.0)
        );

        assertEquals(-1.0, result, 0.000001);
    }

    @Test
    void shouldRejectDifferentDimensions() {
        assertThrows(IllegalArgumentException.class, () ->
                similarityService.calculateCosineSimilarity(
                        List.of(1.0, 0.0),
                        List.of(1.0, 0.0, 1.0)
                )
        );
    }

    @Test
    void shouldRejectEmptyVectors() {
        assertThrows(IllegalArgumentException.class, () ->
                similarityService.calculateCosineSimilarity(
                        List.of(),
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectZeroMagnitudeVectors() {
        assertThrows(IllegalArgumentException.class, () ->
                similarityService.calculateCosineSimilarity(
                        List.of(0.0, 0.0),
                        List.of(1.0, 1.0)
                )
        );
    }

    @Test
    void shouldRejectNullVectors() {
        assertThrows(IllegalArgumentException.class, () ->
                similarityService.calculateCosineSimilarity(
                        null,
                        List.of(1.0, 0.0)
                )
        );
    }

    @Test
    void shouldRejectNaNValues() {
        assertThrows(IllegalArgumentException.class, () ->
                similarityService.calculateCosineSimilarity(
                        List.of(Double.NaN, 0.0),
                        List.of(1.0, 0.0)
                )
        );
    }

    @Test
    void shouldRejectInfiniteValues() {
        assertThrows(IllegalArgumentException.class, () ->
                similarityService.calculateCosineSimilarity(
                        List.of(Double.POSITIVE_INFINITY, 0.0),
                        List.of(1.0, 0.0)
                )
        );
    }
}