package com.staffmanager.validation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Boundary-condition and format validation for staff and department records.
 */
public final class StaffValidator {

    public static final BigDecimal MIN_SALARY = new BigDecimal("10000.00");
    public static final BigDecimal MAX_SALARY = new BigDecimal("10000000.00");
    public static final LocalDate EARLIEST_HIRE_DATE = LocalDate.of(1980, 1, 1);
    public static final Set<String> VALID_STATUSES = Set.of("ACTIVE", "ON_LEAVE", "TERMINATED");

    private static final Pattern DEPT_CODE_PATTERN = Pattern.compile("^[A-Z0-9][A-Z0-9_-]{0,14}[A-Z0-9]$");
    private static final Pattern EMP_CODE_PATTERN = Pattern.compile("^EMP-[0-9]{4,6}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}$");
    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\x00-\\x1F\\x7F]");

    private StaffValidator() {}

    public static String normalizeCode(String code) {
        return code == null ? "" : code.trim().toUpperCase();
    }

    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    public static void validateDepartment(String code, String name) {
        Map<String, String> errors = new LinkedHashMap<>();

        String cleanCode = normalizeCode(code);
        if (cleanCode.length() < 2 || cleanCode.length() > 16 || !DEPT_CODE_PATTERN.matcher(cleanCode).matches()) {
            errors.put("code", "Department code must be 2-16 chars (A-Z, 0-9, _, -) without leading/trailing symbols.");
        }

        validateText(name, "name", 2, 60, errors);

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    public static BigDecimal validateStaff(
            String employeeCode,
            String fullName,
            String email,
            String role,
            Integer departmentId,
            BigDecimal salary,
            String status,
            LocalDate hireDate) {
        Map<String, String> errors = new LinkedHashMap<>();

        String cleanCode = normalizeCode(employeeCode);
        if (!EMP_CODE_PATTERN.matcher(cleanCode).matches()) {
            errors.put("employeeCode", "Employee code must match EMP-0001 through EMP-999999.");
        }

        validateText(fullName, "fullName", 2, 80, errors);

        String cleanEmail = normalizeEmail(email);
        if (cleanEmail.length() > 120 || !EMAIL_PATTERN.matcher(cleanEmail).matches()) {
            errors.put("email", "Valid email address (max 120 chars) is required.");
        }

        validateText(role, "role", 2, 60, errors);

        if (departmentId == null || departmentId <= 0) {
            errors.put("departmentId", "Valid department ID (> 0) is required.");
        }

        BigDecimal normalizedSalary = null;
        if (salary == null) {
            errors.put("salary", "Salary is required.");
        } else {
            if (salary.stripTrailingZeros().scale() > 2) {
                errors.put("salary", "Salary can have at most 2 decimal places.");
            } else if (salary.compareTo(MIN_SALARY) < 0 || salary.compareTo(MAX_SALARY) > 0) {
                errors.put("salary", "Salary must be between " + MIN_SALARY + " and " + MAX_SALARY + ".");
            } else {
                normalizedSalary = salary.setScale(2, RoundingMode.UNNECESSARY);
            }
        }

        String cleanStatus = normalizeCode(status);
        if (!VALID_STATUSES.contains(cleanStatus)) {
            errors.put("status", "Status must be one of: ACTIVE, ON_LEAVE, TERMINATED.");
        }

        if (hireDate == null) {
            errors.put("hireDate", "Hire date is required (YYYY-MM-DD).");
        } else if (hireDate.isBefore(EARLIEST_HIRE_DATE) || hireDate.isAfter(LocalDate.now())) {
            errors.put("hireDate", "Hire date must be between " + EARLIEST_HIRE_DATE + " and today.");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        return normalizedSalary;
    }

    private static void validateText(String value, String field, int minLen, int maxLen, Map<String, String> errors) {
        if (value == null) {
            errors.put(field, field + " is required.");
            return;
        }
        if (CONTROL_CHARS.matcher(value).find()) {
            errors.put(field, field + " contains invalid control characters.");
            return;
        }
        String trimmed = value.trim();
        if (trimmed.length() < minLen || trimmed.length() > maxLen) {
            errors.put(field, field + " must be between " + minLen + " and " + maxLen + " characters.");
        }
    }
}
