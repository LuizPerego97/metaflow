package com.perego.metaflow.assistant.api;

import jakarta.validation.constraints.NotBlank;

public record AssistantChatRequest(
        @NotBlank(message = "The message cannot be empty.")
        String message
) {
}