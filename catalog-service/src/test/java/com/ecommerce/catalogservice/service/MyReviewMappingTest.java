package com.ecommerce.catalogservice.service;

import com.ecommerce.catalogservice.dto.MyReviewResponse;
import com.ecommerce.catalogservice.entity.Product;
import com.ecommerce.catalogservice.entity.ProductImage;
import com.ecommerce.catalogservice.entity.Review;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MyReviewMappingTest {

    private static Review review() {
        Review review = new Review();
        review.setId(3L);
        review.setProductId(9L);
        review.setUserId(1L);
        review.setRating(4);
        review.setTitle("Great");
        review.setComment("Fits well");
        review.setVerifiedPurchase(true);
        return review;
    }

    private static ProductImage image(String url, Integer order) {
        ProductImage image = new ProductImage();
        image.setImageUrl(url);
        image.setDisplayOrder(order);
        return image;
    }

    @Test
    void usesFirstImageByDisplayOrder() {
        Product product = new Product();
        product.setId(9L);
        product.setName("Sparx Running Shoes");
        product.setImages(List.of(image("https://cdn/second.jpg", 2), image("https://cdn/first.jpg", 1)));

        MyReviewResponse response = ReviewService.toMyReview(review(), product);

        assertEquals("Sparx Running Shoes", response.productName());
        assertEquals("https://cdn/first.jpg", response.productImage());
        assertEquals(4, response.rating());
        assertEquals(true, response.verifiedPurchase());
    }

    @Test
    void deletedProductStillMapsWithoutImage() {
        MyReviewResponse response = ReviewService.toMyReview(review(), null);

        assertEquals("Product no longer available", response.productName());
        assertNull(response.productImage());
    }
}
