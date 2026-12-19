package com.staffmanager;

import com.staffmanager.validation.StaffValidator;
import com.staffmanager.validation.ValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Functional boundary-condition tests for StaffValidator.
 */
class StaffValidatorTest {

    @Test
    void acceptsValidMinimumAndMaximumBoundaries() {
        BigDecimal minSalary = StaffValidator.validateStaff(
                "EMP-0001", "Al", "a@b.co", "QA", 1,
                new BigDecimal("10000.00"), "ACTIVE", LocalDate.of(1980, 1, 1));
        assertEquals(new BigDecimal("10000.00"), minSalary);

        BigDecimal maxSalary = StaffValidator.validateStaff(
                "EMP-999999", "N".repeat(80), "user.name+tag@company.co.in", "R".repeat(60), 99,
                new BigDecimal("10000000.00"), "TERMINATED", LocalDate.now());
        assertEquals(new BigDecimal("10000000.00"), maxSalary);
    }

    @Test
    void rejectsOutOfBoundsSalariesAndExcessDecimals() {
        assertThrows(ValidationException.class, () -> StaffValidator.validateStaff(
                "EMP-1001", "Aarav", "aarav@corp.com", "Dev", 1,
                new BigDecimal("9999.99"), "ACTIVE", LocalDate.now()));

        assertThrows(ValidationException.class, () -> StaffValidator.validateStaff(
                "EMP-1001", "Aarav", "aarav@corp.com", "Dev", 1,
                new BigDecimal("10000000.01"), "ACTIVE", LocalDate.now()));

        assertThrows(ValidationException.class, () -> StaffValidator.validateStaff(
                "EMP-1001", "Aarav", "aarav@corp.com", "Dev", 1,
                new BigDecimal("50000.123"), "ACTIVE", LocalDate.now()));
    }

    @Test
    void rejectsMalformedCodesEmailsDatesAndControlChars() {
        assertThrows(ValidationException.class, () -> StaffValidator.validateStaff(
                "BAD-12", "Aarav", "aarav@corp.com", "Dev", 1,
                new BigDecimal("50000.00"), "ACTIVE", LocalDate.now()));

        assertThrows(ValidationException.class, () -> StaffValidator.validateStaff(
                "EMP-1001", "Aarav", "not-an-email", "Dev", 1,
                new BigDecimal("50000.00"), "ACTIVE", LocalDate.now()));

        assertThrows(ValidationException.class, () -> StaffValidator.validateStaff(
                "EMP-1001", "Bad" + '\0' + "Name", "aarav@corp.com", "Dev", 1,
                new BigDecimal("50000.00"), "ACTIVE", LocalDate.now()));

        assertThrows(ValidationException.class, () -> StaffValidator.validateStaff(
                "EMP-1001", "Aarav", "aarav@corp.com", "Dev", 1,
                new BigDecimal("50000.00"), "ACTIVE", LocalDate.now().plusDays(1)));

        assertThrows(ValidationException.class, () -> StaffValidator.validateStaff(
                "EMP-1001", "Aarav", "aarav@corp.com", "Dev", 1,
                new BigDecimal("50000.00"), "UNKNOWN", LocalDate.now()));
    }
}
