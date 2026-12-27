package com.ecommerce.authservice.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class MfaSetupCompleteResponse {

    private String token;
    private Long userId;
    private String role;

    /** Shown once. Only hashes are stored. */
    private List<String> backupCodes;
}
