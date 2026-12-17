package com.ecommerce.orderservice.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ecommerce.orderservice.client.PaymentClient;
import com.ecommerce.orderservice.dto.ReturnResponse;
import com.ecommerce.orderservice.entity.Order;
import com.ecommerce.orderservice.entity.OrderStatus;
import com.ecommerce.orderservice.entity.PaymentStatus;
import com.ecommerce.orderservice.entity.ReturnRequest;
import com.ecommerce.orderservice.entity.ReturnStatus;
import com.ecommerce.orderservice.repository.OrderRepository;
import com.ecommerce.orderservice.repository.ReturnRequestRepository;

import lombok.RequiredArgsConstructor;

/** Customer return requests; the seller (or admin) approves with a refund or rejects. */
@Service
@RequiredArgsConstructor
public class ReturnService {

    private final OrderRepository orderRepository;
    private final ReturnRequestRepository returnRepository;
    private final PaymentClient paymentClient;

    @Value("${internal.service.key}")
    private String internalServiceKey;

    @Value("${returns.window-days:7}")
    private int windowDays;

    @Transactional
    public ReturnResponse request(Long userId, Long orderId, String reason, String details) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        assertEligible(order, LocalDateTime.now());

        if (returnRepository.existsByOrderIdAndStatusIn(orderId,
                Set.of(ReturnStatus.REQUESTED, ReturnStatus.REFUNDED))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A return request already exists for this order");
        }

        ReturnRequest request = new ReturnRequest();
        request.setOrderId(orderId);
        request.setUserId(userId);
        request.setReason(reason.trim());
        request.setDetails(details == null || details.isBlank() ? null : details.trim());

        return ReturnResponse.from(returnRepository.save(request));
    }

    /** Only delivered and paid orders can be returned, inside the return window. */
    void assertEligible(Order order, LocalDateTime now) {
        if (order.getStatus() != OrderStatus.DELIVERED || order.getPaymentStatus() != PaymentStatus.PAID) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only delivered and paid orders can be returned");
        }
        LocalDateTime deliveredAt = order.getUpdatedAt() != null ? order.getUpdatedAt() : order.getCreatedAt();
        if (deliveredAt.plusDays(windowDays).isBefore(now)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The " + windowDays + "-day return window has passed");
        }
    }

    @Transactional(readOnly = true)
    public List<ReturnResponse> mine(Long userId) {
        return returnRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(ReturnResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ReturnResponse> forOrder(Long userId, Long orderId) {
        orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        return returnRepository.findByOrderIdOrderByCreatedAtDesc(orderId).stream()
                .map(ReturnResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ReturnResponse> forSeller(Long sellerId) {
        return returnRepository.findForSeller(sellerId).stream().map(ReturnResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ReturnResponse> all() {
        return returnRepository.findAllByOrderByCreatedAtDesc().stream().map(ReturnResponse::from).toList();
    }

    /**
     * Approve (refund the payment) or reject a request.
     * sellerId is null for platform admins; for sellers the order must contain one of their items.
     */
    @Transactional
    public ReturnResponse decide(Long returnId, Long sellerId, boolean approve, String note) {
        ReturnRequest request = returnRepository.findById(returnId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Return request not found"));

        if (request.getStatus() != ReturnStatus.REQUESTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This request was already decided");
        }

        Order order = orderRepository.findById(request.getOrderId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        if (sellerId != null && order.getItems().stream().noneMatch(i -> sellerId.equals(i.getSellerId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This return is not for your products");
        }

        request.setDecisionNote(note == null || note.isBlank() ? null : note.trim());
        request.setDecidedAt(LocalDateTime.now());

        if (approve) {
            try {
                paymentClient.refundPayment(order.getId(), internalServiceKey);
            } catch (RuntimeException e) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "The refund could not be processed. Please try again.");
            }
            order.setPaymentStatus(PaymentStatus.REFUNDED);
            orderRepository.save(order);
            request.setStatus(ReturnStatus.REFUNDED);
            request.setRefundAmount(order.getTotalAmount());
        } else {
            request.setStatus(ReturnStatus.REJECTED);
        }

        return ReturnResponse.from(returnRepository.save(request));
    }
}
