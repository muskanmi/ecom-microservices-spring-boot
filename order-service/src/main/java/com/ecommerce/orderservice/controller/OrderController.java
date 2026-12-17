package com.ecommerce.orderservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.ecommerce.orderservice.dto.CouponValidationRequest;
import com.ecommerce.orderservice.dto.CouponValidationResponse;
import com.ecommerce.orderservice.dto.CreateOrderRequest;
import com.ecommerce.orderservice.dto.OrderResponse;
import com.ecommerce.orderservice.dto.UpdateOrderStatusRequest;
import com.ecommerce.orderservice.dto.UpdatePaymentStatusRequest;
import com.ecommerce.orderservice.dto.UpdateShippingInfoRequest;
import com.ecommerce.orderservice.entity.Coupon;
import com.ecommerce.orderservice.service.CouponService;
import com.ecommerce.orderservice.service.OrderService;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

        @Value("${internal.service.key}")
        private String internalServiceKey;

        private final OrderService orderService;
        private final CouponService couponService;

        @PostMapping
        public ResponseEntity<OrderResponse> createOrder(
                        @RequestHeader("X-User-Id") Long userId,
                        @Valid @RequestBody CreateOrderRequest request) {

                return ResponseEntity.ok(
                                orderService.createOrder(
                                                userId,
                                                request));
        }

        @GetMapping
        public ResponseEntity<List<OrderResponse>> getUserOrders(
                        @RequestHeader("X-User-Id") Long userId) {

                return ResponseEntity.ok(
                                orderService.getUserOrders(userId));
        }

        @GetMapping("/{orderId}")
        public ResponseEntity<OrderResponse> getOrderById(
                        @RequestHeader("X-User-Id") Long userId,
                        @PathVariable Long orderId) {

                return ResponseEntity.ok(
                                orderService.getOrderById(
                                                orderId,
                                                userId));
        }

        @PostMapping("/{orderId}/cancel")
        public ResponseEntity<OrderResponse> cancelOrder(
                        @RequestHeader("X-User-Id") Long userId,
                        @PathVariable Long orderId) {

                return ResponseEntity.ok(
                                orderService.cancelOrder(
                                                orderId,
                                                userId));
        }

        @PutMapping("/internal/{orderId}/payment-status")
        public ResponseEntity<OrderResponse> updatePaymentStatus(
                        @PathVariable Long orderId,
                        @RequestBody UpdatePaymentStatusRequest request,
                        @RequestHeader("X-Internal-Service-Key") String serviceKey) {

                if (!internalServiceKey.equals(serviceKey)) {
                        return ResponseEntity.status(403).build();
                }

                return ResponseEntity.ok(
                                orderService.updatePaymentStatus(
                                                orderId,
                                                request.getPaymentStatus()));
        }

        @PutMapping("/internal/{orderId}/status")
        public ResponseEntity<OrderResponse> updateOrderStatus(
                        @PathVariable Long orderId,
                        @Valid @RequestBody UpdateOrderStatusRequest request,
                        @RequestHeader("X-Internal-Service-Key") String serviceKey) {

                if (!internalServiceKey.equals(serviceKey)) {
                        return ResponseEntity
                                        .status(403)
                                        .build();
                }

                return ResponseEntity.ok(
                                orderService.updateOrderStatus(
                                                orderId,
                                                request.getStatus()));
        }

        @PutMapping("/internal/{orderId}/shipping")
        public ResponseEntity<OrderResponse> updateShippingInfo(
                        @PathVariable Long orderId,
                        @Valid @RequestBody UpdateShippingInfoRequest request,
                        @RequestHeader("X-Internal-Service-Key") String serviceKey) {

                if (!internalServiceKey.equals(serviceKey)) {
                        return ResponseEntity.status(403).build();
                }

                return ResponseEntity.ok(
                                orderService.updateShippingInfo(
                                                orderId,
                                                request));
        }

        /** Used by catalog-service to mark reviews as "verified purchase". */
        @GetMapping("/internal/purchased")
        public ResponseEntity<java.util.Map<String, Boolean>> hasPurchased(
                        @RequestHeader("X-Internal-Service-Key") String serviceKey,
                        @RequestParam Long userId,
                        @RequestParam Long productId) {

                if (!internalServiceKey.equals(serviceKey)) {
                        return ResponseEntity.status(403).build();
                }

                return ResponseEntity.ok(java.util.Map.of(
                                "purchased",
                                orderService.hasDeliveredPurchase(userId, productId)));
        }

        @GetMapping("/internal/admin")
        public ResponseEntity<List<OrderResponse>> getAllOrdersForAdmin(
                        @RequestHeader("X-Internal-Service-Key") String serviceKey) {

                if (!internalServiceKey.equals(serviceKey)) {
                        return ResponseEntity.status(403).build();
                }

                return ResponseEntity.ok(
                                orderService.getAllOrdersForAdmin());
        }

        @GetMapping("/internal/admin/{orderId}")
        public ResponseEntity<OrderResponse> getOrderForAdmin(
                        @PathVariable Long orderId,
                        @RequestHeader("X-Internal-Service-Key") String serviceKey) {

                if (!internalServiceKey.equals(serviceKey)) {
                        return ResponseEntity.status(403).build();
                }

                return ResponseEntity.ok(
                                orderService.getOrderForAdmin(orderId));
        }

        @GetMapping("/internal/seller")
        public ResponseEntity<List<OrderResponse>> getOrdersForSeller(
                        @RequestParam Long sellerId,
                        @RequestHeader("X-Internal-Service-Key") String serviceKey) {

                if (!internalServiceKey.equals(serviceKey)) {
                        return ResponseEntity.status(403).build();
                }

                return ResponseEntity.ok(
                                orderService.getOrdersForSeller(sellerId));
        }

        @GetMapping("/internal/seller/{orderId}")
        public ResponseEntity<OrderResponse> getOrderForSeller(
                        @PathVariable Long orderId,
                        @RequestParam Long sellerId,
                        @RequestHeader("X-Internal-Service-Key") String serviceKey) {

                if (!internalServiceKey.equals(serviceKey)) {
                        return ResponseEntity.status(403).build();
                }

                return ResponseEntity.ok(
                                orderService.getOrderForSeller(orderId, sellerId));
        }

        @PutMapping("/internal/seller/{orderId}/status")
        public ResponseEntity<OrderResponse> updateSellerOrderStatus(
                        @PathVariable Long orderId,
                        @RequestParam Long sellerId,
                        @Valid @RequestBody UpdateOrderStatusRequest request,
                        @RequestHeader("X-Internal-Service-Key") String serviceKey) {

                if (!internalServiceKey.equals(serviceKey)) {
                        return ResponseEntity.status(403).build();
                }

                return ResponseEntity.ok(
                                orderService.updateOrderStatusForSeller(
                                                orderId, sellerId, request.getStatus()));
        }

        @PutMapping("/internal/seller/{orderId}/shipping")
        public ResponseEntity<OrderResponse> updateSellerShippingInfo(
                        @PathVariable Long orderId,
                        @RequestParam Long sellerId,
                        @Valid @RequestBody UpdateShippingInfoRequest request,
                        @RequestHeader("X-Internal-Service-Key") String serviceKey) {

                if (!internalServiceKey.equals(serviceKey)) {
                        return ResponseEntity.status(403).build();
                }

                return ResponseEntity.ok(
                                orderService.updateShippingInfoForSeller(
                                                orderId, sellerId, request));
        }

        @PostMapping("/coupons/validate")
        public ResponseEntity<CouponValidationResponse> validateCoupon(
                        @Valid @RequestBody CouponValidationRequest request) {

                return ResponseEntity.ok(
                                couponService.validateCoupon(
                                                request.getCode(),
                                                request.getSubtotal()));
        }

        @GetMapping("/coupons/available/count")
        public ResponseEntity<Long> getAvailableCouponCount() {
                return ResponseEntity.ok(
                                couponService.getAvailableCouponCount());
        }

        @GetMapping("/coupons/available")
        public ResponseEntity<List<Coupon>> getAvailableCoupons() {
                return ResponseEntity.ok(
                                couponService.getAvailableCoupons());
        }

}
