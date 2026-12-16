package com.ecommerce.supportai.controller;

import com.ecommerce.supportai.action.ActionService;
import com.ecommerce.supportai.dto.ChatResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The customer's answer to an action card: confirm or decline. */
@RestController
@RequestMapping("/api/support/actions")
public class SupportActionController {

    private final ActionService actionService;

    public SupportActionController(ActionService actionService) {
        this.actionService = actionService;
    }

    @PostMapping("/{id}/confirm")
    public ResponseEntity<ChatResponse> confirm(@RequestHeader("X-User-Id") Long userId, @PathVariable String id) {
        return ResponseEntity.ok(ChatResponse.of(actionService.confirm(userId, id)));
    }

    @PostMapping("/{id}/decline")
    public ResponseEntity<ChatResponse> decline(@RequestHeader("X-User-Id") Long userId, @PathVariable String id) {
        return ResponseEntity.ok(ChatResponse.of(actionService.decline(userId, id)));
    }
}
