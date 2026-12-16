package com.ecommerce.supportai.controller;

import com.ecommerce.supportai.dto.ChatResponse;
import com.ecommerce.supportai.exception.AiUnavailableException;
import com.ecommerce.supportai.exception.GlobalExceptionHandler;
import com.ecommerce.supportai.service.SupportChatService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SupportChatController.class)
@Import(GlobalExceptionHandler.class)
class SupportChatControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    SupportChatService chatService;

    @Test
    void returnsTheAssistantReply() throws Exception {
        when(chatService.reply(7L, "Where is my order?")).thenReturn(ChatResponse.of("Please share your order ID."));

        mvc.perform(post("/api/support/chat")
                        .header("X-User-Id", "7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Where is my order?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response").value("Please share your order ID."));
    }

    @Test
    void rejectsBlankMessages() throws Exception {
        mvc.perform(post("/api/support/chat")
                        .header("X-User-Id", "7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Message is required"));
    }

    @Test
    void reportsServiceUnavailableWhenTheModelFails() throws Exception {
        when(chatService.reply(anyLong(), anyString())).thenThrow(new AiUnavailableException("down", new RuntimeException()));

        mvc.perform(post("/api/support/chat")
                        .header("X-User-Id", "7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"hi\"}"))
                .andExpect(status().isServiceUnavailable());
    }
}
