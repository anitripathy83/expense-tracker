package com.expensetracker.ui.utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.expensetracker.ui.models.Expense;

import java.io.*;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public class ApiClient {

    // Override with -Dexpensetracker.api.url=... if the backend runs on another port
    private static final String BASE_URL =
            System.getProperty("expensetracker.api.url", "http://localhost:8080/api/expenses");
    private static final Gson GSON = new GsonBuilder().create();

    // ── GET all expenses ──────────────────────────────────────────────────────
    public static List<Expense> getAllExpenses() throws IOException {
        String json = get(BASE_URL);
        Type listType = new TypeToken<List<Expense>>() {}.getType();
        return GSON.fromJson(json, listType);
    }

    // ── GET summary: total ────────────────────────────────────────────────────
    public static BigDecimal getTotalExpenses() throws IOException {
        String json = get(BASE_URL + "/summary/total");
        Type mapType = new TypeToken<Map<String, BigDecimal>>() {}.getType();
        Map<String, BigDecimal> map = GSON.fromJson(json, mapType);
        return map.getOrDefault("total", BigDecimal.ZERO);
    }

    // ── GET summary: by category ──────────────────────────────────────────────
    public static Map<String, BigDecimal> getTotalByCategory() throws IOException {
        String json = get(BASE_URL + "/summary/by-category");
        Type mapType = new TypeToken<Map<String, BigDecimal>>() {}.getType();
        return GSON.fromJson(json, mapType);
    }

    // ── POST create expense ───────────────────────────────────────────────────
    public static Expense createExpense(Expense expense) throws IOException {
        String body = GSON.toJson(expense);
        String response = post(BASE_URL, body);
        return GSON.fromJson(response, Expense.class);
    }

    // ── PUT update expense ────────────────────────────────────────────────────
    public static Expense updateExpense(Long id, Expense expense) throws IOException {
        String body = GSON.toJson(expense);
        String response = put(BASE_URL + "/" + id, body);
        return GSON.fromJson(response, Expense.class);
    }

    // ── DELETE expense ────────────────────────────────────────────────────────
    public static void deleteExpense(Long id) throws IOException {
        delete(BASE_URL + "/" + id);
    }

    // ── HTTP Helpers ──────────────────────────────────────────────────────────

    private static String get(String urlStr) throws IOException {
        HttpURLConnection conn = openConnection(urlStr, "GET");
        return readResponse(conn);
    }

    private static String post(String urlStr, String body) throws IOException {
        HttpURLConnection conn = openConnection(urlStr, "POST");
        writeBody(conn, body);
        return readResponse(conn);
    }

    private static String put(String urlStr, String body) throws IOException {
        HttpURLConnection conn = openConnection(urlStr, "PUT");
        writeBody(conn, body);
        return readResponse(conn);
    }

    private static void delete(String urlStr) throws IOException {
        HttpURLConnection conn = openConnection(urlStr, "DELETE");
        readResponse(conn);
    }

    private static HttpURLConnection openConnection(String urlStr, String method) throws IOException {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Accept", "application/json");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);
        return conn;
    }

    private static void writeBody(HttpURLConnection conn, String body) throws IOException {
        conn.setDoOutput(true);
        try (OutputStream os = conn.getOutputStream()) {
            os.write(body.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static String readResponse(HttpURLConnection conn) throws IOException {
        int code = conn.getResponseCode();
        boolean ok = code >= 200 && code < 300;
        try {
            String body = readAll(ok ? conn.getInputStream() : conn.getErrorStream());
            if (!ok) throw new ApiException(code, errorMessage(code, body));
            return body;
        } finally {
            conn.disconnect();
        }
    }

    /** The backend explains errors in the "detail" field of a JSON problem response. */
    private static String errorMessage(int code, String body) {
        try {
            JsonObject problem = GSON.fromJson(body, JsonObject.class);
            if (problem != null && problem.has("detail")) return problem.get("detail").getAsString();
        } catch (JsonParseException | IllegalStateException | UnsupportedOperationException e) {
            // not a JSON problem response, use the generic message
        }
        return "The server returned an error (HTTP " + code + ").";
    }

    private static String readAll(InputStream is) throws IOException {
        if (is == null) return "";
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            return sb.toString();
        }
    }
}
