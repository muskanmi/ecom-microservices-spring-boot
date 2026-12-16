package com.ecommerce.supportai.history;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Stores each customer's conversation so it survives page reloads and restarts. */
@Service
public class ChatHistoryService {

    private final ChatLogRepository repository;
    private final Clock clock;

    public ChatHistoryService(ChatLogRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public void append(Long userId, ChatRole role, String text) {
        if (text != null && !text.isBlank()) {
            repository.save(new ChatLogEntry(userId, role, text, clock.instant()));
        }
    }

    /** The latest messages, oldest first. */
    @Transactional(readOnly = true)
    public List<ChatMessageDTO> recent(Long userId, int limit) {

        List<ChatMessageDTO> messages = new ArrayList<>(
                repository.findByUserIdOrderByIdDesc(userId, PageRequest.of(0, Math.max(1, limit))).stream()
                        .map(entry -> new ChatMessageDTO(entry.getRole(), entry.getText(), entry.getCreatedAt()))
                        .toList());

        Collections.reverse(messages);
        return messages;
    }

    @Transactional
    public void clear(Long userId) {
        repository.deleteByUserId(userId);
    }
}
