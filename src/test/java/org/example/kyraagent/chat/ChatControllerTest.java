
package org.example.kyraagent.chat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.BDDMockito.given;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ChatController.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ConversationService conversationService;

    @Test
    void shouldReturnAiResponse() throws Exception {

        given(conversationService.chat(isNull(), eq("Olá Kyra")))
                .willReturn(new ChatResponse(
                        "Olá! Como posso ajudar?",
                        "1"
                ));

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
