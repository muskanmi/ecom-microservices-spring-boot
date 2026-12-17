package com.ecommerce.orderservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReturnRequestBody(
        @NotBlank @Size(max = 40) String reason,
        @Size(max = 1000) String details) {
}
