package com.ecommerce.supportai.history;

import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Gives the model its memory from the saved conversation. Messages are written by
 * {@link ChatHistoryService} after each reply, so saving here is intentionally a no-op.
 */
@Component
public class DatabaseChatMemoryRepository implements ChatMemoryRepository {

    static final String PREFIX = "user-";
    static final int WINDOW = 20;

    private final ChatHistoryService history;

    public DatabaseChatMemoryRepository(ChatHistoryService history) {
        this.history = history;
    }

    public static String conversationId(Long userId) {
        return PREFIX + userId;
    }

    @Override
    public List<String> findConversationIds() {
        return List.of();
    }

    @Override
    public List<Message> findByConversationId(String conversationId) {

        if (conversationId == null || !conversationId.startsWith(PREFIX)) {
            return List.of();
        }

        Long userId;

        try {
            userId = Long.valueOf(conversationId.substring(PREFIX.length()));
        } catch (NumberFormatException e) {
            return List.of();
        }

        return history.recent(userId, WINDOW).stream()
                .<Message>map(m -> m.role() == ChatRole.USER ? new UserMessage(m.text()) : new AssistantMessage(m.text()))
                .toList();
    }

    @Override
    public void saveAll(String conversationId, List<Message> messages) {
        // The conversation is stored by ChatHistoryService.
    }

    @Override
    public void deleteByConversationId(String conversationId) {
        if (conversationId != null && conversationId.startsWith(PREFIX)) {
            try {
                history.clear(Long.valueOf(conversationId.substring(PREFIX.length())));
            } catch (NumberFormatException ignored) {
                // not one of our conversation ids
            }
        }
    }
}
