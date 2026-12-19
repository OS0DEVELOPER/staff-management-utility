package com.staffmanager.util;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lightweight, zero-dependency JSON utilities for the local REST API.
 */
public final class JsonUtil {

    private JsonUtil() {}

    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    public static String quote(String value) {
        return value == null ? "null" : "\"" + escape(value) + "\"";
    }

    public static String errorJson(String message) {
        return "{\"error\":" + quote(message) + "}";
    }

    public static String validationErrorJson(String message, Map<String, String> fields) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"error\":").append(quote(message)).append(",\"fields\":{");
        boolean first = true;
        for (Map.Entry<String, String> entry : fields.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append(quote(entry.getKey())).append(":").append(quote(entry.getValue()));
        }
        sb.append("}}");
        return sb.toString();
    }

    /**
     * Parses a flat JSON object (string, number, boolean, or null values) into a String map.
     */
    public static Map<String, String> parseFlatObject(String json) {
        Map<String, String> result = new LinkedHashMap<>();
        if (json == null) {
            return result;
        }
        String trimmed = json.trim();
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) {
            throw new IllegalArgumentException("Request body must be a JSON object.");
        }
        int i = 1;
        int end = trimmed.length() - 1;
        while (i < end) {
            i = skipWhitespace(trimmed, i, end);
            if (i >= end) break;
            if (trimmed.charAt(i) == ',') {
                i++;
                continue;
            }
            if (trimmed.charAt(i) != '"') {
                throw new IllegalArgumentException("Expected JSON string key at position " + i);
            }
            int[] next = new int[1];
            String key = readJsonString(trimmed, i, next);
            i = skipWhitespace(trimmed, next[0], end);
            if (i >= end || trimmed.charAt(i) != ':') {
                throw new IllegalArgumentException("Expected ':' after key '" + key + "'");
            }
            i = skipWhitespace(trimmed, i + 1, end);
            if (i >= end) {
                throw new IllegalArgumentException("Missing value for key '" + key + "'");
            }
            char ch = trimmed.charAt(i);
            if (ch == '"') {
                String val = readJsonString(trimmed, i, next);
                result.put(key, val);
                i = next[0];
            } else {
                int startVal = i;
                while (i < end && trimmed.charAt(i) != ',') {
                    i++;
                }
                String rawVal = trimmed.substring(startVal, i).trim();
                if ("null".equals(rawVal)) {
                    result.put(key, null);
                } else {
                    result.put(key, rawVal);
                }
            }
        }
        return result;
    }

    private static int skipWhitespace(String s, int i, int end) {
        while (i < end && Character.isWhitespace(s.charAt(i))) {
            i++;
        }
        return i;
    }

    private static String readJsonString(String s, int startQuote, int[] nextPos) {
        StringBuilder sb = new StringBuilder();
        int i = startQuote + 1;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '\\') {
                i++;
                if (i >= s.length()) throw new IllegalArgumentException("Unterminated escape sequence.");
                char esc = s.charAt(i);
                switch (esc) {
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/' -> sb.append('/');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'u' -> {
                        if (i + 4 >= s.length()) throw new IllegalArgumentException("Invalid unicode escape.");
                        String hex = s.substring(i + 1, i + 5);
                        sb.append((char) Integer.parseInt(hex, 16));
                        i += 4;
                    }
                    default -> throw new IllegalArgumentException("Invalid escape character: \\" + esc);
                }
            } else if (c == '"') {
                nextPos[0] = i + 1;
                return sb.toString();
            } else {
                sb.append(c);
            }
            i++;
        }
        throw new IllegalArgumentException("Unterminated JSON string.");
    }
}
