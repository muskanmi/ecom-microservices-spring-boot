package com.ecommerce.orderservice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import com.ecommerce.orderservice.client.PaymentClient;
import com.ecommerce.orderservice.dto.ReturnResponse;
import com.ecommerce.orderservice.entity.Order;
import com.ecommerce.orderservice.entity.OrderItem;
import com.ecommerce.orderservice.entity.OrderStatus;
import com.ecommerce.orderservice.entity.PaymentStatus;
import com.ecommerce.orderservice.entity.ReturnRequest;
import com.ecommerce.orderservice.entity.ReturnStatus;
import com.ecommerce.orderservice.repository.OrderRepository;
import com.ecommerce.orderservice.repository.ReturnRequestRepository;

class ReturnServiceTest {

    private OrderRepository orders;
    private ReturnRequestRepository returns;
    private PaymentClient payments;
    private ReturnService service;

    @BeforeEach
    void setUp() {
        orders = mock(OrderRepository.class);
        returns = mock(ReturnRequestRepository.class);
        payments = mock(PaymentClient.class);
        service = new ReturnService(orders, returns, payments);
        ReflectionTestUtils.setField(service, "internalServiceKey", "key");
        ReflectionTestUtils.setField(service, "windowDays", 7);
        when(returns.save(any(ReturnRequest.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private Order deliveredOrder(long id, long sellerId) {
        Order o = new Order();
        o.setId(id);
        o.setUserId(5L);
        o.setStatus(OrderStatus.DELIVERED);
        o.setPaymentStatus(PaymentStatus.PAID);
        o.setTotalAmount(new BigDecimal("999.00"));
        o.setCreatedAt(LocalDateTime.now().minusDays(5));
        o.setUpdatedAt(LocalDateTime.now().minusDays(1));
        OrderItem item = new OrderItem();
        item.setSellerId(sellerId);
        o.getItems().add(item);
        return o;
    }

    @Test
    void deliveredOrderInsideTheWindowCanBeReturned() {
        when(orders.findByIdAndUserId(10L, 5L)).thenReturn(Optional.of(deliveredOrder(10L, 3L)));

        ReturnResponse response = service.request(5L, 10L, " Damaged ", "box was torn");

        assertThat(response.status()).isEqualTo("REQUESTED");
        assertThat(response.reason()).isEqualTo("Damaged");
    }

    @Test
    void undeliveredOrderCannotBeReturned() {
        Order o = deliveredOrder(10L, 3L);
        o.setStatus(OrderStatus.SHIPPED);
        when(orders.findByIdAndUserId(10L, 5L)).thenReturn(Optional.of(o));

        assertThatThrownBy(() -> service.request(5L, 10L, "x", null))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("delivered");
    }

    @Test
    void returnWindowIsEnforced() {
        Order o = deliveredOrder(10L, 3L);
        o.setUpdatedAt(LocalDateTime.now().minusDays(10));
        when(orders.findByIdAndUserId(10L, 5L)).thenReturn(Optional.of(o));

        assertThatThrownBy(() -> service.request(5L, 10L, "x", null))
                .hasMessageContaining("window");
    }

    @Test
    void secondRequestForTheSameOrderIsRejected() {
        when(orders.findByIdAndUserId(10L, 5L)).thenReturn(Optional.of(deliveredOrder(10L, 3L)));
        when(returns.existsByOrderIdAndStatusIn(anyLong(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.request(5L, 10L, "x", null))
                .hasMessageContaining("already exists");
    }

    private ReturnRequest pending() {
        ReturnRequest r = new ReturnRequest();
        r.setId(1L);
        r.setOrderId(10L);
        r.setStatus(ReturnStatus.REQUESTED);
        return r;
    }

    @Test
    void approvalRefundsThePaymentAndMarksTheOrderRefunded() {
        Order o = deliveredOrder(10L, 3L);
        when(returns.findById(1L)).thenReturn(Optional.of(pending()));
        when(orders.findById(10L)).thenReturn(Optional.of(o));

        ReturnResponse response = service.decide(1L, 3L, true, "ok");

        assertThat(response.status()).isEqualTo("REFUNDED");
        assertThat(response.refundAmount()).isEqualByComparingTo("999.00");
        assertThat(o.getPaymentStatus()).isEqualTo(PaymentStatus.REFUNDED);
        verify(payments).refundPayment(10L, "key");
    }

    @Test
    void rejectionDoesNotTouchThePayment() {
        when(returns.findById(1L)).thenReturn(Optional.of(pending()));
        when(orders.findById(10L)).thenReturn(Optional.of(deliveredOrder(10L, 3L)));

        ReturnResponse response = service.decide(1L, 3L, false, "Used item");

        assertThat(response.status()).isEqualTo("REJECTED");
        assertThat(response.decisionNote()).isEqualTo("Used item");
        verify(payments, never()).refundPayment(anyLong(), anyString());
    }

    @Test
    void anotherSellerCannotDecide() {
        when(returns.findById(1L)).thenReturn(Optional.of(pending()));
        when(orders.findById(10L)).thenReturn(Optional.of(deliveredOrder(10L, 3L)));

        assertThatThrownBy(() -> service.decide(1L, 99L, true, null))
                .hasMessageContaining("not for your products");
    }

    @Test
    void failedRefundKeepsTheRequestOpen() {
        ReturnRequest r = pending();
        when(returns.findById(1L)).thenReturn(Optional.of(r));
        when(orders.findById(10L)).thenReturn(Optional.of(deliveredOrder(10L, 3L)));
        when(payments.refundPayment(anyLong(), anyString())).thenThrow(new RuntimeException("stripe down"));

        assertThatThrownBy(() -> service.decide(1L, 3L, true, null))
                .isInstanceOf(ResponseStatusException.class);
        assertThat(r.getStatus()).isEqualTo(ReturnStatus.REQUESTED);
        assertThat(List.of(r)).hasSize(1);
    }
}
