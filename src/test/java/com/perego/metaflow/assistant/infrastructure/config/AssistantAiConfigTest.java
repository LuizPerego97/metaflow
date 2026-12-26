package com.perego.metaflow.assistant.infrastructure.config;

import com.perego.metaflow.assistant.infrastructure.tools.WorkoutAssistantTools;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssistantAiConfigTest {

    @Mock
    private ChatClient.Builder builder;

    @Mock
    private ChatClient expectedClient;

    @Mock
    private WorkoutAssistantTools workoutAssistantTools;

    @Test
    void workoutAssistantChatClientShouldRegisterSystemPromptAndTools() {
        when(builder.defaultSystem(anyString())).thenReturn(builder);
        when(builder.defaultTools(any(Object[].class))).thenReturn(builder);
        when(builder.build()).thenReturn(expectedClient);

        AssistantAiConfig config = new AssistantAiConfig();
        ChatClient actual = config.workoutAssistantChatClient(builder, workoutAssistantTools);

        assertSame(expectedClient, actual);

        ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
        verify(builder).defaultSystem(promptCaptor.capture());
        assertTrue(promptCaptor.getValue().contains("Nunca invente"));
        assertTrue(promptCaptor.getValue().contains("ferramentas disponíveis"));

        verify(builder).defaultTools(workoutAssistantTools);
        verify(builder).build();
    }
}
