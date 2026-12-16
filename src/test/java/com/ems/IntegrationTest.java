package com.ems;

import com.ems.database.AdminDAO;
import com.ems.database.DatabaseConnection;
import com.ems.database.EmployeeDAO;
import com.ems.model.Employee;
import com.ems.security.PasswordUtil;
import org.junit.jupiter.api.*;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for the Employee Management System.
 *
 * Testing methodology:
 *   Integration testing — verifies that multiple components interact correctly
 *   with each other and with the database layer. Unlike unit tests that isolate
 *   a single class, each test here exercises the collaboration between two or
 *   more real components (no mocks).
 *
 * Component integrations covered:
 *   - PasswordUtil  ↔  AdminDAO       (hashing integrated into admin creation & login)
 *   - AdminDAO      ↔  DatabaseConnection  (SQL operations reach the real DB layer)
 *   - EmployeeDAO   ↔  DatabaseConnection  (CRUD operations persist and retrieve correctly)
 *   - AdminDAO      ↔  EmployeeDAO     (shared connection, independent tables)
 *   - EmployeeDAO   ↔  EmployeeDAO     (sequential operations reflect correct DB state)
 *   - AdminDAO      ↔  PasswordUtil    (lockout + reset cycle with real hash verification)
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class IntegrationTest {

    private static Connection sharedConn;
    private static AdminDAO adminDAO;
    private static EmployeeDAO employeeDAO;

    @BeforeAll
    static void setup() throws Exception {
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
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS employees (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    employee_id TEXT NOT NULL UNIQUE,
                    full_name TEXT NOT NULL,
                    department TEXT NOT NULL,
                    position TEXT NOT NULL,
                    salary REAL NOT NULL CHECK (salary > 0),
                    date_hired TEXT NOT NULL
                )
            """);
        }
        adminDAO = new AdminDAO();
        employeeDAO = new EmployeeDAO();
    }

    @AfterEach
    void clearTables() throws Exception {
        try (Statement stmt = sharedConn.createStatement()) {
            stmt.execute("DELETE FROM admins");
            stmt.execute("DELETE FROM employees");
        }
    }

    @AfterAll
    static void teardown() throws Exception {
        DatabaseConnection.setTestConnection(null);
        sharedConn.close();
    }

    // ── PasswordUtil ↔ AdminDAO ───────────────────────────────────────────────

    /**
     * PasswordUtil.generateSalt() and PasswordUtil.hashPassword() are called
     * internally by AdminDAO.createAdmin(). Verifies the hash stored in the DB
     * is not the plain-text password — confirming PasswordUtil is integrated.
     */
    @Test
    @Order(1)
    void testPasswordUtilIntegratedIntoAdminCreation() throws Exception {
        adminDAO.createAdmin("admin", "SecurePass1!");

        try (Statement stmt = sharedConn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT password_hash, salt FROM admins WHERE username = 'admin'")) {
            assertTrue(rs.next());
            String storedHash = rs.getString("password_hash");
            String storedSalt = rs.getString("salt");

            assertNotEquals("SecurePass1!", storedHash, "Password must not be stored as plain text");
            assertFalse(storedHash.isBlank());
            assertFalse(storedSalt.isBlank());
        }
    }

    /**
     * PasswordUtil.verifyPassword() is called internally by AdminDAO.login().
     * Verifies that the hash stored during createAdmin() is correctly verified
     * during login — confirming the full PasswordUtil ↔ AdminDAO round-trip.
     */
    @Test
    @Order(2)
    void testPasswordUtilVerifyIntegratedIntoAdminLogin() {
        adminDAO.createAdmin("admin", "SecurePass1!");
        assertEquals("LOGIN_SUCCESS", adminDAO.login("admin", "SecurePass1!"),
            "Login must succeed when PasswordUtil correctly verifies the stored hash");
    }

    /**
     * Verifies that a password hashed independently via PasswordUtil matches
     * what AdminDAO stored — confirming both components use the same algorithm.
     */
    @Test
    @Order(3)
    void testPasswordUtilHashMatchesAdminDAOStoredHash() throws Exception {
        adminDAO.createAdmin("admin", "SecurePass1!");

        try (Statement stmt = sharedConn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT password_hash, salt FROM admins WHERE username = 'admin'")) {
            assertTrue(rs.next());
            String storedHash = rs.getString("password_hash");
            String storedSalt = rs.getString("salt");

            assertTrue(PasswordUtil.verifyPassword("SecurePass1!", storedSalt, storedHash),
                "PasswordUtil.verifyPassword must validate the hash that AdminDAO stored");
        }
    }

    // ── AdminDAO ↔ DatabaseConnection ────────────────────────────────────────

    /**
     * AdminDAO.createAdmin() writes to the DB via DatabaseConnection.
     * Verifies the row is actually present in the database after the call.
     */
    @Test
    @Order(4)
    void testAdminDAOWritesPersistToDatabase() throws Exception {
        adminDAO.createAdmin("admin", "SecurePass1!");

        try (Statement stmt = sharedConn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM admins")) {
            assertTrue(rs.next());
            assertEquals(1, rs.getInt(1), "One admin row must exist in the database");
        }
    }

    /**
     * AdminDAO.hasAdmin() reads from the DB via DatabaseConnection.
     * Verifies the read reflects the actual database state after a direct insert.
     */
    @Test
    @Order(5)
    void testAdminDAOReadReflectsActualDatabaseState() throws Exception {
        assertFalse(adminDAO.hasAdmin());

        try (Statement stmt = sharedConn.createStatement()) {
            String salt = PasswordUtil.generateSalt();
            String hash = PasswordUtil.hashPassword("pass", salt);
            stmt.execute("INSERT INTO admins (username, password_hash, salt) VALUES ('admin', '" + hash + "', '" + salt + "')");
        }

        assertTrue(adminDAO.hasAdmin(), "hasAdmin() must reflect the row inserted directly into the DB");
    }

    // ── EmployeeDAO ↔ DatabaseConnection ─────────────────────────────────────

    /**
     * EmployeeDAO.addEmployee() writes via DatabaseConnection.
     * Verifies the row is present in the DB after the call.
     */
    @Test
    @Order(6)
    void testEmployeeDAOAddPersistsToDatabase() throws Exception {
        employeeDAO.addEmployee(new Employee("E001", "Alice", "IT", "Dev", 50000.0, "2023-01-01"));

        try (Statement stmt = sharedConn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM employees")) {
            assertTrue(rs.next());
            assertEquals(1, rs.getInt(1));
        }
    }

    /**
     * EmployeeDAO.getAllEmployees() reads via DatabaseConnection.
     * Verifies the list reflects rows inserted directly into the DB.
     */
    @Test
    @Order(7)
    void testEmployeeDAOGetAllReflectsActualDatabaseState() throws Exception {
        try (Statement stmt = sharedConn.createStatement()) {
            stmt.execute("INSERT INTO employees (employee_id, full_name, department, position, salary, date_hired) VALUES ('E001', 'Alice', 'IT', 'Dev', 50000, '2023-01-01')");
            stmt.execute("INSERT INTO employees (employee_id, full_name, department, position, salary, date_hired) VALUES ('E002', 'Bob', 'HR', 'Mgr', 60000, '2023-01-01')");
        }

        List<Employee> employees = employeeDAO.getAllEmployees();
        assertEquals(2, employees.size(), "getAllEmployees() must return all rows in the database");
    }

    /**
     * EmployeeDAO.deleteEmployee() removes via DatabaseConnection.
     * Verifies the row is gone from the DB after the call.
     */
    @Test
    @Order(8)
    void testEmployeeDAODeleteRemovesFromDatabase() throws Exception {
        employeeDAO.addEmployee(new Employee("E001", "Alice", "IT", "Dev", 50000.0, "2023-01-01"));
        employeeDAO.deleteEmployee("E001");

        try (Statement stmt = sharedConn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM employees")) {
            assertTrue(rs.next());
            assertEquals(0, rs.getInt(1), "Row must be removed from the database after delete");
        }
    }

    // ── EmployeeDAO ↔ EmployeeDAO (sequential state) ─────────────────────────

    /**
     * Add → Update → Search: verifies that sequential EmployeeDAO operations
     * correctly reflect each other's changes in the shared database.
     */
    @Test
    @Order(9)
    void testEmployeeDAOAddThenUpdateThenSearchReflectsChanges() {
        employeeDAO.addEmployee(new Employee("E001", "Alice", "IT", "Dev", 50000.0, "2023-01-01"));
        employeeDAO.updateEmployee(new Employee("E001", "Alice Updated", "Finance", "Lead", 90000.0, "2023-01-01"));

        List<Employee> result = employeeDAO.searchEmployees("E001");
        assertEquals(1, result.size());
        assertEquals("Alice Updated", result.get(0).getFullName());
        assertEquals("Finance", result.get(0).getDepartment());
        assertEquals(90000.0, result.get(0).getSalary());
    }

    /**
     * Add → Delete → GetAll: verifies that delete is reflected in subsequent reads.
     */
    @Test
    @Order(10)
    void testEmployeeDAOAddThenDeleteThenGetAllReturnsEmpty() {
        employeeDAO.addEmployee(new Employee("E001", "Alice", "IT", "Dev", 50000.0, "2023-01-01"));
        employeeDAO.deleteEmployee("E001");
        assertTrue(employeeDAO.getAllEmployees().isEmpty(),
            "getAllEmployees() must return empty after the only record is deleted");
    }

    // ── AdminDAO ↔ EmployeeDAO (shared connection, independent tables) ────────

    /**
     * Verifies that AdminDAO and EmployeeDAO operations on the same shared
     * connection do not interfere with each other's tables.
     */
    @Test
    @Order(11)
    void testAdminDAOAndEmployeeDAOOperateIndependentlyOnSharedConnection() {
        adminDAO.createAdmin("admin", "SecurePass1!");
        employeeDAO.addEmployee(new Employee("E001", "Alice", "IT", "Dev", 50000.0, "2023-01-01"));

        assertTrue(adminDAO.hasAdmin(), "Admin table must be unaffected by employee operations");
        assertEquals(1, employeeDAO.getAllEmployees().size(), "Employee table must be unaffected by admin operations");
    }

    // ── AdminDAO ↔ PasswordUtil (lockout + reset cycle) ──────────────────────

    /**
     * Verifies the full lockout and reset cycle:
     * failed attempts increment (PasswordUtil returns false) →
     * lockout is set → correct password is blocked →
     * after expiry, resetAttempts() clears the lockout →
     * PasswordUtil.verifyPassword() succeeds again.
     */
    @Test
    @Order(12)
    void testAdminLockoutAndResetCycleIntegration() throws Exception {
        adminDAO.createAdmin("admin", "SecurePass1!");

        // Trigger lockout
        for (int i = 0; i < 5; i++) {
            adminDAO.login("admin", "WrongPass!");
        }
        assertNotEquals("LOGIN_SUCCESS", adminDAO.login("admin", "SecurePass1!"),
            "Correct password must be blocked while account is locked");

        // Simulate lockout expiry by setting lockout_until to the past
        String pastTime = java.time.Instant.now().minusSeconds(5).toString();
        try (Statement stmt = sharedConn.createStatement()) {
            stmt.execute("UPDATE admins SET lockout_until = '" + pastTime + "' WHERE username = 'admin'");
        }

        // After expiry, login with correct password must succeed
        assertEquals("LOGIN_SUCCESS", adminDAO.login("admin", "SecurePass1!"),
            "Login must succeed after lockout expires and attempts are reset");
    }

    /**
     * Verifies that a successful login resets the failed_attempts counter to 0
     * in the database — confirming AdminDAO.resetAttempts() integrates with the DB.
     */
    @Test
    @Order(13)
    void testSuccessfulLoginResetsFailedAttemptsInDatabase() throws Exception {
        adminDAO.createAdmin("admin", "SecurePass1!");

        // Cause some failed attempts
        adminDAO.login("admin", "WrongPass!");
        adminDAO.login("admin", "WrongPass!");

        // Successful login should reset attempts
        adminDAO.login("admin", "SecurePass1!");

        try (Statement stmt = sharedConn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT failed_attempts FROM admins WHERE username = 'admin'")) {
            assertTrue(rs.next());
            assertEquals(0, rs.getInt("failed_attempts"),
                "failed_attempts must be reset to 0 after a successful login");
        }
    }
}
