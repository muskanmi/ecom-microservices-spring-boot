package com.ecommerce.supportai.service;

import com.ecommerce.supportai.exception.AiUnavailableException;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/**
 * Step 1 of the support assistant: send the customer's message to the LLM through Spring AI's
 * ChatClient and return its reply. Later steps add history, documents (RAG) and tools.
 */
@Service
public class SupportChatService {

    static final String SYSTEM_PROMPT = """
            You are the customer support assistant for SmartCart, an online marketplace.
            Help customers with orders, returns, refunds, payments and products.
            Be polite, brief and practical. If you need an order ID to help, ask for it.
            Never invent order details, prices or policies you were not given;
            say you are not sure and offer to connect the customer to a human agent.
            """;

    private final ChatClient chatClient;

    public SupportChatService(ChatClient.Builder builder) {
        this.chatClient = builder.defaultSystem(SYSTEM_PROMPT).build();
    }

    public String reply(String message) {
        try {
            return chatClient.prompt().user(message).call().content();
        } catch (RuntimeException e) {
            throw new AiUnavailableException("The assistant could not answer right now", e);
        }
    }
}
