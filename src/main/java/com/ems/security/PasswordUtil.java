
package com.ems.security;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

public class PasswordUtil {

    private static final int ITERATIONS = 210000;
    private static final int KEY_LENGTH = 256;

    // Generate a random salt
    public static String generateSalt() {

        byte[] salt = new byte[16];

        SecureRandom random = new SecureRandom();
        random.nextBytes(salt);

        return Base64.getEncoder().encodeToString(salt);
    }

    // Hash the password using PBKDF2
    public static String hashPassword(String password, String salt) {

        PBEKeySpec spec = new PBEKeySpec(
            password.toCharArray(),
            Base64.getDecoder().decode(salt),
            ITERATIONS,
            KEY_LENGTH
        );

        try {
            SecretKeyFactory factory =
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");

            byte[] hash = factory.generateSecret(spec).getEncoded();

            return Base64.getEncoder().encodeToString(hash);

        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(
                "Password hashing failed.", e
            );

        } finally {
            spec.clearPassword();
        }
    }

    // Verify the entered password
    public static boolean verifyPassword(
            String password, String salt, String storedHash) {

        if (password == null || salt == null || storedHash == null) {
            return false;
        }

        try {
            String enteredHash = hashPassword(password, salt);

            byte[] enteredBytes =
                Base64.getDecoder().decode(enteredHash);

            byte[] storedBytes =
                Base64.getDecoder().decode(storedHash);

            return java.security.MessageDigest.isEqual(
                enteredBytes, storedBytes
            );

        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}

