package com.staffmanager.service;

import com.staffmanager.dao.DepartmentDao;
import com.staffmanager.dao.StaffDao;
import com.staffmanager.model.Department;
import com.staffmanager.model.StaffMember;
import com.staffmanager.validation.StaffValidator;
import com.staffmanager.validation.ValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

/**
 * Core service layer orchestrating validation, business rules, and relational integrity.
 */
public class StaffService {
    private final DepartmentDao departmentDao;
    private final StaffDao staffDao;

    public StaffService(DepartmentDao departmentDao, StaffDao staffDao) {
        this.departmentDao = departmentDao;
        this.staffDao = staffDao;
    }

    public Department createDepartment(String code, String name) throws SQLException {
        StaffValidator.validateDepartment(code, name);
        String cleanCode = StaffValidator.normalizeCode(code);
        String cleanName = name.trim();

        if (departmentDao.findByCode(cleanCode).isPresent()) {
            throw new ValidationException("code", "Department code '" + cleanCode + "' already exists.");
        }
        if (departmentDao.findByName(cleanName).isPresent()) {
            throw new ValidationException("name", "Department name '" + cleanName + "' already exists.");
        }
        return departmentDao.create(cleanCode, cleanName);
    }

    public List<Department> listDepartments() throws SQLException {
        return departmentDao.findAll();
    }

    public void deleteDepartment(int id) throws SQLException {
        if (departmentDao.findById(id).isEmpty()) {
            throw new NoSuchElementException("Department ID " + id + " not found.");
        }
        int assignedCount = staffDao.countByDepartment(id);
        if (assignedCount > 0) {
            throw new IllegalStateException(
                    "Cannot delete department: " + assignedCount + " staff member(s) are still assigned to it.");
        }
        departmentDao.delete(id);
    }

    public StaffMember createStaff(
            String employeeCode,
            String fullName,
            String email,
            String role,
            Integer departmentId,
            BigDecimal salary,
            String status,
            LocalDate hireDate) throws SQLException {
        String effectiveStatus = (status == null || status.isBlank()) ? "ACTIVE" : status;
        BigDecimal normalizedSalary = StaffValidator.validateStaff(
                employeeCode, fullName, email, role, departmentId, salary, effectiveStatus, hireDate);

        String cleanCode = StaffValidator.normalizeCode(employeeCode);
        String cleanEmail = StaffValidator.normalizeEmail(email);

        if (departmentDao.findById(departmentId).isEmpty()) {
            throw new ValidationException("departmentId", "Referenced department ID " + departmentId + " does not exist.");
        }
        if (staffDao.findByEmployeeCode(cleanCode).isPresent()) {
            throw new ValidationException("employeeCode", "Employee code '" + cleanCode + "' already exists.");
        }
        if (staffDao.findByEmail(cleanEmail).isPresent()) {
            throw new ValidationException("email", "Email '" + cleanEmail + "' is already registered.");
        }

        return staffDao.create(
                cleanCode,
                fullName.trim(),
                cleanEmail,
                role.trim(),
                departmentId,
                normalizedSalary,
                StaffValidator.normalizeCode(effectiveStatus),
                hireDate);
    }

    public StaffMember getStaff(int id) throws SQLException {
        return staffDao.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Staff member ID " + id + " not found."));
    }

    public List<StaffMember> searchStaff(String query, Integer departmentId, String status) throws SQLException {
        return staffDao.search(query, departmentId, status);
    }

    public StaffMember updateStaff(
            int id,
            String fullName,
            String email,
            String role,
            Integer departmentId,
            BigDecimal salary,
            String status,
            LocalDate hireDate) throws SQLException {
        StaffMember existing = getStaff(id);

        String nextName = fullName != null ? fullName : existing.getFullName();
        String nextEmail = email != null ? email : existing.getEmail();
        String nextRole = role != null ? role : existing.getRole();
        Integer nextDeptId = departmentId != null ? departmentId : existing.getDepartmentId();
        BigDecimal nextSalary = salary != null ? salary : existing.getSalary();
        String nextStatus = status != null ? status : existing.getStatus();
        LocalDate nextHireDate = hireDate != null ? hireDate : existing.getHireDate();

        BigDecimal normalizedSalary = StaffValidator.validateStaff(
                existing.getEmployeeCode(), nextName, nextEmail, nextRole, nextDeptId, nextSalary, nextStatus, nextHireDate);

        String cleanEmail = StaffValidator.normalizeEmail(nextEmail);
        if (departmentDao.findById(nextDeptId).isEmpty()) {
            throw new ValidationException("departmentId", "Referenced department ID " + nextDeptId + " does not exist.");
        }

        Optional<StaffMember> emailOwner = staffDao.findByEmail(cleanEmail);
        if (emailOwner.isPresent() && emailOwner.get().getId() != id) {
            throw new ValidationException("email", "Email '" + cleanEmail + "' belongs to another staff member.");
        }

        return staffDao.update(
                id,
                nextName.trim(),
                cleanEmail,
                nextRole.trim(),
                nextDeptId,
                normalizedSalary,
                StaffValidator.normalizeCode(nextStatus),
                nextHireDate)
                .orElseThrow(() -> new NoSuchElementException("Staff member ID " + id + " not found."));
    }

    public void deleteStaff(int id) throws SQLException {
        if (!staffDao.delete(id)) {
            throw new NoSuchElementException("Staff member ID " + id + " not found.");
        }
    }

    public Map<String, Object> getSummary() throws SQLException {
        List<StaffMember> all = staffDao.search(null, null, null);
        List<Department> depts = departmentDao.findAll();

        long activeCount = all.stream().filter(s -> "ACTIVE".equals(s.getStatus())).count();
        long onLeaveCount = all.stream().filter(s -> "ON_LEAVE".equals(s.getStatus())).count();
        BigDecimal totalPayroll = all.stream()
                .filter(s -> !"TERMINATED".equals(s.getStatus()))
                .map(StaffMember::getSalary)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalStaff", all.size());
        summary.put("activeStaff", activeCount);
        summary.put("onLeaveStaff", onLeaveCount);
        summary.put("totalDepartments", depts.size());
        summary.put("totalPayroll", totalPayroll);
        return summary;
    }

    public String exportCsv() throws SQLException {
        StringBuilder sb = new StringBuilder();
        sb.append("ID,Employee Code,Full Name,Email,Role,Department,Salary,Status,Hire Date,Updated At\n");
        for (StaffMember s : staffDao.search(null, null, null)) {
            sb.append(s.getId()).append(',')
              .append(csvCell(s.getEmployeeCode())).append(',')
              .append(csvCell(s.getFullName())).append(',')
              .append(csvCell(s.getEmail())).append(',')
              .append(csvCell(s.getRole())).append(',')
              .append(csvCell(s.getDepartmentName())).append(',')
              .append(s.getSalary().toPlainString()).append(',')
              .append(csvCell(s.getStatus())).append(',')
              .append(s.getHireDate()).append(',')
              .append(csvCell(s.getUpdatedAt())).append('\n');
        }
        return sb.toString();
    }

    public void seedDemoDataIfEmpty() throws SQLException {
        if (!departmentDao.findAll().isEmpty()) {
            return;
        }
        Department eng = createDepartment("ENG", "Engineering");
        Department qa = createDepartment("QA", "Quality Engineering");
        Department ops = createDepartment("OPS", "IT Operations");
        createDepartment("HR", "Human Resources");

        createStaff("EMP-1001", "Aarav Kulkarni", "aarav.kulkarni@company.com", "Backend Engineer",
                eng.getId(), new BigDecimal("850000.00"), "ACTIVE", LocalDate.of(2024, 6, 15));
        createStaff("EMP-1002", "Meera Deshmukh", "meera.deshmukh@company.com", "QA Automation Lead",
                qa.getId(), new BigDecimal("920000.00"), "ACTIVE", LocalDate.of(2023, 11, 1));
        createStaff("EMP-1003", "Rohan Joshi", "rohan.joshi@company.com", "DevOps Engineer",
                ops.getId(), new BigDecimal("780000.00"), "ON_LEAVE", LocalDate.of(2025, 1, 20));
    }

    private static String csvCell(String val) {
        if (val == null) return "";
        if (val.contains(",") || val.contains("\"") || val.contains("\n")) {
            return "\"" + val.replace("\"", "\"\"") + "\"";
        }
        return val;
    }
}
