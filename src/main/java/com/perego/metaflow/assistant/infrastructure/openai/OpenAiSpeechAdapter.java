package com.perego.metaflow.assistant.infrastructure.openai;

import com.perego.metaflow.assistant.domain.port.SpeechSynthesisPort;
import org.springframework.ai.openai.OpenAiAudioSpeechModel;
import org.springframework.stereotype.Component;

@Component
public class OpenAiSpeechAdapter implements SpeechSynthesisPort {

    private final OpenAiAudioSpeechModel speechModel;

    public OpenAiSpeechAdapter(OpenAiAudioSpeechModel speechModel) {
        this.speechModel = speechModel;
    }

    @Override
    public byte[] synthesize(String text) {
        byte[] audio = speechModel.call(text);
        return audio != null ? audio : new byte[0];
    }
}