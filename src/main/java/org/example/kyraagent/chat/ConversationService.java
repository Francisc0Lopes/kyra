package org.example.kyraagent.chat;

import org.example.kyraagent.ai.ChatMessage;
import org.example.kyraagent.ai.OllamaService;
import org.example.kyraagent.memory.Memory;
import org.example.kyraagent.memory.MemoryRetrievalService;
import org.example.kyraagent.memory.MemoryExtractionService;
import org.example.kyraagent.repository.ConversationRepository;
import org.example.kyraagent.repository.MessageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ConversationService {

    private final OllamaService ollamaService;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final MemoryRetrievalService memoryRetrievalService;
    private final MemoryExtractionService memoryExtractionService;
    private final ConversationContextService conversationContextService;
    private final ConversationSummaryService conversationSummaryService;

    public ConversationService(
            OllamaService ollamaService,
            ConversationRepository conversationRepository,
            MessageRepository messageRepository,
            MemoryRetrievalService memoryRetrievalService,
            MemoryExtractionService memoryExtractionService,
            ConversationContextService conversationContextService,
            ConversationSummaryService conversationSummaryService
    ) {
        this.ollamaService = ollamaService;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.memoryRetrievalService = memoryRetrievalService;
        this.memoryExtractionService = memoryExtractionService;
        this.conversationContextService = conversationContextService;
        this.conversationSummaryService = conversationSummaryService;
    }

    @Transactional
    public ChatResponse chat(String conversationId, String message) {

        Conversation conversation;

        if (conversationId == null || conversationId.isBlank()) {

            conversation = new Conversation();

            String title = message.length() > 80
                    ? message.substring(0, 80)
                    : message;

            conversation.setTitle(title);

            conversation = conversationRepository.save(conversation);

        } else {

            Long id = Long.parseLong(conversationId);

            conversation = conversationRepository.findById(id)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Conversation not found: " + id
                            )
                    );
        }

        // Guardar mensagem do utilizador
        messageRepository.save(
                new Message("user", message, conversation)
        );

        // Extrair automaticamente possíveis memórias
        memoryExtractionService.extractFromMessage(message);
        // Atualizar o resumo das mensagens antigas
        conversationSummaryService.updateSummary(conversation);
        // Recuperar histórico completo
        List<ChatMessage> fullHistory = messageRepository
                .findByConversation_IdOrderByIdAsc(conversation.getId())
                .stream()
                .map(savedMessage -> new ChatMessage(
                        savedMessage.getRole(),
                        savedMessage.getContent()
                ))
                .toList();

        List<ChatMessage> history =
                conversationContextService.selectRecentMessages(fullHistory);

        // Recuperar apenas memórias relevantes para a mensagem atual
        List<Memory> memories =
                memoryRetrievalService.retrieveRelevantMemories(message);

        String memoryContext = memories.stream()
                .map(memory -> "- [" + memory.getCategory() + "] "
                        + memory.getContent())
                .collect(Collectors.joining("\n"));

        // Gerar resposta da Kyra
        String response = ollamaService.generateResponse(
                history,
                memoryContext,
                conversation.getSummary()
        );

        // Guardar resposta
        messageRepository.save(
                new Message("assistant", response, conversation)
        );

        return new ChatResponse(
                response,
                conversation.getId().toString()
        );
    }
}
