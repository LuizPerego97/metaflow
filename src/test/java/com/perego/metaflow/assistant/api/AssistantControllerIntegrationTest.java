package com.perego.metaflow.assistant.api;

import com.perego.metaflow.assistant.domain.port.AssistantChatPort;
import com.perego.metaflow.assistant.domain.port.AudioTranscriptionPort;
import com.perego.metaflow.assistant.domain.port.SpeechSynthesisPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.io.InputStream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AssistantControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AssistantChatPort assistantChatPort;

    @MockitoBean
    private AudioTranscriptionPort audioTranscriptionPort;

    @MockitoBean
    private SpeechSynthesisPort speechSynthesisPort;

    private RequestPostProcessor workoutUser() {
        return user("athlete").roles("WORKOUT");
    }

    private RequestPostProcessor adminUser() {
        return user("admin").roles("ADMIN");
    }

    private RequestPostProcessor basicUser() {
        return user("basic").roles("USER");
    }

    @Test
    void chatShouldReturnReplyForAuthorizedRoles() throws Exception {
        when(assistantChatPort.chat("Como foi meu treino?")).thenReturn("Seu volume total foi 4100 kg.");

        mockMvc.perform(post("/api/v1/assistant/chat")
                        .with(workoutUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": "  Como foi meu treino?  "
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("Seu volume total foi 4100 kg."));

        verify(assistantChatPort).chat("Como foi meu treino?");
    }

    @Test
    void chatShouldRejectBlankMessageWithValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/assistant/chat")
                        .with(adminUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": "   "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.message").exists());

        verifyNoInteractions(assistantChatPort);
    }

    @Test
    void transcribeShouldAcceptMultipartAudioWithOptionalLanguage() throws Exception {
        MockMultipartFile audioFile = new MockMultipartFile(
                "audio",
                "comando.webm",
                "audio/webm",
                new byte[]{1, 2, 3, 4}
        );
        when(audioTranscriptionPort.transcribe(any(InputStream.class), eq("comando.webm"), eq("pt")))
                .thenReturn("Registrar supino reto 4x10 com 80 kg");

        mockMvc.perform(multipart("/api/v1/assistant/transcribe")
                        .file(audioFile)
                        .with(workoutUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("Registrar supino reto 4x10 com 80 kg"));

        verify(audioTranscriptionPort).transcribe(any(InputStream.class), eq("comando.webm"), eq("pt"));

        when(audioTranscriptionPort.transcribe(any(InputStream.class), eq("command.mp3"), eq("en")))
                .thenReturn("Log squat 3x5 at 100 kg");

        MockMultipartFile englishAudio = new MockMultipartFile(
                "audio",
                "command.mp3",
                "audio/mpeg",
                new byte[]{5, 6, 7}
        );

        mockMvc.perform(multipart("/api/v1/assistant/transcribe")
                        .file(englishAudio)
                        .param("language", "en")
                        .with(adminUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("Log squat 3x5 at 100 kg"));

        verify(audioTranscriptionPort).transcribe(any(InputStream.class), eq("command.mp3"), eq("en"));
    }

    @Test
    void speechShouldReturnMpegAudioBytes() throws Exception {
        byte[] fakeMp3 = new byte[]{0x49, 0x44, 0x33, 0x01};
        when(speechSynthesisPort.synthesize("Treino finalizado")).thenReturn(fakeMp3);

        mockMvc.perform(post("/api/v1/assistant/speech")
                        .with(workoutUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": "Treino finalizado"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentType("audio/mpeg"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"reply.mp3\""))
                .andExpect(content().bytes(fakeMp3));

        verify(speechSynthesisPort).synthesize("Treino finalizado");
    }

    @Test
    void speechShouldRejectBlankMessageWithValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/assistant/speech")
                        .with(workoutUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.message").exists());

        verifyNoInteractions(speechSynthesisPort);
    }

    @Test
    void voiceShouldReturnTranscriptAndReplyAsJsonByDefault() throws Exception {
        MockMultipartFile audioFile = new MockMultipartFile(
                "audio",
                "comando.webm",
                "audio/webm",
                new byte[]{1, 2, 3, 4}
        );
        when(audioTranscriptionPort.transcribe(any(InputStream.class), eq("comando.webm"), eq("pt")))
                .thenReturn("Liste meus treinos");
        when(assistantChatPort.chat("Liste meus treinos"))
                .thenReturn("Você possui 1 sessão de hipertrofia.");

        mockMvc.perform(multipart("/api/v1/assistant/voice")
                        .file(audioFile)
                        .with(workoutUser()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.transcript").value("Liste meus treinos"))
                .andExpect(jsonPath("$.reply").value("Você possui 1 sessão de hipertrofia."));

        verify(audioTranscriptionPort).transcribe(any(InputStream.class), eq("comando.webm"), eq("pt"));
        verify(assistantChatPort).chat("Liste meus treinos");
        verifyNoInteractions(speechSynthesisPort);
    }

    @Test
    void voiceWithAudioResponseTrueShouldReturnMpegAudio() throws Exception {
        MockMultipartFile audioFile = new MockMultipartFile(
                "audio",
                "criar.mp3",
                "audio/mpeg",
                new byte[]{7, 8, 9}
        );
        byte[] fakeMp3 = new byte[]{0x49, 0x44, 0x33, 0x02};
        when(audioTranscriptionPort.transcribe(any(InputStream.class), eq("criar.mp3"), eq("en")))
                .thenReturn("Create a strength workout for 2026-12-26");
        when(assistantChatPort.chat("Create a strength workout for 2026-12-26"))
                .thenReturn("Created Strength session.");
        when(speechSynthesisPort.synthesize("Created Strength session."))
                .thenReturn(fakeMp3);

        mockMvc.perform(multipart("/api/v1/assistant/voice")
                        .file(audioFile)
                        .param("language", "en")
                        .param("audioResponse", "true")
                        .with(adminUser()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("audio/mpeg"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"reply.mp3\""))
                .andExpect(content().bytes(fakeMp3));

        verify(audioTranscriptionPort).transcribe(any(InputStream.class), eq("criar.mp3"), eq("en"));
        verify(assistantChatPort).chat("Create a strength workout for 2026-12-26");
        verify(speechSynthesisPort).synthesize("Created Strength session.");
    }

    @Test
    void voiceShouldRejectMissingOrEmptyAudioWithoutCallingAiPorts() throws Exception {
        mockMvc.perform(multipart("/api/v1/assistant/voice")
                        .with(workoutUser()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid request"));

        MockMultipartFile emptyAudio = new MockMultipartFile(
                "audio",
                "empty.webm",
                "audio/webm",
                new byte[0]
        );
        mockMvc.perform(multipart("/api/v1/assistant/voice")
                        .file(emptyAudio)
                        .with(workoutUser()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid request"));

        verifyNoInteractions(audioTranscriptionPort, assistantChatPort, speechSynthesisPort);
    }

    @Test
    void voiceShouldRejectEmptyTranscriptWithoutCallingChatOrSpeech() throws Exception {
        MockMultipartFile audioFile = new MockMultipartFile(
                "audio",
                "silencio.webm",
                "audio/webm",
                new byte[]{1, 2, 3}
        );
        when(audioTranscriptionPort.transcribe(any(InputStream.class), eq("silencio.webm"), eq("pt")))
                .thenReturn("   ");

        mockMvc.perform(multipart("/api/v1/assistant/voice")
                        .file(audioFile)
                        .with(workoutUser()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid request"));

        verify(audioTranscriptionPort).transcribe(any(InputStream.class), eq("silencio.webm"), eq("pt"));
        verifyNoInteractions(assistantChatPort, speechSynthesisPort);
    }

    @Test
    void assistantEndpointsShouldEnforceWorkoutAndAdminRoles() throws Exception {
        mockMvc.perform(post("/api/v1/assistant/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": "Olá"
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/assistant/chat")
                        .with(basicUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": "Olá"
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/assistant/speech")
                        .with(basicUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": "Olá"
                                }
                                """))
                .andExpect(status().isForbidden());

        MockMultipartFile audioFile = new MockMultipartFile(
                "audio",
                "comando.webm",
                "audio/webm",
                new byte[]{1, 2, 3}
        );

        mockMvc.perform(multipart("/api/v1/assistant/transcribe")
                        .file(audioFile)
                        .with(basicUser()))
                .andExpect(status().isForbidden());

        mockMvc.perform(multipart("/api/v1/assistant/voice")
                        .file(audioFile)
                        .with(basicUser()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(assistantChatPort, audioTranscriptionPort, speechSynthesisPort);
    }
}
