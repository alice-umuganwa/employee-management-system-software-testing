package com.ems;

import com.ems.model.Employee;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the Employee model.
 *
 * Testing methodology:
 *   - Black-box unit testing: validates public API (getters/setters) without
 *     knowledge of internal implementation.
 *   - White-box unit testing: exercises every field assignment path inside the
 *     constructor and setId(), including boundary and edge-case values to
 *     ensure no silent truncation or default substitution occurs.
 */
class EmployeeTest {

    private Employee sample() {
        return new Employee("EMP-001", "Jane Doe", "Engineering", "Developer", 75000.0, "2024-01-15");
    }

    // ── BLACK-BOX: public contract ───────────────────────────────────────────

    @Test
    void testFieldsAreStoredCorrectly() {
        Employee e = sample();
        assertAll("Employee fields",
            () -> assertEquals("EMP-001",      e.getEmployeeId()),
            () -> assertEquals("Jane Doe",     e.getFullName()),
            () -> assertEquals("Engineering",  e.getDepartment()),
            () -> assertEquals("Developer",    e.getPosition()),
            () -> assertEquals(75000.0,        e.getSalary()),
            () -> assertEquals("2024-01-15",   e.getDateHired())
        );
    }

    @Test
    void testSetIdUpdatesId() {
        Employee e = sample();
        e.setId(42);
        assertEquals(42, e.getId());
    }

    @Test
    void testDefaultIdIsZero() {
        assertEquals(0, sample().getId());
    }

    // ── WHITE-BOX: internal constructor paths & boundary values ──────────────

    /** White-box: constructor assigns each parameter directly — verify no field
     *  is swapped (e.g. department vs position share the same type). */
    @Test
    void testConstructorDoesNotSwapDepartmentAndPosition() {
        Employee e = new Employee("X", "Name", "Finance", "Accountant", 1.0, "2020-01-01");
        assertEquals("Finance",    e.getDepartment());
        assertEquals("Accountant", e.getPosition());
    }

    /** White-box: salary field is a primitive double — verify minimum positive
     *  boundary (smallest positive double) is stored without loss. */
    @Test
    void testSalaryBoundaryMinimumPositiveValue() {
        Employee e = new Employee("X", "Name", "Dept", "Pos", Double.MIN_VALUE, "2020-01-01");
        assertEquals(Double.MIN_VALUE, e.getSalary());
    }

    /** White-box: salary field accepts zero — the DB constraint rejects it,
     *  but the model itself has no guard, so this path must not throw. */
    @Test
    void testSalaryZeroIsAcceptedByModel() {
        Employee e = new Employee("X", "Name", "Dept", "Pos", 0.0, "2020-01-01");
        assertEquals(0.0, e.getSalary());
    }

    /** White-box: salary field accepts negative — model has no guard. */
    @Test
    void testSalaryNegativeIsAcceptedByModel() {
        Employee e = new Employee("X", "Name", "Dept", "Pos", -500.0, "2020-01-01");
        assertEquals(-500.0, e.getSalary());
    }

    /** White-box: empty string fields — constructor has no null/blank guard,
     *  so empty strings must be stored as-is (not converted to null). */
    @Test
    void testEmptyStringFieldsStoredAsEmptyNotNull() {
        Employee e = new Employee("", "", "", "", 1.0, "");
        assertAll(
            () -> assertEquals("", e.getEmployeeId()),
            () -> assertEquals("", e.getFullName()),
            () -> assertEquals("", e.getDepartment()),
            () -> assertEquals("", e.getPosition()),
            () -> assertEquals("", e.getDateHired())
        );
    }

    /** White-box: setId() overwrites any previously set value — tests the
     *  single assignment path inside the setter. */
    @Test
    void testSetIdOverwritesPreviousValue() {
        Employee e = sample();
        e.setId(10);
        e.setId(99);
        assertEquals(99, e.getId());
    }

    /** White-box: setId() with zero resets the id field to its default. */
    @Test
    void testSetIdToZeroResetsId() {
        Employee e = sample();
        e.setId(5);
        e.setId(0);
        assertEquals(0, e.getId());
    }
}
