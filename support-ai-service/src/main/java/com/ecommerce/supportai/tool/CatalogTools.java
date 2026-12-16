package com.ecommerce.supportai.tool;

import com.ecommerce.supportai.client.CatalogClient;
import com.ecommerce.supportai.dto.ProductSummary;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Product discovery tools: search the catalogue and compare options for the customer. */
@Component
public class CatalogTools {

    static final int MAX_RESULTS = 6;

    private final CatalogClient catalogClient;

    public CatalogTools(CatalogClient catalogClient) {
        this.catalogClient = catalogClient;
    }

    @Tool(description = "Search the product catalogue for products that are in stock. Use it when the customer "
            + "wants to find, compare or get recommendations for products, e.g. 'a handbag under 2000'. "
            + "Results are sorted by lowest price first.")
    public Object searchProducts(
            @ToolParam(description = "Words to look for in the product name, description or category, e.g. 'handbag'",
                    required = false) String keyword,
            @ToolParam(description = "Category name to restrict to", required = false) String category,
            @ToolParam(description = "Minimum price in rupees", required = false) BigDecimal minPrice,
            @ToolParam(description = "Maximum price in rupees", required = false) BigDecimal maxPrice) {
        try {
            List<ProductSummary> found = filter(catalogClient.products(category, minPrice, maxPrice), keyword);

            if (found.isEmpty()) {
                return "No matching products are in stock right now.";
            }

            return found;
        } catch (RuntimeException e) {
            return "The product catalogue is not available right now.";
        }
    }

    @Tool(description = "Get full details of one product by its numeric id, including price, discount and stock.")
    public Object getProductDetails(@ToolParam(description = "The product id") Long productId) {
        try {
            ProductSummary product = catalogClient.product(productId);
            return product == null ? "Product not found." : product;
        } catch (RuntimeException e) {
            return "Product not found.";
        }
    }

    /** Active, in-stock products matching the keyword, cheapest first, trimmed to a short list. */
    static List<ProductSummary> filter(List<ProductSummary> products, String keyword) {

        String needle = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);

        return products.stream()
                .filter(p -> !Boolean.FALSE.equals(p.active()))
                .filter(p -> p.stock() != null && p.stock() > 0)
                .filter(p -> needle.isEmpty() || contains(p.name(), needle) || contains(p.categoryName(), needle)
                        || contains(p.description(), needle))
                .sorted(Comparator.comparing(ProductSummary::price, Comparator.nullsLast(Comparator.naturalOrder())))
                .limit(MAX_RESULTS)
                .map(p -> new ProductSummary(p.id(), p.name(), shorten(p.description()), p.price(), p.mrp(),
                        p.categoryName(), p.stock(), p.active()))
                .toList();
    }

    private static boolean contains(String text, String needle) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(needle);
    }

    private static String shorten(String text) {
        return text == null || text.length() <= 140 ? text : text.substring(0, 140) + "...";
    }
}
