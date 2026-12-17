package com.ecommerce.orderservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.ecommerce.orderservice.entity.ReturnRequest;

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

    public static ReturnResponse from(ReturnRequest r) {
        return new ReturnResponse(r.getId(), r.getOrderId(), r.getReason(), r.getDetails(),
                r.getStatus().name(), r.getDecisionNote(), r.getRefundAmount(),
                r.getCreatedAt(), r.getDecidedAt());
    }
}
