package com.staffmanager.cli;

import com.staffmanager.dao.DepartmentDao;
import com.staffmanager.dao.StaffDao;
import com.staffmanager.db.ConnectionFactory;
import com.staffmanager.db.DatabaseConfig;
import com.staffmanager.model.Department;
import com.staffmanager.model.StaffMember;
import com.staffmanager.service.StaffService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Simple CLI entry point for verifying CRUD workflows from the terminal.
 */
public class StaffCliApp {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            printUsage();
            return;
        }
        boolean demo = false;
        int startIdx = 0;
        if ("--demo".equals(args[0])) {
            demo = true;
            startIdx = 1;
        }
        if (startIdx >= args.length) {
            printUsage();
            return;
        }

        DatabaseConfig config = DatabaseConfig.loadDefault(demo);
        ConnectionFactory factory = new ConnectionFactory(config);
        factory.initializeSchema();
        StaffService service = new StaffService(new DepartmentDao(factory), new StaffDao(factory));
        if (config.isDemoMode()) {
            service.seedDemoDataIfEmpty();
        }

        String cmd = args[startIdx];
        switch (cmd) {
            case "list-depts" -> {
                for (Department d : service.listDepartments()) {
                    System.out.printf("%-4d %-10s %s%n", d.getId(), d.getCode(), d.getName());
                }
            }
            case "list-staff" -> {
                List<StaffMember> list = service.searchStaff(null, null, null);
                for (StaffMember s : list) {
                    System.out.printf("%-4d %-10s %-20s %-26s %-18s %10s [%s]%n",
                            s.getId(), s.getEmployeeCode(), s.getFullName(), s.getEmail(),
                            s.getDepartmentName(), s.getSalary().toPlainString(), s.getStatus());
                }
            }
            case "add-dept" -> {
                if (args.length < startIdx + 3) {
                    System.err.println("Usage: add-dept <CODE> <NAME>");
                    return;
                }
                Department d = service.createDepartment(args[startIdx + 1], args[startIdx + 2]);
                System.out.println("Created department: " + d.getId() + " (" + d.getCode() + " - " + d.getName() + ")");
            }
            case "add-staff" -> {
                if (args.length < startIdx + 8) {
                    System.err.println("Usage: add-staff <EMP-CODE> <NAME> <EMAIL> <ROLE> <DEPT_ID> <SALARY> <HIRE_DATE>");
                    return;
                }
                StaffMember s = service.createStaff(
                        args[startIdx + 1], args[startIdx + 2], args[startIdx + 3], args[startIdx + 4],
                        Integer.parseInt(args[startIdx + 5]), new BigDecimal(args[startIdx + 6]),
                        "ACTIVE", LocalDate.parse(args[startIdx + 7]));
                System.out.println("Created staff: " + s.getEmployeeCode() + " | " + s.getFullName());
            }
            case "summary" -> {
                Map<String, Object> sum = service.getSummary();
                System.out.printf("Staff: %s | Active: %s | On Leave: %s | Departments: %s | Active Payroll: %s%n",
                        sum.get("totalStaff"), sum.get("activeStaff"), sum.get("onLeaveStaff"),
                        sum.get("totalDepartments"), sum.get("totalPayroll"));
            }
            default -> printUsage();
        }
    }

    private static void printUsage() {
        System.out.println("Staff Management CLI Commands:");
        System.out.println("  [--demo] list-depts");
        System.out.println("  [--demo] list-staff");
        System.out.println("  [--demo] add-dept <CODE> <NAME>");
        System.out.println("  [--demo] add-staff <EMP-CODE> <NAME> <EMAIL> <ROLE> <DEPT_ID> <SALARY> <YYYY-MM-DD>");
        System.out.println("  [--demo] summary");
    }
}
