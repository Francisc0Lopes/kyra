package org.example.kyraagent.repository;

import org.example.kyraagent.chat.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationRepository
        extends JpaRepository<Conversation, Long> {
}