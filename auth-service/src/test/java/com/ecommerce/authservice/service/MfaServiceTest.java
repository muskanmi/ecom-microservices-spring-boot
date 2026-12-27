package com.ecommerce.authservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import com.ecommerce.authservice.client.NotificationClient;
import com.ecommerce.authservice.dto.MfaLoginResponse;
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

class MfaServiceTest {

    private static final String TOKEN = "raw-challenge-token";

    private UserRepository userRepository;
    private MfaChallengeRepository challengeRepository;
    private MfaBackupCodeRepository backupCodeRepository;
    private NotificationClient notificationClient;
    private SecretCipher cipher;
    private MfaService service;

    private User user;
    private MfaChallenge challenge;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        challengeRepository = mock(MfaChallengeRepository.class);
        backupCodeRepository = mock(MfaBackupCodeRepository.class);
        notificationClient = mock(NotificationClient.class);
        cipher = new SecretCipher("unit-test-secret");

        service = new MfaService(userRepository, challengeRepository, backupCodeRepository,
                cipher, notificationClient);
        ReflectionTestUtils.setField(service, "internalServiceKey", "test-key");
        ReflectionTestUtils.setField(service, "enforced", true);
        ReflectionTestUtils.setField(service, "issuer", "Marketplace");

        user = new User();
        user.setId(7L);
        user.setEmail("muskan@example.com");
        user.setRole("CUSTOMER");

        challenge = new MfaChallenge();
        challenge.setId(1L);
        challenge.setUserId(7L);
        challenge.setTokenHash(MfaService.hash(TOKEN));
        challenge.setExpiresAt(LocalDateTime.now().plusMinutes(5));

        when(challengeRepository.findByTokenHash(MfaService.hash(TOKEN)))
                .thenReturn(Optional.of(challenge));
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));
    }

    private String enableTotp() {
        String secret = TotpUtil.generateSecret();
        user.setMfaEnabled(true);
        user.setTotpSecret(cipher.encrypt(secret));
        return secret;
    }

    @Test
    void enforcedModeRequiresSecondStepForEveryone() {
        assertTrue(service.isMfaRequired(user));
        ReflectionTestUtils.setField(service, "enforced", false);
        assertFalse(service.isMfaRequired(user));
        user.setMfaEnabled(true);
        assertTrue(service.isMfaRequired(user));
    }

    @Test
    void newUserGetsSetupChallengeAndExistingUserGetsVerifyChallenge() {
        MfaLoginResponse setup = service.startChallenge(user);
        assertTrue(setup.isMfaSetupRequired());
        assertFalse(setup.isMfaRequired());
        assertNotNull(setup.getChallengeToken());
        assertEquals("m***@example.com", setup.getMaskedEmail());

        enableTotp();
        MfaLoginResponse verify = service.startChallenge(user);
        assertTrue(verify.isMfaRequired());
        assertEquals(java.util.List.of("TOTP", "EMAIL", "BACKUP"), verify.getMethods());
    }

    @Test
    void correctAuthenticatorCodeLogsInAndConsumesTheChallenge() {
        String secret = enableTotp();
        String code = TotpUtil.codeAt(secret, System.currentTimeMillis());

        Optional<User> result = service.verifyLogin(TOKEN, "TOTP", code);

        assertTrue(result.isPresent());
        verify(challengeRepository).delete(challenge);
    }

    @Test
    void wrongCodeIsCountedAndChallengeLocksAfterFiveTries() {
        enableTotp();

        for (int i = 1; i <= MfaService.MAX_ATTEMPTS; i++) {
            assertTrue(service.verifyLogin(TOKEN, "TOTP", "12345x").isEmpty());
            assertEquals(i, challenge.getAttempts());
        }
        assertThrows(MfaSessionException.class, () -> service.verifyLogin(TOKEN, "TOTP", "123456"));
        verify(challengeRepository, never()).delete(any(MfaChallenge.class));
    }

    @Test
    void expiredOrUnknownChallengeIsRejected() {
        challenge.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        assertThrows(MfaSessionException.class, () -> service.verifyLogin(TOKEN, "TOTP", "123456"));
        assertThrows(MfaSessionException.class, () -> service.verifyLogin("unknown", "TOTP", "123456"));
    }

    @Test
    void backupCodeWorksOnceAndIgnoresCaseAndDashes() {
        enableTotp();
        MfaBackupCode stored = new MfaBackupCode();
        stored.setUserId(7L);
        when(backupCodeRepository.findByUserIdAndCodeHashAndUsedFalse(
                7L, MfaService.hash("ABCDE23456"))).thenReturn(Optional.of(stored));

        assertTrue(service.verifyLogin(TOKEN, "BACKUP", "abcde-23456").isPresent());
        assertTrue(stored.isUsed());
        verify(backupCodeRepository).save(stored);

        // a used code is no longer returned by the "used = false" lookup
        when(backupCodeRepository.findByUserIdAndCodeHashAndUsedFalse(
                7L, MfaService.hash("ABCDE23456"))).thenReturn(Optional.empty());
        challenge.setAttempts(0);
        assertTrue(service.verifyLogin(TOKEN, "BACKUP", "ABCDE-23456").isEmpty());
    }

    @Test
    void emailCodeIsSentHashedAndWorksOnlyOnce() {
        enableTotp();
        service.sendEmailCode(TOKEN);

        ArgumentCaptor<SendEmailRequest> mail = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(notificationClient).sendEmail(eq("test-key"), mail.capture());
        assertEquals("muskan@example.com", mail.getValue().getRecipientEmail());

        Matcher matcher = Pattern.compile("code is (\\d{6})").matcher(mail.getValue().getMessage());
        assertTrue(matcher.find());
        String code = matcher.group(1);
        assertNotEquals(code, challenge.getEmailOtpHash()); // stored hashed, not plain

        assertTrue(service.verifyLogin(TOKEN, "EMAIL", code).isPresent());
        assertNull(challenge.getEmailOtpHash());
    }

    @Test
    void emailCodeResendIsRateLimited() {
        enableTotp();
        service.sendEmailCode(TOKEN);
        assertThrows(IllegalStateException.class, () -> service.sendEmailCode(TOKEN));
        verify(notificationClient, times(1)).sendEmail(any(), any());
    }

    @Test
    void emailDeliveryFailureGivesAFriendlyMessageWithoutLeakingDetails() {
        enableTotp();
        doThrow(new RuntimeException("[500] during [POST] to http://notification-service:8086"))
                .when(notificationClient).sendEmail(any(), any());

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> service.sendEmailCode(TOKEN));

        assertTrue(thrown.getMessage().startsWith("We could not send the email right now"));
        assertFalse(thrown.getMessage().contains("notification-service"));
    }

    @Test
    void firstTimeSetupWithAuthenticatorEnablesMfaAndReturnsEightBackupCodes() {
        String secret = TotpUtil.generateSecret();
        challenge.setPendingTotpSecret(cipher.encrypt(secret));
        String code = TotpUtil.codeAt(secret, System.currentTimeMillis());

        Optional<MfaService.SetupResult> result = service.completeSetup(TOKEN, "TOTP", code);

        assertTrue(result.isPresent());
        assertTrue(user.isMfaEnabled());
        assertNotEquals(secret, user.getTotpSecret()); // stored encrypted
        assertEquals(secret, cipher.decrypt(user.getTotpSecret()));
        assertEquals(MfaService.BACKUP_CODE_COUNT, result.get().backupCodes().size());
        verify(backupCodeRepository, times(MfaService.BACKUP_CODE_COUNT)).save(any(MfaBackupCode.class));
        verify(challengeRepository).delete(challenge);
    }

    @Test
    void wrongSetupCodeDoesNotEnableMfa() {
        challenge.setPendingTotpSecret(cipher.encrypt(TotpUtil.generateSecret()));

        assertTrue(service.completeSetup(TOKEN, "TOTP", "12345x").isEmpty());
        assertFalse(user.isMfaEnabled());
        assertEquals(1, challenge.getAttempts());
    }

    @Test
    void emailOnlySetupLeavesNoAuthenticatorSecret() {
        service.sendEmailCode(TOKEN);
        ArgumentCaptor<SendEmailRequest> mail = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(notificationClient).sendEmail(any(), mail.capture());
        Matcher matcher = Pattern.compile("code is (\\d{6})").matcher(mail.getValue().getMessage());
        assertTrue(matcher.find());

        assertTrue(service.completeSetup(TOKEN, "EMAIL", matcher.group(1)).isPresent());
        assertTrue(user.isMfaEnabled());
        assertNull(user.getTotpSecret());
    }

    @Test
    void helpersFormatCodesAndMaskEmails() {
        assertEquals("ABCDE23456", MfaService.normalizeBackupCode(" abcde-23456 "));
        assertTrue(MfaService.randomBackupCode().matches("[A-Z2-9]{5}-[A-Z2-9]{5}"));
        assertEquals("a***@x.com", MfaService.maskEmail("abc@x.com"));
        assertEquals("", MfaService.maskEmail("nope"));
        assertEquals(MfaService.hash("x"), MfaService.hash("x"));
        assertNotEquals(MfaService.hash("x"), MfaService.hash("y"));
    }
}
