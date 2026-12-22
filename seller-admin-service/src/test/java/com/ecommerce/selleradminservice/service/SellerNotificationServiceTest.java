package com.ecommerce.selleradminservice.service;

import com.ecommerce.selleradminservice.dto.CatalogProductResponse;
import com.ecommerce.selleradminservice.dto.NotificationItem;
import com.ecommerce.selleradminservice.dto.OrderItemResponse;
import com.ecommerce.selleradminservice.dto.OrderResponse;
import com.ecommerce.selleradminservice.dto.ReturnResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SellerNotificationServiceTest {

    private static OrderResponse order(long id, String status, String payment, LocalDateTime at) {
        OrderItemResponse line = new OrderItemResponse();
        line.setProductName("Sparx Running Shoes");
        OrderResponse order = new OrderResponse();
        order.setId(id);
        order.setOrderNumber("ORD-" + id);
        order.setStatus(status);
        order.setPaymentStatus(payment);
        order.setTotalAmount(new BigDecimal("1799"));
        order.setCreatedAt(at);
        order.setItems(List.of(line));
        return order;
    }

    private static CatalogProductResponse product(long id, int stock, Boolean active) {
        CatalogProductResponse product = new CatalogProductResponse();
        product.setId(id);
        product.setName("Product " + id);
        product.setStock(stock);
        product.setActive(active);
        return product;
    }

    @Test
    void ordersReturnsAndStockBecomeNotifications_newestFirst_stockLast() {
        LocalDateTime now = LocalDateTime.now();
        List<NotificationItem> items = SellerNotificationService.buildItems(
                List.of(order(1, "CONFIRMED", "PAID", now.minusHours(2)),
                        order(2, "PENDING_PAYMENT", "PENDING", now.minusMinutes(5)),
                        order(3, "CANCELLED", "REFUNDED", now.minusDays(1))),
                List.of(new ReturnResponse(9L, 1L, "Wrong size", null, "REQUESTED",
                        null, null, now.minusHours(1), null),
                        new ReturnResponse(10L, 1L, "Damaged", null, "APPROVED",
                                null, null, now, null)),
                List.of(product(7, 2, true), product(8, 50, true), product(9, 0, false)));

        // 3 orders + 1 open return + 1 low-stock product (approved return,
        // healthy stock and inactive product are all skipped)
        assertEquals(5, items.size());
        assertEquals("order-2-PENDING_PAYMENT", items.get(0).key());
        assertEquals("Order placed · payment pending", items.get(0).title());
        assertEquals("New order received", items.get(2).title());
        assertEquals("Order cancelled", items.get(3).title());
        assertEquals("STOCK", items.get(4).type());
    }

    @Test
    void readRulesUseBaselineAndExplicitKeys() {
        LocalDateTime baseline = LocalDateTime.of(2026, 12, 22, 10, 0);
        NotificationItem old = new NotificationItem(
                "order-1-CONFIRMED", "ORDER", "t", "m", "/l", baseline.minusDays(40), false);
        NotificationItem fresh = new NotificationItem(
                "order-2-CONFIRMED", "ORDER", "t", "m", "/l", baseline.plusMinutes(1), false);
        NotificationItem stock = new NotificationItem(
                "stock-7-2", "STOCK", "t", "m", "/l", null, false);

        assertTrue(SellerNotificationService.isRead(old, baseline, Set.of()));
        assertFalse(SellerNotificationService.isRead(fresh, baseline, Set.of()));
        assertTrue(SellerNotificationService.isRead(fresh, baseline, Set.of("order-2-CONFIRMED")));
        assertFalse(SellerNotificationService.isRead(stock, baseline, Set.of()));
        assertTrue(SellerNotificationService.isRead(stock, baseline, Set.of("stock-7-2")));
    }
}
