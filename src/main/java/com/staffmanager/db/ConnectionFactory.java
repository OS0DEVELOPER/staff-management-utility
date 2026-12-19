package com.staffmanager.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Creates JDBC connections and initializes the relational schema.
 */
public class ConnectionFactory {
    private final DatabaseConfig config;

    public ConnectionFactory(DatabaseConfig config) {
        this.config = config;
    }

    public DatabaseConfig getConfig() {
        return config;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(config.getUrl(), config.getUser(), config.getPassword());
    }

    public void initializeSchema() throws SQLException {
        String createDepartments = """
                CREATE TABLE IF NOT EXISTS departments (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    code VARCHAR(16) NOT NULL UNIQUE,
                    name VARCHAR(60) NOT NULL UNIQUE,
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """;

        String createStaff = """
                CREATE TABLE IF NOT EXISTS staff (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    employee_code VARCHAR(16) NOT NULL UNIQUE,
                    full_name VARCHAR(80) NOT NULL,
                    email VARCHAR(120) NOT NULL UNIQUE,
                    role VARCHAR(60) NOT NULL,
                    department_id INT NOT NULL,
                    salary DECIMAL(12, 2) NOT NULL,
                    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
                    hire_date DATE NOT NULL,
                    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    CONSTRAINT fk_staff_department
                        FOREIGN KEY (department_id) REFERENCES departments(id)
                        ON DELETE RESTRICT
                        ON UPDATE CASCADE,
                    CONSTRAINT chk_staff_salary CHECK (salary >= 10000.00 AND salary <= 10000000.00),
                    CONSTRAINT chk_staff_status CHECK (status IN ('ACTIVE', 'ON_LEAVE', 'TERMINATED'))
                )
                """;

        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(createDepartments);
            stmt.execute(createStaff);
        }
    }
}
