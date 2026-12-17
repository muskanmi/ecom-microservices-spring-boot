package com.ecommerce.supportai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** What catalog-service returns for GET /api/products/{id}/reviews (only the fields we need). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ReviewData(double average, long count, List<Entry> reviews) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Entry(int rating, String title, String comment, boolean verifiedPurchase) {
    }
}
