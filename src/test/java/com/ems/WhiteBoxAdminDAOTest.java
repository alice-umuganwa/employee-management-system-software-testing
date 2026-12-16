package com.ems;

import com.ems.database.AdminDAO;
import com.ems.database.DatabaseConnection;
import org.junit.jupiter.api.*;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

/**
 * White-box unit tests for AdminDAO.
 *
 * Testing methodology:
 *   White-box testing — tests are designed by inspecting the internal source
 *   code of AdminDAO to ensure every branch and code path is exercised.
 *
 * Internal paths covered:
 *
 *   hasAdmin()
 *     - Path 1: COUNT(*) = 0  → returns false
 *     - Path 2: COUNT(*) > 0  → returns true
 *
 *   createAdmin()
 *     - Path 3: null username          → early return false
 *     - Path 4: blank username         → early return false
 *     - Path 5: null password          → early return false
 *     - Path 6: empty password         → early return false
 *     - Path 7: valid inputs, no admin exists → INSERT succeeds, returns true
 *     - Path 8: valid inputs, admin already exists → WHERE NOT EXISTS blocks INSERT, returns false
 *
 *   login()
 *     - Path 9:  null username         → early return message
 *     - Path 10: blank username        → early return message
 *     - Path 11: null password         → early return message
 *     - Path 12: username not in DB    → "Invalid username or password."
 *     - Path 13: correct password      → resetAttempts() called, returns "LOGIN_SUCCESS"
 *     - Path 14: wrong password (1st)  → increments attempts, returns remaining-attempts message
 *     - Path 15: wrong password x5    → sets lockout_until, returns locked message
 *     - Path 16: account locked, correct password → lockout blocks login
 *     - Path 17: account locked, time expired     → resetAttempts() called, login succeeds
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class WhiteBoxAdminDAOTest {

    private static Connection sharedConn;
    private static AdminDAO dao;

    @BeforeAll
    static void setupDatabase() throws Exception {
        sharedConn = DriverManager.getConnection("jdbc:sqlite::memory:");
        DatabaseConnection.setTestConnection(sharedConn);

        try (Statement stmt = sharedConn.createStatement()) {
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS admins (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    username TEXT NOT NULL UNIQUE,
                    password_hash TEXT NOT NULL,
                    salt TEXT NOT NULL,
                    failed_attempts INTEGER NOT NULL DEFAULT 0,
                    lockout_until TEXT
                )
            """);
        }
        dao = new AdminDAO();
    }

    @AfterEach
    void clearAdmins() throws Exception {
        try (Statement stmt = sharedConn.createStatement()) {
            stmt.execute("DELETE FROM admins");
        }
    }

    @AfterAll
    static void teardown() throws Exception {
        DatabaseConnection.setTestConnection(null);
        sharedConn.close();
    }

    // ── hasAdmin() ───────────────────────────────────────────────────────────

    /** Path 1: COUNT(*) = 0 → false branch of result.getInt(1) > 0 */
    @Test
    @Order(1)
    void testHasAdminPath1ReturnsFalseWhenTableEmpty() {
        assertFalse(dao.hasAdmin());
    }

    /** Path 2: COUNT(*) > 0 → true branch of result.getInt(1) > 0 */
    @Test
    @Order(2)
    void testHasAdminPath2ReturnsTrueAfterInsert() {
        dao.createAdmin("admin", "Pass1!");
        assertTrue(dao.hasAdmin());
    }

    // ── createAdmin() ────────────────────────────────────────────────────────

    /** Path 3: null username hits first null-check, returns false immediately */
    @Test
    @Order(3)
    void testCreateAdminPath3NullUsernameReturnsFalse() {
        assertFalse(dao.createAdmin(null, "Pass1!"));
    }

    /** Path 4: blank username hits trim().isEmpty() check, returns false */
    @Test
    @Order(4)
    void testCreateAdminPath4BlankUsernameReturnsFalse() {
        assertFalse(dao.createAdmin("   ", "Pass1!"));
    }

    /** Path 5: null password hits second null-check, returns false */
    @Test
    @Order(5)
    void testCreateAdminPath5NullPasswordReturnsFalse() {
        assertFalse(dao.createAdmin("admin", null));
    }

    /** Path 6: empty password hits password.isEmpty() check, returns false */
    @Test
    @Order(6)
    void testCreateAdminPath6EmptyPasswordReturnsFalse() {
        assertFalse(dao.createAdmin("admin", ""));
    }

    /** Path 7: valid inputs, table empty → WHERE NOT EXISTS passes, executeUpdate() > 0 */
    @Test
    @Order(7)
    void testCreateAdminPath7ValidInputsSucceeds() {
        assertTrue(dao.createAdmin("admin", "Pass1!"));
        assertTrue(dao.hasAdmin());
    }

    /** Path 8: valid inputs but admin already exists → WHERE NOT EXISTS blocks INSERT,
     *  executeUpdate() = 0, returns false */
    @Test
    @Order(8)
    void testCreateAdminPath8SecondAdminBlockedByWhereNotExists() {
        dao.createAdmin("admin", "Pass1!");
        assertFalse(dao.createAdmin("admin2", "Pass2!"));
    }

    // ── login() ──────────────────────────────────────────────────────────────

    /** Path 9: null username hits first null-check, returns early message */
    @Test
    @Order(9)
    void testLoginPath9NullUsernameReturnsMessage() {
        String result = dao.login(null, "pass");
        assertFalse(result.isBlank());
        assertNotEquals("LOGIN_SUCCESS", result);
    }

    /** Path 10: blank username hits trim().isEmpty() check, returns early message */
    @Test
    @Order(10)
    void testLoginPath10BlankUsernameReturnsMessage() {
        String result = dao.login("  ", "pass");
        assertFalse(result.isBlank());
        assertNotEquals("LOGIN_SUCCESS", result);
    }

    /** Path 11: null password hits password == null check, returns early message */
    @Test
    @Order(11)
    void testLoginPath11NullPasswordReturnsMessage() {
        dao.createAdmin("admin", "Pass1!");
        String result = dao.login("admin", null);
        assertFalse(result.isBlank());
        assertNotEquals("LOGIN_SUCCESS", result);
    }

    /** Path 12: username not found → !result.next() branch → "Invalid username or password." */
    @Test
    @Order(12)
    void testLoginPath12UnknownUsernameReturnsInvalidMessage() {
        String result = dao.login("nobody", "pass");
        assertTrue(result.contains("Invalid"));
    }

    /** Path 13: correct password → PasswordUtil.verifyPassword() true branch →
     *  resetAttempts() called, returns "LOGIN_SUCCESS" */
    @Test
    @Order(13)
    void testLoginPath13CorrectPasswordReturnsLoginSuccess() {
        dao.createAdmin("admin", "CorrectPass!");
        assertEquals("LOGIN_SUCCESS", dao.login("admin", "CorrectPass!"));
    }

    /** Path 14: wrong password (first attempt) → valid=false, attempts++ (1 < 5),
     *  updateFailedAttempts() called with null lockout, returns remaining-attempts message */
    @Test
    @Order(14)
    void testLoginPath14FirstWrongPasswordIncrementsAttemptsAndReturnsRemaining() {
        dao.createAdmin("admin", "CorrectPass!");
        String result = dao.login("admin", "WrongPass!");
        assertTrue(result.contains("Attempts") || result.contains("attempts"),
            "Expected remaining-attempts message but got: " + result);
    }

    /** Path 15: wrong password x5 → attempts reaches MAX_ATTEMPTS (5),
     *  updateFailedAttempts() called with non-null lockout_until, returns locked message */
    @Test
    @Order(15)
    void testLoginPath15FiveWrongPasswordsTriggersLockout() {
        dao.createAdmin("admin", "CorrectPass!");
        for (int i = 0; i < 5; i++) {
            dao.login("admin", "WrongPass!");
        }
        String result = dao.login("admin", "WrongPass!");
        assertTrue(result.toLowerCase().contains("locked"),
            "Expected locked message but got: " + result);
    }

    /** Path 16: account locked, correct password supplied →
     *  now.isBefore(unlockTime) true branch → returns locked message, not LOGIN_SUCCESS */
    @Test
    @Order(16)
    void testLoginPath16LockedAccountBlocksCorrectPassword() {
        dao.createAdmin("admin", "CorrectPass!");
        for (int i = 0; i < 5; i++) {
            dao.login("admin", "WrongPass!");
        }
        String result = dao.login("admin", "CorrectPass!");
        assertNotEquals("LOGIN_SUCCESS", result,
            "Locked account must not allow login even with correct password");
        assertTrue(result.toLowerCase().contains("locked"));
    }

    /** Path 17: lockout_until is in the past → now.isBefore(unlockTime) false branch →
     *  attempts reset to 0, resetAttempts() called, login proceeds normally and succeeds */
    @Test
    @Order(17)
    void testLoginPath17ExpiredLockoutResetsAttemptsAndAllowsLogin() throws Exception {
        dao.createAdmin("admin", "CorrectPass!");

        // Manually set lockout_until to 2 seconds in the past to simulate expiry
        String pastTime = java.time.Instant.now().minusSeconds(2).toString();
        try (Statement stmt = sharedConn.createStatement()) {
            stmt.execute("UPDATE admins SET failed_attempts = 5, lockout_until = '"
                + pastTime + "' WHERE username = 'admin'");
        }

        String result = dao.login("admin", "CorrectPass!");
        assertEquals("LOGIN_SUCCESS", result,
            "Expired lockout must allow login with correct password");
    }
}
