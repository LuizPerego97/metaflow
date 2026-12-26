package com.perego.metaflow.assistant.application;

import com.perego.metaflow.assistant.domain.port.SpeechSynthesisPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SpeechSynthesisServiceTest {

    @Mock
    private SpeechSynthesisPort speechSynthesisPort;

    @InjectMocks
    private SpeechSynthesisService speechSynthesisService;

    @Test
    void synthesizeShouldTrimTextAndDelegateToPort() {
        byte[] expectedAudio = new byte[]{10, 20, 30};
        when(speechSynthesisPort.synthesize("Treino concluído!")).thenReturn(expectedAudio);

        byte[] audio = speechSynthesisService.synthesize("  Treino concluído!  ");

        assertArrayEquals(expectedAudio, audio);
        verify(speechSynthesisPort).synthesize("Treino concluído!");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n"})
    void synthesizeShouldRejectNullOrBlankText(String text) {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> speechSynthesisService.synthesize(text)
        );

        assertEquals("O texto para síntese de voz não pode estar vazio.", ex.getMessage());
        verifyNoInteractions(speechSynthesisPort);
    }
}
