package org.example.kyraagent.chat;

import org.example.kyraagent.ai.ChatMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConversationContextServiceTest {

    private ConversationContextService contextService;

    @BeforeEach
    void setUp() {
        contextService = new ConversationContextService(
                3, 12000);
    }

    @Test
    void shouldReturnOnlyRecentMessages() {
        List<ChatMessage> history = List.of(
                new ChatMessage("user", "Mensagem 1"),
                new ChatMessage("assistant", "Resposta 1"),
                new ChatMessage("user", "Mensagem 2"),
                new ChatMessage("assistant", "Resposta 2"),
                new ChatMessage("user", "Mensagem 3")
        );

        List<ChatMessage> result =
                contextService.selectRecentMessages(history);

        assertEquals(3, result.size());
        assertEquals("Mensagem 2", result.get(0).content());
        assertEquals("Resposta 2", result.get(1).content());
        assertEquals("Mensagem 3", result.get(2).content());
    }

    @Test
    void shouldNotStartWithAssistantMessage() {
        List<ChatMessage> history = List.of(
                new ChatMessage("user", "Mensagem 1"),
                new ChatMessage("assistant", "Resposta 1"),
                new ChatMessage("user", "Mensagem 2"),
                new ChatMessage("assistant", "Resposta 2"),
                new ChatMessage("user", "Mensagem 3")
        );

        List<ChatMessage> result =
                contextService.selectRecentMessages(history);

        assertEquals("user", result.get(0).role());
        assertEquals("Mensagem 2", result.get(0).content());
    }

    @Test
    void shouldReturnEmptyListWhenHistoryHasNoUserMessages() {
        List<ChatMessage> history = List.of(
                new ChatMessage("assistant", "Resposta 1"),
                new ChatMessage("assistant", "Resposta 2")
        );

        List<ChatMessage> result =
                contextService.selectRecentMessages(history);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldReturnEmptyListWhenHistoryIsEmpty() {
        assertTrue(
                contextService.selectRecentMessages(List.of()).isEmpty()
        );
    }

    @Test
    void shouldRejectInvalidMessageLimit() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ConversationContextService(0, 12000)
        );
    }

    @Test
    void shouldRejectInvalidCharacterLimit() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ConversationContextService(20, 0)
        );
    }
    @Test
    void shouldRespectMaximumCharacterLimit() {
        ConversationContextService service =
                new ConversationContextService(20, 15);

        List<ChatMessage> history = List.of(
                new ChatMessage("user", "Old"),
                new ChatMessage("assistant", "A1"),
                new ChatMessage("user", "Recent"),
                new ChatMessage("assistant", "A2"),
                new ChatMessage("user", "Current")
        );

        List<ChatMessage> result =
                service.selectRecentMessages(history);

        assertEquals(3, result.size());
        assertEquals("Recent", result.get(0).content());
        assertEquals("A2", result.get(1).content());
        assertEquals("Current", result.get(2).content());

        int totalCharacters = result.stream()
                .mapToInt(message -> message.content().length())
                .sum();

        assertEquals(15, totalCharacters);
        assertTrue(totalCharacters <= 15);
    }

    @Test
    void shouldPreserveLatestUserMessageWhenItExceedsCharacterLimit() {
        ConversationContextService service =
                new ConversationContextService(20, 10);

        List<ChatMessage> history = List.of(
                new ChatMessage("user", "Mensagem antiga"),
                new ChatMessage("assistant", "Resposta antiga"),
                new ChatMessage("user", "Esta mensagem ultrapassa o limite")
        );

        List<ChatMessage> result =
                service.selectRecentMessages(history);

        assertEquals(1, result.size());
        assertEquals(
                "Esta mensagem ultrapassa o limite",
                result.get(0).content()
        );
    }

}