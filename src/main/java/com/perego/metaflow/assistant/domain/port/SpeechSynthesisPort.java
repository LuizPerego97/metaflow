package com.perego.metaflow.assistant.domain.port;

public interface SpeechSynthesisPort {
    byte[] synthesize(String text);
}
