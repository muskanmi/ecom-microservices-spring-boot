package com.ecommerce.selleradminservice.dto;

import java.time.LocalDateTime;

/** type is one of ORDER, RETURN, STOCK. createdAt is null for stock alerts. */
public record NotificationItem(
        String key,
        String type,
        String title,
        String message,
        String link,
        LocalDateTime createdAt,
        boolean read) {

    public NotificationItem withRead(boolean value) {
        return new NotificationItem(key, type, title, message, link, createdAt, value);
    }
}
