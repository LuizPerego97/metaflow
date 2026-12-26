package com.perego.metaflow.assistant.application;

import com.perego.metaflow.assistant.domain.port.AssistantChatPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssistantChatServiceTest {

    @Mock
    private AssistantChatPort assistantChatPort;

    @InjectMocks
    private AssistantChatService assistantChatService;

    @Test
    void askShouldTrimMessageAndDelegateToPort() {
        when(assistantChatPort.chat("Qual meu último treino?")).thenReturn("Você treinou peito ontem.");

        String reply = assistantChatService.ask("  Qual meu último treino?  ");

        assertEquals("Você treinou peito ontem.", reply);
        verify(assistantChatPort).chat("Qual meu último treino?");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n"})
    void askShouldRejectNullOrBlankMessage(String message) {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> assistantChatService.ask(message)
        );

        assertEquals("A mensagem não pode estar vazia.", ex.getMessage());
        verifyNoInteractions(assistantChatPort);
    }
}
