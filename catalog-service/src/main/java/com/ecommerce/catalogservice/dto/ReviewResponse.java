package com.ecommerce.catalogservice.dto;

import java.time.LocalDateTime;

public record ReviewResponse(
        Long id,
        Long productId,
        String authorName,
        int rating,
        String title,
        String comment,
        boolean verifiedPurchase,
        boolean mine,
        LocalDateTime createdAt) {
}
