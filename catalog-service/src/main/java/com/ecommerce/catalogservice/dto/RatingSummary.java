package com.ecommerce.catalogservice.dto;

public record RatingSummary(Long productId, double average, long count) {
}
