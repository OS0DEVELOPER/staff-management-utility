package com.staffmanager.model;

import com.staffmanager.util.JsonUtil;
import java.math.BigDecimal;
import java.time.LocalDate;

public class StaffMember {
    private final int id;
    private final String employeeCode;
    private final String fullName;
    private final String email;
    private final String role;
    private final int departmentId;
    private final String departmentName;
    private final BigDecimal salary;
    private final String status;
    private final LocalDate hireDate;
    private final String updatedAt;

    public StaffMember(
            int id,
            String employeeCode,
            String fullName,
            String email,
            String role,
            int departmentId,
            String departmentName,
            BigDecimal salary,
            String status,
            LocalDate hireDate,
            String updatedAt) {
        this.id = id;
        this.employeeCode = employeeCode;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.departmentId = departmentId;
        this.departmentName = departmentName;
        this.salary = salary;
        this.status = status;
        this.hireDate = hireDate;
        this.updatedAt = updatedAt;
    }

    public int getId() { return id; }
    public String getEmployeeCode() { return employeeCode; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getRole() { return role; }
    public int getDepartmentId() { return departmentId; }
    public String getDepartmentName() { return departmentName; }
    public BigDecimal getSalary() { return salary; }
    public String getStatus() { return status; }
    public LocalDate getHireDate() { return hireDate; }
    public String getUpdatedAt() { return updatedAt; }

    public String toJson() {
        return "{"
                + "\"id\":" + id + ","
                + "\"employeeCode\":" + JsonUtil.quote(employeeCode) + ","
                + "\"fullName\":" + JsonUtil.quote(fullName) + ","
                + "\"email\":" + JsonUtil.quote(email) + ","
                + "\"role\":" + JsonUtil.quote(role) + ","
                + "\"departmentId\":" + departmentId + ","
                + "\"departmentName\":" + JsonUtil.quote(departmentName) + ","
                + "\"salary\":" + salary.toPlainString() + ","
                + "\"status\":" + JsonUtil.quote(status) + ","
                + "\"hireDate\":" + JsonUtil.quote(hireDate.toString()) + ","
                + "\"updatedAt\":" + JsonUtil.quote(updatedAt)
                + "}";
    }
}
