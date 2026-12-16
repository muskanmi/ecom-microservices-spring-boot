package com.ecommerce.supportai.tool;

import com.ecommerce.supportai.client.OrderClient;
import com.ecommerce.supportai.dto.CartDetails;
import com.ecommerce.supportai.dto.CartView;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** Cart and coupon tools. */
@Component
public class ShoppingTools {

    private final OrderClient orderClient;

    public ShoppingTools(OrderClient orderClient) {
        this.orderClient = orderClient;
    }

    @Tool(description = "Show what is in the signed-in customer's shopping cart, with quantities and the total.")
    public Object getMyCart(ToolContext toolContext) {
        try {
            Long userId = Long.valueOf(String.valueOf(toolContext.getContext().get(OrderTools.USER_ID)));
            CartView cart = toView(orderClient.cart(userId));

            return cart.lines().isEmpty() ? "The cart is empty." : cart;
        } catch (RuntimeException e) {
            return "The cart is not available right now.";
        }
    }

    @Tool(description = "List the discount coupons currently available to customers, with their minimum order "
            + "amount and maximum discount. Use it when the customer asks about offers, coupons or discounts.")
    public Object getAvailableCoupons() {
        try {
            var coupons = orderClient.availableCoupons();
            return coupons.isEmpty() ? "There are no coupons available right now." : coupons;
        } catch (RuntimeException e) {
            return "Coupons are not available right now.";
        }
    }

    static CartView toView(CartDetails details) {

        List<CartView.Line> lines = details == null || details.items() == null ? List.<CartView.Line>of()
                : details.items().stream()
                .filter(item -> item.product() != null && item.quantity() != null)
                .map(item -> {
                    BigDecimal price = item.product().price() == null ? BigDecimal.ZERO : item.product().price();
                    return new CartView.Line(item.product().name(), item.quantity(), price,
                            price.multiply(BigDecimal.valueOf(item.quantity())));
                })
                .toList();

        int totalItems = lines.stream().mapToInt(CartView.Line::quantity).sum();
        BigDecimal subtotal = lines.stream().map(CartView.Line::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CartView(lines, totalItems, subtotal);
    }
}
