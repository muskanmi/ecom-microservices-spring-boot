package com.ecommerce.supportai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CouponInfo(
        String code,
        String type,
        BigDecimal value,
        BigDecimal minimumOrderAmount,
        BigDecimal maximumDiscountAmount,
        String expiresAt
) {
}
