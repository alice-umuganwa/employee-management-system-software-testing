
package com.ems.model;

public class Employee {

    private int id;
    private String employeeId;
    private String fullName;
    private String department;
    private String position;
    private double salary;
    private String dateHired;

    public Employee(String employeeId, String fullName,
                    String department, String position,
                    double salary, String dateHired) {

        this.employeeId = employeeId;
        this.fullName = fullName;
        this.department = department;
        this.position = position;
        this.salary = salary;
        this.dateHired = dateHired;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getDepartment() {
        return department;
    }

    public String getPosition() {
        return position;
    }

    public double getSalary() {
        return salary;
    }

    public String getDateHired() {
        return dateHired;
    }
}
