package com.ecommerce.supportai.tool;

import com.ecommerce.supportai.client.OrderClient;
import com.ecommerce.supportai.dto.OrderSummary;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Tools the model may call. The model decides WHEN to call them; this Java code runs them.
 * The customer id comes from the request context, never from the model, so a customer
 * can only ever see their own orders.
 */
@Component
public class OrderTools {

    public static final String USER_ID = "userId";
    private static final int MAX_ORDERS = 10;

    private final OrderClient orderClient;

    public OrderTools(OrderClient orderClient) {
        this.orderClient = orderClient;
    }

    @Tool(description = "List the signed-in customer's most recent orders with status, payment status and total. "
            + "Use this when the customer asks about their orders without giving an order number.")
    public Object getMyOrders(ToolContext toolContext) {
        try {
            List<OrderSummary> orders = orderClient.listOrders(userId(toolContext));
            return orders.stream().limit(MAX_ORDERS).toList();
        } catch (RuntimeException e) {
            return "Order information is not available right now.";
        }
    }

    @Tool(description = "Get status, payment status, tracking details and items of one order of the signed-in "
            + "customer, by its order number such as ORD-1234ABCD.")
    public Object getOrderStatus(
            @ToolParam(description = "The order number, for example ORD-48E1865CDCB4") String orderNumber,
            ToolContext toolContext) {
        try {
            String wanted = orderNumber == null ? "" : orderNumber.trim();

            return orderClient.listOrders(userId(toolContext)).stream()
                    .filter(order -> order.orderNumber() != null && order.orderNumber().equalsIgnoreCase(wanted))
                    .findFirst()
                    .<Object>map(order -> order)
                    .orElse("No order with number " + wanted + " was found for this customer.");
        } catch (RuntimeException e) {
            return "Order information is not available right now.";
        }
    }

    private static Long userId(ToolContext toolContext) {
        return Long.valueOf(String.valueOf(toolContext.getContext().get(USER_ID)));
    }
}
