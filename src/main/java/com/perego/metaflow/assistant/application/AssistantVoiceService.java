package com.perego.metaflow.assistant.application;

import com.perego.metaflow.shared.exception.InvalidRequestException;
import org.springframework.stereotype.Service;

import java.io.InputStream;

@Service
public class AssistantVoiceService {

    private final AudioTranscriptionService transcriptionService;
    private final AssistantChatService chatService;
    private final SpeechSynthesisService speechService;

    public AssistantVoiceService(
            AudioTranscriptionService transcriptionService,
            AssistantChatService chatService,
            SpeechSynthesisService speechService
    ) {
        this.transcriptionService = transcriptionService;
        this.chatService = chatService;
        this.speechService = speechService;
    }

    public VoiceCommandResult process(
            InputStream audioStream,
            String filename,
            String language,
            boolean audioResponse
    ) {
        if (audioStream == null) {
            throw new InvalidRequestException("O arquivo de áudio é obrigatório e não pode estar vazio.");
        }

        String rawTranscript = transcriptionService.transcribe(audioStream, filename, language);
        if (rawTranscript == null || rawTranscript.isBlank()) {
            throw new InvalidRequestException("Não foi possível transcrever texto a partir do áudio enviado.");
        }

        String transcript = rawTranscript.trim();
        String reply = chatService.ask(transcript);

        if (audioResponse) {
            byte[] audio = speechService.synthesize(reply);
            return new VoiceCommandResult(transcript, reply, audio);
        }

        return new VoiceCommandResult(transcript, reply, null);
    }

    public record VoiceCommandResult(String transcript, String reply, byte[] audio) {
    }
}
