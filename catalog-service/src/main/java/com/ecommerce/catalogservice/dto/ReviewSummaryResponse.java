package com.ecommerce.catalogservice.dto;

import java.util.List;
import java.util.Map;

public record ReviewSummaryResponse(
        Long productId,
        double average,
        long count,
        Map<Integer, Long> distribution,
        List<ReviewResponse> reviews) {
}
