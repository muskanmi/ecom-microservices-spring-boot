package com.ecommerce.supportai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductSummary(
        Long id,
        String name,
        String description,
        BigDecimal price,
        BigDecimal mrp,
        String categoryName,
        Integer stock,
        Boolean active
) {
}
