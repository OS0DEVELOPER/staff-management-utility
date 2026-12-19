package com.staffmanager.dao;

import com.staffmanager.db.ConnectionFactory;
import com.staffmanager.model.Department;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DepartmentDao {
    private final ConnectionFactory connectionFactory;

    public DepartmentDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public Department create(String code, String name) throws SQLException {
        String sql = "INSERT INTO departments (code, name) VALUES (?, ?)";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, code);
            ps.setString(2, name);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    return findById(id).orElseThrow(() -> new SQLException("Failed to fetch created department."));
                }
            }
        }
        throw new SQLException("Department insert succeeded without returning generated key.");
    }

    public Optional<Department> findById(int id) throws SQLException {
        String sql = "SELECT id, code, name, created_at FROM departments WHERE id = ?";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public Optional<Department> findByCode(String code) throws SQLException {
        String sql = "SELECT id, code, name, created_at FROM departments WHERE UPPER(code) = UPPER(?)";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public Optional<Department> findByName(String name) throws SQLException {
        String sql = "SELECT id, code, name, created_at FROM departments WHERE LOWER(name) = LOWER(?)";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public List<Department> findAll() throws SQLException {
        String sql = "SELECT id, code, name, created_at FROM departments ORDER BY name ASC";
        List<Department> list = new ArrayList<>();
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM departments WHERE id = ?";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new IllegalStateException("Cannot delete department because staff members are still assigned to it.", ex);
        }
    }

    private Department mapRow(ResultSet rs) throws SQLException {
        return new Department(
                rs.getInt("id"),
                rs.getString("code"),
                rs.getString("name"),
                String.valueOf(rs.getTimestamp("created_at")));
    }
}
