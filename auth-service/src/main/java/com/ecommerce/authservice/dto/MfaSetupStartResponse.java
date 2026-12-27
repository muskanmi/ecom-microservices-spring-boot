package com.ecommerce.authservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class MfaSetupStartResponse {

    /** Base32 secret for manual entry in an authenticator app. */
    private String secret;

    /** otpauth:// URI the frontend turns into a QR code. */
    private String otpauthUri;
}
