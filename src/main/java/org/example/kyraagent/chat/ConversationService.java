package org.example.kyraagent.chat;

import org.example.kyraagent.ai.ChatMessage;
import org.example.kyraagent.ai.OllamaService;
import org.example.kyraagent.repository.ConversationRepository;
import org.example.kyraagent.repository.MessageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ConversationService {

    private final OllamaService ollamaService;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;

    public ConversationService(
            OllamaService ollamaService,
            ConversationRepository conversationRepository,
            MessageRepository messageRepository
    ) {
        this.ollamaService = ollamaService;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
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

        // Recuperar histórico completo
        List<ChatMessage> history = messageRepository
                .findByConversation_IdOrderByIdAsc(conversation.getId())
                .stream()
                .map(savedMessage -> new ChatMessage(
                        savedMessage.getRole(),
                        savedMessage.getContent()
                ))
                .toList();

        // Enviar histórico ao Ollama
        String response = ollamaService.generateResponse(history);

        // Guardar resposta da Kyra
        messageRepository.save(
                new Message("assistant", response, conversation)
        );

        return new ChatResponse(
                response,
                conversation.getId().toString()
        );
    }
}