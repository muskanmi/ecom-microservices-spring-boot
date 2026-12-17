package com.ecommerce.catalogservice.service;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Asks order-service whether a user has a DELIVERED order containing the product. */
@Component
public class PurchaseVerifier {

    private static final Logger log = LoggerFactory.getLogger(PurchaseVerifier.class);

    private final RestClient client;
    private final String internalKey;

    public PurchaseVerifier(
            @Value("${order.service.url}") String orderServiceUrl,
            @Value("${internal.service.key}") String internalKey) {
        this.client = RestClient.builder().baseUrl(orderServiceUrl).build();
        this.internalKey = internalKey;
    }

    @SuppressWarnings("unchecked")
    public boolean hasPurchased(Long userId, Long productId) {
        try {
            Map<String, Object> body = client.get()
                    .uri("/api/orders/internal/purchased?userId={u}&productId={p}", userId, productId)
                    .header("X-Internal-Service-Key", internalKey)
                    .retrieve()
                    .body(Map.class);
            return body != null && Boolean.TRUE.equals(body.get("purchased"));
        } catch (Exception e) {
            // Reviews must keep working if order-service is down: just not "verified".
            log.warn("Could not verify purchase for user {} product {}: {}", userId, productId, e.getMessage());
            return false;
        }
    }
}
