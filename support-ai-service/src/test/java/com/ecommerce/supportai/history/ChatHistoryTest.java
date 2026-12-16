package com.ecommerce.supportai.history;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.time.Clock;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@Import({ChatHistoryService.class, DatabaseChatMemoryRepository.class, ChatHistoryTest.TestClock.class})
@TestPropertySource(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class ChatHistoryTest {

    @org.springframework.boot.test.context.TestConfiguration
    static class TestClock {
        @Bean
        Clock clock() {
            return Clock.systemUTC();
        }
    }

    @Autowired
    ChatHistoryService history;

    @Autowired
    DatabaseChatMemoryRepository memory;

    @Test
    void returnsTheLatestMessagesOldestFirst() {
        for (int i = 1; i <= 5; i++) {
            history.append(1L, i % 2 == 1 ? ChatRole.USER : ChatRole.ASSISTANT, "message " + i);
        }

        List<ChatMessageDTO> recent = history.recent(1L, 3);

        assertEquals(List.of("message 3", "message 4", "message 5"), recent.stream().map(ChatMessageDTO::text).toList());
    }

    @Test
    void conversationsAreSeparatePerCustomerAndCanBeCleared() {
        history.append(10L, ChatRole.USER, "mine");
        history.append(11L, ChatRole.USER, "theirs");

        assertEquals(1, history.recent(10L, 50).size());

        history.clear(10L);

        assertTrue(history.recent(10L, 50).isEmpty());
        assertEquals(1, history.recent(11L, 50).size());
    }

    @Test
    void ignoresBlankMessages() {
        history.append(20L, ChatRole.ASSISTANT, "  ");

        assertTrue(history.recent(20L, 50).isEmpty());
    }

    @Test
    void modelMemoryIsRebuiltFromTheSavedConversation() {
        history.append(30L, ChatRole.USER, "Where is my order?");
        history.append(30L, ChatRole.ASSISTANT, "Please share the order number.");

        List<Message> messages = memory.findByConversationId(DatabaseChatMemoryRepository.conversationId(30L));

        assertEquals(2, messages.size());
        assertInstanceOf(UserMessage.class, messages.get(0));
        assertInstanceOf(AssistantMessage.class, messages.get(1));
        assertEquals("Where is my order?", messages.get(0).getText());
        assertTrue(memory.findByConversationId("something-else").isEmpty());
    }
}
