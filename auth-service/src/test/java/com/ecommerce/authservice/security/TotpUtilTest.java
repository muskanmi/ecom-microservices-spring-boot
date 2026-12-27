package com.ecommerce.authservice.security;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class TotpUtilTest {

    // RFC 6238 test secret "12345678901234567890" (ASCII), SHA-1, last 6 digits of the 8 digit vectors
    private static final String SECRET = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ";

    @Test
    void matchesRfc6238Vectors() {
        assertEquals("287082", TotpUtil.codeAt(SECRET, 59_000L));
        assertEquals("081804", TotpUtil.codeAt(SECRET, 1_111_111_109_000L));
        assertEquals("050471", TotpUtil.codeAt(SECRET, 1_111_111_111_000L));
        assertEquals("005924", TotpUtil.codeAt(SECRET, 1_234_567_890_000L));
        assertEquals("279037", TotpUtil.codeAt(SECRET, 2_000_000_000_000L));
    }

    @Test
    void base32RoundTrips() {
        byte[] raw = "12345678901234567890".getBytes(StandardCharsets.US_ASCII);
        assertEquals(SECRET, TotpUtil.base32Encode(raw));
        assertArrayEquals(raw, TotpUtil.base32Decode(SECRET));
        assertArrayEquals(raw, TotpUtil.base32Decode(SECRET.toLowerCase() + "===="));
    }

    @Test
    void acceptsOneStepOfClockDriftButNotMore() {
        long now = 1_111_111_109_000L; // step boundary region
        String current = TotpUtil.codeAt(SECRET, now);
        assertTrue(TotpUtil.verify(SECRET, current, now));
        assertTrue(TotpUtil.verify(SECRET, current, now + 30_000L));
        assertTrue(TotpUtil.verify(SECRET, current, now - 30_000L));
        assertFalse(TotpUtil.verify(SECRET, current, now + 5 * 30_000L));
    }

    @Test
    void rejectsMalformedCodes() {
        long now = 59_000L;
        assertFalse(TotpUtil.verify(SECRET, null, now));
        assertFalse(TotpUtil.verify(SECRET, "12345", now));
        assertFalse(TotpUtil.verify(SECRET, "12345a", now));
        assertFalse(TotpUtil.verify(SECRET, "", now));
        assertTrue(TotpUtil.verify(SECRET, "287 082", now));
    }

    @Test
    void generatedSecretsAreValidAndUnique() {
        String first = TotpUtil.generateSecret();
        String second = TotpUtil.generateSecret();
        assertEquals(32, first.length());
        assertFalse(first.equals(second));
        assertTrue(TotpUtil.verify(first, TotpUtil.codeAt(first, 1_700_000_000_000L), 1_700_000_000_000L));
    }

    @Test
    void buildsOtpauthUri() {
        String uri = TotpUtil.otpauthUri("Marketplace", "a+b@example.com", SECRET);
        assertTrue(uri.startsWith("otpauth://totp/Marketplace:a%2Bb%40example.com?secret=" + SECRET));
        assertTrue(uri.contains("issuer=Marketplace"));
        assertTrue(uri.contains("digits=6"));
        assertTrue(uri.contains("period=30"));
    }
}
