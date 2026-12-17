package com.ecommerce.selleradminservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ReturnResponse(
        Long id,
        Long orderId,
        String reason,
        String details,
        String status,
        String decisionNote,
        BigDecimal refundAmount,
        LocalDateTime createdAt,
        LocalDateTime decidedAt) {
}
