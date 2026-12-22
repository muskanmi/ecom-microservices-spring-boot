package com.ecommerce.orderservice.service;

import com.ecommerce.orderservice.dto.CustomerNotification;
import com.ecommerce.orderservice.entity.Order;
import com.ecommerce.orderservice.entity.OrderItem;
import com.ecommerce.orderservice.entity.PaymentStatus;
import com.ecommerce.orderservice.entity.ReturnRequest;
import com.ecommerce.orderservice.repository.OrderRepository;
import com.ecommerce.orderservice.repository.ReturnRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A customer's notification feed: one entry for the latest state of each
 * order, plus one per return request. The key contains the status, so when an
 * order moves on (confirmed -> shipped) it becomes a new, unread notification.
 */
@Service
@RequiredArgsConstructor
public class CustomerNotificationService {

    private final OrderRepository orderRepository;
    private final ReturnRequestRepository returnRequestRepository;

    @Transactional(readOnly = true)
    public List<CustomerNotification> getForUser(Long userId, int limit) {
        List<Order> orders = orderRepository.findAllByUserIdOrderByCreatedAtDesc(userId);
        List<ReturnRequest> returns = returnRequestRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return build(orders, returns).stream()
                .limit(Math.max(1, Math.min(limit, 200)))
                .toList();
    }

    static List<CustomerNotification> build(List<Order> orders, List<ReturnRequest> returns) {
        List<CustomerNotification> items = new ArrayList<>();

        for (Order order : orders) {
            if (order.getStatus() == null) {
                continue;
            }
            items.add(fromOrder(order));
        }

        for (ReturnRequest ret : returns) {
            items.add(fromReturn(ret));
        }

        items.sort(Comparator.comparing(
                CustomerNotification::createdAt,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return items;
    }

    private static CustomerNotification fromOrder(Order order) {
        String number = order.getOrderNumber() == null ? "#" + order.getId() : order.getOrderNumber();
        String product = describeItems(order);
        String status = order.getStatus().name();
        LocalDateTime at = order.getUpdatedAt() != null ? order.getUpdatedAt() : order.getCreatedAt();

        String type;
        String title;
        String message;

        switch (order.getStatus()) {
            case PENDING_PAYMENT -> {
                type = "PAYMENT";
                title = "Payment pending";
                message = number + " · Pay " + money(order.getTotalAmount())
                        + " to confirm your order";
            }
            case CONFIRMED -> {
                type = "ORDER";
                title = "Order confirmed";
                message = number + " · " + product + " is being prepared";
            }
            case SHIPPED -> {
                type = "SHIPPING";
                title = "Order shipped";
                message = number + " · " + shippingDetail(order);
            }
            case OUT_FOR_DELIVERY -> {
                type = "SHIPPING";
                title = "Out for delivery";
                message = number + " · " + product + " arrives today";
            }
            case DELIVERED -> {
                type = "SHIPPING";
                title = "Order delivered";
                message = number + " · " + product + " was delivered. Tell others what you think.";
            }
            case CANCELLED -> {
                type = "ORDER";
                boolean refunded = order.getPaymentStatus() == PaymentStatus.REFUNDED;
                title = refunded ? "Order cancelled · refund issued" : "Order cancelled";
                message = number + " · " + product
                        + (refunded ? " · " + money(order.getTotalAmount()) + " refunded" : "");
            }
            default -> {
                type = "ORDER";
                title = "Order update";
                message = number + " · " + product;
            }
        }

        return new CustomerNotification(
                "order-" + order.getId() + "-" + status,
                type,
                title,
                message,
                "/orders/" + order.getId(),
                at);
    }

    private static CustomerNotification fromReturn(ReturnRequest ret) {
        String title;
        String message = "Order #" + ret.getOrderId();
        LocalDateTime at = ret.getCreatedAt();

        switch (ret.getStatus()) {
            case REFUNDED -> {
                title = "Return approved · refund issued";
                message += ret.getRefundAmount() == null
                        ? "" : " · " + money(ret.getRefundAmount()) + " refunded";
                at = ret.getDecidedAt() != null ? ret.getDecidedAt() : at;
            }
            case REJECTED -> {
                title = "Return request rejected";
                if (ret.getDecisionNote() != null && !ret.getDecisionNote().isBlank()) {
                    message += " · " + ret.getDecisionNote();
                }
                at = ret.getDecidedAt() != null ? ret.getDecidedAt() : at;
            }
            default -> {
                title = "Return request received";
                message += " · The seller will review it soon";
            }
        }

        return new CustomerNotification(
                "return-" + ret.getId() + "-" + ret.getStatus().name(),
                "RETURN",
                title,
                message,
                "/orders/" + ret.getOrderId(),
                at);
    }

    private static String describeItems(Order order) {
        List<OrderItem> items = order.getItems() == null ? List.of() : order.getItems();
        String first = items.stream()
                .map(OrderItem::getProductName)
                .filter(name -> name != null && !name.isBlank())
                .findFirst()
                .orElse("Your order");
        return items.size() > 1 ? first + " +" + (items.size() - 1) + " more" : first;
    }

    private static String shippingDetail(Order order) {
        StringBuilder text = new StringBuilder(describeItems(order));
        if (order.getCarrier() != null && !order.getCarrier().isBlank()) {
            text.append(" via ").append(order.getCarrier());
        }
        if (order.getTrackingNumber() != null && !order.getTrackingNumber().isBlank()) {
            text.append(" · Tracking ").append(order.getTrackingNumber());
        }
        if (order.getExpectedDeliveryDate() != null) {
            text.append(" · Expected ").append(order.getExpectedDeliveryDate());
        }
        return text.toString();
    }

    private static String money(BigDecimal value) {
        BigDecimal safe = value == null ? BigDecimal.ZERO : value;
        return "₹" + safe.setScale(2, RoundingMode.HALF_UP);
    }
}
