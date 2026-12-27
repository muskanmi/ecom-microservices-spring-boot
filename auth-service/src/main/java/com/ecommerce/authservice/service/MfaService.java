package com.ecommerce.authservice.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecommerce.authservice.client.NotificationClient;
import com.ecommerce.authservice.dto.MfaLoginResponse;
import com.ecommerce.authservice.dto.MfaSetupStartResponse;
import com.ecommerce.authservice.dto.SendEmailRequest;
import com.ecommerce.authservice.entity.MfaBackupCode;
import com.ecommerce.authservice.entity.MfaChallenge;
import com.ecommerce.authservice.entity.User;
import com.ecommerce.authservice.exception.MfaSessionException;
import com.ecommerce.authservice.repository.MfaBackupCodeRepository;
import com.ecommerce.authservice.repository.MfaChallengeRepository;
import com.ecommerce.authservice.repository.UserRepository;
import com.ecommerce.authservice.security.SecretCipher;
import com.ecommerce.authservice.security.TotpUtil;

import lombok.RequiredArgsConstructor;

/**
 * Second login step. After the password (or later Google) step passes, the user gets an opaque
 * challenge token and must prove a second factor before a real JWT is issued.
 *
 * Failed attempts are returned as empty results rather than thrown, so the attempt counter is
 * committed. Only a missing or exhausted challenge throws.
 */
@Service
@RequiredArgsConstructor
public class MfaService {

    static final int MAX_ATTEMPTS = 5;
    static final int CHALLENGE_MINUTES = 10;
    static final int EMAIL_CODE_MINUTES = 5;
    static final int EMAIL_RESEND_SECONDS = 30;
    static final int MAX_EMAIL_SENDS = 5;
    static final int BACKUP_CODE_COUNT = 8;

    private static final String BACKUP_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final MfaChallengeRepository challengeRepository;
    private final MfaBackupCodeRepository backupCodeRepository;
    private final SecretCipher cipher;
    private final NotificationClient notificationClient;

    @Value("${internal.service.key}")
    private String internalServiceKey;

    @Value("${mfa.enforced:false}")
    private boolean enforced;

    @Value("${mfa.issuer:Marketplace}")
    private String issuer;

    public record SetupResult(User user, List<String> backupCodes) {
    }

    /** True when this user must finish a second step before getting a token. */
    public boolean isMfaRequired(User user) {
        return enforced || user.isMfaEnabled();
    }

    @Transactional
    public MfaLoginResponse startChallenge(User user) {
        challengeRepository.deleteByExpiresAtBefore(LocalDateTime.now());

        String rawToken = randomToken();
        MfaChallenge challenge = new MfaChallenge();
        challenge.setTokenHash(hash(rawToken));
        challenge.setUserId(user.getId());
        challenge.setCreatedAt(LocalDateTime.now());
        challenge.setExpiresAt(LocalDateTime.now().plusMinutes(CHALLENGE_MINUTES));
        challengeRepository.save(challenge);

        if (user.isMfaEnabled()) {
            List<String> methods = new ArrayList<>();
            if (user.getTotpSecret() != null) {
                methods.add("TOTP");
            }
            methods.add("EMAIL");
            methods.add("BACKUP");
            return new MfaLoginResponse(true, false, rawToken, methods, maskEmail(user.getEmail()));
        }
        return new MfaLoginResponse(false, true, rawToken, List.of("TOTP", "EMAIL"),
                maskEmail(user.getEmail()));
    }

    @Transactional
    public MfaSetupStartResponse startTotpSetup(String challengeToken) {
        MfaChallenge challenge = activeChallenge(challengeToken);
        User user = userOf(challenge);
        if (user.isMfaEnabled()) {
            throw new IllegalStateException("Two-factor authentication is already set up.");
        }

        String secret = TotpUtil.generateSecret();
        challenge.setPendingTotpSecret(cipher.encrypt(secret));
        challengeRepository.save(challenge);

        return new MfaSetupStartResponse(secret,
                TotpUtil.otpauthUri(issuer, user.getEmail(), secret));
    }

    @Transactional
    public void sendEmailCode(String challengeToken) {
        MfaChallenge challenge = activeChallenge(challengeToken);
        User user = userOf(challenge);
        LocalDateTime now = LocalDateTime.now();

        if (challenge.getEmailOtpSentAt() != null
                && challenge.getEmailOtpSentAt().plusSeconds(EMAIL_RESEND_SECONDS).isAfter(now)) {
            throw new IllegalStateException("Please wait a few seconds before asking for another code.");
        }
        if (challenge.getEmailSendCount() >= MAX_EMAIL_SENDS) {
            throw new IllegalStateException("Too many codes requested. Please log in again.");
        }

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        challenge.setEmailOtpHash(hash(challenge.getTokenHash() + ":" + code));
        challenge.setEmailOtpExpiresAt(now.plusMinutes(EMAIL_CODE_MINUTES));
        challenge.setEmailOtpSentAt(now);
        challenge.setEmailSendCount(challenge.getEmailSendCount() + 1);
        challengeRepository.save(challenge);

        try {
            notificationClient.sendEmail(internalServiceKey, new SendEmailRequest(
                    user.getEmail(),
                    issuer + " verification code",
                    "Your " + issuer + " verification code is " + code + ". It expires in "
                            + EMAIL_CODE_MINUTES + " minutes. If you did not try to sign in, "
                            + "please change your password."));
        } catch (RuntimeException exception) {
            throw new IllegalStateException(
                    "We could not send the email right now. Use your authenticator app or a backup "
                            + "code, or try again later.");
        }
    }

    /** Second step for a user who already has 2FA. Empty means the code was wrong. */
    @Transactional
    public Optional<User> verifyLogin(String challengeToken, String method, String code) {
        MfaChallenge challenge = activeChallenge(challengeToken);
        User user = userOf(challenge);
        if (!user.isMfaEnabled()) {
            throw new MfaSessionException("Two-factor authentication is not set up. Please log in again.");
        }

        boolean ok = switch (method) {
            case "TOTP" -> user.getTotpSecret() != null
                    && TotpUtil.verify(cipher.decrypt(user.getTotpSecret()), code, System.currentTimeMillis());
            case "EMAIL" -> checkEmailCode(challenge, code);
            case "BACKUP" -> consumeBackupCode(user, code);
            default -> false;
        };

        if (!ok) {
            recordFailure(challenge);
            return Optional.empty();
        }
        challengeRepository.delete(challenge);
        return Optional.of(user);
    }

    /** Finishes first-time setup with an authenticator code or an emailed code. */
    @Transactional
    public Optional<SetupResult> completeSetup(String challengeToken, String method, String code) {
        MfaChallenge challenge = activeChallenge(challengeToken);
        User user = userOf(challenge);
        if (user.isMfaEnabled()) {
            throw new IllegalStateException("Two-factor authentication is already set up.");
        }

        boolean ok;
        String totpSecret = null;
        if ("TOTP".equals(method)) {
            if (challenge.getPendingTotpSecret() == null) {
                throw new IllegalStateException("Start authenticator setup first.");
            }
            totpSecret = cipher.decrypt(challenge.getPendingTotpSecret());
            ok = TotpUtil.verify(totpSecret, code, System.currentTimeMillis());
        } else if ("EMAIL".equals(method)) {
            ok = checkEmailCode(challenge, code);
        } else {
            throw new IllegalArgumentException("Choose authenticator app or email code.");
        }

        if (!ok) {
            recordFailure(challenge);
            return Optional.empty();
        }

        user.setMfaEnabled(true);
        user.setTotpSecret(totpSecret == null ? null : cipher.encrypt(totpSecret));
        userRepository.save(user);

        List<String> backupCodes = replaceBackupCodes(user.getId());
        challengeRepository.delete(challenge);
        return Optional.of(new SetupResult(user, backupCodes));
    }

    /* ----------------------------- helpers ----------------------------- */

    private MfaChallenge activeChallenge(String rawToken) {
        MfaChallenge challenge = challengeRepository.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> new MfaSessionException(
                        "Your login session expired. Please log in again."));
        if (challenge.getExpiresAt().isBefore(LocalDateTime.now())
                || challenge.getAttempts() >= MAX_ATTEMPTS) {
            throw new MfaSessionException("Your login session expired. Please log in again.");
        }
        return challenge;
    }

    private User userOf(MfaChallenge challenge) {
        return userRepository.findById(challenge.getUserId())
                .orElseThrow(() -> new MfaSessionException("Your login session expired. Please log in again."));
    }

    private void recordFailure(MfaChallenge challenge) {
        challenge.setAttempts(challenge.getAttempts() + 1);
        challengeRepository.save(challenge);
    }

    private boolean checkEmailCode(MfaChallenge challenge, String code) {
        if (challenge.getEmailOtpHash() == null || challenge.getEmailOtpExpiresAt() == null
                || challenge.getEmailOtpExpiresAt().isBefore(LocalDateTime.now())) {
            return false;
        }
        String candidate = hash(challenge.getTokenHash() + ":" + code.trim());
        boolean match = MessageDigest.isEqual(
                candidate.getBytes(StandardCharsets.UTF_8),
                challenge.getEmailOtpHash().getBytes(StandardCharsets.UTF_8));
        if (match) {
            challenge.setEmailOtpHash(null); // one time only
        }
        return match;
    }

    private boolean consumeBackupCode(User user, String code) {
        Optional<MfaBackupCode> found = backupCodeRepository.findByUserIdAndCodeHashAndUsedFalse(
                user.getId(), hash(normalizeBackupCode(code)));
        if (found.isEmpty()) {
            return false;
        }
        found.get().setUsed(true);
        backupCodeRepository.save(found.get());
        return true;
    }

    private List<String> replaceBackupCodes(Long userId) {
        backupCodeRepository.deleteByUserId(userId);
        List<String> shown = new ArrayList<>();
        for (int i = 0; i < BACKUP_CODE_COUNT; i++) {
            String raw = randomBackupCode();
            MfaBackupCode entity = new MfaBackupCode();
            entity.setUserId(userId);
            entity.setCodeHash(hash(normalizeBackupCode(raw)));
            entity.setCreatedAt(LocalDateTime.now());
            backupCodeRepository.save(entity);
            shown.add(raw);
        }
        return shown;
    }

    static String randomBackupCode() {
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            if (i == 5) {
                code.append('-');
            }
            code.append(BACKUP_ALPHABET.charAt(RANDOM.nextInt(BACKUP_ALPHABET.length())));
        }
        return code.toString();
    }

    static String normalizeBackupCode(String code) {
        return code.replace("-", "").replace(" ", "").toUpperCase(Locale.ROOT);
    }

    static String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "";
        }
        int at = email.indexOf('@');
        String local = email.substring(0, at);
        String shown = local.length() <= 1 ? local : local.substring(0, 1);
        return shown + "***" + email.substring(at);
    }

    private static String randomToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Unable to hash value.", exception);
        }
    }
}
