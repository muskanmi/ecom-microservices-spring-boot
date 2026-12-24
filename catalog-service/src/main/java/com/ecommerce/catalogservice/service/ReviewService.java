package com.ecommerce.catalogservice.service;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ecommerce.catalogservice.dto.MyReviewResponse;
import com.ecommerce.catalogservice.dto.RatingSummary;
import com.ecommerce.catalogservice.dto.ReviewRequest;
import com.ecommerce.catalogservice.dto.ReviewResponse;
import com.ecommerce.catalogservice.dto.ReviewSummaryResponse;
import com.ecommerce.catalogservice.entity.Product;
import com.ecommerce.catalogservice.entity.ProductImage;
import com.ecommerce.catalogservice.entity.Review;
import com.ecommerce.catalogservice.repository.ProductRepository;
import com.ecommerce.catalogservice.repository.ReviewRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final PurchaseVerifier purchaseVerifier;

    @Transactional(readOnly = true)
    public ReviewSummaryResponse getReviews(Long productId, Long viewerId) {
        List<Review> reviews = reviewRepository.findByProductIdOrderByCreatedAtDesc(productId);

        Map<Integer, Long> distribution = new TreeMap<>();
        for (int star = 5; star >= 1; star--) {
            distribution.put(star, 0L);
        }
        double sum = 0;
        for (Review r : reviews) {
            distribution.merge(r.getRating(), 1L, Long::sum);
            sum += r.getRating();
        }
        double average = reviews.isEmpty() ? 0 : round1(sum / reviews.size());

        return new ReviewSummaryResponse(
                productId,
                average,
                reviews.size(),
                distribution,
                reviews.stream().map(r -> toResponse(r, viewerId)).toList());
    }

    /** One review per user per product: posting again edits the existing one. */
    @Transactional
    public ReviewResponse upsert(Long productId, Long userId, ReviewRequest request) {
        if (!productRepository.existsById(productId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
        }

        Review review = reviewRepository.findByProductIdAndUserId(productId, userId)
                .orElseGet(() -> {
                    Review fresh = new Review();
                    fresh.setProductId(productId);
                    fresh.setUserId(userId);
                    return fresh;
                });

        review.setRating(request.rating());
        review.setTitle(clean(request.title()));
        review.setComment(clean(request.comment()));
        String name = clean(request.authorName());
        review.setAuthorName(name == null ? "Customer" : name);
        review.setVerifiedPurchase(purchaseVerifier.hasPurchased(userId, productId));

        return toResponse(reviewRepository.save(review), userId);
    }

    @Transactional
    public void delete(Long productId, Long reviewId, Long userId) {
        Review review = reviewRepository.findById(reviewId)
                .filter(r -> r.getProductId().equals(productId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found"));
        if (!review.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only delete your own review");
        }
        reviewRepository.delete(review);
    }

    /** Everything this customer has reviewed, newest first, with product name and image. */
    @Transactional(readOnly = true)
    public List<MyReviewResponse> getMyReviews(Long userId) {
        List<Review> reviews = reviewRepository.findByUserIdOrderByUpdatedAtDesc(userId);
        if (reviews.isEmpty()) {
            return List.of();
        }

        Map<Long, Product> products = new HashMap<>();
        productRepository
                .findAllById(reviews.stream().map(Review::getProductId).distinct().toList())
                .forEach(product -> products.put(product.getId(), product));

        return reviews.stream()
                .map(review -> toMyReview(review, products.get(review.getProductId())))
                .toList();
    }

    static MyReviewResponse toMyReview(Review review, Product product) {
        String image = product == null || product.getImages() == null
                ? null
                : product.getImages().stream()
                        .filter(img -> img.getImageUrl() != null)
                        .min(Comparator.comparing(
                                img -> img.getDisplayOrder() == null ? Integer.MAX_VALUE : img.getDisplayOrder()))
                        .map(ProductImage::getImageUrl)
                        .orElse(null);

        return new MyReviewResponse(
                review.getId(), review.getProductId(),
                product == null ? "Product no longer available" : product.getName(),
                image, review.getRating(), review.getTitle(), review.getComment(),
                review.isVerifiedPurchase(), review.getCreatedAt(), review.getUpdatedAt());
    }

    @Transactional(readOnly = true)
    public List<RatingSummary> ratingsFor(Collection<Long> productIds) {
        if (productIds.isEmpty()) {
            return List.of();
        }
        Map<Long, RatingSummary> found = new HashMap<>();
        for (Object[] row : reviewRepository.aggregateByProductIds(productIds)) {
            Long id = (Long) row[0];
            found.put(id, new RatingSummary(id, round1(((Number) row[1]).doubleValue()),
                    ((Number) row[2]).longValue()));
        }
        return productIds.stream()
                .map(id -> found.getOrDefault(id, new RatingSummary(id, 0, 0)))
                .toList();
    }

    private ReviewResponse toResponse(Review r, Long viewerId) {
        return new ReviewResponse(
                r.getId(), r.getProductId(), r.getAuthorName(), r.getRating(),
                r.getTitle(), r.getComment(), r.isVerifiedPurchase(),
                viewerId != null && viewerId.equals(r.getUserId()),
                r.getCreatedAt());
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private static String clean(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
