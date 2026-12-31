package org.example.kyraagent.chat;

import org.example.kyraagent.ai.ChatMessage;
import org.example.kyraagent.ai.OllamaService;
import org.example.kyraagent.repository.ConversationRepository;
import org.example.kyraagent.repository.MessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConversationSummaryServiceTest {

    @Mock
    private OllamaService ollamaService;

    @Mock
    private ConversationRepository conversationRepository;

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private Conversation conversation;

    private ConversationSummaryService summaryService;

    @BeforeEach
    void setUp() {
        summaryService = new ConversationSummaryService(
                ollamaService,
                conversationRepository,
                messageRepository,
                20,
                3
        );

        when(conversation.getId()).thenReturn(1L);
    }

    @Test
    void shouldNotSummarizeWhenHistoryFitsWithinLimit() {
        List<Message> messages = createMessages(20);

        when(messageRepository
                .findByConversation_IdOrderByIdAsc(1L))
                .thenReturn(messages);

        summaryService.updateSummary(conversation);

        verifyNoInteractions(ollamaService);
        verify(conversationRepository, never()).save(any());
    }

    @Test
    void shouldSummarizeOlderMessages() {
        List<Message> messages = createMessages(25);

        when(messageRepository
                .findByConversation_IdOrderByIdAsc(1L))
                .thenReturn(messages);

        when(ollamaService.generateConversationSummary(
                isNull(),
                anyList()
        )).thenReturn("Resumo atualizado");

        summaryService.updateSummary(conversation);

        verify(ollamaService).generateConversationSummary(
                isNull(),
                argThat(selected -> selected.size() == 6)
        );

        verify(conversation).setSummary("Resumo atualizado");
        verify(conversation).setSummarizedMessageId(6L);
        verify(conversationRepository).save(conversation);
    }

    @Test
    void shouldNotSummarizeMessagesAlreadyProcessed() {
        List<Message> messages = createMessages(25);

        when(conversation.getSummarizedMessageId())
                .thenReturn(3L);

        when(conversation.getSummary())
                .thenReturn("Resumo anterior");

        when(messageRepository
                .findByConversation_IdOrderByIdAsc(1L))
                .thenReturn(messages);

        when(ollamaService.generateConversationSummary(
                eq("Resumo anterior"),
                anyList()
        )).thenReturn("Resumo atualizado");

        summaryService.updateSummary(conversation);

        verify(ollamaService).generateConversationSummary(
                eq("Resumo anterior"),
                argThat(selected ->
                        selected.size() == 3
                                && selected.get(0).content().equals("Mensagem 4")
                                && selected.get(1).content().equals("Mensagem 5")
                                && selected.get(2).content().equals("Mensagem 6")
                )
        );

        verify(conversation).setSummarizedMessageId(6L);
        verify(conversationRepository).save(conversation);
    }

    @Test
    void shouldNotUpdateSummaryWhenOllamaReturnsEmptyResponse() {
        List<Message> messages = createMessages(25);

        when(messageRepository
                .findByConversation_IdOrderByIdAsc(1L))
                .thenReturn(messages);

        when(ollamaService.generateConversationSummary(
                isNull(),
                anyList()
        )).thenReturn(" ");

        assertThrows(
                IllegalStateException.class,
                () -> summaryService.updateSummary(conversation)
        );

        verify(conversation, never()).setSummary(anyString());
        verify(conversation, never()).setSummarizedMessageId(anyLong());
        verify(conversationRepository, never()).save(any());
    }

    private List<Message> createMessages(int count) {
        List<Message> messages = new ArrayList<>();
        Conversation testConversation = new Conversation();

        try {
            Field idField = Message.class.getDeclaredField("id");
            idField.setAccessible(true);

            for (int i = 1; i <= count; i++) {
                Message message = new Message(
                        i % 2 == 1 ? "user" : "assistant",
                        "Mensagem " + i,
                        testConversation
                );

                idField.set(message, (long) i);
                messages.add(message);
            }

        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(
                    "Não foi possível atribuir o ID da mensagem no teste.",
                    exception
            );
        }

        return messages;
    }
}