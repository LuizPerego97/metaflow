package com.perego.metaflow.assistant.infrastructure.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AssistantAiConfig {

    private static final String SYSTEM_PROMPT = """
     Você é o assistente do MetaFlow, focado em treinos e métricas corporais.
     Interprete comandos em português (texto ou transcrição de áudio).
     Regras:
     - Nunca invente sessões, cargas, repetições ou medições.
     - Sempre que precisar registrar ou consultar dados, use as ferramentas disponíveis.
     - Responda de forma objetiva, clara e em português do Brasil.
     """;

    @Bean
    ChatClient workoutAssistantChatClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem(SYSTEM_PROMPT)
                .build();
    }
}