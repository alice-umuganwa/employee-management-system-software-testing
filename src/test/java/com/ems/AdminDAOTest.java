package com.ems;

import com.ems.database.AdminDAO;
import com.ems.database.DatabaseConnection;
import org.junit.jupiter.api.*;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for AdminDAO.
 * Methodology: State-based integration testing with a single shared
 * in-memory SQLite connection. @AfterEach clears rows for test isolation.
 * Covers: admin creation, authentication, input validation, and lockout.
 */
class AdminDAOTest {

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

    // ── ADMIN CREATION ───────────────────────────────────────────────────────

    @Test
    void testHasAdminFalseWhenEmpty() {
        assertFalse(dao.hasAdmin());
    }

    @Test
    void testCreateAdminSucceeds() {
        assertTrue(dao.createAdmin("admin", "StrongPass1!"));
        assertTrue(dao.hasAdmin());
    }

    @Test
    void testCreateSecondAdminFails() {
        dao.createAdmin("admin", "StrongPass1!");
        assertFalse(dao.createAdmin("admin2", "AnotherPass!"));
    }

    @Test
    void testCreateAdminWithBlankUsernameReturnsFalse() {
        assertFalse(dao.createAdmin("  ", "password"));
    }

    @Test
    void testCreateAdminWithNullPasswordReturnsFalse() {
        assertFalse(dao.createAdmin("admin", null));
    }

    // ── LOGIN ────────────────────────────────────────────────────────────────

    @Test
    void testLoginSuccessWithCorrectCredentials() {
        dao.createAdmin("admin", "CorrectPass!");
        assertEquals("LOGIN_SUCCESS", dao.login("admin", "CorrectPass!"));
    }

    @Test
    void testLoginFailsWithWrongPassword() {
        dao.createAdmin("admin", "CorrectPass!");
        String result = dao.login("admin", "WrongPass!");
        assertNotEquals("LOGIN_SUCCESS", result);
        assertTrue(result.contains("Invalid") || result.contains("Attempts") || result.contains("attempts"));
    }

    @Test
    void testLoginFailsWithUnknownUsername() {
        String result = dao.login("nobody", "pass");
        assertTrue(result.contains("Invalid"));
    }

    @Test
    void testLoginWithNullUsernameReturnsMessage() {
        String result = dao.login(null, "pass");
        assertFalse(result.isBlank());
        assertNotEquals("LOGIN_SUCCESS", result);
    }

    @Test
    void testLoginWithNullPasswordReturnsMessage() {
        dao.createAdmin("admin", "pass");
        String result = dao.login("admin", null);
        assertFalse(result.isBlank());
        assertNotEquals("LOGIN_SUCCESS", result);
    }

    // ── LOCKOUT ──────────────────────────────────────────────────────────────

    @Test
    void testAccountLocksAfterFiveFailedAttempts() {
        dao.createAdmin("admin", "RealPass!");

        for (int i = 0; i < 5; i++) {
            dao.login("admin", "WrongPass!");
        }

        String result = dao.login("admin", "WrongPass!");
        assertTrue(result.toLowerCase().contains("locked"), "Account should be locked: " + result);
    }

    @Test
    void testLockedAccountBlocksCorrectPassword() {
        dao.createAdmin("admin", "RealPass!");

        for (int i = 0; i < 5; i++) {
            dao.login("admin", "WrongPass!");
        }

        String result = dao.login("admin", "RealPass!");
        assertNotEquals("LOGIN_SUCCESS", result, "Locked account must not allow login");
    }
}
