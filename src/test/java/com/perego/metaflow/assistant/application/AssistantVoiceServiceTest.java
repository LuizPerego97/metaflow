package com.perego.metaflow.assistant.application;

import com.perego.metaflow.assistant.application.AssistantVoiceService.VoiceCommandResult;
import com.perego.metaflow.shared.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssistantVoiceServiceTest {

    @Mock
    private AudioTranscriptionService transcriptionService;

    @Mock
    private AssistantChatService chatService;

    @Mock
    private SpeechSynthesisService speechService;

    @InjectMocks
    private AssistantVoiceService voiceService;

    @Test
    void processWithoutAudioResponseShouldTranscribeAndAskChatOnly() {
        InputStream stream = new ByteArrayInputStream(new byte[]{1, 2, 3});
        when(transcriptionService.transcribe(stream, "cmd.webm", "pt"))
                .thenReturn("  Liste meus treinos  ");
        when(chatService.ask("Liste meus treinos"))
                .thenReturn("Você tem 2 sessões cadastradas.");

        VoiceCommandResult result = voiceService.process(stream, "cmd.webm", "pt", false);

        assertEquals("Liste meus treinos", result.transcript());
        assertEquals("Você tem 2 sessões cadastradas.", result.reply());
        assertNull(result.audio());
        verify(transcriptionService).transcribe(stream, "cmd.webm", "pt");
        verify(chatService).ask("Liste meus treinos");
        verifyNoInteractions(speechService);
    }

    @Test
    void processWithAudioResponseShouldAlsoSynthesizeSpeech() {
        InputStream stream = new ByteArrayInputStream(new byte[]{4, 5, 6});
        byte[] expectedAudio = new byte[]{9, 8, 7};
        when(transcriptionService.transcribe(stream, "cmd.mp3", "pt"))
                .thenReturn("Crie um treino de força para hoje");
        when(chatService.ask("Crie um treino de força para hoje"))
                .thenReturn("Sessão criada com sucesso.");
        when(speechService.synthesize("Sessão criada com sucesso."))
                .thenReturn(expectedAudio);

        VoiceCommandResult result = voiceService.process(stream, "cmd.mp3", "pt", true);

        assertEquals("Crie um treino de força para hoje", result.transcript());
        assertEquals("Sessão criada com sucesso.", result.reply());
        assertArrayEquals(expectedAudio, result.audio());
        verify(transcriptionService).transcribe(stream, "cmd.mp3", "pt");
        verify(chatService).ask("Crie um treino de força para hoje");
        verify(speechService).synthesize("Sessão criada com sucesso.");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n"})
    void processShouldRejectBlankTranscriptWithoutCallingChatOrSpeech(String transcript) {
        InputStream stream = new ByteArrayInputStream(new byte[]{1});
        when(transcriptionService.transcribe(stream, "vazio.webm", "pt")).thenReturn(transcript);

        assertThrows(
                InvalidRequestException.class,
                () -> voiceService.process(stream, "vazio.webm", "pt", true)
        );

        verifyNoInteractions(chatService, speechService);
    }

    @Test
    void processShouldRejectNullAudioStreamWithoutCallingServices() {
        assertThrows(
                InvalidRequestException.class,
                () -> voiceService.process(null, "cmd.webm", "pt", false)
        );

        verifyNoInteractions(transcriptionService, chatService, speechService);
    }
}
