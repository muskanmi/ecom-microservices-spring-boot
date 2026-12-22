package com.ecommerce.selleradminservice.dto;

import java.util.List;

public record NotificationsResponse(
        List<NotificationItem> items,
        long unreadCount,
        long total) {
}
