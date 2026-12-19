package com.staffmanager;

import com.staffmanager.dao.DepartmentDao;
import com.staffmanager.dao.StaffDao;
import com.staffmanager.db.ConnectionFactory;
import com.staffmanager.db.DatabaseConfig;
import com.staffmanager.model.Department;
import com.staffmanager.model.StaffMember;
import com.staffmanager.service.StaffService;
import com.staffmanager.validation.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end functional and integration tests verifying CRUD workflows,
 * relational data integrity, and SQL/backend defect fixes.
 */
class StaffIntegrationTest {

    private StaffService service;

    @BeforeEach
    void setUp() throws SQLException {
        String dbName = "test_" + UUID.randomUUID().toString().replace("-", "");
        ConnectionFactory factory = new ConnectionFactory(DatabaseConfig.h2MySqlMode(dbName));
        factory.initializeSchema();
        service = new StaffService(new DepartmentDao(factory), new StaffDao(factory));
    }

    @Test
    void fullCrudLifecycleAndJoinDepartmentResolution() throws SQLException {
        Department eng = service.createDepartment("ENG", "Engineering");
        Department qa = service.createDepartment("QA", "Quality Engineering");

        StaffMember created = service.createStaff(
                "EMP-2001", "Riya Patil", "riya.patil@company.com", "Backend Developer",
                eng.getId(), new BigDecimal("750000.00"), "ACTIVE", LocalDate.of(2025, 3, 10));
        assertEquals("Engineering", created.getDepartmentName());
        assertEquals("EMP-2001", created.getEmployeeCode());

        // Transfer department & adjust salary while preserving untouched fields
        StaffMember updated = service.updateStaff(
                created.getId(), null, null, "SDET", qa.getId(),
                new BigDecimal("820000.00"), "ON_LEAVE", null);
        assertEquals("Riya Patil", updated.getFullName());
        assertEquals("riya.patil@company.com", updated.getEmail());
        assertEquals("Quality Engineering", updated.getDepartmentName());
        assertEquals("ON_LEAVE", updated.getStatus());

        // Search & filter verification
        List<StaffMember> filtered = service.searchStaff("riya", qa.getId(), "ON_LEAVE");
        assertEquals(1, filtered.size());
        assertEquals(created.getId(), filtered.get(0).getId());

        service.deleteStaff(created.getId());
        assertTrue(service.searchStaff(null, null, null).isEmpty());
    }

    @Test
    void enforcesForeignKeyAndDepartmentDeleteRestriction() throws SQLException {
        // Non-existent department ID must be rejected
        assertThrows(ValidationException.class, () -> service.createStaff(
                "EMP-3001", "Karan Shah", "karan@company.com", "Analyst",
                9999, new BigDecimal("500000.00"), "ACTIVE", LocalDate.of(2025, 1, 5)));

        Department ops = service.createDepartment("OPS", "IT Operations");
        StaffMember member = service.createStaff(
                "EMP-3002", "Karan Shah", "karan@company.com", "SysAdmin",
                ops.getId(), new BigDecimal("550000.00"), "ACTIVE", LocalDate.of(2025, 1, 5));

        // Deleting a department with assigned staff must fail (relational integrity)
        assertThrows(IllegalStateException.class, () -> service.deleteDepartment(ops.getId()));

        // Once staff member is removed, department deletion succeeds cleanly
        service.deleteStaff(member.getId());
        assertDoesNotThrow(() -> service.deleteDepartment(ops.getId()));
        assertTrue(service.listDepartments().isEmpty());
    }

    @Test
    void rejectsCaseInsensitiveDuplicateEmailAndDuplicateEmployeeCode() throws SQLException {
        Department eng = service.createDepartment("ENG", "Engineering");
        service.createStaff(
                "EMP-4001", "Neha Verma", "Neha.Verma@Company.com", "Engineer",
                eng.getId(), new BigDecimal("600000.00"), "ACTIVE", LocalDate.of(2024, 9, 1));

        // Regression test: case-insensitive email collision
        assertThrows(ValidationException.class, () -> service.createStaff(
                "EMP-4002", "Another User", "neha.verma@company.com", "Engineer",
                eng.getId(), new BigDecimal("600000.00"), "ACTIVE", LocalDate.of(2024, 9, 1)));

        // Duplicate employee code collision
        assertThrows(ValidationException.class, () -> service.createStaff(
                "emp-4001", "Another User", "unique@company.com", "Engineer",
                eng.getId(), new BigDecimal("600000.00"), "ACTIVE", LocalDate.of(2024, 9, 1)));
    }
}
