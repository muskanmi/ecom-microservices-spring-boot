package com.ecommerce.authservice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class MfaChallengeRequest {

    @NotBlank
    private String challengeToken;
}
