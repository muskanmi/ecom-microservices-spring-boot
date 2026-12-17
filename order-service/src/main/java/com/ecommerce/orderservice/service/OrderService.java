package com.ecommerce.orderservice.service;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ecommerce.orderservice.client.CatalogStockClient;
import com.ecommerce.orderservice.client.NotificationClient;
import com.ecommerce.orderservice.client.PaymentClient;
import com.ecommerce.orderservice.dto.CartDetailsResponse;
import com.ecommerce.orderservice.dto.CartItemDetailResponse;
import com.ecommerce.orderservice.dto.CatalogProductImageResponse;
import com.ecommerce.orderservice.dto.CatalogProductResponse;
import com.ecommerce.orderservice.dto.CatalogStockDeductionItemRequest;
import com.ecommerce.orderservice.dto.CatalogStockDeductionRequest;
import com.ecommerce.orderservice.dto.CreateOrderRequest;
import com.ecommerce.orderservice.dto.CouponValidationResponse;
import com.ecommerce.orderservice.dto.OrderItemResponse;
import com.ecommerce.orderservice.dto.OrderResponse;
import com.ecommerce.orderservice.dto.PaymentRefundResponse;
import com.ecommerce.orderservice.dto.SendEmailRequest;
import com.ecommerce.orderservice.dto.ShippingAddressRequest;
import com.ecommerce.orderservice.dto.ShippingAddressResponse;
import com.ecommerce.orderservice.dto.UpdateShippingInfoRequest;
import com.ecommerce.orderservice.entity.Order;
import com.ecommerce.orderservice.entity.OrderItem;
import com.ecommerce.orderservice.entity.OrderStatus;
import com.ecommerce.orderservice.entity.PaymentStatus;
import com.ecommerce.orderservice.entity.ShippingAddress;
import com.ecommerce.orderservice.exception.InsufficientStockException;
import com.ecommerce.orderservice.repository.OrderRepository;

import feign.FeignException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartService cartService;
    private final CouponService couponService;
    private final CatalogStockClient catalogStockClient;
    private final PaymentClient paymentClient;
    private final NotificationClient notificationClient;

    @Value("${internal.service.key}")
    private String internalServiceKey;

    @Transactional
    public OrderResponse createOrder(
            Long userId,
            CreateOrderRequest request) {

        CartDetailsResponse cart = cartService.getCartDetails(userId);

        if (cart == null ||
                cart.getItems() == null ||
                cart.getItems().isEmpty()) {

            throw new RuntimeException("Cart is empty");
        }

        BigDecimal subtotal = BigDecimal.ZERO;

        Order order = Order.builder()
                .userId(userId)
                .customerEmail(request.getCustomerEmail())
                .orderNumber(generateOrderNumber())
                .discount(BigDecimal.ZERO)
                .shippingFee(BigDecimal.ZERO)
                .status(OrderStatus.PENDING_PAYMENT)
                .paymentStatus(PaymentStatus.PENDING)
                .shippingAddress(
                        mapShippingAddress(
                                request.getShippingAddress()))
                .build();

        for (CartItemDetailResponse cartItem : cart.getItems()) {

            CatalogProductResponse product = cartItem.getProduct();

            if (product == null) {
                throw new RuntimeException(
                        "Product information not available");
            }

            if (product.getPrice() == null) {
                throw new RuntimeException(
                        "Product price not available");
            }

            int quantity = cartItem.getQuantity();

            if (quantity <= 0) {
                throw new RuntimeException(
                        "Invalid cart quantity");
            }

            if (product.getStock() == null ||
                    quantity > product.getStock()) {

                throw new InsufficientStockException(
                        "Only " +
                                product.getStock() +
                                " items are available for " +
                                product.getName());
            }

            BigDecimal itemTotal = product.getPrice()
                    .multiply(
                            BigDecimal.valueOf(quantity))
                    .setScale(
                            2,
                            RoundingMode.HALF_UP);

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .productId(product.getId())
                    .sellerId(product.getSellerId())
                    .productName(product.getName())
                    .productImage(
                            getPrimaryImage(product))
                    .quantity(quantity)
                    .price(product.getPrice())
                    .totalPrice(itemTotal)
                    .build();

            order.getItems().add(orderItem);

            subtotal = subtotal.add(itemTotal);
        }

        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);

        BigDecimal discount = BigDecimal.ZERO;
        String appliedCouponCode = null;

        if (request.getCouponCode() != null
                && !request.getCouponCode().isBlank()) {

            // Always validate and calculate the discount on the server.
            // Never trust the discount or total displayed by the frontend.
            CouponValidationResponse couponValidation = couponService.validateCoupon(
                    request.getCouponCode(),
                    subtotal);

            discount = couponValidation.getDiscount();
            appliedCouponCode = couponValidation.getCode();
        }

        BigDecimal shippingFee = BigDecimal.ZERO;

        BigDecimal totalAmount = subtotal
                .subtract(discount)
                .add(shippingFee)
                .max(BigDecimal.ZERO)
                .setScale(
                        2,
                        RoundingMode.HALF_UP);

        order.setSubtotal(subtotal);
        order.setDiscount(discount);
        order.setCouponCode(appliedCouponCode);
        order.setShippingFee(shippingFee);
        order.setTotalAmount(totalAmount);

        Order savedOrder = orderRepository.save(order);

        return mapToResponse(savedOrder);
    }

    @Transactional
    public OrderResponse getOrderById(
            Long orderId,
            Long userId) {

        Order order = orderRepository
                .findByIdAndUserId(orderId, userId)
                .orElseThrow(
                        () -> new RuntimeException(
                                "Order not found"));

        return mapToResponse(order);
    }

    @Transactional
    public OrderResponse cancelOrder(
            Long orderId,
            Long userId) {

        System.out.println(
                "===== CUSTOMER ORDER CANCELLATION =====");

        System.out.println(
                "Order ID: " + orderId);

        System.out.println(
                "User ID: " + userId);

        /*
         * ---------------------------------------------------------
         * FIND ORDER BELONGING TO THIS USER
         * ---------------------------------------------------------
         */
        Order order = orderRepository
                .findByIdAndUserId(orderId, userId)
                .orElseThrow(
                        () -> new RuntimeException(
                                "Order not found"));

        System.out.println(
                "Current order status: "
                        + order.getStatus());

        System.out.println(
                "Current payment status: "
                        + order.getPaymentStatus());

        /*
         * ---------------------------------------------------------
         * ALREADY CANCELLED
         * ---------------------------------------------------------
         */
        if (order.getStatus() == OrderStatus.CANCELLED) {

            throw new RuntimeException(
                    "Order is already cancelled");
        }

        /*
         * ---------------------------------------------------------
         * CASE 1:
         *
         * Payment is still pending.
         *
         * No Stripe refund is required.
         * ---------------------------------------------------------
         */
        if (order.getStatus() == OrderStatus.PENDING_PAYMENT
                && order.getPaymentStatus() == PaymentStatus.PENDING) {

            order.setStatus(
                    OrderStatus.CANCELLED);

            order.setPaymentStatus(
                    PaymentStatus.CANCELLED);

            Order savedOrder = orderRepository.save(order);

            System.out.println(
                    "===== PENDING ORDER CANCELLED =====");

            return mapToResponse(savedOrder);
        }

        /*
         * ---------------------------------------------------------
         * CASE 2:
         *
         * Order is already paid.
         *
         * Refund payment through Payment Service.
         * ---------------------------------------------------------
         */
        if (order.getStatus() == OrderStatus.CONFIRMED
                && order.getPaymentStatus() == PaymentStatus.PAID) {

            System.out.println(
                    "===== PAID ORDER CANCELLATION =====");

            /*
             * 1. Refund Stripe payment
             */
            PaymentRefundResponse refundResponse = paymentClient.refundPayment(
                    orderId,
                    internalServiceKey);

            System.out.println(
                    "Payment refund status: "
                            + refundResponse.getPaymentStatus());

            System.out.println(
                    "Stripe refund ID: "
                            + refundResponse.getStripeRefundId());

            /*
             * 2. Build stock restoration request
             * from the order's stored items.
             */
            List<CatalogStockDeductionItemRequest> stockItems = order.getItems()
                    .stream()
                    .map(item -> new CatalogStockDeductionItemRequest(
                            item.getProductId(),
                            item.getQuantity()))
                    .toList();

            CatalogStockDeductionRequest stockRequest = new CatalogStockDeductionRequest(
                    stockItems);

            System.out.println(
                    "===== STOCK RESTORATION REQUEST =====");

            stockItems.forEach(item -> System.out.println(
                    "Product ID: "
                            + item.getProductId()
                            + ", Quantity: "
                            + item.getQuantity()));

            /*
             * 3. Restore stock
             */
            catalogStockClient.restoreStock(
                    stockRequest,
                    internalServiceKey);

            System.out.println(
                    "===== STOCK RESTORATION SUCCESS =====");

            /*
             * 4. Update order
             */
            order.setStatus(
                    OrderStatus.CANCELLED);

            order.setPaymentStatus(
                    PaymentStatus.REFUNDED);

            Order savedOrder = orderRepository.save(order);

            System.out.println(
                    "===== PAID ORDER CANCELLED SUCCESSFULLY =====");

            System.out.println(
                    "Order status: "
                            + savedOrder.getStatus());

            System.out.println(
                    "Payment status: "
                            + savedOrder.getPaymentStatus());

            return mapToResponse(savedOrder);
        }

        /*
         * ---------------------------------------------------------
         * Any other state cannot be cancelled.
         * ---------------------------------------------------------
         */
        throw new RuntimeException(
                "This order cannot be cancelled at this stage.");
    }

    @Transactional
    public boolean hasDeliveredPurchase(Long userId, Long productId) {
        return orderRepository.hasDeliveredPurchase(userId, productId);
    }

    public List<OrderResponse> getUserOrders(
            Long userId) {

        return orderRepository
                .findAllByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public OrderResponse updatePaymentStatus(
            Long orderId,
            String paymentStatus) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        System.out.println(
                "===== PAYMENT STATUS UPDATE =====");

        System.out.println(
                "Order ID: " + order.getId());

        System.out.println(
                "Current order payment status: "
                        + order.getPaymentStatus());

        System.out.println(
                "Requested payment status: "
                        + paymentStatus);

        PaymentStatus newPaymentStatus;

        try {

            newPaymentStatus = PaymentStatus.valueOf(
                    paymentStatus.toUpperCase());

        } catch (IllegalArgumentException e) {

            throw new RuntimeException(
                    "Invalid payment status: "
                            + paymentStatus);
        }

        /*
         * Idempotency:
         *
         * Stripe can send the same webhook more than once.
         * If this order is already PAID, don't deduct stock again.
         */
        if (order.getPaymentStatus() == PaymentStatus.PAID
                && newPaymentStatus == PaymentStatus.PAID) {

            System.out.println(
                    "ORDER ALREADY PAID -> SKIPPING STOCK DEDUCTION");

            return mapToResponse(order);
        }

        /*
         * Successful Stripe payment.
         */
        if (newPaymentStatus == PaymentStatus.PAID) {

            /*
             * Build stock deduction request from the
             * order's stored items.
             */
            List<CatalogStockDeductionItemRequest> stockItems = order.getItems()
                    .stream()
                    .map(item -> new CatalogStockDeductionItemRequest(
                            item.getProductId(),
                            item.getQuantity()))
                    .toList();

            System.out.println(
                    "===== STOCK DEDUCTION REQUEST =====");

            stockItems.forEach(item -> System.out.println(
                    "Product ID: "
                            + item.getProductId()
                            + ", Quantity: "
                            + item.getQuantity()));

            CatalogStockDeductionRequest stockRequest = new CatalogStockDeductionRequest(
                    stockItems);

            /*
             * Deduct stock before confirming the order.
             */
            try {

                catalogStockClient.deductStock(
                        stockRequest,
                        internalServiceKey);

                System.out.println(
                        "===== STOCK DEDUCTION SUCCESS =====");

            } catch (FeignException.Conflict e) {

                /*
                 * Catalog Service returns 409 when there
                 * isn't enough stock.
                 */
                System.out.println(
                        "===== INSUFFICIENT STOCK =====");

                System.out.println(
                        "Catalog Service returned 409 Conflict");

                throw new InsufficientStockException(
                        "Insufficient stock for one or more products in this order.");
            }

            /*
             * Stock deduction succeeded.
             */
            order.setPaymentStatus(
                    PaymentStatus.PAID);

            order.setStatus(
                    OrderStatus.CONFIRMED);

            /*
             * Clear cart only after successful payment
             * AND successful stock deduction.
             */
            cartService.clearCart(
                    order.getUserId());
        }

        /*
         * Payment cancelled.
         */
        else if (newPaymentStatus == PaymentStatus.CANCELLED) {

            order.setPaymentStatus(
                    PaymentStatus.CANCELLED);

            order.setStatus(
                    OrderStatus.CANCELLED);
        }

        /*
         * Payment refunded.
         */
        else if (newPaymentStatus == PaymentStatus.REFUNDED) {

            System.out.println(
                    "===== REFUND RECEIVED FROM PAYMENT SERVICE =====");

            System.out.println(
                    "Order ID: " + order.getId());

            order.setPaymentStatus(
                    PaymentStatus.REFUNDED);

            order.setStatus(
                    OrderStatus.CANCELLED);

            System.out.println(
                    "Order payment status set to REFUNDED");

            System.out.println(
                    "Order status set to CANCELLED");
        }

        /*
         * Any other payment status.
         */
        else {

            order.setPaymentStatus(
                    newPaymentStatus);
        }

        Order savedOrder = orderRepository.save(order);

        return mapToResponse(savedOrder);
    }

    @Transactional
    public OrderResponse updateOrderStatus(
            Long orderId,
            String requestedStatus) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        OrderStatus newStatus;

        try {

            newStatus = OrderStatus.valueOf(
                    requestedStatus
                            .trim()
                            .toUpperCase());

        } catch (IllegalArgumentException e) {

            throw new RuntimeException(
                    "Invalid order status: "
                            + requestedStatus);
        }

        /*
         * ---------------------------------------------------------
         * IDEMPOTENCY
         * ---------------------------------------------------------
         *
         * If the order already has the requested status,
         * do nothing and return the existing order.
         *
         * This also prevents duplicate notification emails.
         */
        if (order.getStatus() == newStatus) {
            return mapToResponse(order);
        }

        /*
         * ---------------------------------------------------------
         * VALID STATUS TRANSITIONS
         * ---------------------------------------------------------
         *
         * CONFIRMED -> SHIPPED
         * SHIPPED -> OUT_FOR_DELIVERY
         * OUT_FOR_DELIVERY -> DELIVERED
         */
        boolean validTransition = (order.getStatus() == OrderStatus.CONFIRMED
                && newStatus == OrderStatus.SHIPPED)

                || (order.getStatus() == OrderStatus.SHIPPED
                        && newStatus == OrderStatus.OUT_FOR_DELIVERY)

                || (order.getStatus() == OrderStatus.OUT_FOR_DELIVERY
                        && newStatus == OrderStatus.DELIVERED);

        if (!validTransition) {

            throw new RuntimeException(
                    "Invalid order status transition: "
                            + order.getStatus()
                            + " -> "
                            + newStatus);
        }

        /*
         * ---------------------------------------------------------
         * PAYMENT VALIDATION
         * ---------------------------------------------------------
         *
         * An order must be paid before it can be shipped.
         */
        if (newStatus == OrderStatus.SHIPPED
                && order.getPaymentStatus() != PaymentStatus.PAID) {

            throw new RuntimeException(
                    "Only paid orders can be shipped.");
        }

        /*
         * ---------------------------------------------------------
         * UPDATE ORDER STATUS
         * ---------------------------------------------------------
         */
        order.setStatus(newStatus);

        /*
         * Save first.
         *
         * Only send the notification after the order status
         * has been successfully persisted.
         */
        Order savedOrder = orderRepository.save(order);

        /*
         * ---------------------------------------------------------
         * SEND CUSTOMER NOTIFICATION
         * ---------------------------------------------------------
         *
         * Notification failure is handled inside
         * sendOrderStatusNotification(), so an email problem
         * will not break the order-status update.
         */
        sendOrderStatusNotification(
                savedOrder,
                newStatus);

        return mapToResponse(savedOrder);
    }

    private void sendOrderStatusNotification(
            Order order,
            OrderStatus status) {

        String customerEmail = order.getCustomerEmail();

        if (customerEmail == null || customerEmail.isBlank()) {
            System.out.println(
                    "Order status notification skipped: customer email is missing.");
            return;
        }

        String subject;
        String message;

        String expectedDelivery = order.getExpectedDeliveryDate() != null
                ? order.getExpectedDeliveryDate()
                        .format(DateTimeFormatter.ofPattern("dd MMMM yyyy"))
                : "Not available";

        switch (status) {

            case SHIPPED -> {

                subject = "Your Order Has Shipped - "
                        + order.getOrderNumber();

                message = "Hello,\n\n"
                        + "Good news! Your order "
                        + order.getOrderNumber()
                        + " has been shipped.\n\n"

                        + "Carrier: "
                        + safeValue(order.getCarrier())
                        + "\n"

                        + "Tracking Number: "
                        + safeValue(order.getTrackingNumber())
                        + "\n"

                        + "Expected Delivery: "
                        + expectedDelivery
                        + "\n\n"

                        + "You can track your order from your Marketplace account.\n\n"

                        + "Thank you for shopping with Marketplace.\n\n"
                        + "Regards,\n"
                        + "Marketplace Team";
            }

            case OUT_FOR_DELIVERY -> {

                subject = "Your Order Is Out for Delivery - "
                        + order.getOrderNumber();

                message = "Hello,\n\n"
                        + "Your order "
                        + order.getOrderNumber()
                        + " is now out for delivery.\n\n"

                        + "Carrier: "
                        + safeValue(order.getCarrier())
                        + "\n"

                        + "Tracking Number: "
                        + safeValue(order.getTrackingNumber())
                        + "\n\n"

                        + "Please keep your phone available in case the delivery partner needs to contact you.\n\n"

                        + "Thank you for shopping with Marketplace.\n\n"
                        + "Regards,\n"
                        + "Marketplace Team";
            }

            case DELIVERED -> {

                subject = "Order Delivered - "
                        + order.getOrderNumber();

                message = "Hello,\n\n"
                        + "Your order "
                        + order.getOrderNumber()
                        + " has been delivered successfully.\n\n"

                        + "We hope you enjoy your purchase!\n\n"

                        + "Thank you for shopping with Marketplace.\n\n"
                        + "Regards,\n"
                        + "Marketplace Team";
            }

            default -> {
                return;
            }
        }

        try {

            SendEmailRequest request = new SendEmailRequest(
                    customerEmail,
                    subject,
                    message);

            notificationClient.sendEmail(
                    internalServiceKey,
                    request);

            System.out.println(
                    "===== ORDER STATUS NOTIFICATION SENT =====");

            System.out.println(
                    "Order: "
                            + order.getOrderNumber());

            System.out.println(
                    "Status: "
                            + status);

            System.out.println(
                    "Recipient: "
                            + customerEmail);

        } catch (Exception e) {

            /*
             * Notification failure must NOT fail
             * the order-status update.
             */

            System.out.println(
                    "===== ORDER STATUS NOTIFICATION FAILED =====");

            System.out.println(
                    "Order: "
                            + order.getOrderNumber());

            System.out.println(
                    "Status: "
                            + status);

            System.out.println(
                    "Reason: "
                            + e.getMessage());
        }
    }

    private String safeValue(String value) {
        return value == null || value.isBlank()
                ? "Not available"
                : value;
    }

    @Transactional
    public OrderResponse updateShippingInfo(
            Long orderId,
            UpdateShippingInfoRequest request) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new RuntimeException(
                    "Shipping information cannot be added to a cancelled order.");
        }

        if (order.getStatus() == OrderStatus.DELIVERED) {
            throw new RuntimeException(
                    "Shipping information cannot be updated for a delivered order.");
        }

        if (order.getPaymentStatus() != PaymentStatus.PAID) {
            throw new RuntimeException(
                    "Shipping information can only be added for paid orders.");
        }

        order.setCarrier(request.getCarrier().trim());
        order.setTrackingNumber(request.getTrackingNumber().trim());
        order.setExpectedDeliveryDate(request.getExpectedDeliveryDate());

        return mapToResponse(orderRepository.save(order));
    }

    private String generateOrderNumber() {

        return "ORD-" +
                UUID.randomUUID()
                        .toString()
                        .replace("-", "")
                        .substring(0, 12)
                        .toUpperCase();
    }

    private ShippingAddress mapShippingAddress(
            ShippingAddressRequest request) {

        return new ShippingAddress(
                request.getFullName(),
                request.getPhone(),
                request.getAddressLine1(),
                request.getAddressLine2(),
                request.getCity(),
                request.getState(),
                request.getPincode(),
                request.getCountry() == null ||
                        request.getCountry().isBlank()
                                ? "India"
                                : request.getCountry());
    }

    private String getPrimaryImage(
            CatalogProductResponse product) {

        if (product.getImages() == null ||
                product.getImages().isEmpty()) {

            return null;
        }

        return product.getImages()
                .stream()
                .sorted(
                        Comparator.comparing(
                                CatalogProductImageResponse::getDisplayOrder,
                                Comparator.nullsLast(
                                        Integer::compareTo)))
                .map(CatalogProductImageResponse::getImageUrl)
                .findFirst()
                .orElse(null);
    }

    private OrderResponse mapToResponse(
            Order order) {

        List<OrderItemResponse> items = order.getItems()
                .stream()
                .map(item -> new OrderItemResponse(
                        item.getId(),
                        item.getProductId(),
                        item.getProductName(),
                        item.getProductImage(),
                        item.getQuantity(),
                        item.getPrice(),
                        item.getTotalPrice()))
                .toList();

        ShippingAddress address = order.getShippingAddress();

        ShippingAddressResponse addressResponse = address == null
                ? null
                : new ShippingAddressResponse(
                        address.getFullName(),
                        address.getPhone(),
                        address.getAddressLine1(),
                        address.getAddressLine2(),
                        address.getCity(),
                        address.getState(),
                        address.getPincode(),
                        address.getCountry());

        return new OrderResponse(
                order.getId(),
                order.getUserId(),
                order.getCustomerEmail(),
                order.getOrderNumber(),
                order.getSubtotal(),
                order.getDiscount(),
                order.getShippingFee(),
                order.getTotalAmount(),
                order.getStatus().name(),
                order.getPaymentStatus().name(),
                order.getCouponCode(),
                addressResponse,
                order.getCreatedAt(),
                items,
                order.getCarrier(),
                order.getTrackingNumber(),
                order.getExpectedDeliveryDate());
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrdersForAdmin() {

        return orderRepository
                .findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderForAdmin(Long orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        return mapToResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersForSeller(Long sellerId) {
        if (sellerId == null || sellerId <= 0) {
            throw new IllegalArgumentException("Invalid seller ID.");
        }

        return orderRepository.findOrdersBySellerId(sellerId)
                .stream()
                .map(order -> {
                    // Include only this seller's items.
                    List<OrderItemResponse> sellerItems = order.getItems()
                            .stream()
                            .filter(item -> sellerId.equals(item.getSellerId()))
                            .map(item -> new OrderItemResponse(
                                    item.getId(),
                                    item.getProductId(),
                                    item.getProductName(),
                                    item.getProductImage(),
                                    item.getQuantity(),
                                    item.getPrice(),
                                    item.getTotalPrice()))
                            .toList();

                    // Calculate totals from this seller's items only.
                    BigDecimal sellerSubtotal = sellerItems.stream()
                            .map(OrderItemResponse::getTotalPrice)
                            .filter(java.util.Objects::nonNull)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    return new OrderResponse(
                            order.getId(),
                            order.getUserId(),
                            order.getCustomerEmail(),
                            order.getOrderNumber(),
                            sellerSubtotal,
                            BigDecimal.ZERO,
                            BigDecimal.ZERO,
                            sellerSubtotal,
                            order.getStatus().name(),
                            order.getPaymentStatus().name(),
                            order.getCouponCode(),
                            order.getShippingAddress() == null ? null
                                    : new ShippingAddressResponse(
                                            order.getShippingAddress().getFullName(),
                                            order.getShippingAddress().getPhone(),
                                            order.getShippingAddress().getAddressLine1(),
                                            order.getShippingAddress().getAddressLine2(),
                                            order.getShippingAddress().getCity(),
                                            order.getShippingAddress().getState(),
                                            order.getShippingAddress().getPincode(),
                                            order.getShippingAddress().getCountry()),
                            order.getCreatedAt(),
                            sellerItems,
                            order.getCarrier(),
                            order.getTrackingNumber(),
                            order.getExpectedDeliveryDate());
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderForSeller(Long orderId, Long sellerId) {

        if (sellerId == null || sellerId <= 0) {
            throw new IllegalArgumentException("Invalid seller ID.");
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        List<OrderItemResponse> sellerItems = order.getItems()
                .stream()
                .filter(item -> sellerId.equals(item.getSellerId()))
                .map(item -> new OrderItemResponse(
                        item.getId(),
                        item.getProductId(),
                        item.getProductName(),
                        item.getProductImage(),
                        item.getQuantity(),
                        item.getPrice(),
                        item.getTotalPrice()))
                .toList();

        if (sellerItems.isEmpty()) {
            throw new IllegalStateException(
                    "You are not authorized to access this order.");
        }

        BigDecimal sellerSubtotal = sellerItems.stream()
                .map(OrderItemResponse::getTotalPrice)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        OrderResponse response = getOrderForAdmin(orderId);

        response.setItems(sellerItems);
        response.setSubtotal(sellerSubtotal);
        response.setDiscount(BigDecimal.ZERO);
        response.setShippingFee(BigDecimal.ZERO);
        response.setTotalAmount(sellerSubtotal);

        return response;
    }

    private Order getOrderForSellerUpdate(Long orderId, Long sellerId) {
        if (sellerId == null || sellerId <= 0) {
            throw new IllegalArgumentException("Invalid seller ID.");
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        if (order.getItems() == null || order.getItems().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This order cannot be managed by the seller.");
        }

        boolean ownsAllItems = order.getItems().stream()
                .allMatch(item -> sellerId.equals(item.getSellerId()));

        if (!ownsAllItems) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot update an order containing another seller's items.");
        }

        return order;
    }

    @Transactional
    public OrderResponse updateOrderStatusForSeller(
            Long orderId,
            Long sellerId,
            String status) {

        getOrderForSellerUpdate(orderId, sellerId);

        return updateOrderStatus(orderId, status);
    }

    @Transactional
    public OrderResponse updateShippingInfoForSeller(
            Long orderId,
            Long sellerId,
            UpdateShippingInfoRequest request) {

        getOrderForSellerUpdate(orderId, sellerId);

        return updateShippingInfo(orderId, request);
    }
}
