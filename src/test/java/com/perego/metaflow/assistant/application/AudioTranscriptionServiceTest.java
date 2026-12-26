package com.perego.metaflow.assistant.application;

import com.perego.metaflow.assistant.domain.port.AudioTranscriptionPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AudioTranscriptionServiceTest {

    @Mock
    private AudioTranscriptionPort audioTranscriptionPort;

    @InjectMocks
    private AudioTranscriptionService audioTranscriptionService;

    @Test
    void transcribeShouldDelegateWithProvidedFilenameAndLanguage() {
        InputStream stream = new ByteArrayInputStream(new byte[]{1, 2, 3});
        when(audioTranscriptionPort.transcribe(stream, "treino.mp3", "en"))
                .thenReturn("Bench press 4x10");

        String result = audioTranscriptionService.transcribe(stream, "treino.mp3", "en");

        assertEquals("Bench press 4x10", result);
        verify(audioTranscriptionPort).transcribe(stream, "treino.mp3", "en");
    }

    @Test
    void transcribeShouldApplyDefaultsWhenFilenameAndLanguageAreMissingOrBlank() {
        InputStream stream1 = new ByteArrayInputStream(new byte[]{1});
        InputStream stream2 = new ByteArrayInputStream(new byte[]{2});
        when(audioTranscriptionPort.transcribe(stream1, "audio.webm", "pt")).thenReturn("Texto 1");
        when(audioTranscriptionPort.transcribe(stream2, "audio.webm", "pt")).thenReturn("Texto 2");

        assertEquals("Texto 1", audioTranscriptionService.transcribe(stream1, null, null));
        assertEquals("Texto 2", audioTranscriptionService.transcribe(stream2, "   ", "  "));

        verify(audioTranscriptionPort).transcribe(stream1, "audio.webm", "pt");
        verify(audioTranscriptionPort).transcribe(stream2, "audio.webm", "pt");
    }

    @Test
    void transcribeShouldRejectNullAudioStream() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> audioTranscriptionService.transcribe(null, "audio.mp3", "pt")
        );

        assertEquals("O áudio não pode ser nulo.", ex.getMessage());
        verifyNoInteractions(audioTranscriptionPort);
    }
}
