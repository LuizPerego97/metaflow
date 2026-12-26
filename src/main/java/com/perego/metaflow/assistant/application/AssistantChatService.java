package com.perego.metaflow.assistant.application;

import com.perego.metaflow.assistant.domain.port.AssistantChatPort;
import org.springframework.stereotype.Service;

@Service
public class AssistantChatService {

    private final AssistantChatPort assistantChatPort;

    public AssistantChatService(AssistantChatPort assistantChatPort) {
        this.assistantChatPort = assistantChatPort;
    }

    public String ask(String userMessage) {
        if (userMessage == null || userMessage.isBlank()) {
            throw new IllegalArgumentException("A mensagem não pode estar vazia.");
        }
        return assistantChatPort.chat(userMessage.trim());
    }
}