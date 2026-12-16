package com.ecommerce.supportai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** The cart as order-service returns it. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CartDetails(List<Item> items) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(Long productId, Integer quantity, ProductSummary product) {
    }
}
