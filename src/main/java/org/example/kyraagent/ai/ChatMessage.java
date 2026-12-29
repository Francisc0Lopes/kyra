package org.example.kyraagent.ai;

public record ChatMessage(
        String role,
        String content
) {}