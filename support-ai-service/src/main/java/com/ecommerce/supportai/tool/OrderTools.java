package com.ecommerce.supportai.tool;

import com.ecommerce.supportai.action.ActionCollector;
import com.ecommerce.supportai.action.ActionType;
import com.ecommerce.supportai.action.ActionView;
import com.ecommerce.supportai.action.PendingAction;
import com.ecommerce.supportai.action.PendingActionStore;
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
    private final PendingActionStore actionStore;

    public OrderTools(OrderClient orderClient, PendingActionStore actionStore) {
        this.orderClient = orderClient;
        this.actionStore = actionStore;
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

    @Tool(description = "Ask the customer to confirm cancelling one of their orders. This does NOT cancel anything: "
            + "it shows the customer a Confirm button and the order is cancelled only if they press it. "
            + "Call it only after the customer clearly says they want to cancel a specific order.")
    public String requestOrderCancellation(
            @ToolParam(description = "The order number, for example ORD-48E1865CDCB4") String orderNumber,
            ToolContext toolContext) {
        try {
            String wanted = orderNumber == null ? "" : orderNumber.trim();
            Long userId = userId(toolContext);

            OrderSummary order = orderClient.listOrders(userId).stream()
                    .filter(o -> o.orderNumber() != null && o.orderNumber().equalsIgnoreCase(wanted))
                    .findFirst()
                    .orElse(null);

            if (order == null) {
                return "No order with number " + wanted + " was found for this customer.";
            }

            if (!isCancellable(order)) {
                return "Order " + order.orderNumber() + " cannot be cancelled because its status is "
                        + order.status() + " and its payment status is " + order.paymentStatus()
                        + ". Only orders waiting for payment, or confirmed and paid, can be cancelled. "
                        + "Offer to connect the customer to a human agent if they still need help.";
            }

            String description = "PAID".equals(order.paymentStatus())
                    ? "Your payment will be refunded to your original payment method."
                    : "No payment has been taken for this order.";

            PendingAction action = actionStore.create(
                    userId, ActionType.CANCEL_ORDER, order.id(), order.orderNumber(), description);

            ActionCollector collector = (ActionCollector) toolContext.getContext().get(ActionCollector.KEY);

            if (collector != null) {
                collector.add(order.orderNumber(), new ActionView(action.id(), ActionType.CANCEL_ORDER,
                        "Cancel order " + order.orderNumber() + "?", description, "Yes, cancel order"));
            }

            return "A confirmation card is now shown to the customer. The order is NOT cancelled yet. "
                    + "Tell the customer to press the confirm button to cancel order " + order.orderNumber() + ".";
        } catch (RuntimeException e) {
            return "Order information is not available right now.";
        }
    }

    /** Only orders waiting for payment, or confirmed and paid, can be cancelled by the customer. */
    @Tool(description = "Ask the customer to confirm a return and refund request for a DELIVERED order. This does NOT "
            + "send anything: it shows a Confirm button and the request goes to the seller only if the customer "
            + "presses it. Call it only after the customer clearly wants to return a specific delivered order "
            + "and has told you the reason (damaged, wrong item, not as described, size issue, changed mind).")
    public String requestOrderReturn(
            @ToolParam(description = "The order number, for example ORD-48E1865CDCB4") String orderNumber,
            @ToolParam(description = "Short reason in the customer's words, for example 'Damaged or defective'") String reason,
            ToolContext toolContext) {
        try {
            String wanted = orderNumber == null ? "" : orderNumber.trim();
            String why = reason == null || reason.isBlank() ? "Other" : reason.trim();
            Long userId = userId(toolContext);

            OrderSummary order = orderClient.listOrders(userId).stream()
                    .filter(o -> o.orderNumber() != null && o.orderNumber().equalsIgnoreCase(wanted))
                    .findFirst()
                    .orElse(null);

            if (order == null) {
                return "No order with number " + wanted + " was found for this customer.";
            }

            if (!isReturnable(order)) {
                return "Order " + order.orderNumber() + " cannot be returned because its status is "
                        + order.status() + " and its payment status is " + order.paymentStatus()
                        + ". Only delivered and paid orders can be returned, within 7 days of delivery. "
                        + "Offer to connect the customer to a human agent if they still need help.";
            }

            String description = "Reason: " + why + ". The seller reviews your request and, if approved, "
                    + "your payment is refunded to your original payment method.";

            PendingAction action = actionStore.create(
                    userId, ActionType.RETURN_ORDER, order.id(), order.orderNumber(), description, why);

            ActionCollector collector = (ActionCollector) toolContext.getContext().get(ActionCollector.KEY);

            if (collector != null) {
                collector.add(order.orderNumber(), new ActionView(action.id(), ActionType.RETURN_ORDER,
                        "Return order " + order.orderNumber() + "?", description, "Yes, request return"));
            }

            return "A confirmation card is now shown to the customer. The return request is NOT sent yet. "
                    + "Tell the customer to press the confirm button to return order " + order.orderNumber() + ".";
        } catch (RuntimeException e) {
            return "Order information is not available right now.";
        }
    }

    public static boolean isReturnable(OrderSummary order) {
        return "DELIVERED".equals(order.status()) && "PAID".equals(order.paymentStatus());
    }

    public static boolean isCancellable(OrderSummary order) {
        return ("PENDING_PAYMENT".equals(order.status()) && "PENDING".equals(order.paymentStatus()))
                || ("CONFIRMED".equals(order.status()) && "PAID".equals(order.paymentStatus()));
    }

    private static Long userId(ToolContext toolContext) {
        return Long.valueOf(String.valueOf(toolContext.getContext().get(USER_ID)));
    }
}
