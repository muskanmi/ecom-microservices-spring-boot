package com.ecommerce.supportai.ai;

import com.ecommerce.supportai.dto.ProductSummary;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Ranks catalogue products against keywords. Pure Java so it is easy to test. */
public final class ProductMatcher {

    private static final int MAX_RESULTS = 6;

    private ProductMatcher() {
    }

    public static List<ProductSummary> match(List<ProductSummary> products, List<String> keywords,
            String category, BigDecimal minPrice, BigDecimal maxPrice) {

        List<String> words = keywords == null ? List.of() : keywords.stream()
                .filter(k -> k != null && !k.isBlank())
                .map(k -> k.trim().toLowerCase(Locale.ROOT))
                .toList();

        return products.stream()
                .filter(p -> !Boolean.FALSE.equals(p.active()))
                .filter(p -> p.stock() != null && p.stock() > 0)
                .filter(p -> category == null || category.isBlank() || containsIgnoreCase(p.categoryName(), category))
                .filter(p -> minPrice == null || (p.price() != null && p.price().compareTo(minPrice) >= 0))
                .filter(p -> maxPrice == null || (p.price() != null && p.price().compareTo(maxPrice) <= 0))
                .map(p -> new Scored(p, score(p, words)))
                .filter(s -> words.isEmpty() || s.score > 0)
                .sorted(Comparator.comparingInt((Scored s) -> s.score).reversed()
                        .thenComparing(s -> s.product.price(), Comparator.nullsLast(Comparator.naturalOrder())))
                .limit(MAX_RESULTS)
                .map(s -> s.product)
                .toList();
    }

    /** Name hits count 3, category 2, description 1. */
    static int score(ProductSummary p, List<String> words) {
        int total = 0;
        for (String w : words) {
            if (containsIgnoreCase(p.name(), w)) {
                total += 3;
            }
            if (containsIgnoreCase(p.categoryName(), w)) {
                total += 2;
            }
            if (containsIgnoreCase(p.description(), w)) {
                total += 1;
            }
        }
        return total;
    }

    private static boolean containsIgnoreCase(String text, String needle) {
        return text != null && needle != null
                && text.toLowerCase(Locale.ROOT).contains(needle.toLowerCase(Locale.ROOT));
    }

    private record Scored(ProductSummary product, int score) {
    }
}
