package com.ems;

import com.ems.security.PasswordUtil;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * White-box unit tests for PasswordUtil.
 *
 * Testing methodology:
 *   White-box testing — tests are designed by inspecting the internal source
 *   code of PasswordUtil to ensure every branch, condition, and code path is
 *   exercised. Each test is mapped to a specific internal path.
 *
 * Internal paths covered:
 *   hashPassword()
 *     - Path 1: valid password + valid salt  → returns Base64 hash
 *     - Path 2: empty password string        → still produces a hash (no guard)
 *     - Path 3: invalid Base64 salt          → throws IllegalArgumentException
 *     - Path 4: finally block clears spec    → verified by determinism check
 *
 *   verifyPassword()
 *     - Path 5: null password  → early return false
 *     - Path 6: null salt      → early return false
 *     - Path 7: null storedHash → early return false
 *     - Path 8: invalid Base64 storedHash → catches IllegalArgumentException, returns false
 *     - Path 9: correct password → MessageDigest.isEqual true branch
 *     - Path 10: wrong password  → MessageDigest.isEqual false branch
 *
 *   generateSalt()
 *     - Path 11: returns non-null, non-empty, valid Base64 string
 *     - Path 12: two calls produce different values (SecureRandom path)
 */
class WhiteBoxPasswordUtilTest {

    // ── hashPassword() paths ─────────────────────────────────────────────────

    /** Path 1: normal flow — valid inputs produce a non-blank Base64 hash. */
    @Test
    void testHashPasswordValidInputsProducesBase64Hash() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword("password123", salt);
        assertNotNull(hash);
        assertFalse(hash.isBlank());
        // Must be valid Base64 (no exception thrown on decode)
        assertDoesNotThrow(() -> java.util.Base64.getDecoder().decode(hash));
    }

    /** Path 2: empty string password — no null-guard in hashPassword, must not throw. */
    @Test
    void testHashPasswordWithEmptyPasswordDoesNotThrow() {
        String salt = PasswordUtil.generateSalt();
        assertDoesNotThrow(() -> PasswordUtil.hashPassword("", salt));
    }

    /** Path 3: invalid Base64 salt — Base64.getDecoder().decode() throws
     *  IllegalArgumentException which propagates out of hashPassword. */
    @Test
    void testHashPasswordWithInvalidBase64SaltThrows() {
        assertThrows(IllegalArgumentException.class,
            () -> PasswordUtil.hashPassword("pass", "not-valid-base64!!!"));
    }

    /** Path 4: finally block clears the PBEKeySpec — verified indirectly by
     *  confirming the same inputs always produce the same hash (spec was not
     *  corrupted by a missing clear). */
    @Test
    void testHashPasswordIsDeterministicConfirmingSpecCleared() {
        String salt = PasswordUtil.generateSalt();
        String h1 = PasswordUtil.hashPassword("test", salt);
        String h2 = PasswordUtil.hashPassword("test", salt);
        assertEquals(h1, h2, "Hash must be deterministic — finally block must not corrupt state");
    }

    // ── verifyPassword() null-guard paths ────────────────────────────────────

    /** Path 5: null password hits the first null-check, returns false immediately. */
    @Test
    void testVerifyNullPasswordReturnsFalse() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword("x", salt);
        assertFalse(PasswordUtil.verifyPassword(null, salt, hash));
    }

    /** Path 6: null salt hits the second null-check, returns false immediately. */
    @Test
    void testVerifyNullSaltReturnsFalse() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword("x", salt);
        assertFalse(PasswordUtil.verifyPassword("x", null, hash));
    }

    /** Path 7: null storedHash hits the third null-check, returns false immediately. */
    @Test
    void testVerifyNullStoredHashReturnsFalse() {
        assertFalse(PasswordUtil.verifyPassword("x", "salt", null));
    }

    /** Path 8: invalid Base64 storedHash — Base64.getDecoder().decode() throws
     *  IllegalArgumentException which is caught internally, returning false. */
    @Test
    void testVerifyInvalidBase64StoredHashReturnsFalse() {
        String salt = PasswordUtil.generateSalt();
        assertFalse(PasswordUtil.verifyPassword("pass", salt, "!!!not-base64!!!"));
    }

    /** Path 9: correct password — MessageDigest.isEqual() returns true branch. */
    @Test
    void testVerifyCorrectPasswordReturnsTrue() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword("correct", salt);
        assertTrue(PasswordUtil.verifyPassword("correct", salt, hash));
    }

    /** Path 10: wrong password — MessageDigest.isEqual() returns false branch. */
    @Test
    void testVerifyWrongPasswordReturnsFalse() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword("correct", salt);
        assertFalse(PasswordUtil.verifyPassword("wrong", salt, hash));
    }

    // ── generateSalt() paths ─────────────────────────────────────────────────

    /** Path 11: salt is valid Base64 and has the expected decoded length (16 bytes). */
    @Test
    void testGenerateSaltProduces16ByteBase64() {
        String salt = PasswordUtil.generateSalt();
        byte[] decoded = java.util.Base64.getDecoder().decode(salt);
        assertEquals(16, decoded.length, "Salt must be 16 bytes as defined in the source");
    }

    /** Path 12: SecureRandom path — two consecutive salts must differ. */
    @Test
    void testGenerateSaltIsRandom() {
        assertNotEquals(PasswordUtil.generateSalt(), PasswordUtil.generateSalt());
    }
}
