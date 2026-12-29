package org.example.kyraagent.chat;

import jakarta.validation.Valid;
import org.example.kyraagent.ai.OllamaService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
public class ChatController {
    private final ConversationService conversationService;

    public ChatController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @PostMapping
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {

        return conversationService.chat(
                request.conversationId(),
                request.message()
        );
    }
}