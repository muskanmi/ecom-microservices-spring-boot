package com.ecommerce.orderservice.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.ecommerce.orderservice.entity.Order;
import com.ecommerce.orderservice.entity.OrderItem;
import com.ecommerce.orderservice.entity.OrderStatus;
import com.ecommerce.orderservice.entity.PaymentStatus;
import com.ecommerce.orderservice.entity.ShippingAddress;

class InvoicePdfBuilderTest {

    @Test
    void buildsARealPdf() {
        Order order = new Order();
        order.setOrderNumber("ORD-42");
        order.setStatus(OrderStatus.CONFIRMED);
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setCreatedAt(LocalDateTime.of(2026, 12, 1, 10, 0));
        order.setSubtotal(new BigDecimal("1000"));
        order.setDiscount(new BigDecimal("100"));
        order.setCouponCode("SAVE10");
        order.setShippingFee(new BigDecimal("49"));
        order.setTotalAmount(new BigDecimal("949"));

        ShippingAddress address = new ShippingAddress();
        address.setFullName("Muskan");
        address.setCity("Delhi");
        order.setShippingAddress(address);

        OrderItem item = new OrderItem();
        item.setProductName("Leather Handbag");
        item.setQuantity(1);
        item.setPrice(new BigDecimal("1000"));
        item.setTotalPrice(new BigDecimal("1000"));
        order.getItems().add(item);

        byte[] pdf = InvoicePdfBuilder.build(order);

        assertThat(new String(pdf, 0, 5, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");
        assertThat(pdf.length).isGreaterThan(1000);
    }

    @Test
    void formatsMoneyWithRupeesAndGrouping() {
        assertThat(InvoicePdfBuilder.money(new BigDecimal("1169.1"))).isEqualTo("Rs. 1,169.10");
        assertThat(InvoicePdfBuilder.money(null)).isEqualTo("Rs. 0.00");
    }
}
