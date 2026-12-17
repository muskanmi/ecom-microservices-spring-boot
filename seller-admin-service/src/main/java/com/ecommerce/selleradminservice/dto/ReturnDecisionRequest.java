package com.ecommerce.selleradminservice.dto;

import jakarta.validation.constraints.Size;

public record ReturnDecisionRequest(boolean approve, @Size(max = 500) String note) {
}
