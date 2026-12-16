package com.ecommerce.supportai.dto;

import com.ecommerce.supportai.action.ActionView;

import java.util.List;

/** The assistant's reply, plus any action cards the customer must confirm. */
public record ChatResponse(String response, List<ActionView> actions) {

    public static ChatResponse of(String response) {
        return new ChatResponse(response, List.of());
    }
}
