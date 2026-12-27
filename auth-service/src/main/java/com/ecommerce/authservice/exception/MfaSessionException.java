package com.ecommerce.authservice.exception;

/** The login challenge is missing, expired or has used all its attempts. */
public class MfaSessionException extends RuntimeException {

    public MfaSessionException(String message) {
        super(message);
    }
}
