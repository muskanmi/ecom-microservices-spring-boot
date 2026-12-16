package com.ecommerce.supportai.action;

import com.ecommerce.supportai.client.OrderClient;
import com.ecommerce.supportai.dto.OrderSummary;
import com.ecommerce.supportai.history.ChatHistoryService;
import com.ecommerce.supportai.history.ChatRole;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** Carries out an action only after the customer has pressed Confirm. */
@Service
public class ActionService {

    private final PendingActionStore store;
    private final OrderClient orderClient;
    private final ChatHistoryService history;

    public ActionService(PendingActionStore store, OrderClient orderClient, ChatHistoryService history) {
        this.store = store;
        this.orderClient = orderClient;
        this.history = history;
    }

    public String confirm(Long userId, String actionId) {

        PendingAction action = store.take(userId, actionId);

        if (action.type() == ActionType.CANCEL_ORDER) {
            try {
                String message = cancelMessage(orderClient.cancelOrder(userId, action.orderId()), action.orderNumber());
                history.append(userId, ChatRole.ASSISTANT, message);
                return message;
            } catch (RuntimeException e) {
                throw new ActionFailedException(
                        "Sorry, I could not cancel order " + action.orderNumber() + ". Please try again or contact support.", e);
            }
        }

        throw new ActionNotFoundException();
    }

    public String decline(Long userId, String actionId) {
        PendingAction action = store.take(userId, actionId);
        String message = "Okay, I have not changed order " + action.orderNumber() + ".";
        history.append(userId, ChatRole.ASSISTANT, message);
        return message;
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
