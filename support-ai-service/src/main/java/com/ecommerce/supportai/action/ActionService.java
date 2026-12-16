package com.ecommerce.supportai.action;

import com.ecommerce.supportai.client.OrderClient;
import com.ecommerce.supportai.dto.OrderSummary;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** Carries out an action only after the customer has pressed Confirm. */
@Service
public class ActionService {

    private final PendingActionStore store;
    private final OrderClient orderClient;

    public ActionService(PendingActionStore store, OrderClient orderClient) {
        this.store = store;
        this.orderClient = orderClient;
    }

    public String confirm(Long userId, String actionId) {

        PendingAction action = store.take(userId, actionId);

        if (action.type() == ActionType.CANCEL_ORDER) {
            try {
                return cancelMessage(orderClient.cancelOrder(userId, action.orderId()), action.orderNumber());
            } catch (RuntimeException e) {
                throw new ActionFailedException(
                        "Sorry, I could not cancel order " + action.orderNumber() + ". Please try again or contact support.", e);
            }
        }

        throw new ActionNotFoundException();
    }

    public String decline(Long userId, String actionId) {
        PendingAction action = store.take(userId, actionId);
        return "Okay, I have not changed order " + action.orderNumber() + ".";
    }

    static String cancelMessage(OrderSummary result, String orderNumber) {

        String payment = result == null ? null : result.paymentStatus();

        if ("REFUNDED".equals(payment)) {
            return "Order " + orderNumber + " has been cancelled and your payment of " + money(result.totalAmount())
                    + " is being refunded to your original payment method.";
        }

        return "Order " + orderNumber + " has been cancelled. No payment was taken, so nothing needs to be refunded.";
    }

    private static String money(BigDecimal amount) {
        if (amount == null) {
            return "the amount";
        }

        NumberFormat format = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);

        return "Rs. " + format.format(amount);
    }
}
