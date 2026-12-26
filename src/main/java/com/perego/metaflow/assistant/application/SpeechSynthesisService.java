package com.perego.metaflow.assistant.application;

import com.perego.metaflow.assistant.domain.port.SpeechSynthesisPort;
import org.springframework.stereotype.Service;

@Service
public class SpeechSynthesisService {

    private final SpeechSynthesisPort speechSynthesisPort;

    public SpeechSynthesisService(SpeechSynthesisPort speechSynthesisPort) {
        this.speechSynthesisPort = speechSynthesisPort;
    }

    public byte[] synthesize(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("O texto para síntese de voz não pode estar vazio.");
        }
        return speechSynthesisPort.synthesize(text.trim());
    }
}