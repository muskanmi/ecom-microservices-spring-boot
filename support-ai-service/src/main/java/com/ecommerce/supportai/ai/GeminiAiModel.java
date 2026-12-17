package com.ecommerce.supportai.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeType;
import org.springframework.util.MimeTypeUtils;

/** AiModel backed by Gemini through Spring AI's ChatClient (no memory, no tools). */
@Component
public class GeminiAiModel implements AiModel {

    private final ChatClient chatClient;

    public GeminiAiModel(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    @Override
    public String text(String system, String user) {
        return chatClient.prompt().system(system).user(user).call().content();
    }

    @Override
    public <T> T structured(String system, String user, Class<T> type) {
        return chatClient.prompt().system(system).user(user).call().entity(type);
    }

    @Override
    public <T> T structuredFromImage(String system, String user, byte[] image, String mimeType, Class<T> type) {
        MimeType mime = MimeTypeUtils.parseMimeType(mimeType);
        return chatClient.prompt()
                .system(system)
                .user(u -> u.text(user).media(mime, new ByteArrayResource(image)))
                .call()
                .entity(type);
    }
}
