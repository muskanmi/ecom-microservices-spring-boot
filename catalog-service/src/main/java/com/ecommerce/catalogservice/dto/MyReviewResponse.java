package com.ecommerce.catalogservice.dto;

import java.time.LocalDateTime;

/** A review as shown on the customer's "My Reviews" page, with its product. */
public record MyReviewResponse(
        Long id,
        Long productId,
        String productName,
        String productImage,
        int rating,
        String title,
        String comment,
        boolean verifiedPurchase,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
