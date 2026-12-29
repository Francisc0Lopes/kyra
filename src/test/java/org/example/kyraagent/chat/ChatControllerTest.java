package org.example.kyraagent.chat;

import org.example.kyraagent.ai.OllamaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ChatController.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OllamaService ollamaService;

    @Test
    void shouldReturnAiResponse() throws Exception {

        given(ollamaService.generateResponse("Olá Kyra"))
                .willReturn("Olá! Como posso ajudar?");

        mockMvc.perform(post("/api/chat")
                        .contentType("application/json")
                        .content("""
                                {
                                    "message": "Olá Kyra"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response")
                        .value("Olá! Como posso ajudar?"));
    }

    @Test
    void shouldRejectBlankMessage() throws Exception {

        mockMvc.perform(post("/api/chat")
                        .contentType("application/json")
                        .content("""
                            {
                                "message": "   "
                            }
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.response")
                        .value("A mensagem não pode estar vazia."));
    }

    @Test
    void shouldRejectMessageLongerThan2000Characters() throws Exception {

        String longMessage = "a".repeat(2001);

        mockMvc.perform(post("/api/chat")
                        .contentType("application/json")
                        .content("""
                            {"message": "%s"}
                            """.formatted(longMessage)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.response")
                        .value("A mensagem não pode ultrapassar 2000 caracteres."));
    }
}