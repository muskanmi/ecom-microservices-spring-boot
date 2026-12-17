package com.ecommerce.orderservice.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.ecommerce.orderservice.dto.TimelineStep;
import com.ecommerce.orderservice.entity.Order;
import com.ecommerce.orderservice.entity.OrderStatus;
import com.ecommerce.orderservice.entity.PaymentStatus;

class OrderTimelineBuilderTest {

    private Order order(OrderStatus status, PaymentStatus payment) {
        Order o = new Order();
        o.setOrderNumber("ORD-1");
        o.setStatus(status);
        o.setPaymentStatus(payment);
        o.setCreatedAt(LocalDateTime.of(2026, 12, 1, 10, 0));
        o.setUpdatedAt(LocalDateTime.of(2026, 12, 3, 9, 0));
        return o;
    }

    @Test
    void shippedOrderHasThreeDoneStepsAndShippedIsCurrent() {
        Order o = order(OrderStatus.SHIPPED, PaymentStatus.PAID);
        o.setCarrier("Delhivery");
        o.setTrackingNumber("DL123");
        o.setExpectedDeliveryDate(LocalDate.of(2026, 12, 6));

        List<TimelineStep> steps = OrderTimelineBuilder.build(o);

        assertThat(steps).extracting(TimelineStep::key)
                .containsExactly("PLACED", "CONFIRMED", "SHIPPED", "OUT_FOR_DELIVERY", "DELIVERED");
        assertThat(steps).extracting(TimelineStep::done).containsExactly(true, true, true, false, false);
        assertThat(steps.get(2).current()).isTrue();
        assertThat(steps.get(2).detail()).isEqualTo("Delhivery · DL123");
        assertThat(steps.get(4).detail()).isEqualTo("Expected by 2026-12-06");
    }

    @Test
    void pendingPaymentOnlyShowsPlacedAsDone() {
        List<TimelineStep> steps = OrderTimelineBuilder.build(order(OrderStatus.PENDING_PAYMENT, PaymentStatus.PENDING));

        assertThat(steps.get(0).current()).isTrue();
        assertThat(steps.stream().filter(TimelineStep::done)).hasSize(1);
    }

    @Test
    void deliveredOrderIsFullyDone() {
        List<TimelineStep> steps = OrderTimelineBuilder.build(order(OrderStatus.DELIVERED, PaymentStatus.PAID));

        assertThat(steps).allMatch(TimelineStep::done);
        assertThat(steps.get(4).current()).isTrue();
        assertThat(steps.get(4).detail()).isNull();
    }

    @Test
    void cancelledOrderShowsRefundNote() {
        List<TimelineStep> steps = OrderTimelineBuilder.build(order(OrderStatus.CANCELLED, PaymentStatus.REFUNDED));

        assertThat(steps).extracting(TimelineStep::key).containsExactly("PLACED", "CANCELLED");
        assertThat(steps.get(1).detail()).isEqualTo("Payment refunded");
    }
}
