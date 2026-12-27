package com.ecommerce.authservice.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class SecretCipherTest {

    @Test
    void encryptsAndDecrypts() {
        SecretCipher cipher = new SecretCipher("unit-test-secret");
        String encrypted = cipher.encrypt("GEZDGNBVGY3TQOJQ");
        assertNotEquals("GEZDGNBVGY3TQOJQ", encrypted);
        assertEquals("GEZDGNBVGY3TQOJQ", cipher.decrypt(encrypted));
    }

    @Test
    void sameInputGivesDifferentCiphertext() {
        SecretCipher cipher = new SecretCipher("unit-test-secret");
        assertNotEquals(cipher.encrypt("same"), cipher.encrypt("same"));
    }

    @Test
    void wrongKeyCannotDecrypt() {
        String encrypted = new SecretCipher("key-one").encrypt("secret");
        SecretCipher other = new SecretCipher("key-two");
        assertThrows(IllegalStateException.class, () -> other.decrypt(encrypted));
    }
}
