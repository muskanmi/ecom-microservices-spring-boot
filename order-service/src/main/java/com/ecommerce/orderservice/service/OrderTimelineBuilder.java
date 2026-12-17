package com.ecommerce.orderservice.service;

import java.util.ArrayList;
import java.util.List;

import com.ecommerce.orderservice.dto.TimelineStep;
import com.ecommerce.orderservice.entity.Order;
import com.ecommerce.orderservice.entity.OrderStatus;
import com.ecommerce.orderservice.entity.PaymentStatus;

/**
 * Builds the tracking stepper from the order's current state.
 * Only "placed" and the current stage carry a timestamp, because the order stores
 * createdAt and updatedAt but not a full status history.
 */
public final class OrderTimelineBuilder {

    private OrderTimelineBuilder() {
    }

    public static List<TimelineStep> build(Order order) {
        List<TimelineStep> steps = new ArrayList<>();
        OrderStatus status = order.getStatus();

        steps.add(new TimelineStep("PLACED", "Order placed",
                true, status == OrderStatus.PENDING_PAYMENT, order.getCreatedAt(), order.getOrderNumber()));

        if (status == OrderStatus.CANCELLED) {
            boolean refunded = order.getPaymentStatus() == PaymentStatus.REFUNDED;
            steps.add(new TimelineStep("CANCELLED", "Order cancelled",
                    true, true, order.getUpdatedAt(),
                    refunded ? "Payment refunded" : "No payment was taken"));
            return steps;
        }

        int stage = switch (status) {
            case PENDING_PAYMENT -> 0;
            case CONFIRMED -> 1;
            case SHIPPED -> 2;
            case OUT_FOR_DELIVERY -> 3;
            case DELIVERED -> 4;
            case CANCELLED -> -1;
        };

        steps.add(step("CONFIRMED", "Payment confirmed", 1, stage, order, null));

        String shipDetail = null;
        if (order.getCarrier() != null) {
            shipDetail = order.getCarrier()
                    + (order.getTrackingNumber() != null ? " · " + order.getTrackingNumber() : "");
        }
        steps.add(step("SHIPPED", "Shipped", 2, stage, order, shipDetail));
        steps.add(step("OUT_FOR_DELIVERY", "Out for delivery", 3, stage, order, null));

        String deliveryDetail = stage < 4 && order.getExpectedDeliveryDate() != null
                ? "Expected by " + order.getExpectedDeliveryDate()
                : null;
        steps.add(step("DELIVERED", "Delivered", 4, stage, order, deliveryDetail));

        return steps;
    }

    private static TimelineStep step(String key, String label, int index, int stage, Order order, String detail) {
        boolean done = stage >= index;
        boolean current = stage == index;
        return new TimelineStep(key, label, done, current, current ? order.getUpdatedAt() : null, detail);
    }
}
