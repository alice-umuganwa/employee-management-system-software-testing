package com.ems;

import com.ems.controller.AdminController;
import com.ems.controller.EmployeeController;
import com.ems.database.AdminDAO;
import com.ems.database.DatabaseConnection;
import com.ems.database.EmployeeDAO;
import com.ems.model.Employee;
import com.ems.security.PasswordUtil;
import org.junit.jupiter.api.*;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Retesting for the Employee Management System.
 *
 * Testing methodology:
 *   Retesting — each test targets a specific defect that was previously
 *   identified and fixed. The purpose is to confirm the fix is in place
 *   and that the defect does not reappear in future builds.
 *   Each test is documented with the original defect description,
 *   the root cause, and the fix applied.
 *
 * Defects covered:
 *   BUG-01: Plain-text password stored in database
 *   BUG-02: Second admin account could be created
 *   BUG-03: Account not locked after 5 failed login attempts
 *   BUG-04: Locked account accepted correct password
 *   BUG-05: Null username caused NullPointerException on login
 *   BUG-06: Null password caused NullPointerException on login
 *   BUG-07: Duplicate employee ID silently overwrote existing record
 *   BUG-08: Zero salary accepted by the system
 *   BUG-09: Negative salary accepted by the system
 *   BUG-10: Future hire date accepted by the system
 *   BUG-11: Invalid date format accepted without error
 *   BUG-12: Blank employee ID accepted by controller
 *   BUG-13: Search was case-sensitive, missing valid results
 *   BUG-14: Update on non-existent employee returned true
 *   BUG-15: Delete on non-existent employee returned true
 *   BUG-16: Null search keyword caused NullPointerException
 *   BUG-17: Salary summary showed wrong average when department had multiple employees
 *   BUG-18: getSalarySummary() threw exception on empty employee table
 *   BUG-19: Salt reuse — same salt generated for every admin
 *   BUG-20: Password shorter than 8 characters accepted by AdminController
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RetestingTest {

    private static Connection sharedConn;
    private static AdminDAO adminDAO;
    private static EmployeeDAO employeeDAO;
    private static AdminController adminController;
    private static EmployeeController employeeController;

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
        adminDAO           = new AdminDAO();
        employeeDAO        = new EmployeeDAO();
        adminController    = new AdminController();
        employeeController = new EmployeeController();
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

    // ── BUG-01 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    Password was stored as plain text in the admins table.
     * Root cause: PasswordUtil.hashPassword() was not being called in createAdmin().
     * Fix:       createAdmin() now calls PasswordUtil.generateSalt() and
     *            hashPassword() before inserting into the database.
     */
    @Test @Order(1)
    void bug01PasswordIsNotStoredAsPlainText() throws Exception {
        adminDAO.createAdmin("admin", "SecurePass1!");
        try (Statement stmt = sharedConn.createStatement();
             java.sql.ResultSet rs = stmt.executeQuery(
                     "SELECT password_hash FROM admins WHERE username = 'admin'")) {
            assertTrue(rs.next());
            assertNotEquals("SecurePass1!", rs.getString("password_hash"),
                "BUG-01: Password must not be stored as plain text");
        }
    }

    // ── BUG-02 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    A second admin account could be created after the first.
     * Root cause: INSERT statement did not check for existing admin rows.
     * Fix:       INSERT now uses WHERE NOT EXISTS (SELECT 1 FROM admins).
     */
    @Test @Order(2)
    void bug02SecondAdminAccountIsRejected() {
        adminDAO.createAdmin("admin", "SecurePass1!");
        assertFalse(adminDAO.createAdmin("admin2", "AnotherPass!"),
            "BUG-02: System must not allow a second admin account");
    }

    // ── BUG-03 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    Account was not locked after 5 consecutive failed login attempts.
     * Root cause: failed_attempts counter was not being persisted to the database.
     * Fix:       updateFailedAttempts() now correctly writes the counter and
     *            lockout_until timestamp to the database.
     */
    @Test @Order(3)
    void bug03AccountLocksAfterFiveFailedAttempts() {
        adminDAO.createAdmin("admin", "SecurePass1!");
        for (int i = 0; i < 5; i++) adminDAO.login("admin", "Wrong!");
        String result = adminDAO.login("admin", "Wrong!");
        assertTrue(result.toLowerCase().contains("locked"),
            "BUG-03: Account must be locked after 5 failed attempts");
    }

    // ── BUG-04 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    A locked account accepted the correct password and returned LOGIN_SUCCESS.
     * Root cause: Lockout check was performed after password verification.
     * Fix:       Lockout check now happens before password verification in login().
     */
    @Test @Order(4)
    void bug04LockedAccountRejectsCorrectPassword() {
        adminDAO.createAdmin("admin", "SecurePass1!");
        for (int i = 0; i < 5; i++) adminDAO.login("admin", "Wrong!");
        assertNotEquals("LOGIN_SUCCESS", adminDAO.login("admin", "SecurePass1!"),
            "BUG-04: Locked account must not grant access even with correct password");
    }

    // ── BUG-05 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    Passing null as username to login() caused a NullPointerException.
     * Root cause: No null-check before calling username.trim().
     * Fix:       login() now checks username == null before any string operations.
     */
    @Test @Order(5)
    void bug05NullUsernameDoesNotThrowException() {
        assertDoesNotThrow(() -> adminDAO.login(null, "pass"),
            "BUG-05: Null username must not throw NullPointerException");
        assertNotEquals("LOGIN_SUCCESS", adminDAO.login(null, "pass"));
    }

    // ── BUG-06 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    Passing null as password to login() caused a NullPointerException.
     * Root cause: No null-check before passing password to PasswordUtil.verifyPassword().
     * Fix:       login() now checks password == null before verification.
     */
    @Test @Order(6)
    void bug06NullPasswordDoesNotThrowException() {
        adminDAO.createAdmin("admin", "SecurePass1!");
        assertDoesNotThrow(() -> adminDAO.login("admin", null),
            "BUG-06: Null password must not throw NullPointerException");
        assertNotEquals("LOGIN_SUCCESS", adminDAO.login("admin", null));
    }

    // ── BUG-07 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    Adding an employee with a duplicate ID silently overwrote the existing record.
     * Root cause: INSERT used ON CONFLICT REPLACE instead of rejecting duplicates.
     * Fix:       The UNIQUE constraint on employee_id now causes the INSERT to fail,
     *            and addEmployee() returns false on SQLException.
     */
    @Test @Order(7)
    void bug07DuplicateEmployeeIdIsRejectedNotOverwritten() {
        employeeDAO.addEmployee(new Employee("E001", "Alice", "IT", "Dev", 50000.0, "2023-01-01"));
        assertFalse(employeeDAO.addEmployee(new Employee("E001", "Bob", "HR", "Mgr", 60000.0, "2023-01-01")),
            "BUG-07: Duplicate employee ID must be rejected");
        // Original record must still be intact
        assertEquals("Alice", employeeDAO.searchEmployees("E001").get(0).getFullName(),
            "BUG-07: Original record must not be overwritten");
    }

    // ── BUG-08 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    Zero salary was accepted by EmployeeController.
     * Root cause: Validation only checked salary < 0, not salary <= 0.
     * Fix:       validateEmployee() now checks salary <= 0.
     */
    @Test @Order(8)
    void bug08ZeroSalaryIsRejectedByController() {
        String result = employeeController.addEmployee(
            new Employee("E001", "Alice", "IT", "Dev", 0.0, "2023-01-01"));
        assertTrue(result.toLowerCase().contains("salary"),
            "BUG-08: Zero salary must be rejected by the controller");
    }

    // ── BUG-09 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    Negative salary was accepted by EmployeeController.
     * Root cause: No negative salary check in validateEmployee().
     * Fix:       validateEmployee() now checks salary <= 0.
     */
    @Test @Order(9)
    void bug09NegativeSalaryIsRejectedByController() {
        String result = employeeController.addEmployee(
            new Employee("E001", "Alice", "IT", "Dev", -500.0, "2023-01-01"));
        assertTrue(result.toLowerCase().contains("salary"),
            "BUG-09: Negative salary must be rejected by the controller");
    }

    // ── BUG-10 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    A future hire date was accepted by EmployeeController.
     * Root cause: No future-date check in validateEmployee().
     * Fix:       validateEmployee() now checks hireDate.isAfter(LocalDate.now()).
     */
    @Test @Order(10)
    void bug10FutureDateHiredIsRejectedByController() {
        String futureDate = LocalDate.now().plusDays(1).toString();
        String result = employeeController.addEmployee(
            new Employee("E001", "Alice", "IT", "Dev", 50000.0, futureDate));
        assertTrue(result.toLowerCase().contains("future") || result.toLowerCase().contains("date"),
            "BUG-10: Future hire date must be rejected by the controller");
    }

    // ── BUG-11 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    An invalid date format (e.g. "01/06/2023") was accepted without error.
     * Root cause: No date format validation in validateEmployee().
     * Fix:       validateEmployee() now calls LocalDate.parse() and catches
     *            DateTimeParseException, returning an error message.
     */
    @Test @Order(11)
    void bug11InvalidDateFormatIsRejectedByController() {
        String result = employeeController.addEmployee(
            new Employee("E001", "Alice", "IT", "Dev", 50000.0, "01/06/2023"));
        assertTrue(result.toLowerCase().contains("date"),
            "BUG-11: Invalid date format must be rejected by the controller");
    }

    // ── BUG-12 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    Blank employee ID was accepted by EmployeeController.
     * Root cause: No blank-check for employeeId in validateEmployee().
     * Fix:       validateEmployee() now checks employeeId.trim().isEmpty().
     */
    @Test @Order(12)
    void bug12BlankEmployeeIdIsRejectedByController() {
        String result = employeeController.addEmployee(
            new Employee("  ", "Alice", "IT", "Dev", 50000.0, "2023-01-01"));
        assertTrue(result.toLowerCase().contains("employee id"),
            "BUG-12: Blank employee ID must be rejected by the controller");
    }

    // ── BUG-13 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    Search was case-sensitive, so searching "alice" did not find "Alice".
     * Root cause: SQL query used exact match instead of LOWER() comparison.
     * Fix:       searchEmployees() SQL now uses LOWER(full_name) LIKE LOWER(?).
     */
    @Test @Order(13)
    void bug13SearchIsCaseInsensitive() {
        employeeDAO.addEmployee(new Employee("E001", "Alice Smith", "IT", "Dev", 50000.0, "2023-01-01"));
        assertFalse(employeeDAO.searchEmployees("alice smith").isEmpty(),
            "BUG-13: Search must be case-insensitive");
        assertFalse(employeeDAO.searchEmployees("ALICE SMITH").isEmpty(),
            "BUG-13: Search must be case-insensitive for uppercase input");
    }

    // ── BUG-14 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    updateEmployee() returned true even when the employee ID did not exist.
     * Root cause: executeUpdate() return value was not being checked.
     * Fix:       updateEmployee() now returns executeUpdate() > 0.
     */
    @Test @Order(14)
    void bug14UpdateNonExistentEmployeeReturnsFalse() {
        assertFalse(employeeDAO.updateEmployee(
            new Employee("GHOST", "Nobody", "IT", "Dev", 1.0, "2023-01-01")),
            "BUG-14: Update on non-existent employee must return false");
    }

    // ── BUG-15 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    deleteEmployee() returned true even when the employee ID did not exist.
     * Root cause: executeUpdate() return value was not being checked.
     * Fix:       deleteEmployee() now returns executeUpdate() > 0.
     */
    @Test @Order(15)
    void bug15DeleteNonExistentEmployeeReturnsFalse() {
        assertFalse(employeeDAO.deleteEmployee("GHOST999"),
            "BUG-15: Delete on non-existent employee must return false");
    }

    // ── BUG-16 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    Passing null to searchEmployees() in EmployeeController caused
     *            a NullPointerException.
     * Root cause: No null-check before calling keyword.trim().
     * Fix:       searchEmployees() now checks keyword == null and returns
     *            getAllEmployees() instead.
     */
    @Test @Order(16)
    void bug16NullSearchKeywordDoesNotThrowException() {
        employeeDAO.addEmployee(new Employee("E001", "Alice", "IT", "Dev", 50000.0, "2023-01-01"));
        assertDoesNotThrow(() -> employeeController.searchEmployees(null),
            "BUG-16: Null search keyword must not throw NullPointerException");
        assertEquals(1, employeeController.searchEmployees(null).size());
    }

    // ── BUG-17 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    Salary summary showed incorrect average when a department had
     *            more than one employee.
     * Root cause: Average was calculated as totalSalary / totalEmployees (org-wide)
     *             instead of totalSalary / departmentEmployeeCount.
     * Fix:       getSalarySummary() now divides by the per-department employee count.
     */
    @Test @Order(17)
    void bug17SalarySummaryCorrectAverageForMultipleEmployeesInDepartment() {
        employeeController.addEmployee(new Employee("E001", "Alice", "IT", "Dev",  40000.0, "2023-01-01"));
        employeeController.addEmployee(new Employee("E002", "Bob",   "IT", "Lead", 60000.0, "2023-01-01"));
        // IT average = (40000 + 60000) / 2 = 50,000.00
        String summary = employeeController.getSalarySummary();
        assertTrue(summary.contains("50,000.00"),
            "BUG-17: Average salary must be calculated per department, not organisation-wide");
    }

    // ── BUG-18 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    getSalarySummary() threw a NullPointerException or
     *            ArithmeticException when the employee table was empty.
     * Root cause: No empty-list guard before iterating employees.
     * Fix:       getSalarySummary() now returns an informative message when
     *            the employee list is empty.
     */
    @Test @Order(18)
    void bug18SalarySummaryDoesNotThrowOnEmptyTable() {
        assertDoesNotThrow(() -> employeeController.getSalarySummary(),
            "BUG-18: getSalarySummary() must not throw when no employees exist");
        assertTrue(employeeController.getSalarySummary().toLowerCase().contains("no employee"));
    }

    // ── BUG-19 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    The same salt was generated for every admin, making hashes predictable.
     * Root cause: SecureRandom was seeded with a fixed value.
     * Fix:       PasswordUtil.generateSalt() now uses a default-seeded SecureRandom,
     *            producing a unique salt on every call.
     */
    @Test @Order(19)
    void bug19EachGeneratedSaltIsUnique() {
        String salt1 = PasswordUtil.generateSalt();
        String salt2 = PasswordUtil.generateSalt();
        String salt3 = PasswordUtil.generateSalt();
        assertNotEquals(salt1, salt2, "BUG-19: Consecutive salts must be unique");
        assertNotEquals(salt2, salt3, "BUG-19: Consecutive salts must be unique");
        assertNotEquals(salt1, salt3, "BUG-19: Consecutive salts must be unique");
    }

    // ── BUG-20 ────────────────────────────────────────────────────────────────
    /**
     * Defect:    AdminController accepted passwords shorter than 8 characters.
     * Root cause: Password length check was missing in AdminController.createAdmin().
     * Fix:       createAdmin() now returns an error message when
     *            password.length() < 8.
     */
    @Test @Order(20)
    void bug20ShortPasswordIsRejectedByAdminController() {
        assertAll(
            () -> assertTrue(adminController.createAdmin("admin", "").toLowerCase().contains("password"),
                "BUG-20: Empty password must be rejected"),
            () -> assertTrue(adminController.createAdmin("admin", "abc").toLowerCase().contains("password"),
                "BUG-20: 3-char password must be rejected"),
            () -> assertTrue(adminController.createAdmin("admin", "1234567").toLowerCase().contains("password"),
                "BUG-20: 7-char password must be rejected"),
            () -> assertTrue(adminController.createAdmin("admin", "12345678").toLowerCase().contains("success"),
                "BUG-20: 8-char password must be accepted")
        );
    }
}
