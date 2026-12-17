package com.ecommerce.orderservice.dto;

import jakarta.validation.constraints.Size;

public record ReturnDecisionBody(boolean approve, @Size(max = 500) String note) {
}
