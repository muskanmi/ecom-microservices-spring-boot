package com.ecommerce.supportai.client;

import com.ecommerce.supportai.dto.OrderSummary;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/** Reads a customer's orders from order-service, always on behalf of that customer. */
@Component
public class OrderClient {

    private final RestClient restClient;

    public OrderClient(RestClient orderRestClient) {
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
}
