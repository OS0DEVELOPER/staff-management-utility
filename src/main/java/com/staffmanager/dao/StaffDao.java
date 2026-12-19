package com.staffmanager.dao;

import com.staffmanager.db.ConnectionFactory;
import com.staffmanager.model.StaffMember;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class StaffDao {
    private static final String BASE_SELECT = """
            SELECT s.id, s.employee_code, s.full_name, s.email, s.role,
                   s.department_id, d.name AS department_name,
                   s.salary, s.status, s.hire_date, s.updated_at
            FROM staff s
            INNER JOIN departments d ON s.department_id = d.id
            """;

    private final ConnectionFactory connectionFactory;

    public StaffDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public StaffMember create(
            String employeeCode,
            String fullName,
            String email,
            String role,
            int departmentId,
            BigDecimal salary,
            String status,
            LocalDate hireDate) throws SQLException {
        String sql = """
                INSERT INTO staff (employee_code, full_name, email, role, department_id, salary, status, hire_date)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, employeeCode);
            ps.setString(2, fullName);
            ps.setString(3, email);
            ps.setString(4, role);
            ps.setInt(5, departmentId);
            ps.setBigDecimal(6, salary);
            ps.setString(7, status);
            ps.setDate(8, Date.valueOf(hireDate));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    return findById(id).orElseThrow(() -> new SQLException("Created staff record not found."));
                }
            }
        }
        throw new SQLException("Staff insert succeeded without returning generated key.");
    }

    public Optional<StaffMember> findById(int id) throws SQLException {
        String sql = BASE_SELECT + " WHERE s.id = ?";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public Optional<StaffMember> findByEmployeeCode(String employeeCode) throws SQLException {
        String sql = BASE_SELECT + " WHERE UPPER(s.employee_code) = UPPER(?)";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, employeeCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public Optional<StaffMember> findByEmail(String email) throws SQLException {
        String sql = BASE_SELECT + " WHERE LOWER(s.email) = LOWER(?)";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public List<StaffMember> search(String query, Integer departmentId, String status) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (query != null && !query.isBlank()) {
            String like = "%" + query.trim().toLowerCase() + "%";
            sql.append(" AND (LOWER(s.employee_code) LIKE ? OR LOWER(s.full_name) LIKE ? OR LOWER(s.email) LIKE ? OR LOWER(s.role) LIKE ?)");
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (departmentId != null && departmentId > 0) {
            sql.append(" AND s.department_id = ?");
            params.add(departmentId);
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND UPPER(s.status) = UPPER(?)");
            params.add(status.trim());
        }

        sql.append(" ORDER BY s.id DESC");

        List<StaffMember> list = new ArrayList<>();
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Optional<StaffMember> update(
            int id,
            String fullName,
            String email,
            String role,
            int departmentId,
            BigDecimal salary,
            String status,
            LocalDate hireDate) throws SQLException {
        String sql = """
                UPDATE staff
                SET full_name = ?, email = ?, role = ?, department_id = ?,
                    salary = ?, status = ?, hire_date = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, email);
            ps.setString(3, role);
            ps.setInt(4, departmentId);
            ps.setBigDecimal(5, salary);
            ps.setString(6, status);
            ps.setDate(7, Date.valueOf(hireDate));
            ps.setInt(8, id);
            if (ps.executeUpdate() == 0) {
                return Optional.empty();
            }
        }
        return findById(id);
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM staff WHERE id = ?";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public int countByDepartment(int departmentId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM staff WHERE department_id = ?";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, departmentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private StaffMember mapRow(ResultSet rs) throws SQLException {
        return new StaffMember(
                rs.getInt("id"),
                rs.getString("employee_code"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("role"),
                rs.getInt("department_id"),
                rs.getString("department_name"),
                rs.getBigDecimal("salary"),
                rs.getString("status"),
                rs.getDate("hire_date").toLocalDate(),
                String.valueOf(rs.getTimestamp("updated_at")));
    }
}
