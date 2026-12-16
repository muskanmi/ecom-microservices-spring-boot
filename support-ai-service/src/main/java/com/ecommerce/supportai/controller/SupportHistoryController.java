package com.ecommerce.supportai.controller;

import com.ecommerce.supportai.history.ChatHistoryService;
import com.ecommerce.supportai.history.ChatMessageDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/support/history")
public class SupportHistoryController {

    private static final int MAX = 100;

    private final ChatHistoryService history;

    public SupportHistoryController(ChatHistoryService history) {
        this.history = history;
    }

    @GetMapping
    public ResponseEntity<List<ChatMessageDTO>> history(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam(defaultValue = "50") int limit) {
        return ResponseEntity.ok(history.recent(userId, Math.min(limit, MAX)));
    }

    /** Lets the customer wipe their conversation. */
    @DeleteMapping
    public ResponseEntity<Void> clear(@RequestHeader("X-User-Id") Long userId) {
        history.clear(userId);
        return ResponseEntity.noContent().build();
    }
}
