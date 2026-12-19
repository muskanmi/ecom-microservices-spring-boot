package com.ecommerce.supportai.action;

import com.ecommerce.supportai.client.OrderClient;
import com.ecommerce.supportai.dto.OrderItemSummary;
import com.ecommerce.supportai.dto.OrderSummary;
import com.ecommerce.supportai.history.ChatHistoryService;
import com.ecommerce.supportai.tool.OrderTools;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ActionFlowTest {

    /** A clock the test can move forward. */
    static class MovableClock extends Clock {
        private Instant now = Instant.parse("2026-12-16T10:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private final MovableClock clock = new MovableClock();
    private final OrderClient orderClient = mock(OrderClient.class);
    private PendingActionStore store;
    private ActionService actions;
    private OrderTools tools;

    private static OrderSummary order(long id, String number, String status, String payment) {
        return new OrderSummary(id, number, status, payment, new BigDecimal("1169.1"), "2026-10-24T10:00:00",
                null, null, null, List.of(new OrderItemSummary("Handbag", 1)));
    }

    @BeforeEach
    void setUp() {
        store = new PendingActionStore(clock);
        actions = new ActionService(store, orderClient, mock(ChatHistoryService.class));
        tools = new OrderTools(orderClient, store);
    }

    @Test
    void requestingCancellationOnlyCreatesACardAndNeverCancels() {
        when(orderClient.listOrders(5L)).thenReturn(List.of(order(11, "ORD-A", "CONFIRMED", "PAID")));
        ActionCollector collector = new ActionCollector();

        String reply = tools.requestOrderCancellation("ord-a",
                new ToolContext(Map.of(OrderTools.USER_ID, 5L, ActionCollector.KEY, collector)));

        assertEquals(1, collector.views().size());
        assertTrue(collector.views().get(0).title().contains("ORD-A"));
        assertTrue(reply.contains("NOT cancelled yet"));
        verify(orderClient, never()).cancelOrder(5L, 11L);
    }

    @Test
    void asksOnlyOnceEvenIfTheModelCallsTheToolTwice() {
        when(orderClient.listOrders(5L)).thenReturn(List.of(order(11, "ORD-A", "CONFIRMED", "PAID")));
        ActionCollector collector = new ActionCollector();
        ToolContext context = new ToolContext(Map.of(OrderTools.USER_ID, 5L, ActionCollector.KEY, collector));

        tools.requestOrderCancellation("ORD-A", context);
        tools.requestOrderCancellation("ORD-A", context);

        assertEquals(1, collector.views().size());
    }

    @Test
    void shippedOrdersCannotBeCancelled() {
        when(orderClient.listOrders(5L)).thenReturn(List.of(order(12, "ORD-S", "SHIPPED", "PAID")));
        ActionCollector collector = new ActionCollector();

        String reply = tools.requestOrderCancellation("ORD-S",
                new ToolContext(Map.of(OrderTools.USER_ID, 5L, ActionCollector.KEY, collector)));

        assertTrue(collector.views().isEmpty());
        assertTrue(reply.contains("cannot be cancelled"));
    }

    @Test
    void cancellationRules() {
        assertTrue(OrderTools.isCancellable(order(1, "A", "PENDING_PAYMENT", "PENDING")));
        assertTrue(OrderTools.isCancellable(order(1, "A", "CONFIRMED", "PAID")));
        assertFalse(OrderTools.isCancellable(order(1, "A", "CONFIRMED", "PENDING")));
        assertFalse(OrderTools.isCancellable(order(1, "A", "CANCELLED", "REFUNDED")));
        assertFalse(OrderTools.isCancellable(order(1, "A", "DELIVERED", "PAID")));
    }

    @Test
    void confirmingCancelsTheOrderOnceAndExplainsTheRefund() {
        PendingAction action = store.create(5L, ActionType.CANCEL_ORDER, 11L, "ORD-A", "x");
        when(orderClient.cancelOrder(5L, 11L)).thenReturn(order(11, "ORD-A", "CANCELLED", "REFUNDED"));

        String message = actions.confirm(5L, action.id());

        assertTrue(message.contains("cancelled") && message.contains("Rs. 1,169.10"));
        assertThrows(ActionNotFoundException.class, () -> actions.confirm(5L, action.id()));
    }

    @Test
    void anotherCustomerCannotUseSomeoneElsesAction() {
        PendingAction action = store.create(5L, ActionType.CANCEL_ORDER, 11L, "ORD-A", "x");

        assertThrows(ActionNotFoundException.class, () -> actions.confirm(6L, action.id()));
        verify(orderClient, never()).cancelOrder(6L, 11L);
    }

    @Test
    void actionsExpireAfterTenMinutes() {
        PendingAction action = store.create(5L, ActionType.CANCEL_ORDER, 11L, "ORD-A", "x");
        clock.advance(Duration.ofMinutes(11));

        assertThrows(ActionNotFoundException.class, () -> actions.confirm(5L, action.id()));
        verify(orderClient, never()).cancelOrder(5L, 11L);
    }

    @Test
    void decliningLeavesTheOrderUntouched() {
        PendingAction action = store.create(5L, ActionType.CANCEL_ORDER, 11L, "ORD-A", "x");

        assertTrue(actions.decline(5L, action.id()).contains("not changed"));
        verify(orderClient, never()).cancelOrder(5L, 11L);
    }

    @Test
    void aFailedCancellationIsReportedAsFailed() {
        PendingAction action = store.create(5L, ActionType.CANCEL_ORDER, 11L, "ORD-A", "x");
        when(orderClient.cancelOrder(5L, 11L)).thenThrow(new RuntimeException("boom"));

        assertThrows(ActionFailedException.class, () -> actions.confirm(5L, action.id()));
    }

    @Test
    void returnRequestOnlyCreatesACardUntilConfirmed() {
        when(orderClient.listOrders(5L)).thenReturn(List.of(order(21, "ORD-D", "DELIVERED", "PAID")));
        ActionCollector collector = new ActionCollector();

        String reply = tools.requestOrderReturn("ORD-D", "Damaged or defective",
                new ToolContext(Map.of(OrderTools.USER_ID, 5L, ActionCollector.KEY, collector)));

        assertEquals(1, collector.views().size());
        assertTrue(reply.contains("NOT sent yet"));
        verify(orderClient, never()).requestReturn(5L, 21L, "Damaged or defective");
    }

    @Test
    void confirmingAReturnSendsTheRequestWithTheReason() {
        PendingAction action = store.create(5L, ActionType.RETURN_ORDER, 21L, "ORD-D", "x", "Wrong item");

        String message = actions.confirm(5L, action.id());

        verify(orderClient).requestReturn(5L, 21L, "Wrong item");
        assertTrue(message.contains("sent to the seller"));
    }

    @Test
    void decliningAReturnSendsNothing() {
        PendingAction action = store.create(5L, ActionType.RETURN_ORDER, 21L, "ORD-D", "x", "Wrong item");

        String message = actions.decline(5L, action.id());

        assertTrue(message.contains("not sent a return request"));
        verify(orderClient, never()).requestReturn(5L, 21L, "Wrong item");
    }

    @Test
    void onlyDeliveredPaidOrdersAreReturnable() {
        when(orderClient.listOrders(5L)).thenReturn(List.of(order(22, "ORD-P", "SHIPPED", "PAID")));
        ActionCollector collector = new ActionCollector();

        String reply = tools.requestOrderReturn("ORD-P", "Changed my mind",
                new ToolContext(Map.of(OrderTools.USER_ID, 5L, ActionCollector.KEY, collector)));

        assertTrue(collector.views().isEmpty());
        assertTrue(reply.contains("cannot be returned"));
        assertTrue(OrderTools.isReturnable(order(1, "A", "DELIVERED", "PAID")));
        assertFalse(OrderTools.isReturnable(order(1, "A", "DELIVERED", "REFUNDED")));
    }
}
