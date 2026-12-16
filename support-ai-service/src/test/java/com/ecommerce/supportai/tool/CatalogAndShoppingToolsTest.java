package com.ecommerce.supportai.tool;

import com.ecommerce.supportai.dto.CartDetails;
import com.ecommerce.supportai.dto.CartView;
import com.ecommerce.supportai.dto.ProductSummary;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogAndShoppingToolsTest {

    private static ProductSummary product(long id, String name, String price, int stock, boolean active) {
        return new ProductSummary(id, name, "A nice " + name, new BigDecimal(price), new BigDecimal("3000"),
                "Accessories", stock, active);
    }

    @Test
    void searchKeepsOnlyActiveInStockMatchesCheapestFirst() {
        List<ProductSummary> result = CatalogTools.filter(List.of(
                product(1, "Leather Handbag", "2499", 5, true),
                product(2, "Canvas Handbag", "999", 3, true),
                product(3, "Sold Out Handbag", "500", 0, true),
                product(4, "Hidden Handbag", "400", 9, false),
                product(5, "Sunglasses", "700", 9, true)), "handbag");

        assertEquals(List.of(2L, 1L), result.stream().map(ProductSummary::id).toList());
    }

    @Test
    void searchWithoutKeywordReturnsAtMostSixProducts() {
        List<ProductSummary> many = java.util.stream.IntStream.range(0, 12)
                .mapToObj(i -> product(i, "Item " + i, String.valueOf(100 + i), 1, true)).toList();

        assertEquals(CatalogTools.MAX_RESULTS, CatalogTools.filter(many, null).size());
    }

    @Test
    void cartTotalsAreCalculatedInJava() {
        CartDetails details = new CartDetails(List.of(
                new CartDetails.Item(1L, 2, product(1, "Handbag", "1299.50", 5, true)),
                new CartDetails.Item(2L, 1, product(2, "Sunglasses", "700", 5, true))));

        CartView view = ShoppingTools.toView(details);

        assertEquals(3, view.totalItems());
        assertEquals(0, new BigDecimal("3299.00").compareTo(view.subtotal()));
        assertTrue(view.lines().stream().anyMatch(l -> l.productName().equals("Handbag") && l.quantity() == 2));
    }

    @Test
    void emptyOrMissingCartGivesAnEmptyView() {
        assertTrue(ShoppingTools.toView(null).lines().isEmpty());
        assertTrue(ShoppingTools.toView(new CartDetails(null)).lines().isEmpty());
    }
}
