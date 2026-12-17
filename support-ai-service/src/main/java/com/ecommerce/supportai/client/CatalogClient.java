package com.ecommerce.supportai.client;

import com.ecommerce.supportai.dto.ProductSummary;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;

/** Reads the public product catalogue from catalog-service. */
@Component
public class CatalogClient {

    private final RestClient restClient;

    public CatalogClient(@Qualifier("catalogRestClient") RestClient catalogRestClient) {
        this.restClient = catalogRestClient;
    }

    public List<ProductSummary> products(String category, BigDecimal minPrice, BigDecimal maxPrice) {
        List<ProductSummary> products = restClient.get()
                .uri(uri -> {
                    uri.path("/api/products");
                    if (category != null && !category.isBlank()) {
                        uri.queryParam("category", category);
                    }
                    if (minPrice != null) {
                        uri.queryParam("minPrice", minPrice);
                    }
                    if (maxPrice != null) {
                        uri.queryParam("maxPrice", maxPrice);
                    }
                    return uri.build();
                })
                .retrieve()
                .body(new ParameterizedTypeReference<List<ProductSummary>>() {
                });

        return products == null ? List.of() : products;
    }

    public ProductSummary product(Long id) {
        return restClient.get().uri("/api/products/{id}", id).retrieve().body(ProductSummary.class);
    }

    public com.ecommerce.supportai.dto.ReviewData reviews(Long productId) {
        return restClient.get().uri("/api/products/{id}/reviews", productId).retrieve()
                .body(com.ecommerce.supportai.dto.ReviewData.class);
    }
}
