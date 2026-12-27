package com.ecommerce.authservice.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;

/** Returned instead of a token when a second step is still needed. */
@Data
@AllArgsConstructor
public class MfaLoginResponse {

    /** The user has 2FA set up and must enter a code. */
    private boolean mfaRequired;

    /** The user has no 2FA yet and must set it up before getting a token. */
    private boolean mfaSetupRequired;

    private String challengeToken;

    /** TOTP, EMAIL and/or BACKUP for verifying; TOTP and/or EMAIL for setup. */
    private List<String> methods;

    private String maskedEmail;
}
