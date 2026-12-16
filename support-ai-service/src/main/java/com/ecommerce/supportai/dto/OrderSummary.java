package com.ecommerce.supportai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.util.List;

/** The parts of an order the assistant is allowed to see and explain to the customer. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderSummary(
        Long id,
        String orderNumber,
        String status,
        String paymentStatus,
        BigDecimal totalAmount,
        String createdAt,
        String carrier,
        String trackingNumber,
        String expectedDeliveryDate,
        List<OrderItemSummary> items
) {
}
