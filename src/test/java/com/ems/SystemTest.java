package com.ems;

import com.ems.controller.AdminController;
import com.ems.controller.EmployeeController;
import com.ems.database.DatabaseConnection;
import com.ems.model.Employee;
import org.junit.jupiter.api.*;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * System tests for the Employee Management System.
 *
 * Testing methodology:
 *   System testing — validates the complete system against its requirements
 *   by exercising the full stack through the controller layer (the real
 *   entry point of the application). No component is isolated or mocked.
 *   Tests verify observable system behaviour from the user's perspective,
 *   including all validation rules, business rules, and system constraints.
 *
 * System requirements verified:
 *   REQ-01: System allows only one administrator account
 *   REQ-02: Admin username must not be blank
 *   REQ-03: Admin password must be at least 8 characters
 *   REQ-04: Admin can log in with correct credentials
 *   REQ-05: Login fails with incorrect credentials
 *   REQ-06: Account locks after 5 consecutive failed login attempts
 *   REQ-07: Employee ID is required and must be unique
 *   REQ-08: Employee full name is required
 *   REQ-09: Department is required
 *   REQ-10: Position is required
 *   REQ-11: Salary must be greater than zero
 *   REQ-12: Date hired is required and must be in YYYY-MM-DD format
 *   REQ-13: Date hired cannot be in the future
 *   REQ-14: System can retrieve all employee records
 *   REQ-15: System can search employees by ID or name (case-insensitive)
 *   REQ-16: Empty or null search keyword returns all employees
 *   REQ-17: System can update existing employee details
 *   REQ-18: System can delete an existing employee
 *   REQ-19: System generates a salary summary per department and organisation
 *   REQ-20: Salary summary reports correct totals and averages
 *   REQ-21: Full system workflow — setup to employee lifecycle
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SystemTest {

    private static Connection sharedConn;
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
        adminController = new AdminController();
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

    // helper to build a valid employee
    private Employee validEmployee(String id, String name, String dept, String pos, double salary) {
        return new Employee(id, name, dept, pos, salary, "2023-06-01");
    }

    // ── REQ-01 to REQ-03: Admin Registration ─────────────────────────────────

    /** REQ-01: System allows only one administrator account */
    @Test
    @Order(1)
    void req01OnlyOneAdminAccountAllowed() {
        adminController.createAdmin("admin", "SecurePass1!");
        String result = adminController.createAdmin("admin2", "SecurePass2!");
        assertTrue(result.toLowerCase().contains("unable"),
            "System must reject a second admin account");
    }

    /** REQ-02: Admin username must not be blank */
    @Test
    @Order(2)
    void req02BlankUsernameRejected() {
        String result = adminController.createAdmin("  ", "SecurePass1!");
        assertTrue(result.toLowerCase().contains("username"),
            "System must reject blank username");
    }

    /** REQ-03: Admin password must be at least 8 characters */
    @Test
    @Order(3)
    void req03PasswordTooShortRejected() {
        String result = adminController.createAdmin("admin", "short");
        assertTrue(result.toLowerCase().contains("password"),
            "System must reject passwords shorter than 8 characters");
    }

    /** REQ-03 boundary: password of exactly 8 characters is accepted */
    @Test
    @Order(4)
    void req03BoundaryEightCharPasswordAccepted() {
        String result = adminController.createAdmin("admin", "Pass1234");
        assertTrue(result.toLowerCase().contains("success"),
            "Password of exactly 8 characters must be accepted");
    }

    // ── REQ-04 to REQ-06: Admin Login ─────────────────────────────────────────

    /** REQ-04: Admin can log in with correct credentials */
    @Test
    @Order(5)
    void req04LoginWithCorrectCredentialsSucceeds() {
        adminController.createAdmin("admin", "SecurePass1!");
        assertEquals("LOGIN_SUCCESS", adminController.login("admin", "SecurePass1!"));
    }

    /** REQ-05: Login fails with incorrect password */
    @Test
    @Order(6)
    void req05LoginWithWrongPasswordFails() {
        adminController.createAdmin("admin", "SecurePass1!");
        String result = adminController.login("admin", "WrongPass!");
        assertNotEquals("LOGIN_SUCCESS", result);
        assertFalse(result.isBlank());
    }

    /** REQ-05: Login fails with blank username */
    @Test
    @Order(7)
    void req05LoginWithBlankUsernameRejected() {
        String result = adminController.login("  ", "SecurePass1!");
        assertTrue(result.toLowerCase().contains("username"));
    }

    /** REQ-05: Login fails with blank password */
    @Test
    @Order(8)
    void req05LoginWithBlankPasswordRejected() {
        adminController.createAdmin("admin", "SecurePass1!");
        String result = adminController.login("admin", "");
        assertTrue(result.toLowerCase().contains("password"));
    }

    /** REQ-06: Account locks after 5 consecutive failed login attempts */
    @Test
    @Order(9)
    void req06AccountLocksAfterFiveFailedAttempts() {
        adminController.createAdmin("admin", "SecurePass1!");
        for (int i = 0; i < 5; i++) {
            adminController.login("admin", "WrongPass!");
        }
        String result = adminController.login("admin", "WrongPass!");
        assertTrue(result.toLowerCase().contains("locked"),
            "System must lock account after 5 failed attempts");
    }

    /** REQ-06: Locked account blocks even correct password */
    @Test
    @Order(10)
    void req06LockedAccountBlocksCorrectPassword() {
        adminController.createAdmin("admin", "SecurePass1!");
        for (int i = 0; i < 5; i++) {
            adminController.login("admin", "WrongPass!");
        }
        assertNotEquals("LOGIN_SUCCESS", adminController.login("admin", "SecurePass1!"),
            "Locked account must not grant access even with correct password");
    }

    // ── REQ-07 to REQ-13: Employee Input Validation ───────────────────────────

    /** REQ-07: Employee ID is required */
    @Test
    @Order(11)
    void req07BlankEmployeeIdRejected() {
        Employee e = new Employee("", "Alice", "IT", "Dev", 50000.0, "2023-01-01");
        String result = employeeController.addEmployee(e);
        assertTrue(result.toLowerCase().contains("employee id"),
            "System must reject blank employee ID");
    }

    /** REQ-07: Duplicate employee ID is rejected */
    @Test
    @Order(12)
    void req07DuplicateEmployeeIdRejected() {
        employeeController.addEmployee(validEmployee("E001", "Alice", "IT", "Dev", 50000.0));
        String result = employeeController.addEmployee(validEmployee("E001", "Bob", "HR", "Mgr", 60000.0));
        assertTrue(result.toLowerCase().contains("unable") || result.toLowerCase().contains("already"),
            "System must reject duplicate employee ID");
    }

    /** REQ-08: Full name is required */
    @Test
    @Order(13)
    void req08BlankFullNameRejected() {
        Employee e = new Employee("E001", "", "IT", "Dev", 50000.0, "2023-01-01");
        String result = employeeController.addEmployee(e);
        assertTrue(result.toLowerCase().contains("full name"),
            "System must reject blank full name");
    }

    /** REQ-09: Department is required */
    @Test
    @Order(14)
    void req09BlankDepartmentRejected() {
        Employee e = new Employee("E001", "Alice", "", "Dev", 50000.0, "2023-01-01");
        String result = employeeController.addEmployee(e);
        assertTrue(result.toLowerCase().contains("department"),
            "System must reject blank department");
    }

    /** REQ-10: Position is required */
    @Test
    @Order(15)
    void req10BlankPositionRejected() {
        Employee e = new Employee("E001", "Alice", "IT", "", 50000.0, "2023-01-01");
        String result = employeeController.addEmployee(e);
        assertTrue(result.toLowerCase().contains("position"),
            "System must reject blank position");
    }

    /** REQ-11: Salary must be greater than zero */
    @Test
    @Order(16)
    void req11ZeroSalaryRejected() {
        Employee e = new Employee("E001", "Alice", "IT", "Dev", 0.0, "2023-01-01");
        String result = employeeController.addEmployee(e);
        assertTrue(result.toLowerCase().contains("salary"),
            "System must reject zero salary");
    }

    /** REQ-11: Negative salary is rejected */
    @Test
    @Order(17)
    void req11NegativeSalaryRejected() {
        Employee e = new Employee("E001", "Alice", "IT", "Dev", -1000.0, "2023-01-01");
        String result = employeeController.addEmployee(e);
        assertTrue(result.toLowerCase().contains("salary"),
            "System must reject negative salary");
    }

    /** REQ-12: Date hired is required */
    @Test
    @Order(18)
    void req12BlankDateHiredRejected() {
        Employee e = new Employee("E001", "Alice", "IT", "Dev", 50000.0, "");
        String result = employeeController.addEmployee(e);
        assertTrue(result.toLowerCase().contains("date"),
            "System must reject blank date hired");
    }

    /** REQ-12: Invalid date format is rejected */
    @Test
    @Order(19)
    void req12InvalidDateFormatRejected() {
        Employee e = new Employee("E001", "Alice", "IT", "Dev", 50000.0, "01-01-2023");
        String result = employeeController.addEmployee(e);
        assertTrue(result.toLowerCase().contains("date"),
            "System must reject date not in YYYY-MM-DD format");
    }

    /** REQ-13: Date hired cannot be in the future */
    @Test
    @Order(20)
    void req13FutureDateHiredRejected() {
        String futureDate = LocalDate.now().plusDays(1).toString();
        Employee e = new Employee("E001", "Alice", "IT", "Dev", 50000.0, futureDate);
        String result = employeeController.addEmployee(e);
        assertTrue(result.toLowerCase().contains("future") || result.toLowerCase().contains("date"),
            "System must reject a future hire date");
    }

    /** REQ-13 boundary: today's date is accepted as hire date */
    @Test
    @Order(21)
    void req13BoundaryTodayDateAccepted() {
        String today = LocalDate.now().toString();
        Employee e = new Employee("E001", "Alice", "IT", "Dev", 50000.0, today);
        String result = employeeController.addEmployee(e);
        assertTrue(result.toLowerCase().contains("success"),
            "Today's date must be accepted as a valid hire date");
    }

    // ── REQ-14 to REQ-18: Employee Management Operations ─────────────────────

    /** REQ-14: System retrieves all employee records */
    @Test
    @Order(22)
    void req14GetAllEmployeesReturnsAllRecords() {
        employeeController.addEmployee(validEmployee("E001", "Alice", "IT",      "Dev", 50000.0));
        employeeController.addEmployee(validEmployee("E002", "Bob",   "HR",      "Mgr", 60000.0));
        employeeController.addEmployee(validEmployee("E003", "Carol", "Finance", "Analyst", 70000.0));
        assertEquals(3, employeeController.getAllEmployees().size());
    }

    /** REQ-14: Empty system returns empty list, not null */
    @Test
    @Order(23)
    void req14EmptySystemReturnsEmptyList() {
        List<Employee> result = employeeController.getAllEmployees();
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    /** REQ-15: Search by exact employee ID returns correct record */
    @Test
    @Order(24)
    void req15SearchByIdReturnsCorrectRecord() {
        employeeController.addEmployee(validEmployee("E001", "Alice", "IT", "Dev", 50000.0));
        employeeController.addEmployee(validEmployee("E002", "Bob",   "HR", "Mgr", 60000.0));
        List<Employee> result = employeeController.searchEmployees("E001");
        assertEquals(1, result.size());
        assertEquals("Alice", result.get(0).getFullName());
    }

    /** REQ-15: Search by partial name is case-insensitive */
    @Test
    @Order(25)
    void req15SearchByNameCaseInsensitiveReturnsMatches() {
        employeeController.addEmployee(validEmployee("E001", "Alice Smith", "IT", "Dev", 50000.0));
        employeeController.addEmployee(validEmployee("E002", "Alice Brown", "HR", "Mgr", 60000.0));
        List<Employee> result = employeeController.searchEmployees("alice");
        assertEquals(2, result.size());
    }

    /** REQ-16: Null or empty search keyword returns all employees */
    @Test
    @Order(26)
    void req16NullOrEmptyKeywordReturnsAllEmployees() {
        employeeController.addEmployee(validEmployee("E001", "Alice", "IT", "Dev", 50000.0));
        employeeController.addEmployee(validEmployee("E002", "Bob",   "HR", "Mgr", 60000.0));
        assertEquals(2, employeeController.searchEmployees(null).size());
        assertEquals(2, employeeController.searchEmployees("").size());
    }

    /** REQ-17: System updates existing employee details successfully */
    @Test
    @Order(27)
    void req17UpdateEmployeeSucceeds() {
        employeeController.addEmployee(validEmployee("E001", "Alice", "IT", "Dev", 50000.0));
        Employee updated = new Employee("E001", "Alice Updated", "Finance", "Lead", 90000.0, "2023-06-01");
        String result = employeeController.updateEmployee(updated);
        assertTrue(result.toLowerCase().contains("success"));

        Employee fetched = employeeController.searchEmployees("E001").get(0);
        assertEquals("Alice Updated", fetched.getFullName());
        assertEquals(90000.0, fetched.getSalary());
    }

    /** REQ-17: Update fails for non-existent employee */
    @Test
    @Order(28)
    void req17UpdateNonExistentEmployeeFails() {
        String result = employeeController.updateEmployee(
            validEmployee("GHOST", "Nobody", "IT", "Dev", 1.0));
        assertTrue(result.toLowerCase().contains("not found") || result.toLowerCase().contains("failed"));
    }

    /** REQ-18: System deletes an existing employee successfully */
    @Test
    @Order(29)
    void req18DeleteEmployeeSucceeds() {
        employeeController.addEmployee(validEmployee("E001", "Alice", "IT", "Dev", 50000.0));
        String result = employeeController.deleteEmployee("E001");
        assertTrue(result.toLowerCase().contains("success"));
        assertTrue(employeeController.getAllEmployees().isEmpty());
    }

    /** REQ-18: Delete fails for non-existent employee */
    @Test
    @Order(30)
    void req18DeleteNonExistentEmployeeFails() {
        String result = employeeController.deleteEmployee("GHOST");
        assertTrue(result.toLowerCase().contains("not found") || result.toLowerCase().contains("failed"));
    }

    /** REQ-18: Delete with blank ID is rejected */
    @Test
    @Order(31)
    void req18DeleteWithBlankIdRejected() {
        String result = employeeController.deleteEmployee("  ");
        assertTrue(result.toLowerCase().contains("employee id") || result.toLowerCase().contains("provide"));
    }

    // ── REQ-19 to REQ-20: Salary Summary ─────────────────────────────────────

    /** REQ-19: Salary summary returns message when no employees exist */
    @Test
    @Order(32)
    void req19SalarySummaryEmptySystemReturnsMessage() {
        String result = employeeController.getSalarySummary();
        assertTrue(result.toLowerCase().contains("no employee"),
            "System must inform user when no records are available");
    }

    /** REQ-19: Salary summary contains department and organisation sections */
    @Test
    @Order(33)
    void req19SalarySummaryContainsDepartmentAndOrgSections() {
        employeeController.addEmployee(validEmployee("E001", "Alice", "IT", "Dev", 50000.0));
        String summary = employeeController.getSalarySummary();
        assertTrue(summary.contains("DEPARTMENT SALARY SUMMARY"));
        assertTrue(summary.contains("ORGANIZATION SUMMARY"));
    }

    /** REQ-20: Salary summary reports correct total and average per department */
    @Test
    @Order(34)
    void req20SalarySummaryCorrectTotalsAndAverages() {
        employeeController.addEmployee(validEmployee("E001", "Alice", "IT", "Dev",    60000.0));
        employeeController.addEmployee(validEmployee("E002", "Bob",   "IT", "Lead",   90000.0));
        employeeController.addEmployee(validEmployee("E003", "Carol", "HR", "Manager",80000.0));

        String summary = employeeController.getSalarySummary();

        // IT: total = 150,000 | average = 75,000.00
        assertTrue(summary.contains("150,000"), "IT total salary must be 150,000");
        assertTrue(summary.contains("75,000.00"), "IT average salary must be 75,000.00");

        // HR: total = 80,000 | average = 80,000.00
        assertTrue(summary.contains("80,000"), "HR total salary must be 80,000");

        // Organisation total = 230,000
        assertTrue(summary.contains("230,000"), "Organisation total salary must be 230,000");
    }

    /** REQ-20: Organisation total employee count is correct */
    @Test
    @Order(35)
    void req20SalarySummaryCorrectOrganisationEmployeeCount() {
        employeeController.addEmployee(validEmployee("E001", "Alice", "IT", "Dev",  50000.0));
        employeeController.addEmployee(validEmployee("E002", "Bob",   "HR", "Mgr",  60000.0));
        employeeController.addEmployee(validEmployee("E003", "Carol", "Finance", "Analyst", 70000.0));

        String summary = employeeController.getSalarySummary();
        assertTrue(summary.contains("Total Employees: 3"),
            "Organisation summary must show correct total employee count");
    }

    // ── REQ-21: Full System Workflow ──────────────────────────────────────────

    /**
     * REQ-21: Complete system workflow from first-time setup through the
     * full employee lifecycle — register, login, add, search, update,
     * salary summary, delete.
     */
    @Test
    @Order(36)
    void req21FullSystemWorkflowEndToEnd() {
        // 1. Register admin
        String reg = adminController.createAdmin("admin", "SecurePass1!");
        assertTrue(reg.toLowerCase().contains("success"), "Admin registration must succeed");

        // 2. Login
        assertEquals("LOGIN_SUCCESS", adminController.login("admin", "SecurePass1!"));

        // 3. Add employees
        assertTrue(employeeController.addEmployee(
            validEmployee("E001", "Alice Johnson", "Engineering", "Developer", 75000.0))
            .toLowerCase().contains("success"));
        assertTrue(employeeController.addEmployee(
            validEmployee("E002", "Bob Smith", "HR", "Manager", 80000.0))
            .toLowerCase().contains("success"));
        assertTrue(employeeController.addEmployee(
            validEmployee("E003", "Carol White", "Engineering", "Lead", 95000.0))
            .toLowerCase().contains("success"));

        // 4. View all
        assertEquals(3, employeeController.getAllEmployees().size());

        // 5. Search by name
        List<Employee> engineers = employeeController.searchEmployees("Alice");
        assertEquals(1, engineers.size());
        assertEquals("Alice Johnson", engineers.get(0).getFullName());

        // 6. Update employee
        Employee updated = new Employee("E001", "Alice Johnson", "Engineering", "Senior Developer", 95000.0, "2023-06-01");
        assertTrue(employeeController.updateEmployee(updated).toLowerCase().contains("success"));
        assertEquals("Senior Developer", employeeController.searchEmployees("E001").get(0).getPosition());

        // 7. Salary summary
        String summary = employeeController.getSalarySummary();
        assertTrue(summary.contains("DEPARTMENT SALARY SUMMARY"));
        assertTrue(summary.contains("Total Employees: 3"));

        // 8. Delete employee
        assertTrue(employeeController.deleteEmployee("E002").toLowerCase().contains("success"));
        assertEquals(2, employeeController.getAllEmployees().size());
    }
}
