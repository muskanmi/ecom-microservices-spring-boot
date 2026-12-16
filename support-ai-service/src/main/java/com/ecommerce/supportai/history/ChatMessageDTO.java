package com.ecommerce.supportai.history;

import java.time.Instant;

public record ChatMessageDTO(ChatRole role, String text, Instant createdAt) {
}
