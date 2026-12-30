package com.expensetracker.ui.utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.expensetracker.ui.models.Expense;

import java.io.*;
import java.lang.reflect.Type;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public class ApiClient {

    private static final String BASE_URL = "http://localhost:8080/api/expenses";
    private static final Gson GSON = new GsonBuilder().create();

    // ── GET all expenses ──────────────────────────────────────────────────────
    public static List<Expense> getAllExpenses() throws IOException {
        String json = get(BASE_URL);
        Type listType = new TypeToken<List<Expense>>() {}.getType();
        return GSON.fromJson(json, listType);
    }

    // ── GET summary: total ────────────────────────────────────────────────────
    public static double getTotalExpenses() throws IOException {
        String json = get(BASE_URL + "/summary/total");
        Type mapType = new TypeToken<Map<String, Double>>() {}.getType();
        Map<String, Double> map = GSON.fromJson(json, mapType);
        return map.getOrDefault("total", 0.0);
    }

    // ── GET summary: by category ──────────────────────────────────────────────
    public static Map<String, Double> getTotalByCategory() throws IOException {
        String json = get(BASE_URL + "/summary/by-category");
        Type mapType = new TypeToken<Map<String, Double>>() {}.getType();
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
        conn.getResponseCode(); // trigger the request
        conn.disconnect();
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
        InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        if (is == null) return "";
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            return sb.toString();
        } finally {
            conn.disconnect();
        }
    }
}
