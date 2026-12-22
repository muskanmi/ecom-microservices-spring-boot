package com.ecommerce.selleradminservice.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record MarkNotificationsReadRequest(
        @NotEmpty @Size(max = 200) List<String> keys) {
}
