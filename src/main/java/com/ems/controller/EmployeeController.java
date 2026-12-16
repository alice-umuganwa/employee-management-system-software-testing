
package com.ems.controller;

import com.ems.database.EmployeeDAO;
import com.ems.model.Employee;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class EmployeeController {

    private final EmployeeDAO employeeDAO;

    public EmployeeController() {
        employeeDAO = new EmployeeDAO();
    }

    // Add a new employee
    public String addEmployee(Employee employee) {

        String validation = validateEmployee(employee);

        if (validation != null) {
            return validation;
        }

        boolean added = employeeDAO.addEmployee(employee);

        if (added) {
            return "Employee added successfully.";
        }

        return "Unable to add employee. Check whether the Employee ID already exists.";
    }

    // View all employees
    public List<Employee> getAllEmployees() {
        return employeeDAO.getAllEmployees();
    }

    // Search employees by ID or name
    public List<Employee> searchEmployees(String keyword) {

        if (keyword == null || keyword.trim().isEmpty()) {
            return employeeDAO.getAllEmployees();
        }

        return employeeDAO.searchEmployees(keyword.trim());
    }

    // Update employee information
    public String updateEmployee(Employee employee) {

        String validation = validateEmployee(employee);

        if (validation != null) {
            return validation;
        }

        boolean updated = employeeDAO.updateEmployee(employee);

        if (updated) {
            return "Employee updated successfully.";
        }

        return "Employee not found or update failed.";
    }

    // Delete employee
    public String deleteEmployee(String employeeId) {

        if (employeeId == null || employeeId.trim().isEmpty()) {
            return "Please provide an Employee ID.";
        }

        boolean deleted = employeeDAO.deleteEmployee(employeeId.trim());

        if (deleted) {
            return "Employee deleted successfully.";
        }

        return "Employee not found or deletion failed.";
    }

    // Calculate department and organization salary summaries
    public String getSalarySummary() {

        List<Employee> employees = employeeDAO.getAllEmployees();

        if (employees.isEmpty()) {
            return "No employee records available.";
        }

        Map<String, double[]> departmentSummary = new LinkedHashMap<>();

        double organizationTotalSalary = 0;
        int organizationEmployeeCount = employees.size();

        for (Employee employee : employees) {

            String department = employee.getDepartment();

            double[] values = departmentSummary.computeIfAbsent(
                    department, key -> new double[2]
            );

            // Store employee count and total salary
            values[0]++;
            values[1] += employee.getSalary();

            organizationTotalSalary += employee.getSalary();
        }

        StringBuilder summary = new StringBuilder();

        summary.append("DEPARTMENT SALARY SUMMARY\n");
        summary.append("==============================\n\n");

        for (Map.Entry<String, double[]> entry : departmentSummary.entrySet()) {

            String department = entry.getKey();
            double employeeCount = entry.getValue()[0];
            double totalSalary = entry.getValue()[1];
            double averageSalary = totalSalary / employeeCount;

            summary.append("Department: ")
                    .append(department)
                    .append("\n");

            summary.append("Employees: ")
                    .append((int) employeeCount)
                    .append("\n");

            summary.append("Total Salary: ")
                    .append(String.format(
                            Locale.US, "%,.0f", totalSalary
                    ))
                    .append(" RWF\n");

            summary.append("Average Salary: ")
                    .append(String.format(
                            Locale.US, "%,.2f", averageSalary
                    ))
                    .append(" RWF\n\n");
        }

        summary.append("ORGANIZATION SUMMARY\n");
        summary.append("==============================\n");

        summary.append("Total Employees: ")
                .append(organizationEmployeeCount)
                .append("\n");

        summary.append("Total Salary: ")
                .append(String.format(
                        Locale.US, "%,.0f", organizationTotalSalary
                ))
                .append(" RWF\n");

        return summary.toString();
    }

    // Validate employee information
    private String validateEmployee(Employee employee) {

        if (employee == null) {
            return "Employee information is required.";
        }

        if (employee.getEmployeeId() == null ||
                employee.getEmployeeId().trim().isEmpty()) {
            return "Employee ID is required.";
        }

        if (employee.getFullName() == null ||
                employee.getFullName().trim().isEmpty()) {
            return "Full name is required.";
        }

        if (employee.getDepartment() == null ||
                employee.getDepartment().trim().isEmpty()) {
            return "Department is required.";
        }

        if (employee.getPosition() == null ||
                employee.getPosition().trim().isEmpty()) {
            return "Position is required.";
        }

        if (employee.getSalary() <= 0 ||
                !Double.isFinite(employee.getSalary())) {
            return "Salary must be greater than zero.";
        }

        if (employee.getDateHired() == null ||
                employee.getDateHired().trim().isEmpty()) {
            return "Date hired is required.";
        }

        try {

            LocalDate hireDate = LocalDate.parse(employee.getDateHired());

            if (hireDate.isAfter(LocalDate.now())) {
                return "Date hired cannot be in the future.";
            }

        } catch (Exception e) {
            return "Please enter a valid hire date in YYYY-MM-DD format.";
        }

        return null;
    }
}
