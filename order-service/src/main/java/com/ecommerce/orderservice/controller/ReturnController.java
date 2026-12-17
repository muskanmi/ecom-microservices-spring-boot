package com.ecommerce.orderservice.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.ecommerce.orderservice.dto.ReturnDecisionBody;
import com.ecommerce.orderservice.dto.ReturnRequestBody;
import com.ecommerce.orderservice.dto.ReturnResponse;
import com.ecommerce.orderservice.dto.TimelineStep;
import com.ecommerce.orderservice.repository.OrderRepository;
import com.ecommerce.orderservice.service.OrderTimelineBuilder;
import com.ecommerce.orderservice.service.ReturnService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class ReturnController {

    private final ReturnService returnService;
    private final OrderRepository orderRepository;

    @Value("${internal.service.key}")
    private String internalServiceKey;

    // ---------------- customer ----------------

    @GetMapping("/{orderId}/timeline")
    public List<TimelineStep> timeline(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long orderId) {
        return orderRepository.findByIdAndUserId(orderId, userId)
                .map(OrderTimelineBuilder::build)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }

    /** PDF invoice for the customer's own order (not available before payment). */
    @GetMapping("/{orderId}/invoice")
    public org.springframework.http.ResponseEntity<byte[]> invoice(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long orderId) {
        var order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        if (order.getStatus() == com.ecommerce.orderservice.entity.OrderStatus.PENDING_PAYMENT
                || order.getStatus() == com.ecommerce.orderservice.entity.OrderStatus.CANCELLED
                        && order.getPaymentStatus() != com.ecommerce.orderservice.entity.PaymentStatus.REFUNDED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "An invoice is only available for paid orders");
        }

        byte[] pdf = com.ecommerce.orderservice.service.InvoicePdfBuilder.build(order);
        return org.springframework.http.ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"invoice-" + order.getOrderNumber() + ".pdf\"")
                .contentType(org.springframework.http.MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PostMapping("/{orderId}/returns")
    @ResponseStatus(HttpStatus.CREATED)
    public ReturnResponse requestReturn(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long orderId,
            @Valid @RequestBody ReturnRequestBody body) {
        return returnService.request(userId, orderId, body.reason(), body.details());
    }

    @GetMapping("/{orderId}/returns")
    public List<ReturnResponse> returnsForOrder(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long orderId) {
        return returnService.forOrder(userId, orderId);
    }

    @GetMapping("/returns")
    public List<ReturnResponse> myReturns(@RequestHeader("X-User-Id") Long userId) {
        return returnService.mine(userId);
    }

    // ---------------- internal (seller-admin / platform admin) ----------------

    @GetMapping("/internal/returns")
    public List<ReturnResponse> allReturns(
            @RequestHeader("X-Internal-Service-Key") String key) {
        requireKey(key);
        return returnService.all();
    }

    @GetMapping("/internal/returns/seller")
    public List<ReturnResponse> sellerReturns(
            @RequestHeader("X-Internal-Service-Key") String key,
            @RequestParam Long sellerId) {
        requireKey(key);
        return returnService.forSeller(sellerId);
    }

    @PutMapping("/internal/returns/{returnId}/decision")
    public ReturnResponse decide(
            @RequestHeader("X-Internal-Service-Key") String key,
            @PathVariable Long returnId,
            @RequestParam(required = false) Long sellerId,
            @Valid @RequestBody ReturnDecisionBody body) {
        requireKey(key);
        return returnService.decide(returnId, sellerId, body.approve(), body.note());
    }

    private void requireKey(String key) {
        if (!internalServiceKey.equals(key)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Forbidden");
        }
    }
}
