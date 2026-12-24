package com.ecommerce.catalogservice.controller;

import java.util.Arrays;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.ecommerce.catalogservice.dto.MyReviewResponse;
import com.ecommerce.catalogservice.dto.RatingSummary;
import com.ecommerce.catalogservice.dto.ReviewRequest;
import com.ecommerce.catalogservice.dto.ReviewResponse;
import com.ecommerce.catalogservice.dto.ReviewSummaryResponse;
import com.ecommerce.catalogservice.service.ReviewService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    /** Public. X-User-Id is only present when the caller is logged in (used for the "mine" flag). */
    @GetMapping("/{productId}/reviews")
    public ReviewSummaryResponse getReviews(
            @PathVariable Long productId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        return reviewService.getReviews(productId, userId);
    }

    /** Reviews written by the logged-in customer. */
    @GetMapping("/reviews/mine")
    public List<MyReviewResponse> myReviews(@RequestHeader("X-User-Id") Long userId) {
        return reviewService.getMyReviews(userId);
    }

    @PostMapping("/{productId}/reviews")
    public ResponseEntity<ReviewResponse> addOrUpdate(
            @PathVariable Long productId,
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.upsert(productId, userId, request));
    }

    @DeleteMapping("/{productId}/reviews/{reviewId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long productId,
            @PathVariable Long reviewId,
            @RequestHeader("X-User-Id") Long userId) {
        reviewService.delete(productId, reviewId, userId);
        return ResponseEntity.noContent().build();
    }

    /** Public batch endpoint for star ratings on product cards: /api/products/ratings?ids=1,2,3 */
    @GetMapping("/ratings")
    public List<RatingSummary> ratings(@RequestParam String ids) {
        List<Long> parsed = Arrays.stream(ids.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .limit(100)
                .map(Long::valueOf)
                .toList();
        return reviewService.ratingsFor(parsed);
    }
}
