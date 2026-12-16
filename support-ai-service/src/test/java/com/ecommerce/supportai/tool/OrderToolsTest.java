package com.ecommerce.supportai.tool;

import com.ecommerce.supportai.action.PendingActionStore;
import com.ecommerce.supportai.client.OrderClient;
import com.ecommerce.supportai.dto.OrderItemSummary;
import com.ecommerce.supportai.dto.OrderSummary;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OrderToolsTest {

    private final OrderClient client = mock(OrderClient.class);
    private final OrderTools tools = new OrderTools(client, new PendingActionStore(java.time.Clock.systemUTC()));
    private final ToolContext context = new ToolContext(Map.of(OrderTools.USER_ID, 42L));

    private static OrderSummary order(String number, String status, String payment) {
        return new OrderSummary(1L, number, status, payment, new BigDecimal("1169.10"), "2026-10-24T10:00:00",
                null, null, null, List.of(new OrderItemSummary("Handbag", 1)));
    }

    @Test
    void findsAnOrderByNumberIgnoringCase() {
        when(client.listOrders(42L)).thenReturn(List.of(
                order("ORD-AAA", "CONFIRMED", "PAID"),
                order("ORD-48E1865CDCB4", "CANCELLED", "REFUNDED")));

        Object result = tools.getOrderStatus(" ord-48e1865cdcb4 ", context);

        OrderSummary found = assertInstanceOf(OrderSummary.class, result);
        assertEquals("CANCELLED", found.status());
        assertEquals("REFUNDED", found.paymentStatus());
    }

    @Test
    void saysSoWhenTheOrderIsNotTheCustomers() {
        when(client.listOrders(42L)).thenReturn(List.of(order("ORD-AAA", "CONFIRMED", "PAID")));

        Object result = tools.getOrderStatus("ORD-OTHER", context);

        assertTrue(result.toString().contains("No order with number ORD-OTHER"));
    }

    @Test
    void limitsTheListToTheTenMostRecentOrders() {
        when(client.listOrders(42L)).thenReturn(
                IntStream.range(0, 15).mapToObj(i -> order("ORD-" + i, "CONFIRMED", "PAID")).toList());

        Object result = tools.getMyOrders(context);

        assertEquals(10, ((List<?>) result).size());
    }

    @Test
    void doesNotLeakErrorsWhenOrderServiceIsDown() {
        when(client.listOrders(42L)).thenThrow(new RuntimeException("connection refused"));

        assertEquals("Order information is not available right now.", tools.getMyOrders(context));
    }
}
