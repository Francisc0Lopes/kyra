package org.example.kyraagent.ai;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class OllamaEmbeddingServiceTest {

    private MockRestServiceServer server;
    private OllamaEmbeddingService embeddingService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();

        server = MockRestServiceServer.bindTo(builder).build();

        embeddingService = new OllamaEmbeddingService(
                builder.build(),
                "embeddinggemma"
        );
    }

    @Test
    void shouldGenerateEmbedding() {
        server.expect(requestTo("/api/embed"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(content().json("""
                        {
                            "model": "embeddinggemma",
                            "input": "Kyra is a local AI assistant"
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                            "model": "embeddinggemma",
                            "embeddings": [[0.1, 0.2, 0.3]]
                        }
                        """, org.springframework.http.MediaType.APPLICATION_JSON));

        List<Double> embedding = embeddingService.generateEmbedding(
                "Kyra is a local AI assistant"
        );

        assertEquals(List.of(0.1, 0.2, 0.3), embedding);
        server.verify();
    }

    @Test
    void shouldRejectEmptyText() {
        assertThrows(
                IllegalArgumentException.class,
                () -> embeddingService.generateEmbedding(" ")
        );
    }

    @Test
    void shouldRejectEmptyEmbeddingResponse() {
        server.expect(requestTo("/api/embed"))
                .andRespond(withSuccess("""
                        {
                            "model": "embeddinggemma",
                            "embeddings": []
                        }
                        """, org.springframework.http.MediaType.APPLICATION_JSON));

        assertThrows(
                IllegalStateException.class,
                () -> embeddingService.generateEmbedding("Test")
        );

        server.verify();
    }
}