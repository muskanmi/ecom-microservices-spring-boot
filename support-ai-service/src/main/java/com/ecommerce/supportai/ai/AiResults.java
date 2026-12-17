package com.ecommerce.supportai.ai;

import com.ecommerce.supportai.dto.ProductSummary;

import java.math.BigDecimal;
import java.util.List;

/** Request/response shapes of the AI features. */
public final class AiResults {

    private AiResults() {
    }

    /** What the model must return when summarising reviews. */
    public record ReviewDigest(String summary, List<String> pros, List<String> cons) {
    }

    public record ReviewSummary(Long productId, long reviewCount, double average, String summary,
            List<String> pros, List<String> cons) {
    }

    /** What the model extracts from a shopper's sentence. */
    public record SearchIntent(List<String> keywords, String category, BigDecimal minPrice, BigDecimal maxPrice) {
    }

    public record SearchResult(SearchIntent understood, List<ProductSummary> products) {
    }

    /** What the model sees in a photo. */
    public record ImageDescription(String description, List<String> keywords) {
    }

    public record PhotoSearchResult(String description, List<String> keywords, List<ProductSummary> products) {
    }

    public record ListingRequest(String name, String category, String features, String tone) {
    }

    public record ListingDraft(String title, String description, List<String> highlights, List<String> tags) {
    }
}
