package org.example.kyraagent.memory;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MemorySimilarityService {

    public double calculateCosineSimilarity(
            List<Double> first,
            List<Double> second
    ) {

        if (first == null || second == null
                || first.isEmpty() || second.isEmpty()) {
            throw new IllegalArgumentException(
                    "Embeddings cannot be null or empty."
            );
        }

        if (first.size() != second.size()) {
            throw new IllegalArgumentException(
                    "Embeddings must have the same dimensions."
            );
        }

        double dotProduct = 0.0;
        double firstMagnitude = 0.0;
        double secondMagnitude = 0.0;

        for (int i = 0; i < first.size(); i++) {

            double firstValue = first.get(i);
            double secondValue = second.get(i);

            if (!Double.isFinite(firstValue) || !Double.isFinite(secondValue)) {
                throw new IllegalArgumentException(
                        "Embedding values must be finite."
                );
            }
            dotProduct += firstValue * secondValue;

            firstMagnitude += firstValue * firstValue;
            secondMagnitude += secondValue * secondValue;
        }

        if (firstMagnitude == 0.0 || secondMagnitude == 0.0) {
            throw new IllegalArgumentException(
                    "Embeddings cannot have zero magnitude."
            );
        }

        return dotProduct /
                (Math.sqrt(firstMagnitude) * Math.sqrt(secondMagnitude));
    }
}