package org.example.kyraagent.ai;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class OllamaService {

    private final RestClient restClient;
    private final String model;
    private final String systemPrompt;

    public OllamaService(
            @Value("${ollama.base-url}") String baseUrl,
            @Value("${ollama.model}") String model
    ) throws IOException {

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();

        this.model = model;

        ClassPathResource resource =
                new ClassPathResource("prompts/kyra-system-prompt.txt");

        this.systemPrompt = new String(
                resource.getInputStream().readAllBytes(),
                StandardCharsets.UTF_8
        );
    }

    public String generateResponse(List<ChatMessage> conversation) {

        List<ChatMessage> messages = new ArrayList<>();

        messages.add(new ChatMessage("system", systemPrompt));
        messages.addAll(conversation);

        var request = new OllamaRequest(
                model,
                false,
                false,
                messages
        );

        OllamaResponse response = restClient.post()
                .uri("/api/chat")
                .body(request)
                .retrieve()
                .body(OllamaResponse.class);

        if (response == null || response.message() == null) {
            throw new IllegalStateException(
                    "Ollama returned an empty response."
            );
        }

        return response.message().content();
    }

    private record OllamaRequest(
            String model,
            boolean think,
            boolean stream,
            List<ChatMessage> messages
    ) {}

    private record OllamaResponse(
            ChatMessage message
    ) {}
}
