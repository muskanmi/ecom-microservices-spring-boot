package com.ecommerce.supportai.controller;

import com.ecommerce.supportai.dto.ChatRequest;
import com.ecommerce.supportai.dto.ChatResponse;
import com.ecommerce.supportai.service.SupportChatService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/support")
public class SupportChatController {

    private final SupportChatService chatService;

    public SupportChatController(SupportChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody @Valid ChatRequest request) {
        return ResponseEntity.ok(new ChatResponse(chatService.reply(userId, request.message())));
    }
}
