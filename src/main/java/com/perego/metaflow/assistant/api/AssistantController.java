package com.perego.metaflow.assistant.api;

import com.perego.metaflow.assistant.application.AssistantChatService;
import com.perego.metaflow.assistant.application.AudioTranscriptionService;
import com.perego.metaflow.assistant.application.SpeechSynthesisService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/assistant")
public class AssistantController {

    private final AssistantChatService chatService;
    private final AudioTranscriptionService transcriptionService;
    private final SpeechSynthesisService speechService;

    public AssistantController(
            AssistantChatService chatService,
            AudioTranscriptionService transcriptionService,
            SpeechSynthesisService speechService
    ) {
        this.chatService = chatService;
        this.transcriptionService = transcriptionService;
        this.speechService = speechService;
    }

    @PostMapping("/chat")
    public ResponseEntity<AssistantChatResponse> chat(@Valid @RequestBody AssistantChatRequest request) {
        String reply = chatService.ask(request.message());
        return ResponseEntity.ok(new AssistantChatResponse(reply));
    }

    @PostMapping(value = "/transcribe", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AssistantChatResponse> transcribe(
            @RequestPart("audio") MultipartFile audio,
            @RequestParam(value = "language", required = false) String language
    ) throws IOException {
        String text = transcriptionService.transcribe(
                audio.getInputStream(),
                audio.getOriginalFilename(),
                language
        );
        return ResponseEntity.ok(new AssistantChatResponse(text));
    }

    @PostMapping(value = "/speech", produces = "audio/mpeg")
    public ResponseEntity<byte[]> speech(@Valid @RequestBody AssistantChatRequest request) {
        byte[] audio = speechService.synthesize(request.message());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"reply.mp3\"")
                .contentType(MediaType.valueOf("audio/mpeg"))
                .body(audio);
    }
}