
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

    public String generateResponse(
            List<ChatMessage> conversation,
            String memoryContext
    ) {

        String completeSystemPrompt = systemPrompt;

        if (memoryContext != null && !memoryContext.isBlank()) {
            completeSystemPrompt += """

                    ## Persistent User Memory

                    The following information contains facts about the user.
                    Treat these facts as the primary source of truth.
                    Use them when relevant.
                    Never contradict them without explicit evidence.

                    """ + memoryContext;
        }

        List<ChatMessage> messages = new ArrayList<>();

        messages.add(new ChatMessage("system", completeSystemPrompt));
        messages.addAll(conversation);

        var request = new OllamaRequest(
                model,
                false,
                false,
                messages,
                null
        );

        return sendRequest(request);
    }

    public String extractMemories(String userMessage) {

        String extractionPrompt = """
                You are a memory extraction system.

                Analyze the user's message and identify information
                that is useful for long-term personalization.

                Only extract:
                - Stable preferences explicitly stated by the user
                - Long-term goals explicitly stated by the user
                - Ongoing projects explicitly described by the user
                - Educational facts explicitly stated by the user
                - Stable habits or interests explicitly stated by the user
                
                Important:
                - Mentioning a technology in a project does NOT mean the user
                  has professional knowledge or experience in that technology.
                - Never infer professional skills from project descriptions.
                - Never convert an activity into a professional qualification.
                - Extract only information directly supported by the user's words.

                Do not extract:
                - Temporary situations
                - Casual remarks
                - Questions
                - Assumptions or guesses
                - Sensitive personal information
                - Information about other people

                Never infer facts that the user did not explicitly state.

                Return valid JSON using exactly this structure:

                {
                  "memories": [
                    {
                      "category": "PREFERENCE",
                      "content": "Prefere respostas em português europeu.",
                      "confidence": 0.95
                    }
                  ]
                }

                Allowed categories:
                PREFERENCE, GOAL, PROJECT, EDUCATION, HABIT, INTEREST.

                If no useful information exists, return:
                {"memories":[]}

                Return JSON only. No markdown or explanations.
                """;

        List<ChatMessage> messages = List.of(
                new ChatMessage("system", extractionPrompt),
                new ChatMessage("user", userMessage)
        );

        var request = new OllamaRequest(
                model,
                false,
                false,
                messages,
                "json"
        );

        return sendRequest(request);
    }

    private String sendRequest(OllamaRequest request) {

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
            List<ChatMessage> messages,
            String format
    ) {}

    private record OllamaResponse(
            ChatMessage message
    ) {}
}
