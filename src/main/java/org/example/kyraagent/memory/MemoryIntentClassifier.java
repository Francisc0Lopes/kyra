package org.example.kyraagent.memory;

import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

@Component
public class MemoryIntentClassifier {

    public enum MemoryIntent {
        PROJECT,
        GOAL,
        PREFERENCE,
        EDUCATION,
        HABIT,
        INTEREST
    }

    public Set<MemoryIntent> classify(String message) {

        if (message == null || message.isBlank()) {
            return Set.of();
        }

        String normalized = MemoryNormalizer.normalize(message)
                .stream()
                .collect(java.util.stream.Collectors.joining(" "))
                .toLowerCase(Locale.ROOT);

        Set<MemoryIntent> intents = EnumSet.noneOf(MemoryIntent.class);

        if (containsAny(normalized,
                "projeto", "construir", "criar", "desenvolver",
                "aplicacao", "sistema", "programar", "codigo")) {
            intents.add(MemoryIntent.PROJECT);
        }

        if (containsAny(normalized,
                "objetivo", "carreira", "profissional",
                "futuro", "meta", "pretendo")) {
            intents.add(MemoryIntent.GOAL);
        }

        if (containsAny(normalized,
                "prefere", "preferencia", "gosto", "lingua",
                "responder", "respostas")) {
            intents.add(MemoryIntent.PREFERENCE);
        }

        if (containsAny(normalized,
                "estudar", "curso", "formacao", "universidade",
                "licenciatura", "educacao")) {
            intents.add(MemoryIntent.EDUCATION);
        }

        if (containsAny(normalized,
                "rotina", "habito", "costuma", "regularmente")) {
            intents.add(MemoryIntent.HABIT);
        }

        if (containsAny(normalized,
                "interesse", "interessa", "hobby", "gosta")) {
            intents.add(MemoryIntent.INTEREST);
        }

        return Set.copyOf(intents);
    }

    private boolean containsAny(String message, String... keywords) {
        for (String keyword : keywords) {
            if (message.contains(keyword)) {
                return true;
            }
        }

        return false;
    }
}