package com.ecommerce.catalogservice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.ecommerce.catalogservice.dto.ReviewRequest;
import com.ecommerce.catalogservice.dto.ReviewResponse;
import com.ecommerce.catalogservice.dto.ReviewSummaryResponse;
import com.ecommerce.catalogservice.entity.Review;
import com.ecommerce.catalogservice.repository.ProductRepository;
import com.ecommerce.catalogservice.repository.ReviewRepository;

class ReviewServiceTest {

    private ReviewRepository reviews;
    private ProductRepository products;
    private PurchaseVerifier verifier;
    private ReviewService service;

    @BeforeEach
    void setUp() {
        reviews = mock(ReviewRepository.class);
        products = mock(ProductRepository.class);
        verifier = mock(PurchaseVerifier.class);
        service = new ReviewService(reviews, products, verifier);
        when(reviews.save(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void newReviewIsMarkedVerifiedWhenUserBoughtTheProduct() {
        when(products.existsById(5L)).thenReturn(true);
        when(reviews.findByProductIdAndUserId(5L, 9L)).thenReturn(Optional.empty());
        when(verifier.hasPurchased(9L, 5L)).thenReturn(true);

        ReviewResponse saved = service.upsert(5L, 9L,
                new ReviewRequest(5, " Great ", "  Loved it  ", null));

        assertThat(saved.verifiedPurchase()).isTrue();
        assertThat(saved.title()).isEqualTo("Great");
        assertThat(saved.comment()).isEqualTo("Loved it");
        assertThat(saved.authorName()).isEqualTo("Customer");
        assertThat(saved.mine()).isTrue();
    }

    @Test
    void postingAgainEditsTheExistingReview() {
        Review existing = new Review();
        existing.setId(1L);
        existing.setProductId(5L);
        existing.setUserId(9L);
        existing.setRating(2);
        when(products.existsById(5L)).thenReturn(true);
        when(reviews.findByProductIdAndUserId(5L, 9L)).thenReturn(Optional.of(existing));

        ReviewResponse saved = service.upsert(5L, 9L, new ReviewRequest(4, null, null, "Muskan"));

        assertThat(saved.id()).isEqualTo(1L);
        assertThat(saved.rating()).isEqualTo(4);
        assertThat(saved.verifiedPurchase()).isFalse();
        assertThat(saved.authorName()).isEqualTo("Muskan");
    }

    @Test
    void reviewForUnknownProductIsRejected() {
        when(products.existsById(404L)).thenReturn(false);

        assertThatThrownBy(() -> service.upsert(404L, 1L, new ReviewRequest(3, null, null, null)))
                .isInstanceOf(ResponseStatusException.class);
        verify(reviews, never()).save(any());
    }

    @Test
    void cannotDeleteSomeoneElsesReview() {
        Review other = new Review();
        other.setId(7L);
        other.setProductId(5L);
        other.setUserId(2L);
        when(reviews.findById(7L)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.delete(5L, 7L, 9L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("own review");
        verify(reviews, never()).delete(any());
    }

    @Test
    void summaryComputesAverageAndDistribution() {
        when(reviews.findByProductIdOrderByCreatedAtDesc(5L))
                .thenReturn(List.of(review(1L, 5), review(2L, 4), review(3L, 4)));

        ReviewSummaryResponse summary = service.getReviews(5L, 1L);

        assertThat(summary.count()).isEqualTo(3);
        assertThat(summary.average()).isEqualTo(4.3);
        assertThat(summary.distribution().get(4)).isEqualTo(2L);
        assertThat(summary.distribution().get(1)).isZero();
        assertThat(summary.reviews().get(0).mine()).isTrue();
    }

    @Test
    void emptyProductHasZeroAverage() {
        when(reviews.findByProductIdOrderByCreatedAtDesc(5L)).thenReturn(List.of());

        ReviewSummaryResponse summary = service.getReviews(5L, null);

        assertThat(summary.count()).isZero();
        assertThat(summary.average()).isZero();
    }

    private static Review review(Long userId, int rating) {
        Review r = new Review();
        r.setProductId(5L);
        r.setUserId(userId);
        r.setRating(rating);
        return r;
    }
}
