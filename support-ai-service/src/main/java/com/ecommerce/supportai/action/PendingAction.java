package com.ecommerce.supportai.action;

import java.time.Instant;

/** Something the assistant wants to do for the customer, waiting for the customer's approval. */
public record PendingAction(
        String id,
        Long userId,
        ActionType type,
        Long orderId,
        String orderNumber,
        String description,
        Instant expiresAt,
        String reason
) {
}
