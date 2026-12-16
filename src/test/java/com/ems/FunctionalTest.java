package com.ems;

import com.ems.database.AdminDAO;
import com.ems.database.DatabaseConnection;
import com.ems.database.EmployeeDAO;
import com.ems.model.Employee;
import org.junit.jupiter.api.*;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Functional tests for the Employee Management System.
 *
 * Testing methodology:
 *   Functional testing — tests verify complete end-to-end user-facing
 *   workflows and system behaviour from the user's perspective.
 *   Each test represents a real use-case scenario a user would perform,
 *   validating that the system produces the correct observable outcome.
 *
 * Scenarios covered:
 *   Scenario 1:  First-time setup — admin registers successfully
 *   Scenario 2:  Admin cannot register twice
 *   Scenario 3:  Admin logs in with correct credentials
 *   Scenario 4:  Admin login fails with wrong password
 *   Scenario 5:  Admin account locks after 5 failed login attempts
 *   Scenario 6:  Locked account rejects correct password
 *   Scenario 7:  Add a new employee to the system
 *   Scenario 8:  Duplicate employee ID is rejected
 *   Scenario 9:  View all employees after adding multiple records
 *   Scenario 10: Search employee by ID
 *   Scenario 11: Search employee by name (partial, case-insensitive)
 *   Scenario 12: Search returns empty when no match found
 *   Scenario 13: Update employee details
 *   Scenario 14: Update fails for non-existent employee
 *   Scenario 15: Delete an employee
 *   Scenario 16: Delete fails for non-existent employee
 *   Scenario 17: Full workflow — register, login, add, search, update, delete
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FunctionalTest {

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

    // ── Admin Scenarios ───────────────────────────────────────────────────────

    /** Scenario 1: A new system has no admin — first-time setup registers successfully */
    @Test
    @Order(1)
    void scenario1FirstTimeAdminRegistrationSucceeds() {
        assertFalse(adminDAO.hasAdmin(), "System should have no admin initially");
        assertTrue(adminDAO.createAdmin("admin", "SecurePass1!"));
        assertTrue(adminDAO.hasAdmin(), "Admin should exist after registration");
    }

    /** Scenario 2: Admin tries to register a second account — system rejects it */
    @Test
    @Order(2)
    void scenario2SecondAdminRegistrationIsRejected() {
        adminDAO.createAdmin("admin", "SecurePass1!");
        assertFalse(adminDAO.createAdmin("admin2", "AnotherPass!"),
            "System must not allow a second admin account");
    }

    /** Scenario 3: Admin enters correct username and password — login succeeds */
    @Test
    @Order(3)
    void scenario3AdminLoginWithCorrectCredentialsSucceeds() {
        adminDAO.createAdmin("admin", "SecurePass1!");
        assertEquals("LOGIN_SUCCESS", adminDAO.login("admin", "SecurePass1!"));
    }

    /** Scenario 4: Admin enters wrong password — login fails with informative message */
    @Test
    @Order(4)
    void scenario4AdminLoginWithWrongPasswordFails() {
        adminDAO.createAdmin("admin", "SecurePass1!");
        String result = adminDAO.login("admin", "WrongPass!");
        assertNotEquals("LOGIN_SUCCESS", result);
        assertFalse(result.isBlank());
    }

    /** Scenario 5: Admin fails login 5 times — account gets locked */
    @Test
    @Order(5)
    void scenario5AccountLocksAfterFiveFailedAttempts() {
        adminDAO.createAdmin("admin", "SecurePass1!");
        for (int i = 0; i < 5; i++) {
            adminDAO.login("admin", "WrongPass!");
        }
        String result = adminDAO.login("admin", "WrongPass!");
        assertTrue(result.toLowerCase().contains("locked"),
            "Account should be locked after 5 failed attempts");
    }

    /** Scenario 6: Locked account rejects even the correct password */
    @Test
    @Order(6)
    void scenario6LockedAccountRejectsCorrectPassword() {
        adminDAO.createAdmin("admin", "SecurePass1!");
        for (int i = 0; i < 5; i++) {
            adminDAO.login("admin", "WrongPass!");
        }
        assertNotEquals("LOGIN_SUCCESS", adminDAO.login("admin", "SecurePass1!"),
            "Locked account must not grant access even with correct password");
    }

    // ── Employee Management Scenarios ─────────────────────────────────────────

    /** Scenario 7: Admin adds a new employee — record is saved successfully */
    @Test
    @Order(7)
    void scenario7AddNewEmployeeSucceeds() {
        Employee e = new Employee("EMP001", "Jane Doe", "Engineering", "Developer", 75000.0, "2024-01-15");
        assertTrue(employeeDAO.addEmployee(e));
        assertEquals(1, employeeDAO.getAllEmployees().size());
    }

    /** Scenario 8: Admin tries to add employee with existing ID — system rejects it */
    @Test
    @Order(8)
    void scenario8DuplicateEmployeeIdIsRejected() {
        employeeDAO.addEmployee(new Employee("EMP001", "Jane Doe", "Engineering", "Developer", 75000.0, "2024-01-15"));
        assertFalse(employeeDAO.addEmployee(new Employee("EMP001", "John Smith", "HR", "Manager", 80000.0, "2024-02-01")),
            "Duplicate employee ID must be rejected");
    }

    /** Scenario 9: Admin views all employees — all added records are returned */
    @Test
    @Order(9)
    void scenario9ViewAllEmployeesReturnsAllRecords() {
        employeeDAO.addEmployee(new Employee("EMP001", "Jane Doe",   "Engineering", "Developer", 75000.0, "2024-01-15"));
        employeeDAO.addEmployee(new Employee("EMP002", "John Smith", "HR",          "Manager",   80000.0, "2024-02-01"));
        employeeDAO.addEmployee(new Employee("EMP003", "Mary Jane",  "Finance",     "Analyst",   70000.0, "2024-03-10"));
        List<Employee> all = employeeDAO.getAllEmployees();
        assertEquals(3, all.size());
    }

    /** Scenario 10: Admin searches for an employee by exact ID — correct record returned */
    @Test
    @Order(10)
    void scenario10SearchByEmployeeIdReturnsCorrectRecord() {
        employeeDAO.addEmployee(new Employee("EMP001", "Jane Doe", "Engineering", "Developer", 75000.0, "2024-01-15"));
        employeeDAO.addEmployee(new Employee("EMP002", "John Smith", "HR", "Manager", 80000.0, "2024-02-01"));
        List<Employee> result = employeeDAO.searchEmployees("EMP001");
        assertEquals(1, result.size());
        assertEquals("Jane Doe", result.get(0).getFullName());
    }

    /** Scenario 11: Admin searches by partial name (case-insensitive) — all matches returned */
    @Test
    @Order(11)
    void scenario11SearchByPartialNameCaseInsensitiveReturnsMatches() {
        employeeDAO.addEmployee(new Employee("EMP001", "Jane Doe",  "Engineering", "Developer", 75000.0, "2024-01-15"));
        employeeDAO.addEmployee(new Employee("EMP002", "Jane Smith","HR",          "Manager",   80000.0, "2024-02-01"));
        employeeDAO.addEmployee(new Employee("EMP003", "Bob Jones", "Finance",     "Analyst",   70000.0, "2024-03-10"));
        List<Employee> result = employeeDAO.searchEmployees("jane");
        assertEquals(2, result.size(), "Case-insensitive search should return both Jane records");
    }

    /** Scenario 12: Admin searches for a name that doesn't exist — empty result returned */
    @Test
    @Order(12)
    void scenario12SearchWithNoMatchReturnsEmptyList() {
        employeeDAO.addEmployee(new Employee("EMP001", "Jane Doe", "Engineering", "Developer", 75000.0, "2024-01-15"));
        List<Employee> result = employeeDAO.searchEmployees("NONEXISTENT");
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    /** Scenario 13: Admin updates employee details — changes are persisted correctly */
    @Test
    @Order(13)
    void scenario13UpdateEmployeeDetailsArePersisted() {
        employeeDAO.addEmployee(new Employee("EMP001", "Jane Doe", "Engineering", "Developer", 75000.0, "2024-01-15"));
        Employee updated = new Employee("EMP001", "Jane Doe", "Engineering", "Senior Developer", 95000.0, "2024-01-15");
        assertTrue(employeeDAO.updateEmployee(updated));

        Employee fetched = employeeDAO.searchEmployees("EMP001").get(0);
        assertEquals("Senior Developer", fetched.getPosition());
        assertEquals(95000.0, fetched.getSalary());
    }

    /** Scenario 14: Admin tries to update a non-existent employee — operation fails gracefully */
    @Test
    @Order(14)
    void scenario14UpdateNonExistentEmployeeFailsGracefully() {
        assertFalse(employeeDAO.updateEmployee(
            new Employee("GHOST999", "Nobody", "IT", "Dev", 1.0, "2023-01-01")));
    }

    /** Scenario 15: Admin deletes an employee — record is removed from the system */
    @Test
    @Order(15)
    void scenario15DeleteEmployeeRemovesRecord() {
        employeeDAO.addEmployee(new Employee("EMP001", "Jane Doe", "Engineering", "Developer", 75000.0, "2024-01-15"));
        assertTrue(employeeDAO.deleteEmployee("EMP001"));
        assertTrue(employeeDAO.getAllEmployees().isEmpty(), "Employee list should be empty after deletion");
    }

    /** Scenario 16: Admin tries to delete a non-existent employee — operation fails gracefully */
    @Test
    @Order(16)
    void scenario16DeleteNonExistentEmployeeFailsGracefully() {
        assertFalse(employeeDAO.deleteEmployee("GHOST999"));
    }

    /** Scenario 17: Full end-to-end workflow —
     *  register admin → login → add employee → search → update → delete */
    @Test
    @Order(17)
    void scenario17FullWorkflowEndToEnd() {
        // Step 1: Register admin
        assertTrue(adminDAO.createAdmin("admin", "SecurePass1!"));

        // Step 2: Login
        assertEquals("LOGIN_SUCCESS", adminDAO.login("admin", "SecurePass1!"));

        // Step 3: Add employee
        Employee emp = new Employee("EMP001", "Alice Johnson", "IT", "Engineer", 70000.0, "2024-06-01");
        assertTrue(employeeDAO.addEmployee(emp));

        // Step 4: Search by ID
        List<Employee> found = employeeDAO.searchEmployees("EMP001");
        assertEquals(1, found.size());
        assertEquals("Alice Johnson", found.get(0).getFullName());

        // Step 5: Update employee
        Employee updated = new Employee("EMP001", "Alice Johnson", "IT", "Senior Engineer", 90000.0, "2024-06-01");
        assertTrue(employeeDAO.updateEmployee(updated));
        assertEquals("Senior Engineer", employeeDAO.searchEmployees("EMP001").get(0).getPosition());

        // Step 6: Delete employee
        assertTrue(employeeDAO.deleteEmployee("EMP001"));
        assertTrue(employeeDAO.getAllEmployees().isEmpty());
    }
}
