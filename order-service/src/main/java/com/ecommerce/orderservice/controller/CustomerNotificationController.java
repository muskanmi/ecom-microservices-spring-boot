package com.ecommerce.orderservice.controller;

import com.ecommerce.orderservice.dto.CustomerNotification;
import com.ecommerce.orderservice.service.CustomerNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/orders/notifications")
@RequiredArgsConstructor
public class CustomerNotificationController {

    private final CustomerNotificationService notificationService;

    @GetMapping
    public ResponseEntity<List<CustomerNotification>> getNotifications(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam(defaultValue = "100") int limit) {
        return ResponseEntity.ok(notificationService.getForUser(userId, limit));
    }
}
