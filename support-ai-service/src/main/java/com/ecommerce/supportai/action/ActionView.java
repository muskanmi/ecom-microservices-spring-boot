package com.ecommerce.supportai.action;

/** The card the chat window shows: what will happen if the customer confirms. */
public record ActionView(String id, ActionType type, String title, String description, String confirmLabel) {
}
