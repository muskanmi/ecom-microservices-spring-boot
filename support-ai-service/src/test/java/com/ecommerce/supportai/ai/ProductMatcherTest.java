package com.ecommerce.supportai.ai;

import com.ecommerce.supportai.dto.ProductSummary;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProductMatcherTest {

    private static ProductSummary p(long id, String name, String category, String price, int stock, boolean active) {
        return new ProductSummary(id, name, "A nice " + name, new BigDecimal(price), null, category, stock, active);
    }

    private final List<ProductSummary> catalog = List.of(
            p(1, "Red Leather Handbag", "Bags", "1800", 5, true),
            p(2, "Blue Handbag", "Bags", "900", 3, true),
            p(3, "Red Sneakers", "Shoes", "2500", 10, true),
            p(4, "Old Handbag", "Bags", "500", 0, true),
            p(5, "Hidden Handbag", "Bags", "700", 4, false));

    @Test
    void ranksNameMatchesAndSkipsOutOfStockAndInactive() {
        List<ProductSummary> result = ProductMatcher.match(catalog, List.of("red", "handbag"), null, null, null);

        assertThat(result).extracting(ProductSummary::id).containsExactly(1L, 2L, 3L);
    }

    @Test
    void appliesPriceRange() {
        List<ProductSummary> result = ProductMatcher.match(catalog, List.of("handbag"), null, null,
                new BigDecimal("1000"));

        assertThat(result).extracting(ProductSummary::id).containsExactly(2L);
    }

    @Test
    void appliesCategory() {
        List<ProductSummary> result = ProductMatcher.match(catalog, List.of("red"), "shoes", null, null);

        assertThat(result).extracting(ProductSummary::id).containsExactly(3L);
    }

    @Test
    void noKeywordsReturnsCheapestFirstWithinFilters() {
        List<ProductSummary> result = ProductMatcher.match(catalog, List.of(), null, null, null);

        assertThat(result).extracting(ProductSummary::id).containsExactly(2L, 1L, 3L);
    }
}
