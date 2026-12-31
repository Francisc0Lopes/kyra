
package org.example.kyraagent.chat;

import org.example.kyraagent.ai.ChatMessage;
import org.example.kyraagent.ai.OllamaService;
import org.example.kyraagent.repository.ConversationRepository;
import org.example.kyraagent.repository.MessageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ConversationSummaryService {

    private static final Logger log =
            LoggerFactory.getLogger(ConversationSummaryService.class);

    private final OllamaService ollamaService;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final int maxHistoryMessages;
    private final int minMessagesToSummarize;

    public ConversationSummaryService(
            OllamaService ollamaService,
            ConversationRepository conversationRepository,
            MessageRepository messageRepository,
            @Value("${kyra.conversation.max-history-messages:20}")
            int maxHistoryMessages,
            @Value("${kyra.conversation.summary-min-messages:10}")
            int minMessagesToSummarize
    ) {
        this.ollamaService = ollamaService;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.maxHistoryMessages = maxHistoryMessages;
        this.minMessagesToSummarize = minMessagesToSummarize;
    }

    @Transactional
    public void updateSummary(Conversation conversation) {

        List<Message> allMessages =
                messageRepository.findByConversation_IdOrderByIdAsc(
                        conversation.getId()
                );

        log.info(
                "Summary check: conversation={}, totalMessages={}, maxHistory={}, minToSummarize={}, lastSummarizedId={}",
                conversation.getId(),
                allMessages.size(),
                maxHistoryMessages,
                minMessagesToSummarize,
                conversation.getSummarizedMessageId()
        );

        if (allMessages.size() <= maxHistoryMessages) {
            log.info("Summary skipped: history does not exceed maximum.");
            return;
        }

        // Determinar onde começa o histórico recente.
        int recentStartIndex = allMessages.size() - maxHistoryMessages;

        // Evitar começar o histórico recente com uma resposta isolada.
        while (recentStartIndex < allMessages.size()
                && !"user".equalsIgnoreCase(
                allMessages.get(recentStartIndex).getRole()
        )) {
            recentStartIndex++;
        }

        if (recentStartIndex >= allMessages.size()) {
            log.info("Summary skipped: no valid recent history boundary.");
            return;
        }

        // As mensagens anteriores ao histórico recente podem ser resumidas.
        List<Message> olderMessages =
                allMessages.subList(0, recentStartIndex);

        Long lastSummarizedId = conversation.getSummarizedMessageId();

        List<Message> newMessages = olderMessages.stream()
                .filter(message -> lastSummarizedId == null
                        || message.getId() > lastSummarizedId)
                .toList();

        log.info(
                "Summary candidates: olderMessages={}, newMessages={}",
                olderMessages.size(),
                newMessages.size()
        );

        // Evitar chamadas desnecessárias ao Ollama.
        if (newMessages.size() < minMessagesToSummarize) {
            log.info(
                    "Summary skipped: only {} new older messages; minimum required is {}.",
                    newMessages.size(),
                    minMessagesToSummarize
            );
            return;
        }

        List<ChatMessage> messagesToSummarize = newMessages.stream()
                .map(message -> new ChatMessage(
                        message.getRole(),
                        message.getContent()
                ))
                .toList();

        log.info(
                "Generating summary for {} messages.",
                messagesToSummarize.size()
        );

        String updatedSummary =
                ollamaService.generateConversationSummary(
                        conversation.getSummary(),
                        messagesToSummarize
                );

        if (updatedSummary == null || updatedSummary.isBlank()) {
            log.error("Ollama returned an empty conversation summary.");
            throw new IllegalStateException(
                    "Ollama returned an empty conversation summary."
            );
        }

        // Atualizar o resumo e o marcador de progresso.
        conversation.setSummary(updatedSummary);

        conversation.setSummarizedMessageId(
                newMessages.get(newMessages.size() - 1).getId()
        );

        conversationRepository.save(conversation);

        log.info(
                "Summary saved: conversation={}, summarizedMessageId={}",
                conversation.getId(),
                conversation.getSummarizedMessageId()
        );
    }

}
