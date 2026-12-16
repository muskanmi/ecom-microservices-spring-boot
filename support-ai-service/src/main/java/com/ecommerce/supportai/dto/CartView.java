package com.ecommerce.supportai.dto;

import java.math.BigDecimal;
import java.util.List;

/** What the assistant sees of a cart. The totals are calculated in Java, never by the model. */
public record CartView(List<Line> lines, int totalItems, BigDecimal subtotal) {

    public record Line(String productName, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
    }
}
