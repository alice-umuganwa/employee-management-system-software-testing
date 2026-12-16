
package com.ems.database;

import com.ems.model.Employee;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class EmployeeDAO {

    // Add a new employee
    public boolean addEmployee(Employee employee) {

        String sql = """
            INSERT INTO employees
            (employee_id, full_name, department, position, salary, date_hired)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, employee.getEmployeeId());
            statement.setString(2, employee.getFullName());
            statement.setString(3, employee.getDepartment());
            statement.setString(4, employee.getPosition());
            statement.setDouble(5, employee.getSalary());
            statement.setString(6, employee.getDateHired());

            statement.executeUpdate();
            return true;

        } catch (SQLException e) {
            System.out.println("Error saving employee: " + e.getMessage());
            return false;
        }
    }

    // Retrieve all employees
    public List<Employee> getAllEmployees() {

        List<Employee> employees = new ArrayList<>();

        String sql = "SELECT * FROM employees ORDER BY id";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                employees.add(mapEmployee(result));
            }

        } catch (SQLException e) {
            System.out.println("Error retrieving employees: " + e.getMessage());
        }

        return employees;
    }

    // Search by Employee ID or Full Name
    public List<Employee> searchEmployees(String keyword) {

        List<Employee> employees = new ArrayList<>();

        String sql = """
            SELECT * FROM employees
            WHERE LOWER(employee_id) = LOWER(?)
            OR LOWER(full_name) LIKE LOWER(?)
            ORDER BY id
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, keyword.trim());
            statement.setString(2, "%" + keyword.trim() + "%");

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    employees.add(mapEmployee(result));
                }
            }

        } catch (SQLException e) {
            System.out.println("Error searching employees: " + e.getMessage());
        }

        return employees;
    }

    // Update employee details without changing Employee ID
    public boolean updateEmployee(Employee employee) {

        String sql = """
            UPDATE employees
            SET full_name = ?,
                department = ?,
                position = ?,
                salary = ?,
                date_hired = ?
            WHERE employee_id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, employee.getFullName());
            statement.setString(2, employee.getDepartment());
            statement.setString(3, employee.getPosition());
            statement.setDouble(4, employee.getSalary());
            statement.setString(5, employee.getDateHired());
            statement.setString(6, employee.getEmployeeId());

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Error updating employee: " + e.getMessage());
            return false;
        }
    }

    // Delete an employee using Employee ID
    public boolean deleteEmployee(String employeeId) {

        String sql = "DELETE FROM employees WHERE employee_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, employeeId);

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Error deleting employee: " + e.getMessage());
            return false;
        }
    }

    // Convert database records into Employee objects
    private Employee mapEmployee(ResultSet result) throws SQLException {

        Employee employee = new Employee(
            result.getString("employee_id"),
            result.getString("full_name"),
            result.getString("department"),
            result.getString("position"),
            result.getDouble("salary"),
            result.getString("date_hired")
        );

        employee.setId(result.getInt("id"));

        return employee;
    }
}


