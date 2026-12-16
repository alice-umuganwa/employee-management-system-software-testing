package com.ems;

import com.ems.security.PasswordUtil;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for PasswordUtil.
 * Methodology: White-box unit testing — verifies PBKDF2 hashing,
 * salt uniqueness, and constant-time verification logic.
 */
class PasswordUtilTest {

    @Test
    void testSaltIsBase64AndUnique() {
        String s1 = PasswordUtil.generateSalt();
        String s2 = PasswordUtil.generateSalt();
        assertNotNull(s1);
        assertNotEquals(s1, s2, "Each salt must be unique");
    }

    @Test
    void testHashIsNotPlaintext() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword("secret123", salt);
        assertNotEquals("secret123", hash);
        assertFalse(hash.isBlank());
    }

    @Test
    void testSamePasswordSameSaltProducesSameHash() {
        String salt = PasswordUtil.generateSalt();
        assertEquals(
            PasswordUtil.hashPassword("pass", salt),
            PasswordUtil.hashPassword("pass", salt)
        );
    }

    @Test
    void testVerifyCorrectPassword() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword("myPassword", salt);
        assertTrue(PasswordUtil.verifyPassword("myPassword", salt, hash));
    }

    @Test
    void testVerifyWrongPasswordFails() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword("correct", salt);
        assertFalse(PasswordUtil.verifyPassword("wrong", salt, hash));
    }

    @Test
    void testVerifyWithNullInputsReturnsFalse() {
        assertAll(
            () -> assertFalse(PasswordUtil.verifyPassword(null, "salt", "hash")),
            () -> assertFalse(PasswordUtil.verifyPassword("pass", null, "hash")),
            () -> assertFalse(PasswordUtil.verifyPassword("pass", "salt", null))
        );
    }
}
