
package com.ems.view;

import com.ems.controller.EmployeeController;
import com.ems.model.Employee;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class DashboardView extends JFrame {

    private final EmployeeController employeeController;

    private JTable employeeTable;
    private DefaultTableModel tableModel;
    private JLabel totalEmployeesLabel;

    public DashboardView() {

        employeeController = new EmployeeController();

        setTitle("Employee Management System - Dashboard");
        setSize(1150, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        createDashboard();
        loadEmployees();
    }

    // Create dashboard interface
    private void createDashboard() {

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));

        mainPanel.setBorder(
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        );

        JLabel title = new JLabel("EMPLOYEE MANAGEMENT DASHBOARD");
        title.setFont(new Font("Arial", Font.BOLD, 23));

        totalEmployeesLabel = new JLabel("Total Employees: 0");
        totalEmployeesLabel.setFont(new Font("Arial", Font.BOLD, 16));

        JPanel header = new JPanel(new BorderLayout());
        header.add(title, BorderLayout.NORTH);
        header.add(totalEmployeesLabel, BorderLayout.SOUTH);

        // Employee table
        String[] columns = {
                "Employee ID",
                "Full Name",
                "Department",
                "Position",
                "Salary (RWF)",
                "Date Hired"
        };

        tableModel = new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        employeeTable = new JTable(tableModel);
        employeeTable.setRowHeight(25);

        JScrollPane scrollPane = new JScrollPane(employeeTable);

        // Dashboard buttons
        JButton addButton = new JButton("Add Employee");
        JButton refreshButton = new JButton("Refresh");
        JButton searchButton = new JButton("Search");
        JButton clearButton = new JButton("Clear Search");
        JButton updateButton = new JButton("Update");
        JButton deleteButton = new JButton("Delete");
        JButton summaryButton = new JButton("Salary Summary");
        JButton logoutButton = new JButton("Logout");

        addButton.addActionListener(e -> addEmployee());
        refreshButton.addActionListener(e -> loadEmployees());
        searchButton.addActionListener(e -> searchEmployee());
        clearButton.addActionListener(e -> clearSearch());
        updateButton.addActionListener(e -> updateEmployee());
        deleteButton.addActionListener(e -> deleteEmployee());
        summaryButton.addActionListener(e -> showSalarySummary());

        logoutButton.addActionListener(e -> {
            new LoginView().setVisible(true);
            dispose();
        });

        JPanel buttonPanel = new JPanel(
                new FlowLayout(FlowLayout.LEFT)
        );

        buttonPanel.add(addButton);
        buttonPanel.add(refreshButton);
        buttonPanel.add(searchButton);
        buttonPanel.add(clearButton);
        buttonPanel.add(updateButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(summaryButton);
        buttonPanel.add(logoutButton);

        mainPanel.add(header, BorderLayout.NORTH);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    // Load all employee records
    private void loadEmployees() {

        tableModel.setRowCount(0);

        List<Employee> employees =
                employeeController.getAllEmployees();

        for (Employee employee : employees) {

            tableModel.addRow(new Object[]{
                    employee.getEmployeeId(),
                    employee.getFullName(),
                    employee.getDepartment(),
                    employee.getPosition(),
                    employee.getSalary(),
                    employee.getDateHired()
            });
        }

        totalEmployeesLabel.setText(
                "Total Employees: " + employees.size()
        );
    }

    // Add employee
    private void addEmployee() {

        JTextField employeeId = new JTextField();
        JTextField fullName = new JTextField();
        JTextField department = new JTextField();
        JTextField position = new JTextField();
        JTextField salary = new JTextField();
        JTextField dateHired = new JTextField();

        Object[] fields = {
                "Employee ID:", employeeId,
                "Full Name:", fullName,
                "Department:", department,
                "Position:", position,
                "Salary (RWF):", salary,
                "Date Hired (YYYY-MM-DD):", dateHired
        };

        int choice = JOptionPane.showConfirmDialog(
                this,
                fields,
                "Add Employee",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        try {

            Employee employee = new Employee(
                    employeeId.getText().trim(),
                    fullName.getText().trim(),
                    department.getText().trim(),
                    position.getText().trim(),
                    Double.parseDouble(salary.getText().trim()),
                    dateHired.getText().trim()
            );

            String result =
                    employeeController.addEmployee(employee);

            JOptionPane.showMessageDialog(this, result);

            if (result.equals("Employee added successfully.")) {
                loadEmployees();
            }

        } catch (NumberFormatException e) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please enter a valid salary."
            );
        }
    }

    // Search employee
    private void searchEmployee() {

        String keyword = JOptionPane.showInputDialog(
                this,
                "Enter Employee ID or Full Name:"
        );

        if (keyword == null) {
            return;
        }

        List<Employee> employees =
                employeeController.searchEmployees(keyword);

        tableModel.setRowCount(0);

        for (Employee employee : employees) {

            tableModel.addRow(new Object[]{
                    employee.getEmployeeId(),
                    employee.getFullName(),
                    employee.getDepartment(),
                    employee.getPosition(),
                    employee.getSalary(),
                    employee.getDateHired()
            });
        }

        totalEmployeesLabel.setText(
                "Search Results: " + employees.size()
        );

        if (employees.isEmpty()) {

            JOptionPane.showMessageDialog(
                    this,
                    "No employee found."
            );
        }
    }

    // Clear search and restore all employees
    private void clearSearch() {

        loadEmployees();

        employeeTable.clearSelection();

        JOptionPane.showMessageDialog(
                this,
                "Search cleared. All employees are displayed."
        );
    }

    // Update employee
    private void updateEmployee() {

        int selectedRow = employeeTable.getSelectedRow();

        if (selectedRow == -1) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please select an employee first."
            );

            return;
        }

        String id = tableModel.getValueAt(
                selectedRow, 0
        ).toString();

        JTextField fullName = new JTextField(
                tableModel.getValueAt(selectedRow, 1).toString()
        );

        JTextField department = new JTextField(
                tableModel.getValueAt(selectedRow, 2).toString()
        );

        JTextField position = new JTextField(
                tableModel.getValueAt(selectedRow, 3).toString()
        );

        JTextField salary = new JTextField(
                tableModel.getValueAt(selectedRow, 4).toString()
        );

        JTextField dateHired = new JTextField(
                tableModel.getValueAt(selectedRow, 5).toString()
        );

        Object[] fields = {
                "Employee ID (cannot be changed):", id,
                "Full Name:", fullName,
                "Department:", department,
                "Position:", position,
                "Salary (RWF):", salary,
                "Date Hired (YYYY-MM-DD):", dateHired
        };

        int choice = JOptionPane.showConfirmDialog(
                this,
                fields,
                "Update Employee",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        try {

            Employee employee = new Employee(
                    id,
                    fullName.getText().trim(),
                    department.getText().trim(),
                    position.getText().trim(),
                    Double.parseDouble(salary.getText().trim()),
                    dateHired.getText().trim()
            );

            String result =
                    employeeController.updateEmployee(employee);

            JOptionPane.showMessageDialog(this, result);

            if (result.equals("Employee updated successfully.")) {
                loadEmployees();
            }

        } catch (NumberFormatException e) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please enter a valid salary."
            );
        }
    }

    // Delete employee
    private void deleteEmployee() {

        int selectedRow = employeeTable.getSelectedRow();

        if (selectedRow == -1) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please select an employee first."
            );

            return;
        }

        String employeeId = tableModel.getValueAt(
                selectedRow, 0
        ).toString();

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete employee "
                        + employeeId + "?",
                "Confirm Deletion",
                JOptionPane.YES_NO_OPTION
        );

        if (confirmation == JOptionPane.YES_OPTION) {

            String result =
                    employeeController.deleteEmployee(employeeId);

            JOptionPane.showMessageDialog(this, result);

            loadEmployees();
        }
    }

    // Display salary summary
    private void showSalarySummary() {

        String summary = employeeController.getSalarySummary();

        JTextArea summaryArea = new JTextArea(summary);
        summaryArea.setEditable(false);
        summaryArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        summaryArea.setRows(18);
        summaryArea.setColumns(45);

        JScrollPane scrollPane = new JScrollPane(summaryArea);

        JOptionPane.showMessageDialog(
                this,
                scrollPane,
                "Employee Salary Summary",
                JOptionPane.INFORMATION_MESSAGE
        );
    }
}
