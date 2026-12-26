package com.perego.metaflow.assistant.domain.port;

import java.io.InputStream;

public interface AudioTranscriptionPort {
    String transcribe(InputStream audioStream, String filename, String language);
}
