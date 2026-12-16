
package com.ems.database;

import com.ems.security.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;

public class AdminDAO {

    private static final int MAX_ATTEMPTS = 5;
    private static final int LOCKOUT_SECONDS = 30;

    // Check whether an administrator already exists
    public boolean hasAdmin() {

        String sql = "SELECT COUNT(*) FROM admins";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            return result.next() && result.getInt(1) > 0;

        } catch (SQLException e) {
            System.out.println("Error checking administrator: " + e.getMessage());
            return false;
        }
    }

    // Create the first administrator account only
    public boolean createAdmin(String username, String password) {

        if (username == null || username.trim().isEmpty()
                || password == null || password.isEmpty()) {
            return false;
        }

        String salt = PasswordUtil.generateSalt();
        String passwordHash = PasswordUtil.hashPassword(password, salt);

        String sql = """
            INSERT INTO admins (username, password_hash, salt)
            SELECT ?, ?, ?
            WHERE NOT EXISTS (SELECT 1 FROM admins)
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username.trim());
            statement.setString(2, passwordHash);
            statement.setString(3, salt);

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Admin creation failed: " + e.getMessage());
            return false;
        }
    }

    // Authenticate administrator
    public String login(String username, String password) {

        if (username == null || username.trim().isEmpty()
                || password == null) {
            return "Please enter your username and password.";
        }

        String sql = """
            SELECT password_hash, salt, failed_attempts, lockout_until
            FROM admins
            WHERE username = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username.trim());

            try (ResultSet result = statement.executeQuery()) {

                if (!result.next()) {
                    return "Invalid username or password.";
                }

                int attempts = result.getInt("failed_attempts");
                String lockoutUntil = result.getString("lockout_until");

                if (lockoutUntil != null) {

                    Instant unlockTime = Instant.parse(lockoutUntil);
                    Instant now = Instant.now();

                    if (now.isBefore(unlockTime)) {
                        long remaining = java.time.Duration.between(
                            now, unlockTime
                        ).toSeconds() + 1;

                        return "Account locked. Try again in "
                                + remaining + " seconds.";
                    }

                    attempts = 0;
                    resetAttempts(connection, username.trim());
                }

                String storedHash = result.getString("password_hash");
                String salt = result.getString("salt");

                boolean valid = PasswordUtil.verifyPassword(
                    password, salt, storedHash
                );

                if (valid) {
                    resetAttempts(connection, username.trim());
                    return "LOGIN_SUCCESS";
                }

                attempts++;

                if (attempts >= MAX_ATTEMPTS) {

                    Instant unlockTime = Instant.now()
                            .plusSeconds(LOCKOUT_SECONDS);

                    updateFailedAttempts(
                        connection,
                        username.trim(),
                        attempts,
                        unlockTime.toString()
                    );

                    return "Too many failed attempts. "
                            + "Account locked for 30 seconds.";
                }

                updateFailedAttempts(
                    connection,
                    username.trim(),
                    attempts,
                    null
                );

                return "Invalid username or password. Attempts remaining: "
                        + (MAX_ATTEMPTS - attempts);
            }

        } catch (Exception e) {
            System.out.println("Login error: " + e.getMessage());
            return "Unable to process login.";
        }
    }

    // Update failed login attempts
    private void updateFailedAttempts(
            Connection connection,
            String username,
            int attempts,
            String lockoutUntil) throws SQLException {

        String sql = """
            UPDATE admins
            SET failed_attempts = ?, lockout_until = ?
            WHERE username = ?
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, attempts);
            statement.setString(2, lockoutUntil);
            statement.setString(3, username);
            statement.executeUpdate();
        }
    }

    // Reset failed login attempts
    private void resetAttempts(
            Connection connection,
            String username) throws SQLException {

        String sql = """
            UPDATE admins
            SET failed_attempts = 0, lockout_until = NULL
            WHERE username = ?
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            statement.executeUpdate();
        }
    }
}
