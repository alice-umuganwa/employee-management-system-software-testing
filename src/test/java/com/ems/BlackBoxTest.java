package com.ems;

import com.ems.database.AdminDAO;
import com.ems.database.DatabaseConnection;
import com.ems.database.EmployeeDAO;
import com.ems.model.Employee;
import com.ems.security.PasswordUtil;
import org.junit.jupiter.api.*;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Black-box tests for the Employee Management System.
 *
 * Testing methodology:
 *   Black-box testing — tests are written purely against the public API
 *   (inputs and expected outputs) with no knowledge of internal implementation.
 *   Techniques used:
 *     - Equivalence Partitioning: valid and invalid input classes
 *     - Boundary Value Analysis: edge values at partition boundaries
 *
 * Classes covered:
 *   - Employee (model)
 *   - PasswordUtil
 *   - AdminDAO
 *   - EmployeeDAO
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class BlackBoxTest {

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

    // ── Employee Model — Equivalence Partitioning ────────────────────────────

    /** Valid partition: all fields supplied correctly → getters return exact values */
    @Test
    @Order(1)
    void testEmployeeValidPartitionAllFieldsStored() {
        Employee e = new Employee("E001", "Alice Smith", "IT", "Analyst", 60000.0, "2023-01-01");
        assertAll(
            () -> assertEquals("E001",        e.getEmployeeId()),
            () -> assertEquals("Alice Smith", e.getFullName()),
            () -> assertEquals("IT",          e.getDepartment()),
            () -> assertEquals("Analyst",     e.getPosition()),
            () -> assertEquals(60000.0,       e.getSalary()),
            () -> assertEquals("2023-01-01",  e.getDateHired())
        );
    }

    /** Boundary: minimum positive salary (just above zero) is accepted by model */
    @Test
    @Order(2)
    void testEmployeeSalaryBoundaryJustAboveZero() {
        Employee e = new Employee("E002", "Bob", "HR", "Clerk", 0.01, "2023-01-01");
        assertEquals(0.01, e.getSalary(), 0.001);
    }

    /** Boundary: very large salary value stored without overflow */
    @Test
    @Order(3)
    void testEmployeeSalaryBoundaryMaxDouble() {
        Employee e = new Employee("E003", "Carol", "Finance", "CFO", Double.MAX_VALUE, "2023-01-01");
        assertEquals(Double.MAX_VALUE, e.getSalary());
    }

    /** Valid partition: setId with positive integer updates id */
    @Test
    @Order(4)
    void testEmployeeSetIdValidPartition() {
        Employee e = new Employee("E004", "Dave", "IT", "Dev", 50000.0, "2023-01-01");
        e.setId(100);
        assertEquals(100, e.getId());
    }

    /** Boundary: default id before setId is called is 0 */
    @Test
    @Order(5)
    void testEmployeeDefaultIdBoundaryIsZero() {
        Employee e = new Employee("E005", "Eve", "IT", "Dev", 50000.0, "2023-01-01");
        assertEquals(0, e.getId());
    }

    // ── PasswordUtil — Equivalence Partitioning ──────────────────────────────

    /** Valid partition: generateSalt returns non-null, non-empty string */
    @Test
    @Order(6)
    void testPasswordUtilGenerateSaltValidPartition() {
        String salt = PasswordUtil.generateSalt();
        assertNotNull(salt);
        assertFalse(salt.isBlank());
    }

    /** Valid partition: two salts from same method are different (randomness) */
    @Test
    @Order(7)
    void testPasswordUtilSaltUniquenessPartition() {
        assertNotEquals(PasswordUtil.generateSalt(), PasswordUtil.generateSalt());
    }

    /** Valid partition: hashPassword with valid inputs returns non-blank string */
    @Test
    @Order(8)
    void testPasswordUtilHashValidPartitionReturnsHash() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword("myPassword", salt);
        assertNotNull(hash);
        assertFalse(hash.isBlank());
        assertNotEquals("myPassword", hash);
    }

    /** Valid partition: verifyPassword with correct password returns true */
    @Test
    @Order(9)
    void testPasswordUtilVerifyValidPartitionCorrectPassword() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword("secret", salt);
        assertTrue(PasswordUtil.verifyPassword("secret", salt, hash));
    }

    /** Invalid partition: verifyPassword with wrong password returns false */
    @Test
    @Order(10)
    void testPasswordUtilVerifyInvalidPartitionWrongPassword() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword("secret", salt);
        assertFalse(PasswordUtil.verifyPassword("wrong", salt, hash));
    }

    /** Invalid partition: verifyPassword with any null argument returns false */
    @Test
    @Order(11)
    void testPasswordUtilVerifyNullInputsInvalidPartition() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword("x", salt);
        assertAll(
            () -> assertFalse(PasswordUtil.verifyPassword(null, salt, hash)),
            () -> assertFalse(PasswordUtil.verifyPassword("x", null, hash)),
            () -> assertFalse(PasswordUtil.verifyPassword("x", salt, null))
        );
    }

    // ── AdminDAO — Equivalence Partitioning & Boundary Value Analysis ─────────

    /** Valid partition: createAdmin with valid username and password succeeds */
    @Test
    @Order(12)
    void testAdminDAOCreateValidPartitionSucceeds() {
        assertTrue(adminDAO.createAdmin("admin", "StrongPass1!"));
    }

    /** Invalid partition: createAdmin with null username returns false */
    @Test
    @Order(13)
    void testAdminDAOCreateNullUsernameInvalidPartition() {
        assertFalse(adminDAO.createAdmin(null, "Pass1!"));
    }

    /** Invalid partition: createAdmin with null password returns false */
    @Test
    @Order(14)
    void testAdminDAOCreateNullPasswordInvalidPartition() {
        assertFalse(adminDAO.createAdmin("admin", null));
    }

    /** Boundary: createAdmin with single-character username (minimum valid length) */
    @Test
    @Order(15)
    void testAdminDAOCreateBoundarySingleCharUsername() {
        assertTrue(adminDAO.createAdmin("a", "Pass1!"));
    }

    /** Boundary: only one admin allowed — second createAdmin call returns false */
    @Test
    @Order(16)
    void testAdminDAOCreateBoundaryOnlyOneAdminAllowed() {
        adminDAO.createAdmin("admin", "Pass1!");
        assertFalse(adminDAO.createAdmin("admin2", "Pass2!"));
    }

    /** Valid partition: login with correct credentials returns LOGIN_SUCCESS */
    @Test
    @Order(17)
    void testAdminDAOLoginValidPartitionSuccess() {
        adminDAO.createAdmin("admin", "Pass1!");
        assertEquals("LOGIN_SUCCESS", adminDAO.login("admin", "Pass1!"));
    }

    /** Invalid partition: login with wrong password returns failure message */
    @Test
    @Order(18)
    void testAdminDAOLoginInvalidPartitionWrongPassword() {
        adminDAO.createAdmin("admin", "Pass1!");
        String result = adminDAO.login("admin", "Wrong!");
        assertNotEquals("LOGIN_SUCCESS", result);
        assertFalse(result.isBlank());
    }

    /** Invalid partition: login with unknown username returns invalid message */
    @Test
    @Order(19)
    void testAdminDAOLoginInvalidPartitionUnknownUser() {
        String result = adminDAO.login("ghost", "Pass1!");
        assertTrue(result.contains("Invalid"));
    }

    /** Boundary: exactly 5 failed attempts triggers lockout */
    @Test
    @Order(20)
    void testAdminDAOLoginBoundaryFiveAttemptsTriggersLockout() {
        adminDAO.createAdmin("admin", "Pass1!");
        for (int i = 0; i < 5; i++) {
            adminDAO.login("admin", "Wrong!");
        }
        String result = adminDAO.login("admin", "Wrong!");
        assertTrue(result.toLowerCase().contains("locked"));
    }

    // ── EmployeeDAO — Equivalence Partitioning & Boundary Value Analysis ──────

    /** Valid partition: addEmployee with complete valid data returns true */
    @Test
    @Order(21)
    void testEmployeeDAOAddValidPartitionReturnsTrue() {
        Employee e = new Employee("E001", "Alice", "IT", "Dev", 50000.0, "2023-01-01");
        assertTrue(employeeDAO.addEmployee(e));
    }

    /** Invalid partition: addEmployee with duplicate employee_id returns false */
    @Test
    @Order(22)
    void testEmployeeDAOAddDuplicateIdInvalidPartition() {
        Employee e = new Employee("E001", "Alice", "IT", "Dev", 50000.0, "2023-01-01");
        employeeDAO.addEmployee(e);
        assertFalse(employeeDAO.addEmployee(new Employee("E001", "Bob", "HR", "Mgr", 60000.0, "2023-01-01")));
    }

    /** Valid partition: getAllEmployees returns all added records */
    @Test
    @Order(23)
    void testEmployeeDAOGetAllValidPartitionReturnsAll() {
        employeeDAO.addEmployee(new Employee("E001", "Alice", "IT", "Dev", 50000.0, "2023-01-01"));
        employeeDAO.addEmployee(new Employee("E002", "Bob",   "HR", "Mgr", 60000.0, "2023-01-01"));
        assertEquals(2, employeeDAO.getAllEmployees().size());
    }

    /** Boundary: getAllEmployees on empty table returns empty list (not null) */
    @Test
    @Order(24)
    void testEmployeeDAOGetAllBoundaryEmptyTableReturnsEmptyList() {
        List<Employee> result = employeeDAO.getAllEmployees();
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    /** Valid partition: searchEmployees by exact ID returns matching record */
    @Test
    @Order(25)
    void testEmployeeDAOSearchByIdValidPartition() {
        employeeDAO.addEmployee(new Employee("E001", "Alice", "IT", "Dev", 50000.0, "2023-01-01"));
        List<Employee> result = employeeDAO.searchEmployees("E001");
        assertEquals(1, result.size());
        assertEquals("Alice", result.get(0).getFullName());
    }

    /** Valid partition: searchEmployees by partial name returns all matches */
    @Test
    @Order(26)
    void testEmployeeDAOSearchByPartialNameValidPartition() {
        employeeDAO.addEmployee(new Employee("E001", "Alice Smith", "IT", "Dev", 50000.0, "2023-01-01"));
        employeeDAO.addEmployee(new Employee("E002", "Alice Brown", "HR", "Mgr", 60000.0, "2023-01-01"));
        assertEquals(2, employeeDAO.searchEmployees("Alice").size());
    }

    /** Invalid partition: searchEmployees with no match returns empty list */
    @Test
    @Order(27)
    void testEmployeeDAOSearchNoMatchInvalidPartition() {
        employeeDAO.addEmployee(new Employee("E001", "Alice", "IT", "Dev", 50000.0, "2023-01-01"));
        assertTrue(employeeDAO.searchEmployees("ZZZZ").isEmpty());
    }

    /** Valid partition: updateEmployee changes fields correctly */
    @Test
    @Order(28)
    void testEmployeeDAOUpdateValidPartitionChangesFields() {
        employeeDAO.addEmployee(new Employee("E001", "Alice", "IT", "Dev", 50000.0, "2023-01-01"));
        Employee updated = new Employee("E001", "Alice Updated", "Finance", "Lead", 80000.0, "2023-01-01");
        assertTrue(employeeDAO.updateEmployee(updated));
        assertEquals("Alice Updated", employeeDAO.searchEmployees("E001").get(0).getFullName());
    }

    /** Invalid partition: updateEmployee on non-existent ID returns false */
    @Test
    @Order(29)
    void testEmployeeDAOUpdateNonExistentInvalidPartition() {
        assertFalse(employeeDAO.updateEmployee(new Employee("GHOST", "X", "IT", "Dev", 1.0, "2023-01-01")));
    }

    /** Valid partition: deleteEmployee removes the record */
    @Test
    @Order(30)
    void testEmployeeDAODeleteValidPartitionRemovesRecord() {
        employeeDAO.addEmployee(new Employee("E001", "Alice", "IT", "Dev", 50000.0, "2023-01-01"));
        assertTrue(employeeDAO.deleteEmployee("E001"));
        assertTrue(employeeDAO.getAllEmployees().isEmpty());
    }

    /** Invalid partition: deleteEmployee on non-existent ID returns false */
    @Test
    @Order(31)
    void testEmployeeDAODeleteNonExistentInvalidPartition() {
        assertFalse(employeeDAO.deleteEmployee("GHOST"));
    }

    /** Boundary: search is case-insensitive (lower-case keyword matches mixed-case name) */
    @Test
    @Order(32)
    void testEmployeeDAOSearchBoundaryCaseInsensitive() {
        employeeDAO.addEmployee(new Employee("E001", "Alice Smith", "IT", "Dev", 50000.0, "2023-01-01"));
        assertFalse(employeeDAO.searchEmployees("alice smith").isEmpty());
    }
}
