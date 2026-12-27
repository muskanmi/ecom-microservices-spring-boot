package com.ecommerce.authservice.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

/**
 * Created after the first login step (password) passes and lives until the second step
 * completes. It is an opaque random token, not a JWT, so it can never be used as a login token.
 */
@Entity
@Data
@Table(name = "mfa_challenge")
public class MfaChallenge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    private int attempts;

    @Column(length = 255)
    private String pendingTotpSecret;

    @Column(length = 64)
    private String emailOtpHash;

    private LocalDateTime emailOtpExpiresAt;

    private LocalDateTime emailOtpSentAt;

    private int emailSendCount;

    private LocalDateTime createdAt;
}
