package com.ecommerce.selleradminservice.service;

import com.ecommerce.selleradminservice.client.CatalogClient;
import com.ecommerce.selleradminservice.client.OrderClient;
import com.ecommerce.selleradminservice.dto.CatalogProductResponse;
import com.ecommerce.selleradminservice.dto.NotificationItem;
import com.ecommerce.selleradminservice.dto.NotificationsResponse;
import com.ecommerce.selleradminservice.dto.OrderItemResponse;
import com.ecommerce.selleradminservice.dto.OrderResponse;
import com.ecommerce.selleradminservice.dto.ReturnResponse;
import com.ecommerce.selleradminservice.entity.NotificationRead;
import com.ecommerce.selleradminservice.entity.NotificationReadState;
import com.ecommerce.selleradminservice.repository.NotificationReadRepository;
import com.ecommerce.selleradminservice.repository.NotificationReadStateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Builds the seller's notification feed from data they already own (their
 * orders, return requests and stock levels) and remembers what they have read.
 * order-service only returns orders that contain this seller's products, so a
 * customer order shows up here only for sellers whose product is in it.
 */
@Service
@RequiredArgsConstructor
public class SellerNotificationService {

    static final int LOW_STOCK_THRESHOLD = 5;

    private final OrderClient orderClient;
    private final CatalogClient catalogClient;
    private final NotificationReadStateRepository stateRepository;
    private final NotificationReadRepository readRepository;

    @Value("${internal.service.key}")
    private String internalServiceKey;

    // ---------------------------------------------------------------
    // Public API
    // ---------------------------------------------------------------

    @Transactional
    public NotificationsResponse getNotifications(
            Long sellerId, String type, boolean unreadOnly, int limit) {

        List<NotificationItem> all = loadAndMarkRead(sellerId);
        long unread = all.stream().filter(item -> !item.read()).count();

        List<NotificationItem> filtered = all.stream()
                .filter(item -> type == null || type.isBlank()
                        || item.type().equalsIgnoreCase(type))
                .filter(item -> !unreadOnly || !item.read())
                .limit(Math.max(1, Math.min(limit, 200)))
                .toList();

        return new NotificationsResponse(filtered, unread, all.size());
    }

    @Transactional
    public long getUnreadCount(Long sellerId) {
        return loadAndMarkRead(sellerId).stream().filter(item -> !item.read()).count();
    }

    @Transactional
    public void markRead(Long sellerId, List<String> keys) {
        Set<String> existing = readKeys(sellerId);
        keys.stream()
                .filter(key -> key != null && !key.isBlank() && key.length() <= 100)
                .distinct()
                .filter(key -> !existing.contains(key))
                .forEach(key -> readRepository.save(new NotificationRead(sellerId, key)));
    }

    @Transactional
    public void markAllRead(Long sellerId) {
        List<NotificationItem> all = loadAndMarkRead(sellerId);

        NotificationReadState state = stateRepository.findById(sellerId)
                .orElseGet(() -> new NotificationReadState(sellerId, LocalDateTime.now()));
        state.setReadBefore(LocalDateTime.now());
        stateRepository.save(state);

        // Alerts without a timestamp (stock) need an explicit read marker.
        markRead(sellerId, all.stream()
                .filter(item -> !item.read())
                .map(NotificationItem::key)
                .toList());
    }

    // ---------------------------------------------------------------
    // Internals
    // ---------------------------------------------------------------

    private List<NotificationItem> loadAndMarkRead(Long sellerId) {
        List<OrderResponse> orders = safe(() -> orderClient.getOrdersForSeller(sellerId, internalServiceKey));
        List<ReturnResponse> returns = safe(() -> orderClient.getReturnsForSeller(sellerId, internalServiceKey));
        List<CatalogProductResponse> products = safe(
                () -> catalogClient.getAllProducts(internalServiceKey, sellerId, null, null, null));

        // First visit: treat the existing history as read.
        NotificationReadState state = stateRepository.findById(sellerId)
                .orElseGet(() -> stateRepository.save(
                        new NotificationReadState(sellerId, LocalDateTime.now())));

        Set<String> readKeys = readKeys(sellerId);

        return buildItems(orders, returns, products).stream()
                .map(item -> item.withRead(isRead(item, state.getReadBefore(), readKeys)))
                .toList();
    }

    private Set<String> readKeys(Long sellerId) {
        Set<String> keys = new HashSet<>();
        readRepository.findBySellerId(sellerId).forEach(row -> keys.add(row.getKey()));
        return keys;
    }

    static boolean isRead(NotificationItem item, LocalDateTime readBefore, Set<String> readKeys) {
        if (readKeys.contains(item.key())) {
            return true;
        }
        return item.createdAt() != null && !item.createdAt().isAfter(readBefore);
    }

    /** One failing downstream service must not hide the other notifications. */
    private static <T> List<T> safe(java.util.function.Supplier<List<T>> call) {
        try {
            List<T> result = call.get();
            return result == null ? List.of() : result;
        } catch (RuntimeException ex) {
            return List.of();
        }
    }

    static List<NotificationItem> buildItems(
            List<OrderResponse> orders,
            List<ReturnResponse> returns,
            List<CatalogProductResponse> products) {

        List<NotificationItem> items = new ArrayList<>();

        for (OrderResponse order : orders) {
            items.add(orderItem(order));
        }

        for (ReturnResponse ret : returns) {
            String status = upper(ret.status());
            if (!status.contains("REQUEST") && !status.contains("PENDING")) {
                continue;
            }
            items.add(new NotificationItem(
                    "return-" + ret.id(),
                    "RETURN",
                    "Return requested",
                    "Order #" + ret.orderId() + " · "
                            + (ret.reason() == null || ret.reason().isBlank()
                                    ? "No reason given" : ret.reason()),
                    "/admin/returns",
                    ret.createdAt(),
                    false));
        }

        for (CatalogProductResponse product : products) {
            if (Boolean.FALSE.equals(product.getActive())) {
                continue;
            }
            int stock = product.getStock() == null ? 0 : product.getStock();
            if (stock > LOW_STOCK_THRESHOLD) {
                continue;
            }
            items.add(new NotificationItem(
                    "stock-" + product.getId() + "-" + stock,
                    "STOCK",
                    stock <= 0 ? "Out of stock" : "Low stock",
                    product.getName() + " · " + (stock <= 0 ? "0 left" : stock + " left"),
                    "/admin/products/" + product.getId(),
                    null,
                    false));
        }

        items.sort(Comparator.comparing(
                NotificationItem::createdAt,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return items;
    }

    private static NotificationItem orderItem(OrderResponse order) {
        String status = upper(order.getStatus());
        boolean paid = "PAID".equals(upper(order.getPaymentStatus()));

        String title;
        if ("CANCELLED".equals(status)) {
            title = "Order cancelled";
        } else if (paid) {
            title = "New order received";
        } else {
            title = "Order placed · payment pending";
        }

        List<OrderItemResponse> lines = order.getItems() == null ? List.of() : order.getItems();
        String first = lines.stream()
                .map(OrderItemResponse::getProductName)
                .filter(name -> name != null && !name.isBlank())
                .findFirst()
                .orElse("your product");
        String more = lines.size() > 1 ? " +" + (lines.size() - 1) + " more" : "";
        BigDecimal total = order.getTotalAmount() == null
                ? BigDecimal.ZERO : order.getTotalAmount();

        String number = order.getOrderNumber() == null ? "#" + order.getId() : order.getOrderNumber();

        return new NotificationItem(
                "order-" + order.getId() + "-" + status,
                "ORDER",
                title,
                number + " · " + first + more + " · ₹" + total.setScale(2, RoundingMode.HALF_UP),
                "/admin/orders/" + order.getId(),
                order.getCreatedAt(),
                false);
    }

    private static String upper(String value) {
        return value == null ? "" : value.toUpperCase(Locale.ROOT);
    }
}
