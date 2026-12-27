package com.ecommerce.authservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class MfaCodeRequest {

    @NotBlank
    private String challengeToken;

    /** TOTP, EMAIL or BACKUP. */
    @NotBlank
    @Pattern(regexp = "TOTP|EMAIL|BACKUP", message = "method must be TOTP, EMAIL or BACKUP")
    private String method;

    @NotBlank
    @Pattern(regexp = "[A-Za-z0-9 -]{4,20}", message = "Enter the code exactly as shown")
    private String code;
}
