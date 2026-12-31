package org.example.kyraagent.repository;

import org.example.kyraagent.chat.Message;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MessageRepository
        extends JpaRepository<Message, Long> {

    List<Message> findByConversation_IdOrderByIdAsc(
            Long conversationId
    );

    List<Message> findByConversation_IdAndIdGreaterThanOrderByIdAsc(
            Long conversationId,
            Long lastSummarizedMessageId
    );
}