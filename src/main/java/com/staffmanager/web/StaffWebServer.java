package com.staffmanager.web;

import com.staffmanager.dao.DepartmentDao;
import com.staffmanager.dao.StaffDao;
import com.staffmanager.db.ConnectionFactory;
import com.staffmanager.db.DatabaseConfig;
import com.staffmanager.model.Department;
import com.staffmanager.model.StaffMember;
import com.staffmanager.service.StaffService;
import com.staffmanager.util.JsonUtil;
import com.staffmanager.validation.ValidationException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.awt.Desktop;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

/**
 * Local PC Web Dashboard & REST API Server for the Internal Staff Management Utility.
 */
public class StaffWebServer {

    private static final int PORT = 8085;
    private static final Path FRONTEND_HTML = Path.of("frontend", "index.html");

    public static void main(String[] args) throws Exception {
        boolean demoMode = Arrays.asList(args).contains("--demo");
        DatabaseConfig config = DatabaseConfig.loadDefault(demoMode);
        ConnectionFactory factory = new ConnectionFactory(config);
        factory.initializeSchema();

        StaffService service = new StaffService(new DepartmentDao(factory), new StaffDao(factory));
        if (config.isDemoMode()) {
            service.seedDemoDataIfEmpty();
        }

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", PORT), 0);
        server.createContext("/", ex -> handleStatic(ex));
        server.createContext("/api/summary", ex -> handleSummary(ex, service, config.isDemoMode()));
        server.createContext("/api/export.csv", ex -> handleExport(ex, service));
        server.createContext("/api/departments", ex -> handleDepartments(ex, service));
        server.createContext("/api/staff", ex -> handleStaff(ex, service));
        server.setExecutor(null);
        server.start();

        String url = "http://127.0.0.1:" + PORT;
        String modeLabel = config.isDemoMode() ? "H2 In-Memory Demo (MySQL Mode)" : "MySQL (" + config.getUrl() + ")";
        System.out.println("Internal Staff Management Utility running at " + url);
        System.out.println("Database Mode: " + modeLabel);
        System.out.println("Press Ctrl+C to stop.");

        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI.create(url));
            }
        } catch (Exception ignored) {
            // Headless environments can open the URL manually
        }
    }

    private static void handleStatic(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, JsonUtil.errorJson("Method not allowed."));
            return;
        }
        if (!Files.exists(FRONTEND_HTML)) {
            sendJson(ex, 404, JsonUtil.errorJson("frontend/index.html not found."));
            return;
        }
        byte[] html = Files.readAllBytes(FRONTEND_HTML);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.sendResponseHeaders(200, html.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(html);
        }
    }

    private static void handleSummary(HttpExchange ex, StaffService service, boolean demoMode) throws IOException {
        try {
            Map<String, Object> summary = service.getSummary();
            String json = "{"
                    + "\"totalStaff\":" + summary.get("totalStaff") + ","
                    + "\"activeStaff\":" + summary.get("activeStaff") + ","
                    + "\"onLeaveStaff\":" + summary.get("onLeaveStaff") + ","
                    + "\"totalDepartments\":" + summary.get("totalDepartments") + ","
                    + "\"totalPayroll\":" + ((BigDecimal) summary.get("totalPayroll")).toPlainString() + ","
                    + "\"mode\":" + JsonUtil.quote(demoMode ? "H2 Demo (MySQL Mode)" : "MySQL")
                    + "}";
            sendJson(ex, 200, json);
        } catch (SQLException e) {
            sendJson(ex, 500, JsonUtil.errorJson("Database error: " + e.getMessage()));
        }
    }

    private static void handleExport(HttpExchange ex, StaffService service) throws IOException {
        try {
            byte[] csv = service.exportCsv().getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().set("Content-Type", "text/csv; charset=utf-8");
            ex.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"staff_export.csv\"");
            ex.sendResponseHeaders(200, csv.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(csv);
            }
        } catch (SQLException e) {
            sendJson(ex, 500, JsonUtil.errorJson("Export failed: " + e.getMessage()));
        }
    }

    private static void handleDepartments(HttpExchange ex, StaffService service) throws IOException {
        String method = ex.getRequestMethod().toUpperCase();
        String path = ex.getRequestURI().getPath();
        try {
            if ("GET".equals(method)) {
                List<Department> depts = service.listDepartments();
                String json = "[" + depts.stream().map(Department::toJson).collect(Collectors.joining(",")) + "]";
                sendJson(ex, 200, json);
                return;
            }
            if ("POST".equals(method)) {
                Map<String, String> body = JsonUtil.parseFlatObject(readBody(ex));
                Department created = service.createDepartment(body.get("code"), body.get("name"));
                sendJson(ex, 201, created.toJson());
                return;
            }
            if ("DELETE".equals(method) && path.startsWith("/api/departments/")) {
                int id = Integer.parseInt(path.substring("/api/departments/".length()));
                service.deleteDepartment(id);
                sendJson(ex, 200, "{\"deleted\":" + id + "}");
                return;
            }
            sendJson(ex, 404, JsonUtil.errorJson("Endpoint not found."));
        } catch (ValidationException e) {
            sendJson(ex, 400, JsonUtil.validationErrorJson(e.getMessage(), e.getFieldErrors()));
        } catch (IllegalStateException e) {
            sendJson(ex, 409, JsonUtil.errorJson(e.getMessage()));
        } catch (NoSuchElementException e) {
            sendJson(ex, 404, JsonUtil.errorJson(e.getMessage()));
        } catch (IllegalArgumentException e) {
            sendJson(ex, 400, JsonUtil.errorJson("Invalid input: " + e.getMessage()));
        } catch (SQLException e) {
            sendJson(ex, 500, JsonUtil.errorJson("Database error: " + e.getMessage()));
        }
    }

    private static void handleStaff(HttpExchange ex, StaffService service) throws IOException {
        String method = ex.getRequestMethod().toUpperCase();
        String path = ex.getRequestURI().getPath();
        try {
            if ("GET".equals(method)) {
                Map<String, String> qs = parseQuery(ex.getRequestURI().getRawQuery());
                String q = qs.get("q");
                Integer deptId = parseOptionalInt(qs.get("departmentId"));
                String status = qs.get("status");
                List<StaffMember> items = service.searchStaff(q, deptId, status);
                String json = "[" + items.stream().map(StaffMember::toJson).collect(Collectors.joining(",")) + "]";
                sendJson(ex, 200, json);
                return;
            }
            if ("POST".equals(method)) {
                Map<String, String> body = JsonUtil.parseFlatObject(readBody(ex));
                StaffMember created = service.createStaff(
                        body.get("employeeCode"),
                        body.get("fullName"),
                        body.get("email"),
                        body.get("role"),
                        parseOptionalInt(body.get("departmentId")),
                        parseOptionalDecimal(body.get("salary")),
                        body.get("status"),
                        parseOptionalDate(body.get("hireDate")));
                sendJson(ex, 201, created.toJson());
                return;
            }
            if ("PUT".equals(method) && path.startsWith("/api/staff/")) {
                int id = Integer.parseInt(path.substring("/api/staff/".length()));
                Map<String, String> body = JsonUtil.parseFlatObject(readBody(ex));
                StaffMember updated = service.updateStaff(
                        id,
                        body.get("fullName"),
                        body.get("email"),
                        body.get("role"),
                        parseOptionalInt(body.get("departmentId")),
                        parseOptionalDecimal(body.get("salary")),
                        body.get("status"),
                        parseOptionalDate(body.get("hireDate")));
                sendJson(ex, 200, updated.toJson());
                return;
            }
            if ("DELETE".equals(method) && path.startsWith("/api/staff/")) {
                int id = Integer.parseInt(path.substring("/api/staff/".length()));
                service.deleteStaff(id);
                sendJson(ex, 200, "{\"deleted\":" + id + "}");
                return;
            }
            sendJson(ex, 404, JsonUtil.errorJson("Endpoint not found."));
        } catch (ValidationException e) {
            sendJson(ex, 400, JsonUtil.validationErrorJson(e.getMessage(), e.getFieldErrors()));
        } catch (NoSuchElementException e) {
            sendJson(ex, 404, JsonUtil.errorJson(e.getMessage()));
        } catch (DateTimeParseException | IllegalArgumentException e) {
            sendJson(ex, 400, JsonUtil.errorJson("Invalid input format: " + e.getMessage()));
        } catch (SQLException e) {
            sendJson(ex, 500, JsonUtil.errorJson("Database error: " + e.getMessage()));
        }
    }

    private static String readBody(HttpExchange ex) throws IOException {
        try (InputStream is = ex.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void sendJson(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> map = new LinkedHashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) return map;
        for (String pair : rawQuery.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    private static Integer parseOptionalInt(String val) {
        if (val == null || val.isBlank()) return null;
        return Integer.parseInt(val.trim());
    }

    private static BigDecimal parseOptionalDecimal(String val) {
        if (val == null || val.isBlank()) return null;
        return new BigDecimal(val.trim());
    }

    private static LocalDate parseOptionalDate(String val) {
        if (val == null || val.isBlank()) return null;
        return LocalDate.parse(val.trim());
    }
}
