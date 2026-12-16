package com.ems;

import com.ems.database.DatabaseConnection;
import com.ems.model.Employee;
import com.ems.database.EmployeeDAO;
import org.junit.jupiter.api.*;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for EmployeeDAO.
 * Methodology: Each test class shares one in-memory SQLite connection so
 * the schema persists across calls. @AfterEach clears rows for isolation.
 * Covers: Create, Read, Search, Update, Delete (CRUD).
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class EmployeeDAOTest {

    private static Connection sharedConn;
    private static EmployeeDAO dao;

    @BeforeAll
    static void setupDatabase() throws Exception {
        sharedConn = DriverManager.getConnection("jdbc:sqlite::memory:");
        DatabaseConnection.setTestConnection(sharedConn);

        try (Statement stmt = sharedConn.createStatement()) {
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
        dao = new EmployeeDAO();
    }

    @AfterEach
    void clearTable() throws Exception {
        try (Statement stmt = sharedConn.createStatement()) {
            stmt.execute("DELETE FROM employees");
        }
    }

    @AfterAll
    static void teardown() throws Exception {
        DatabaseConnection.setTestConnection(null);
        sharedConn.close();
    }

    private Employee make(String id, String name) {
        return new Employee(id, name, "IT", "Analyst", 50000.0, "2023-06-01");
    }

    // ── CREATE ──────────────────────────────────────────────────────────────

    @Test
    @Order(1)
    void testAddEmployeeReturnsTrue() {
        assertTrue(dao.addEmployee(make("E001", "Alice Smith")));
    }

    @Test
    @Order(2)
    void testAddDuplicateEmployeeIdReturnsFalse() {
        dao.addEmployee(make("E001", "Alice Smith"));
        assertFalse(dao.addEmployee(make("E001", "Bob Jones")));
    }

    // ── READ ─────────────────────────────────────────────────────────────────

    @Test
    @Order(3)
    void testGetAllEmployeesReturnsAddedRecords() {
        dao.addEmployee(make("E001", "Alice Smith"));
        dao.addEmployee(make("E002", "Bob Jones"));
        assertEquals(2, dao.getAllEmployees().size());
    }

    @Test
    @Order(4)
    void testGetAllEmployeesEmptyWhenNoneAdded() {
        assertTrue(dao.getAllEmployees().isEmpty());
    }

    // ── SEARCH ───────────────────────────────────────────────────────────────

    @Test
    @Order(5)
    void testSearchByExactEmployeeId() {
        dao.addEmployee(make("E001", "Alice Smith"));
        List<Employee> results = dao.searchEmployees("E001");
        assertEquals(1, results.size());
        assertEquals("Alice Smith", results.get(0).getFullName());
    }

    @Test
    @Order(6)
    void testSearchByPartialName() {
        dao.addEmployee(make("E001", "Alice Smith"));
        dao.addEmployee(make("E002", "Alice Brown"));
        assertEquals(2, dao.searchEmployees("Alice").size());
    }

    @Test
    @Order(7)
    void testSearchCaseInsensitive() {
        dao.addEmployee(make("E001", "Alice Smith"));
        assertFalse(dao.searchEmployees("alice").isEmpty());
    }

    @Test
    @Order(8)
    void testSearchNoMatchReturnsEmpty() {
        dao.addEmployee(make("E001", "Alice Smith"));
        assertTrue(dao.searchEmployees("XYZ999").isEmpty());
    }

    // ── UPDATE ───────────────────────────────────────────────────────────────

    @Test
    @Order(9)
    void testUpdateEmployeeChangesFields() {
        dao.addEmployee(make("E001", "Alice Smith"));
        Employee updated = new Employee("E001", "Alice Johnson", "HR", "Manager", 90000.0, "2023-06-01");
        assertTrue(dao.updateEmployee(updated));

        List<Employee> results = dao.searchEmployees("E001");
        assertEquals("Alice Johnson", results.get(0).getFullName());
        assertEquals("HR", results.get(0).getDepartment());
    }

    @Test
    @Order(10)
    void testUpdateNonExistentEmployeeReturnsFalse() {
        assertFalse(dao.updateEmployee(make("GHOST", "Nobody")));
    }

    // ── DELETE ───────────────────────────────────────────────────────────────

    @Test
    @Order(11)
    void testDeleteEmployeeReturnsTrue() {
        dao.addEmployee(make("E001", "Alice Smith"));
        assertTrue(dao.deleteEmployee("E001"));
    }

    @Test
    @Order(12)
    void testDeleteRemovesFromDatabase() {
        dao.addEmployee(make("E001", "Alice Smith"));
        dao.deleteEmployee("E001");
        assertTrue(dao.getAllEmployees().isEmpty());
    }

    @Test
    @Order(13)
    void testDeleteNonExistentReturnsFalse() {
        assertFalse(dao.deleteEmployee("GHOST"));
    }
}
