package com.perego.metaflow.assistant.infrastructure.openai;

import com.perego.metaflow.assistant.domain.port.AudioTranscriptionPort;
import org.springframework.ai.audio.transcription.AudioTranscriptionPrompt;
import org.springframework.ai.audio.transcription.AudioTranscriptionResponse;
import org.springframework.ai.openai.OpenAiAudioTranscriptionModel;
import org.springframework.ai.openai.OpenAiAudioTranscriptionOptions;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Component
public class OpenAiTranscriptionAdapter implements AudioTranscriptionPort {

    private final OpenAiAudioTranscriptionModel transcriptionModel;

    public OpenAiTranscriptionAdapter(OpenAiAudioTranscriptionModel transcriptionModel) {
        this.transcriptionModel = transcriptionModel;
    }

    @Override
    public String transcribe(InputStream audioStream, String filename, String language) {
        Resource audioResource = new NamedInputStreamResource(audioStream, filename);

        OpenAiAudioTranscriptionOptions options = OpenAiAudioTranscriptionOptions.builder()
                .language(language)
                .build();

        AudioTranscriptionPrompt prompt = new AudioTranscriptionPrompt(audioResource, options);
        AudioTranscriptionResponse response = transcriptionModel.call(prompt);

        if (response == null || response.getResult() == null) {
            return "";
        }
        return response.getResult().getOutput();
    }

    private static final class NamedInputStreamResource extends InputStreamResource {
        private final String filename;

        private NamedInputStreamResource(InputStream inputStream, String filename) {
            super(inputStream);
            this.filename = filename;
        }

        @Override
        public String getFilename() {
            return filename;
        }
    }
}