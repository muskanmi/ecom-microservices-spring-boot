package com.ecommerce.catalogservice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.ecommerce.catalogservice.entity.Product;
import com.ecommerce.catalogservice.repository.CategoryRepository;
import com.ecommerce.catalogservice.repository.ProductImageRepository;
import com.ecommerce.catalogservice.repository.ProductRepository;
import com.ecommerce.catalogservice.storage.ImageStorage;

class SuggestionsTest {

    private final ProductRepository products = mock(ProductRepository.class);
    private final ProductService service = new ProductService(
            products, mock(ProductImageRepository.class), mock(CategoryRepository.class),
            mock(ImageStorage.class));

    private static Product named(String name) {
        Product p = new Product();
        p.setName(name);
        return p;
    }

    @Test
    void shortQueriesDoNotHitTheDatabase() {
        assertThat(service.suggestNames("h")).isEmpty();
        assertThat(service.suggestNames(null)).isEmpty();
        verifyNoInteractions(products);
    }

    @Test
    void returnsDistinctMatchingNames() {
        when(products.findTop8ByActiveTrueAndNameContainingIgnoreCaseOrderByNameAsc(anyString()))
                .thenReturn(List.of(named("Handbag"), named("Handbag"), named("Handwash")));

        assertThat(service.suggestNames("  han ")).containsExactly("Handbag", "Handwash");
        verify(products).findTop8ByActiveTrueAndNameContainingIgnoreCaseOrderByNameAsc("han");
    }
}
