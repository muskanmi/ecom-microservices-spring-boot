package com.ecommerce.orderservice.dto;

import java.time.LocalDateTime;

/** type is one of ORDER, PAYMENT, SHIPPING, RETURN. */
public record CustomerNotification(
        String key,
        String type,
        String title,
        String message,
        String link,
        LocalDateTime createdAt) {
}
