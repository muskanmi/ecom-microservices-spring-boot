package com.ecommerce.orderservice.service;

import com.ecommerce.orderservice.dto.CustomerNotification;
import com.ecommerce.orderservice.entity.Order;
import com.ecommerce.orderservice.entity.OrderItem;
import com.ecommerce.orderservice.entity.OrderStatus;
import com.ecommerce.orderservice.entity.PaymentStatus;
import com.ecommerce.orderservice.entity.ReturnRequest;
import com.ecommerce.orderservice.entity.ReturnStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomerNotificationServiceTest {

    private static Order order(long id, OrderStatus status, PaymentStatus payment, LocalDateTime updated) {
        Order order = new Order();
        order.setId(id);
        order.setOrderNumber("ORD-" + id);
        order.setStatus(status);
        order.setPaymentStatus(payment);
        order.setTotalAmount(new BigDecimal("1299"));
        order.setCreatedAt(updated.minusDays(1));
        order.setUpdatedAt(updated);
        order.setItems(List.of(
                OrderItem.builder().productName("Lavie Women Handbag").build(),
                OrderItem.builder().productName("Sparx Running Shoes").build()));
        return order;
    }

    @Test
    void oneNotificationPerOrderStateNewestFirst() {
        LocalDateTime now = LocalDateTime.now();
        List<CustomerNotification> items = CustomerNotificationService.build(
                List.of(order(1, OrderStatus.PENDING_PAYMENT, PaymentStatus.PENDING, now.minusHours(3)),
                        order(2, OrderStatus.SHIPPED, PaymentStatus.PAID, now.minusMinutes(10)),
                        order(3, OrderStatus.CANCELLED, PaymentStatus.REFUNDED, now.minusDays(2))),
                List.of());

        assertEquals(3, items.size());
        assertEquals("order-2-SHIPPED", items.get(0).key());
        assertEquals("SHIPPING", items.get(0).type());
        assertEquals("Payment pending", items.get(1).title());
        assertTrue(items.get(1).message().contains("₹1299.00"));
        assertEquals("Order cancelled · refund issued", items.get(2).title());
        assertTrue(items.get(0).message().contains("Lavie Women Handbag +1 more"));
        assertEquals("/orders/2", items.get(0).link());
    }

    @Test
    void returnDecisionsBecomeNotifications() {
        LocalDateTime now = LocalDateTime.now();

        ReturnRequest approved = new ReturnRequest();
        approved.setId(5L);
        approved.setOrderId(7L);
        approved.setStatus(ReturnStatus.REFUNDED);
        approved.setRefundAmount(new BigDecimal("499"));
        approved.setCreatedAt(now.minusDays(1));
        approved.setDecidedAt(now);

        ReturnRequest rejected = new ReturnRequest();
        rejected.setId(6L);
        rejected.setOrderId(8L);
        rejected.setStatus(ReturnStatus.REJECTED);
        rejected.setDecisionNote("Item was used");
        rejected.setCreatedAt(now.minusDays(2));

        List<CustomerNotification> items =
                CustomerNotificationService.build(List.of(), List.of(approved, rejected));

        assertEquals("return-5-REFUNDED", items.get(0).key());
        assertTrue(items.get(0).message().contains("₹499.00 refunded"));
        assertEquals("Return request rejected", items.get(1).title());
        assertTrue(items.get(1).message().contains("Item was used"));
    }
}
