package org.example.kyraagent.cli;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class KyraApiClient {

    private static final String API_URL =
            "http://localhost:8080/api/chat";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public KyraApiClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        this.objectMapper = new ObjectMapper();
    }

    public ChatResult sendMessage(
            String message,
            String conversationId
    ) throws IOException, InterruptedException {

        ChatRequest requestBody =
                new ChatRequest(message, conversationId);

        String json = objectMapper.writeValueAsString(requestBody);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .header("Content-Type", "application/json; charset=UTF-8")
                .timeout(Duration.ofMinutes(5))
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() < 200 ||
                response.statusCode() >= 300) {
            throw new IOException(
                    "API error: HTTP " + response.statusCode()
            );
        }

        JsonNode jsonResponse =
                objectMapper.readTree(response.body());

        String answer = jsonResponse.path("response").asText();
        String newConversationId =
                jsonResponse.path("conversationId").asText(null);

        return new ChatResult(answer, newConversationId);
    }

    private record ChatRequest(
            String message,
            String conversationId
    ) {}

    public record ChatResult(
            String response,
            String conversationId
    ) {}
}
