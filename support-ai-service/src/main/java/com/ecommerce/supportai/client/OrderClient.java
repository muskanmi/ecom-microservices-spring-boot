package com.ecommerce.supportai.client;

import com.ecommerce.supportai.dto.CartDetails;
import com.ecommerce.supportai.dto.CouponInfo;
import com.ecommerce.supportai.dto.OrderSummary;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/** Reads a customer's orders from order-service, always on behalf of that customer. */
@Component
public class OrderClient {

    private final RestClient restClient;

    public OrderClient(@Qualifier("orderRestClient") RestClient orderRestClient) {
        this.restClient = orderRestClient;
    }

    public List<OrderSummary> listOrders(Long userId) {
        List<OrderSummary> orders = restClient.get()
                .uri("/api/orders")
                .header("X-User-Id", String.valueOf(userId))
                .retrieve()
                .body(new ParameterizedTypeReference<List<OrderSummary>>() {
                });

        return orders == null ? List.of() : orders;
    }

    public CartDetails cart(Long userId) {
        return restClient.get()
                .uri("/api/cart/details")
                .header("X-User-Id", String.valueOf(userId))
                .retrieve()
                .body(CartDetails.class);
    }

    public List<CouponInfo> availableCoupons() {
        List<CouponInfo> coupons = restClient.get()
                .uri("/api/orders/coupons/available")
                .retrieve()
                .body(new ParameterizedTypeReference<List<CouponInfo>>() {
                });

        return coupons == null ? List.of() : coupons;
    }

    public void requestReturn(Long userId, Long orderId, String reason) {
        restClient.post()
                .uri("/api/orders/{id}/returns", orderId)
                .header("X-User-Id", String.valueOf(userId))
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(java.util.Map.of("reason", reason, "details", "Requested through the support assistant"))
                .retrieve()
                .toBodilessEntity();
    }

    public OrderSummary cancelOrder(Long userId, Long orderId) {
        return restClient.post()
                .uri("/api/orders/{id}/cancel", orderId)
                .header("X-User-Id", String.valueOf(userId))
                .retrieve()
                .body(OrderSummary.class);
    }
}
