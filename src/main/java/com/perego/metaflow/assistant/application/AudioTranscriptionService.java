package com.perego.metaflow.assistant.application;

import com.perego.metaflow.assistant.domain.port.AudioTranscriptionPort;
import org.springframework.stereotype.Service;

import java.io.InputStream;

@Service
public class AudioTranscriptionService {

    private static final String DEFAULT_LANGUAGE = "pt";

    private final AudioTranscriptionPort audioTranscriptionPort;

    public AudioTranscriptionService(AudioTranscriptionPort audioTranscriptionPort) {
        this.audioTranscriptionPort = audioTranscriptionPort;
    }

    public String transcribe(InputStream audioStream, String filename, String language) {
        if (audioStream == null) {
            throw new IllegalArgumentException("O áudio não pode ser nulo.");
        }
        String safeFilename = (filename == null || filename.isBlank()) ? "audio.webm" : filename;
        String safeLanguage = (language == null || language.isBlank()) ? DEFAULT_LANGUAGE : language;

        return audioTranscriptionPort.transcribe(audioStream, safeFilename, safeLanguage);
    }
}