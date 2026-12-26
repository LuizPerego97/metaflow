package com.perego.metaflow.assistant.infrastructure.openai;

import com.perego.metaflow.assistant.domain.port.AssistantChatPort;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

@Component
public class OpenAiChatAdapter implements AssistantChatPort {

    private final ChatClient chatClient;

    public OpenAiChatAdapter(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    @Override
    public String chat(String userMessage) {
        String response = chatClient.prompt()
                .user(userMessage)
                .call()
                .content();

        return response != null ? response : "";
    }
}