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
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression tests for the Employee Management System.
 *
 * Testing methodology:
 *   Regression testing — re-executes a broad set of previously verified
 *   test cases after any code change, fix, or new feature addition to
 *   confirm that existing functionality has not been broken.
 *   Tests cover every layer: model, security, DAO, and controller.
 *
 * Coverage areas:
 *   REGR-01 to REGR-05:  Employee model integrity
 *   REGR-06 to REGR-10:  PasswordUtil core behaviour
 *   REGR-11 to REGR-17:  AdminDAO core behaviour
 *   REGR-18 to REGR-26:  EmployeeDAO core behaviour
 *   REGR-27 to REGR-33:  AdminController validation
 *   REGR-34 to REGR-45:  EmployeeController validation and operations
 *   REGR-46 to REGR-50:  Salary summary correctness
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RegressionTest {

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
        adminDAO        = new AdminDAO();
        employeeDAO     = new EmployeeDAO();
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

    private Employee emp(String id, String name, String dept, String pos, double salary) {
        return new Employee(id, name, dept, pos, salary, "2023-06-01");
    }

    // ── REGR-01 to REGR-05: Employee Model ───────────────────────────────────

    @Test @Order(1)
    void regr01EmployeeConstructorStoresAllFields() {
        Employee e = new Employee("E001", "Alice", "IT", "Dev", 60000.0, "2023-01-01");
        assertAll(
            () -> assertEquals("E001",       e.getEmployeeId()),
            () -> assertEquals("Alice",      e.getFullName()),
            () -> assertEquals("IT",         e.getDepartment()),
            () -> assertEquals("Dev",        e.getPosition()),
            () -> assertEquals(60000.0,      e.getSalary()),
            () -> assertEquals("2023-01-01", e.getDateHired())
        );
    }

    @Test @Order(2)
    void regr02EmployeeDefaultIdIsZero() {
        assertEquals(0, emp("E001", "Alice", "IT", "Dev", 50000.0).getId());
    }

    @Test @Order(3)
    void regr03EmployeeSetIdUpdatesCorrectly() {
        Employee e = emp("E001", "Alice", "IT", "Dev", 50000.0);
        e.setId(99);
        assertEquals(99, e.getId());
    }

    @Test @Order(4)
    void regr04EmployeeDepartmentAndPositionNotSwapped() {
        Employee e = new Employee("E001", "Alice", "Finance", "Accountant", 50000.0, "2023-01-01");
        assertEquals("Finance",    e.getDepartment());
        assertEquals("Accountant", e.getPosition());
    }

    @Test @Order(5)
    void regr05EmployeeSalaryStoredExactly() {
        Employee e = emp("E001", "Alice", "IT", "Dev", 123456.78);
        assertEquals(123456.78, e.getSalary(), 0.001);
    }

    // ── REGR-06 to REGR-10: PasswordUtil ─────────────────────────────────────

    @Test @Order(6)
    void regr06GenerateSaltReturnsNonBlankString() {
        String salt = PasswordUtil.generateSalt();
        assertNotNull(salt);
        assertFalse(salt.isBlank());
    }

    @Test @Order(7)
    void regr07TwoSaltsAreAlwaysUnique() {
        assertNotEquals(PasswordUtil.generateSalt(), PasswordUtil.generateSalt());
    }

    @Test @Order(8)
    void regr08HashPasswordDoesNotReturnPlaintext() {
        String salt = PasswordUtil.generateSalt();
        assertNotEquals("myPassword", PasswordUtil.hashPassword("myPassword", salt));
    }

    @Test @Order(9)
    void regr09VerifyPasswordCorrectReturnsTrue() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword("pass123", salt);
        assertTrue(PasswordUtil.verifyPassword("pass123", salt, hash));
    }

    @Test @Order(10)
    void regr10VerifyPasswordWrongReturnsFalse() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword("pass123", salt);
        assertFalse(PasswordUtil.verifyPassword("wrong", salt, hash));
    }

    // ── REGR-11 to REGR-17: AdminDAO ─────────────────────────────────────────

    @Test @Order(11)
    void regr11HasAdminFalseOnEmptyTable() {
        assertFalse(adminDAO.hasAdmin());
    }

    @Test @Order(12)
    void regr12CreateAdminSucceedsOnFirstCall() {
        assertTrue(adminDAO.createAdmin("admin", "Pass1!"));
        assertTrue(adminDAO.hasAdmin());
    }

    @Test @Order(13)
    void regr13CreateAdminRejectsNullUsername() {
        assertFalse(adminDAO.createAdmin(null, "Pass1!"));
    }

    @Test @Order(14)
    void regr14CreateAdminRejectsNullPassword() {
        assertFalse(adminDAO.createAdmin("admin", null));
    }

    @Test @Order(15)
    void regr15LoginSuccessWithCorrectCredentials() {
        adminDAO.createAdmin("admin", "Pass1!");
        assertEquals("LOGIN_SUCCESS", adminDAO.login("admin", "Pass1!"));
    }

    @Test @Order(16)
    void regr16LoginFailsWithWrongPassword() {
        adminDAO.createAdmin("admin", "Pass1!");
        assertNotEquals("LOGIN_SUCCESS", adminDAO.login("admin", "Wrong!"));
    }

    @Test @Order(17)
    void regr17AccountLocksAfterFiveFailedAttempts() {
        adminDAO.createAdmin("admin", "Pass1!");
        for (int i = 0; i < 5; i++) adminDAO.login("admin", "Wrong!");
        assertTrue(adminDAO.login("admin", "Wrong!").toLowerCase().contains("locked"));
    }

    // ── REGR-18 to REGR-26: EmployeeDAO ──────────────────────────────────────

    @Test @Order(18)
    void regr18AddEmployeeReturnsTrue() {
        assertTrue(employeeDAO.addEmployee(emp("E001", "Alice", "IT", "Dev", 50000.0)));
    }

    @Test @Order(19)
    void regr19DuplicateEmployeeIdReturnsFalse() {
        employeeDAO.addEmployee(emp("E001", "Alice", "IT", "Dev", 50000.0));
        assertFalse(employeeDAO.addEmployee(emp("E001", "Bob", "HR", "Mgr", 60000.0)));
    }

    @Test @Order(20)
    void regr20GetAllEmployeesReturnsCorrectCount() {
        employeeDAO.addEmployee(emp("E001", "Alice", "IT",      "Dev", 50000.0));
        employeeDAO.addEmployee(emp("E002", "Bob",   "HR",      "Mgr", 60000.0));
        employeeDAO.addEmployee(emp("E003", "Carol", "Finance", "Analyst", 70000.0));
        assertEquals(3, employeeDAO.getAllEmployees().size());
    }

    @Test @Order(21)
    void regr21GetAllEmployeesEmptyTableReturnsEmptyList() {
        assertTrue(employeeDAO.getAllEmployees().isEmpty());
    }

    @Test @Order(22)
    void regr22SearchByIdReturnsCorrectEmployee() {
        employeeDAO.addEmployee(emp("E001", "Alice", "IT", "Dev", 50000.0));
        List<Employee> result = employeeDAO.searchEmployees("E001");
        assertEquals(1, result.size());
        assertEquals("Alice", result.get(0).getFullName());
    }

    @Test @Order(23)
    void regr23SearchCaseInsensitiveReturnsMatch() {
        employeeDAO.addEmployee(emp("E001", "Alice Smith", "IT", "Dev", 50000.0));
        assertFalse(employeeDAO.searchEmployees("alice smith").isEmpty());
    }

    @Test @Order(24)
    void regr24SearchNoMatchReturnsEmptyList() {
        employeeDAO.addEmployee(emp("E001", "Alice", "IT", "Dev", 50000.0));
        assertTrue(employeeDAO.searchEmployees("ZZZZ").isEmpty());
    }

    @Test @Order(25)
    void regr25UpdateEmployeePersistsChanges() {
        employeeDAO.addEmployee(emp("E001", "Alice", "IT", "Dev", 50000.0));
        employeeDAO.updateEmployee(new Employee("E001", "Alice Updated", "Finance", "Lead", 90000.0, "2023-06-01"));
        assertEquals("Alice Updated", employeeDAO.searchEmployees("E001").get(0).getFullName());
    }

    @Test @Order(26)
    void regr26DeleteEmployeeRemovesRecord() {
        employeeDAO.addEmployee(emp("E001", "Alice", "IT", "Dev", 50000.0));
        assertTrue(employeeDAO.deleteEmployee("E001"));
        assertTrue(employeeDAO.getAllEmployees().isEmpty());
    }

    // ── REGR-27 to REGR-33: AdminController ──────────────────────────────────

    @Test @Order(27)
    void regr27AdminControllerCreateSucceeds() {
        assertTrue(adminController.createAdmin("admin", "SecurePass1!").toLowerCase().contains("success"));
    }

    @Test @Order(28)
    void regr28AdminControllerRejectsBlankUsername() {
        assertTrue(adminController.createAdmin("", "SecurePass1!").toLowerCase().contains("username"));
    }

    @Test @Order(29)
    void regr29AdminControllerRejectsShortPassword() {
        assertTrue(adminController.createAdmin("admin", "short").toLowerCase().contains("password"));
    }

    @Test @Order(30)
    void regr30AdminControllerLoginSucceeds() {
        adminController.createAdmin("admin", "SecurePass1!");
        assertEquals("LOGIN_SUCCESS", adminController.login("admin", "SecurePass1!"));
    }

    @Test @Order(31)
    void regr31AdminControllerLoginRejectsBlankUsername() {
        assertTrue(adminController.login("", "SecurePass1!").toLowerCase().contains("username"));
    }

    @Test @Order(32)
    void regr32AdminControllerLoginRejectsBlankPassword() {
        adminController.createAdmin("admin", "SecurePass1!");
        assertTrue(adminController.login("admin", "").toLowerCase().contains("password"));
    }

    @Test @Order(33)
    void regr33AdminControllerRejectsSecondAdmin() {
        adminController.createAdmin("admin", "SecurePass1!");
        assertTrue(adminController.createAdmin("admin2", "SecurePass2!").toLowerCase().contains("unable"));
    }

    // ── REGR-34 to REGR-45: EmployeeController ───────────────────────────────

    @Test @Order(34)
    void regr34EmployeeControllerAddSucceeds() {
        assertTrue(employeeController.addEmployee(emp("E001", "Alice", "IT", "Dev", 50000.0))
            .toLowerCase().contains("success"));
    }

    @Test @Order(35)
    void regr35EmployeeControllerRejectsBlankId() {
        assertTrue(employeeController.addEmployee(new Employee("", "Alice", "IT", "Dev", 50000.0, "2023-01-01"))
            .toLowerCase().contains("employee id"));
    }

    @Test @Order(36)
    void regr36EmployeeControllerRejectsBlankName() {
        assertTrue(employeeController.addEmployee(new Employee("E001", "", "IT", "Dev", 50000.0, "2023-01-01"))
            .toLowerCase().contains("full name"));
    }

    @Test @Order(37)
    void regr37EmployeeControllerRejectsBlankDepartment() {
        assertTrue(employeeController.addEmployee(new Employee("E001", "Alice", "", "Dev", 50000.0, "2023-01-01"))
            .toLowerCase().contains("department"));
    }

    @Test @Order(38)
    void regr38EmployeeControllerRejectsBlankPosition() {
        assertTrue(employeeController.addEmployee(new Employee("E001", "Alice", "IT", "", 50000.0, "2023-01-01"))
            .toLowerCase().contains("position"));
    }

    @Test @Order(39)
    void regr39EmployeeControllerRejectsZeroSalary() {
        assertTrue(employeeController.addEmployee(new Employee("E001", "Alice", "IT", "Dev", 0.0, "2023-01-01"))
            .toLowerCase().contains("salary"));
    }

    @Test @Order(40)
    void regr40EmployeeControllerRejectsFutureDate() {
        String future = LocalDate.now().plusDays(1).toString();
        assertTrue(employeeController.addEmployee(new Employee("E001", "Alice", "IT", "Dev", 50000.0, future))
            .toLowerCase().contains("date") || employeeController.addEmployee(
                new Employee("E001", "Alice", "IT", "Dev", 50000.0, future))
            .toLowerCase().contains("future"));
    }

    @Test @Order(41)
    void regr41EmployeeControllerGetAllReturnsAllRecords() {
        employeeController.addEmployee(emp("E001", "Alice", "IT", "Dev", 50000.0));
        employeeController.addEmployee(emp("E002", "Bob",   "HR", "Mgr", 60000.0));
        assertEquals(2, employeeController.getAllEmployees().size());
    }

    @Test @Order(42)
    void regr42EmployeeControllerSearchNullReturnsAll() {
        employeeController.addEmployee(emp("E001", "Alice", "IT", "Dev", 50000.0));
        employeeController.addEmployee(emp("E002", "Bob",   "HR", "Mgr", 60000.0));
        assertEquals(2, employeeController.searchEmployees(null).size());
    }

    @Test @Order(43)
    void regr43EmployeeControllerUpdateSucceeds() {
        employeeController.addEmployee(emp("E001", "Alice", "IT", "Dev", 50000.0));
        assertTrue(employeeController.updateEmployee(
            new Employee("E001", "Alice Updated", "Finance", "Lead", 90000.0, "2023-06-01"))
            .toLowerCase().contains("success"));
    }

    @Test @Order(44)
    void regr44EmployeeControllerDeleteSucceeds() {
        employeeController.addEmployee(emp("E001", "Alice", "IT", "Dev", 50000.0));
        assertTrue(employeeController.deleteEmployee("E001").toLowerCase().contains("success"));
        assertTrue(employeeController.getAllEmployees().isEmpty());
    }

    @Test @Order(45)
    void regr45EmployeeControllerDeleteBlankIdRejected() {
        assertTrue(employeeController.deleteEmployee("").toLowerCase().contains("employee id")
            || employeeController.deleteEmployee("").toLowerCase().contains("provide"));
    }

    // ── REGR-46 to REGR-50: Salary Summary ───────────────────────────────────

    @Test @Order(46)
    void regr46SalarySummaryEmptyReturnsNoRecordsMessage() {
        assertTrue(employeeController.getSalarySummary().toLowerCase().contains("no employee"));
    }

    @Test @Order(47)
    void regr47SalarySummaryContainsDepartmentSection() {
        employeeController.addEmployee(emp("E001", "Alice", "IT", "Dev", 50000.0));
        assertTrue(employeeController.getSalarySummary().contains("DEPARTMENT SALARY SUMMARY"));
    }

    @Test @Order(48)
    void regr48SalarySummaryContainsOrganisationSection() {
        employeeController.addEmployee(emp("E001", "Alice", "IT", "Dev", 50000.0));
        assertTrue(employeeController.getSalarySummary().contains("ORGANIZATION SUMMARY"));
    }

    @Test @Order(49)
    void regr49SalarySummaryCorrectTotalEmployeeCount() {
        employeeController.addEmployee(emp("E001", "Alice", "IT",      "Dev",     50000.0));
        employeeController.addEmployee(emp("E002", "Bob",   "HR",      "Mgr",     60000.0));
        employeeController.addEmployee(emp("E003", "Carol", "Finance", "Analyst", 70000.0));
        assertTrue(employeeController.getSalarySummary().contains("Total Employees: 3"));
    }

    @Test @Order(50)
    void regr50SalarySummaryCorrectDepartmentTotal() {
        employeeController.addEmployee(emp("E001", "Alice", "IT", "Dev",  40000.0));
        employeeController.addEmployee(emp("E002", "Bob",   "IT", "Lead", 60000.0));
        // IT total = 100,000
        assertTrue(employeeController.getSalarySummary().contains("100,000"));
    }
}
