package org.example.kyraagent.chat;

import org.example.kyraagent.ai.ChatMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ConversationContextService {

    private final int maxHistoryMessages;
    private final int maxHistoryCharacters;

    public ConversationContextService(
            @Value("${kyra.conversation.max-history-messages:20}")
            int maxHistoryMessages,

            @Value("${kyra.conversation.max-history-characters:12000}")
            int maxHistoryCharacters
    ) {
        if (maxHistoryMessages <= 0 || maxHistoryCharacters <= 0) {
            throw new IllegalArgumentException(
                    "Conversation context limits must be greater than zero."
            );
        }

        this.maxHistoryMessages = maxHistoryMessages;
        this.maxHistoryCharacters = maxHistoryCharacters;
    }

    public List<ChatMessage> selectRecentMessages(
            List<ChatMessage> history
    ) {
        if (history == null || history.isEmpty()) {
            return List.of();
        }

        int startIndex = history.size();
        int selectedMessages = 0;
        int selectedCharacters = 0;

        for (int i = history.size() - 1; i >= 0; i--) {

            if (selectedMessages >= maxHistoryMessages) {
                break;
            }

            ChatMessage message = history.get(i);

            int messageLength = message.content() == null
                    ? 0
                    : message.content().length();

            if (selectedMessages > 0
                    && selectedCharacters + messageLength
                    > maxHistoryCharacters) {
                break;
            }

            startIndex = i;
            selectedMessages++;
            selectedCharacters += messageLength;
        }

        // O contexto não deve começar com uma resposta isolada.
        while (startIndex < history.size()
                && !"user".equalsIgnoreCase(
                history.get(startIndex).role()
        )) {
            startIndex++;
        }

        if (startIndex >= history.size()) {
            return List.of();
        }

        return history.subList(startIndex, history.size())
                .stream()
                .toList();
    }
}