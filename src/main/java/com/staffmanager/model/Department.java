package com.staffmanager.model;

import com.staffmanager.util.JsonUtil;

public class Department {
    private final int id;
    private final String code;
    private final String name;
    private final String createdAt;

    public Department(int id, String code, String name, String createdAt) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getCreatedAt() { return createdAt; }

    public String toJson() {
        return "{"
                + "\"id\":" + id + ","
                + "\"code\":" + JsonUtil.quote(code) + ","
                + "\"name\":" + JsonUtil.quote(name) + ","
                + "\"createdAt\":" + JsonUtil.quote(createdAt)
                + "}";
    }
}
