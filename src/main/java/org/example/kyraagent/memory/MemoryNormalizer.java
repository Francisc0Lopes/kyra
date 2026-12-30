package org.example.kyraagent.memory;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

public final class MemoryNormalizer {

    private static final Set<String> IGNORED_WORDS = Set.of(
            "o", "a", "os", "as",
            "um", "uma", "uns", "umas",
            "de", "do", "da", "dos", "das",
            "em", "no", "na", "nos", "nas",
            "para", "por", "com",
            "e", "ou",
            "desenvolver", "desenvolvimento"
    );

    private MemoryNormalizer() {
    }

    public static Set<String> normalize(String content) {

        String normalized = Normalizer
                .normalize(content.toLowerCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^a-z0-9 ]", " ");

        return Arrays.stream(normalized.split("\\s+"))
                .filter(word -> !word.isBlank())
                .filter(word -> !IGNORED_WORDS.contains(word))
                .collect(Collectors.toSet());
    }

    public static boolean areSimilar(String first, String second) {

        Set<String> firstWords = normalize(first);
        Set<String> secondWords = normalize(second);

        if (firstWords.isEmpty() || secondWords.isEmpty()) {
            return false;
        }

        long commonWords = firstWords.stream()
                .filter(secondWords::contains)
                .count();

        double containment = (double) commonWords /
                Math.min(firstWords.size(), secondWords.size());

        double jaccard = (double) commonWords /
                (firstWords.size() + secondWords.size() - commonWords);

        return containment >= 0.80 && jaccard >= 0.40;
    }
}
