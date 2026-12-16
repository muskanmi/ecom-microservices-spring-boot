package com.ecommerce.supportai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderItemSummary(String productName, Integer quantity) {
}
