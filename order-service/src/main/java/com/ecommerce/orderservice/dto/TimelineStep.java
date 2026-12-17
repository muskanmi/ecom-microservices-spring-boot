package com.ecommerce.orderservice.dto;

import java.time.LocalDateTime;

/** One stage of the order journey shown as a stepper in the UI. */
public record TimelineStep(
        String key,
        String label,
        boolean done,
        boolean current,
        LocalDateTime at,
        String detail) {
}
